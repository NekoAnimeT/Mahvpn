package ir.mahvpn.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

data class GeoInfo(val country: String, val city: String, val countryCode: String) {
    val flag: String get() = countryCode.ifBlank { "" }  // no emoji — use country code only
}

/**
 * Resolves a server host (or an exit IP) to a country/city using the free
 * ipwho.is API. Results are cached in-memory for the app session.
 */
object GeoLocator {

    private val cache = ConcurrentHashMap<String, GeoInfo>()

    suspend fun lookup(hostOrIp: String): GeoInfo? {
        if (hostOrIp.isBlank()) return null
        cache[hostOrIp]?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val ip = if (hostOrIp.first().isDigit()) hostOrIp
                    else InetAddress.getByName(hostOrIp).hostAddress ?: return@runCatching null
                val conn = URL("https://ipwho.is/$ip").openConnection() as HttpURLConnection
                conn.connectTimeout = 6000
                conn.readTimeout = 6000
                val json = JSONObject(conn.inputStream.bufferedReader().readText())
                if (!json.optBoolean("success", false)) return@runCatching null
                GeoInfo(
                    country = json.optString("country"),
                    city = json.optString("city"),
                    countryCode = json.optString("country_code")
                ).also { cache[hostOrIp] = it }
            }.getOrNull()
        }
    }

    /** "DE" -> 🇩🇪 */
    fun flagEmoji(countryCode: String): String {
        if (countryCode.length != 2) return ""
        val first = Character.codePointAt(countryCode, 0) - 0x41 + 0x1F1E6
        val second = Character.codePointAt(countryCode, 1) - 0x41 + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }
}
