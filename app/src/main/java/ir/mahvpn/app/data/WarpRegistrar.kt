package ir.mahvpn.app.data

import android.util.Base64
import ir.mahvpn.app.config.WarpRegistration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URL
import java.security.KeyPairGenerator
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.X509TrustManager

/**
 * Registers THIS device with Cloudflare WARP and enrolls a MASQUE key,
 * the same two-step flow the open-source `usque` client uses:
 *   1. POST /reg with a throwaway Curve25519 key (tunnel_type=wireguard)
 *      to create the free device + get its tunnel addresses;
 *   2. generate a P-256 key pair on-device and PATCH /reg/{id} to enroll
 *      it with tunnel_type=masque.
 * Afterwards it also reads the MASQUE edge's certificate public key
 * straight from 162.159.198.2:443, so the resulting profile can pin the
 * endpoint instead of skipping verification.
 *
 * Everything stays on-device; the private key never leaves the phone.
 */
object WarpRegistrar {

    private const val API = "https://api.cloudflareclient.com/v0a4471/reg"
    private const val EDGE_HOST = "162.159.198.2"
    private const val EDGE_SNI = "consumer-masque.cloudflareclient.com"

    suspend fun register(): WarpRegistration? = withContext(Dispatchers.IO) {
        runCatching {
            // 1) create the device with a throwaway WireGuard key
            val random = SecureRandom()
            val wgKey = ByteArray(32).also { random.nextBytes(it) }
            val serial = (1..16).map { "0123456789abcdef"[random.nextInt(16)] }
                .joinToString("")
            val tos = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
                .apply { timeZone = TimeZone.getTimeZone("UTC") }
                .format(Date())
            val regBody = JSONObject()
                .put("key", Base64.encodeToString(wgKey, Base64.NO_WRAP))
                .put("install_id", "")
                .put("fcm_token", "")
                .put("tos", tos)
                .put("model", "PC")
                .put("serial_number", serial)
                .put("os_version", "")
                .put("key_type", "curve25519")
                .put("tunnel_type", "wireguard")
                .put("locale", "en_US")
            val regResp = request("POST", API, regBody, null) ?: return@runCatching null
            val id = regResp.optString("id")
            val token = regResp.optString("token")
            val addresses = regResp.optJSONObject("config")
                ?.optJSONObject("interface")
                ?.optJSONObject("addresses")
            val v4 = addresses?.optString("v4").orEmpty()
            val v6 = addresses?.optString("v6").orEmpty()
            if (id.isBlank() || token.isBlank() || v4.isBlank()) return@runCatching null

            // 2) enroll this device's own P-256 key for MASQUE
            val keyPair = KeyPairGenerator.getInstance("EC").apply {
                initialize(ECGenParameterSpec("secp256r1"))
            }.generateKeyPair()
            val privateKeyB64 = Base64.encodeToString(keyPair.private.encoded, Base64.NO_WRAP)
            val publicKeyB64 = Base64.encodeToString(keyPair.public.encoded, Base64.NO_WRAP)
            val patchBody = JSONObject()
                .put("key", publicKeyB64)
                .put("key_type", "secp256r1")
                .put("tunnel_type", "masque")
            request("PATCH", "$API/$id", patchBody, token) ?: return@runCatching null

            // 3) best effort: pin material from the edge itself
            val (edgeKey, edgeCertHash) = fetchEdgePinMaterial()
            WarpRegistration(
                privateKeyB64 = privateKeyB64,
                addressV4 = "$v4/32",
                addressV6 = if (v6.isBlank()) "" else "$v6/128",
                edgePublicKeyB64 = edgeKey,
                edgeCertSha256Hex = edgeCertHash
            )
        }.getOrNull()
    }

    private fun request(
        method: String,
        url: String,
        body: JSONObject,
        bearer: String?
    ): JSONObject? = runCatching {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.setRequestProperty("User-Agent", "WARP for Android")
        conn.setRequestProperty("CF-Client-Version", "a-6.35-4471")
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        if (bearer != null) conn.setRequestProperty("Authorization", "Bearer $bearer")
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.doOutput = true
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        if (conn.responseCode != 200) return@runCatching null
        JSONObject(conn.inputStream.bufferedReader().readText())
    }.getOrNull()

    /**
     * Reads the MASQUE edge's pin material from its TLS certificate:
     * (SPKI as base64 DER, certificate SHA-256 as lowercase hex).
     */
    private fun fetchEdgePinMaterial(): Pair<String?, String?> {
        var chain: Array<out X509Certificate>? = null
        val result = runCatching {
            val trustManager = object : X509TrustManager {
                override fun checkClientTrusted(c: Array<out X509Certificate>?, a: String?) {}
                override fun checkServerTrusted(c: Array<out X509Certificate>?, a: String?) {
                    chain = c
                }
                override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
            }
            val sslContext = SSLContext.getInstance("TLS").apply {
                init(null, arrayOf(trustManager), SecureRandom())
            }
            val socket = sslContext.socketFactory.createSocket() as SSLSocket
            socket.connect(InetSocketAddress(EDGE_HOST, 443), 10000)
            socket.soTimeout = 10000
            socket.sslParameters = socket.sslParameters.apply {
                serverNames = listOf(SNIHostName(EDGE_SNI))
            }
            socket.startHandshake()
            socket.close()
        }
        if (result.isFailure) return null to null
        val leaf = chain?.firstOrNull() ?: return null to null
        val spki = leaf.publicKey?.encoded?.let {
            Base64.encodeToString(it, Base64.NO_WRAP)
        }
        val hash = runCatching {
            java.security.MessageDigest.getInstance("SHA-256")
                .digest(leaf.encoded)
                .joinToString("") { "%02x".format(it) }
        }.getOrNull()
        return spki to hash
    }
}
