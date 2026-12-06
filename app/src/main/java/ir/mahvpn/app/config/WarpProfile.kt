package ir.mahvpn.app.config

import ir.mahvpn.app.model.SavedConfig
import org.json.JSONArray
import org.json.JSONObject

/**
 * Built-in Cloudflare WARP server over the MASQUE protocol (CONNECT-IP,
 * RFC 9484), using the Xray core's native `masque` outbound — the same
 * approach MSN-GUARD and MahsaNG-style clients use for difficult networks:
 * the tunnel runs inside HTTPS (HTTP/2 over TCP 443), so it survives
 * networks where UDP is throttled or blocked.
 *
 * The device registration below was created for MahVPN through
 * Cloudflare's public WARP registration API (register a WireGuard key,
 * then enroll a P-256 key with tunnel_type=masque, exactly like the
 * open-source `usque` client does). It is a free, shared registration;
 * if it is ever rate-limited, the app can move to per-device
 * registration without changing this profile's shape.
 *
 * Note on verification: the shared fallback registration uses
 * `allowInsecure`, because the MASQUE edge uses a self-signed certificate
 * whose public key could not be pinned from our build environment; with
 * allowInsecure on, Xray skips the endpoint-key pin (see
 * transport/internet/masque/warp.go in Xray-core: "if
 * tlsConfig.InsecureSkipVerify == true { return nil }"). A personal
 * registration created in Settings (WarpRegistrar) reads the edge's real
 * public key from the endpoint itself and pins it — no tradeoff there.
 * Device-key authentication (mTLS) applies in both cases.
 */
/** A WARP device registration: created by WarpRegistrar on-device, or
 *  the shared built-in one when the user has not registered yet. */
data class WarpRegistration(
    val privateKeyB64: String,
    val addressV4: String,
    val addressV6: String,
    val edgePublicKeyB64: String?
)

object WarpProfile {

    const val ENDPOINT_HOST = "162.159.198.2"
    const val ENDPOINT_PORT = 443

    // Shared fallback registration (P-256, tunnel_type=masque), used until
    // the user creates their own from Settings.
    private val SHARED = WarpRegistration(
        privateKeyB64 = "MIGHAgEAMBMGByqGSM49AgEGCCqGSM49AwEHBG0wawIBAQQgJc2blyHvwYfOj/Y61WQ7om6PoGbMCppu+ZvldbQd8KShRANCAAQurWLiGPlRKpmwbNxTaW33jHmC9OwNjn5iLcN+cnjOP/F+qtemdiDmKdldp+WMyusuUJVKS/6gNAuebmtHmfOd",
        addressV4 = "172.16.0.2/32",
        addressV6 = "2606:4700:110:8809:d246:50da:5449:2cc5/128",
        edgePublicKeyB64 = null
    )

    fun registrationFromJson(json: String): WarpRegistration? = runCatching {
        if (json.isBlank()) return null
        val obj = JSONObject(json)
        WarpRegistration(
            privateKeyB64 = obj.getString("privateKey"),
            addressV4 = obj.getString("addressV4"),
            addressV6 = obj.optString("addressV6"),
            edgePublicKeyB64 = obj.optString("edgePublicKey").ifBlank { null }
        )
    }.getOrNull()

    fun registrationToJson(reg: WarpRegistration): String = JSONObject()
        .put("privateKey", reg.privateKeyB64)
        .put("addressV4", reg.addressV4)
        .put("addressV6", reg.addressV6)
        .put("edgePublicKey", reg.edgePublicKeyB64 ?: "")
        .toString()

    /** The WARP/MASQUE entry shown pinned at the top of the server list. */
    fun asSavedConfig(registration: WarpRegistration? = null): SavedConfig {
        val reg = registration ?: SHARED
        val addresses = JSONArray().put(reg.addressV4)
        if (reg.addressV6.isNotBlank()) addresses.put(reg.addressV6)
        val warp = JSONObject()
            .put("privateKey", reg.privateKeyB64)
            .put("address", addresses)
        val tls = JSONObject()
            .put("serverName", "consumer-masque.cloudflareclient.com")
            .put("alpn", JSONArray().put("h2"))
        if (reg.edgePublicKeyB64 != null) {
            // Pin the real edge key (read from the edge by WarpRegistrar):
            // full verification, no insecure fallback.
            warp.put("publicKey", reg.edgePublicKeyB64)
        } else {
            tls.put("allowInsecure", true)
        }
        val stream = JSONObject()
            .put("network", "masque")
            .put("method", "masque")
            .put("masqueSettings", JSONObject().put("warp", warp))
            .put("security", "tls")
            .put("tlsSettings", tls)

        val outbound = JSONObject()
            .put("protocol", "masque")
            .put(
                "settings", JSONObject()
                    .put("address", ENDPOINT_HOST)
                    .put("port", ENDPOINT_PORT)
            )
            .put("streamSettings", stream)

        return SavedConfig(
            name = "Cloudflare WARP · MASQUE",
            json = XrayConfig.wrap(outbound).toString(),
            host = ENDPOINT_HOST,
            port = ENDPOINT_PORT,
            protocol = "MASQUE"
        )
    }
}
