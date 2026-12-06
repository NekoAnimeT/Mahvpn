package ir.mahvpn.app.data

import android.util.Base64
import ir.mahvpn.app.config.ShareLinkParser
import ir.mahvpn.app.model.SavedConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/**
 * Fetches a subscription URL (plain-text list of share links, or the whole
 * body base64-encoded) and parses every usable server out of it.
 * Placeholder/info entries (e.g. ss links pointing at 127.0.0.1) are dropped.
 */
object SubscriptionFetcher {

    suspend fun fetch(url: String): Result<List<SavedConfig>> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.setRequestProperty("User-Agent", "MahVPN/1.0 Android")
            val body = conn.inputStream.bufferedReader().readText()

            // Full-config feeds (Serverless-for-Iran / MITM-DomainFronting)
            // publish a JSON array of complete Xray configs instead of
            // share links. Each element becomes one selectable "server"
            // whose config runs as-is (its own routing included).
            if (body.trimStart().startsWith("[")) {
                return@runCatching parseFullConfigArray(body)
            }

            val text = if (body.contains("://")) body else decodeWholeBody(body)
            text.lineSequence()
                .map { it.trim() }
                .filter { it.contains("://") }
                .mapNotNull { ShareLinkParser.parse(it) }
                .filter { it.host.isNotBlank() && it.host != "127.0.0.1" && it.host != "localhost" }
                .distinctBy { it.configJson }
                .map { SavedConfig(it.name, it.configJson, it.host, it.port, it.protocol) }
                .toList()
        }
    }

    private fun parseFullConfigArray(body: String): List<SavedConfig> = runCatching {
        val arr = org.json.JSONArray(body)
        val out = mutableListOf<SavedConfig>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (!obj.has("outbounds")) continue
            val remarks = obj.optString("remarks").ifBlank { "کانفیگ ${i + 1}" }
            out.add(
                SavedConfig(
                    name = remarks,
                    json = ir.mahvpn.app.config.XrayConfig.prepare(obj.toString()),
                    host = "",
                    port = 0,
                    protocol = "JSON"
                )
            )
        }
        out
    }.getOrDefault(emptyList())

    private fun decodeWholeBody(body: String): String = runCatching {
        val cleaned = body.filter { !it.isWhitespace() }
        String(Base64.decode(cleaned, Base64.DEFAULT or Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
    }.getOrDefault(body)
}
