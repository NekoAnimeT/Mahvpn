package ir.mahvpn.app.config

import android.util.Base64
import org.json.JSONObject
import java.net.URLDecoder

/** A parsed share link / raw config, normalized to a full Xray JSON config. */
data class ParsedConfig(
    val name: String,
    val configJson: String,
    val host: String = "",
    val port: Int = 443,
    val protocol: String = ""
)

/**
 * Parses vless://, vmess://, trojan://, ss:// and hysteria2:// share links
 * (and raw Xray JSON) into a full config JSON ready for the core.
 */
object ShareLinkParser {

    fun parse(rawInput: String): ParsedConfig? {
        val input = rawInput.trim()
        return when {
            input.startsWith("vless://") -> parseVless(input)
            input.startsWith("vmess://") -> parseVmess(input)
            input.startsWith("trojan://") -> parseTrojan(input)
            input.startsWith("ss://") -> parseShadowsocks(input)
            input.startsWith("hysteria2://") || input.startsWith("hy2://") ->
                parseHysteria2(input)
            input.startsWith("{") -> runCatching {
                ParsedConfig(name = "کانفیگ دستی", configJson = XrayConfig.prepare(input), protocol = "JSON")
            }.getOrNull()
            else -> null
        }
    }

    // ---------- vless ----------

    private fun parseVless(link: String): ParsedConfig? = runCatching {
        val body = link.removePrefix("vless://")
        val name = body.substringAfter("#", "").urlDecode().ifBlank { "سرور VLESS" }
        val main = body.substringBefore("#")
        val uuid = main.substringBefore("@")
        val hostPort = main.substringAfter("@").substringBefore("?").substringBefore("/")
        val host = hostPort.substringBeforeLast(":")
        val port = hostPort.substringAfterLast(":").toIntOrNull() ?: 443
        val params = queryParams(main.substringAfter("?", ""))

        val outbound = JSONObject()
            .put("protocol", "vless")
            .put("settings", JSONObject().put("vnext", org.json.JSONArray().put(
                JSONObject()
                    .put("address", host)
                    .put("port", port)
                    .put("users", org.json.JSONArray().put(
                        JSONObject()
                            .put("id", uuid)
                            .put("encryption", params["encryption"] ?: "none")
                            .apply { params["flow"]?.let { put("flow", it) } }
                    ))
            )))
            .put("streamSettings", buildStreamSettings(params, host))

        wrap(outbound, name, host, port, "VLESS")
    }.getOrNull()

    // ---------- trojan ----------

    private fun parseTrojan(link: String): ParsedConfig? = runCatching {
        val body = link.removePrefix("trojan://")
        val name = body.substringAfter("#", "").urlDecode().ifBlank { "سرور Trojan" }
        val main = body.substringBefore("#")
        val password = main.substringBefore("@").urlDecode()
        val hostPort = main.substringAfter("@").substringBefore("?").substringBefore("/")
        val host = hostPort.substringBeforeLast(":")
        val port = hostPort.substringAfterLast(":").toIntOrNull() ?: 443
        val params = queryParams(main.substringAfter("?", ""))

        val outbound = JSONObject()
            .put("protocol", "trojan")
            .put("settings", JSONObject().put("servers", org.json.JSONArray().put(
                JSONObject().put("address", host).put("port", port).put("password", password)
            )))
            .put("streamSettings", buildStreamSettings(params, host))

        wrap(outbound, name, host, port, "TROJAN")
    }.getOrNull()

    // ---------- shadowsocks ----------

    private fun parseShadowsocks(link: String): ParsedConfig? = runCatching {
        val body = link.removePrefix("ss://")
        val name = body.substringAfter("#", "").urlDecode().ifBlank { "سرور Shadowsocks" }
        val main = body.substringBefore("#").substringBefore("?")
        val method: String
        val password: String
        val host: String
        val port: Int
        if ("@" in main) {
            val creds = b64Decode(main.substringBeforeLast("@")) ?: return null
            method = creds.substringBefore(":")
            password = creds.substringAfter(":", "")
            val hostPort = main.substringAfterLast("@")
            host = hostPort.substringBeforeLast(":")
            port = hostPort.substringAfterLast(":").toIntOrNull() ?: 8388
        } else {
            val decoded = b64Decode(main) ?: return null
            val creds = decoded.substringBefore("@")
            method = creds.substringBefore(":")
            password = creds.substringAfter(":", "")
            val hostPort = decoded.substringAfter("@")
            host = hostPort.substringBeforeLast(":")
            port = hostPort.substringAfterLast(":").toIntOrNull() ?: 8388
        }
        if (host.isBlank() || host == "127.0.0.1") return null // info placeholders in subs

        val outbound = JSONObject()
            .put("protocol", "shadowsocks")
            .put("settings", JSONObject().put("servers", org.json.JSONArray().put(
                JSONObject().put("address", host).put("port", port)
                    .put("method", method).put("password", password)
            )))

        wrap(outbound, name, host, port, "SS")
    }.getOrNull()

    // ---------- hysteria2 ----------

    private fun parseHysteria2(link: String): ParsedConfig? = runCatching {
        val body = link.substringAfter("://")
        val name = body.substringAfter("#", "").urlDecode().ifBlank { "سرور Hysteria2" }
        val main = body.substringBefore("#")
        val auth = main.substringBefore("@").urlDecode()
        val hostPort = main.substringAfter("@").substringBefore("?").substringBefore("/")
        val host = hostPort.substringBeforeLast(":")
        val port = hostPort.substringAfterLast(":").toIntOrNull() ?: 443
        val params = queryParams(main.substringAfter("?", ""))
        if (host.isBlank() || host == "127.0.0.1") return null

        val outbound = JSONObject()
            .put("protocol", "hysteria")
            .put(
                "settings", JSONObject()
                    .put("version", 2)
                    .put("address", host)
                    .put("port", port)
            )
            .put(
                "streamSettings", JSONObject()
                    .put("network", "hysteria")
                    .put("security", "tls")
                    .put(
                        "tlsSettings", JSONObject()
                            .put("serverName", params["sni"] ?: params["peer"] ?: host)
                            .put("alpn", org.json.JSONArray().put("h3"))
                    )
                    .put(
                        "hysteriaSettings", JSONObject()
                            .put("version", 2)
                            .put("auth", auth)
                    )
            )

        wrap(outbound, name, host, port, "HY2")
    }.getOrNull()

