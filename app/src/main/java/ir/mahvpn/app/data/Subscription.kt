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

    private fun decodeWholeBody(body: String): String = runCatching {
        val cleaned = body.filter { !it.isWhitespace() }
        String(Base64.decode(cleaned, Base64.DEFAULT or Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
    }.getOrDefault(body)
}