    // ---------- vmess ----------

    private fun parseVmess(link: String): ParsedConfig? = runCatching {
        val decoded = b64Decode(link.removePrefix("vmess://").substringBefore("#")) ?: return null
        val j = JSONObject(decoded)
        val name = j.optString("ps").ifBlank { "سرور VMess" }
        val host = j.optString("add")
        val port = j.optString("port").toIntOrNull() ?: 443

        val params = mutableMapOf<String, String>()
        params["type"] = j.optString("net", "tcp")
        params["security"] = if (j.optString("tls") == "tls") "tls" else "none"
        j.optString("sni").takeIf { it.isNotBlank() }?.let { params["sni"] = it }
        j.optString("host").takeIf { it.isNotBlank() }?.let { params["host"] = it }
        j.optString("path").takeIf { it.isNotBlank() }?.let { params["path"] = it }
        j.optString("type").takeIf { it.isNotBlank() && j.optString("net") == "tcp" }
            ?.let { params["headerType"] = it }

        val outbound = JSONObject()
            .put("protocol", "vmess")
            .put("settings", JSONObject().put("vnext", org.json.JSONArray().put(
                JSONObject()
                    .put("address", host)
                    .put("port", port)
                    .put("users", org.json.JSONArray().put(
                        JSONObject()
                            .put("id", j.optString("id"))
                            .put("alterId", j.optString("aid").toIntOrNull() ?: 0)
                            .put("security", j.optString("scy", "auto"))
                    ))
            )))
            .put("streamSettings", buildStreamSettings(params, host))

        wrap(outbound, name, host, port, "VMESS")
    }.getOrNull()

    // ---------- shared helpers ----------

    private fun wrap(outbound: JSONObject, name: String, host: String, port: Int, protocol: String): ParsedConfig =
        ParsedConfig(name, XrayConfig.wrap(outbound).toString(), host, port, protocol)

    /** Builds streamSettings from share-link query params (vless/vmess/trojan share the format). */
    private fun buildStreamSettings(params: Map<String, String>, host: String): JSONObject {
        val stream = JSONObject()
        val network = params["type"] ?: "tcp"
        val security = params["security"] ?: "none"

        when (network) {
            "ws" -> {
                stream.put("network", "ws")
                stream.put("wsSettings", JSONObject()
                    .put("path", params["path"] ?: "/")
                    .put("headers", JSONObject().put("Host", params["host"] ?: host)))
            }
            "grpc" -> {
                stream.put("network", "grpc")
                stream.put("grpcSettings", JSONObject()
                    // queryParams() lowercases keys, so look up "servicename"
                    .put("serviceName", params["servicename"] ?: "")
                    .put("multiMode", (params["mode"] ?: "") == "multi"))
            }
            "xhttp", "splithttp" -> {
                stream.put("network", "xhttp")
                stream.put("xhttpSettings", JSONObject()
                    .put("path", params["path"] ?: "/")
                    .put("host", params["host"] ?: "")
                    .put("mode", params["mode"] ?: "auto"))
            }
            "httpupgrade" -> {
                stream.put("network", "httpupgrade")
                stream.put("httpupgradeSettings", JSONObject()
                    .put("path", params["path"] ?: "/")
                    .put("host", params["host"] ?: host))
            }
            else -> {
                stream.put("network", "tcp")
                val headerType = params["headerType"] ?: "none"
                if (headerType != "none") {
                    stream.put("tcpSettings", JSONObject().put("header",
                        JSONObject().put("type", headerType)))
                }
            }
        }
        stream.put("security", security)

        if (security == "tls") {
            // NOTE: never emit "allowInsecure" — Xray v26 removed the
            // field entirely and rejects any config that carries it.
            // Links asking for insecure mode simply get standard
            // verification (their certs are publicly valid in practice).
            val tls = JSONObject()
                .put("serverName", params["sni"] ?: params["host"] ?: host)
            params["fp"]?.let { tls.put("fingerprint", it) }
            params["alpn"]?.let { tls.put("alpn", org.json.JSONArray(it.split(","))) }
            stream.put("tlsSettings", tls)
        } else if (security == "reality") {
            val reality = JSONObject()
                .put("serverName", params["sni"] ?: "")
                .put("fingerprint", params["fp"] ?: "chrome")
                .put("publicKey", params["pbk"] ?: "")
                .put("shortId", params["sid"] ?: "")
            params["spx"]?.let { reality.put("spiderX", it) }
            stream.put("realitySettings", reality)
        }
        return stream
    }

    private fun queryParams(query: String): Map<String, String> =
        query.split("&").filter { it.contains("=") }.associate {
            it.substringBefore("=").lowercase() to it.substringAfter("=").urlDecode()
        }

    private fun String.urlDecode(): String =
        runCatching { URLDecoder.decode(this, "UTF-8") }.getOrDefault(this)

    private fun b64Decode(text: String): String? = runCatching {
        val flags = Base64.DEFAULT or Base64.URL_SAFE or Base64.NO_WRAP
        String(Base64.decode(text, flags), Charsets.UTF_8)
    }.getOrNull()
}
