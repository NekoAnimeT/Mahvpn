package ir.mahvpn.app.model

import org.json.JSONObject
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID

/**
 * A user-built Aether profile.
 *
 * Clean-room implementation written from the public `aether://` link
 * format and the Aether core's documented CLI flags — no PattNG code.
 * The profile only describes what the user picked; the actual tunnel is
 * run by the Aether core binary, which exposes a local SOCKS5 proxy
 * that MahVPN chains into its TUN/Xray path.
 */
data class AetherConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "اتصال من",
    /** masque | wg | gool | mim */
    val protocol: String = "masque",
    /** Optional fixed endpoint "ip:port"; blank = let the core scan. */
    val endpoint: String = "",
    /** turbo | balanced | thorough | verified | ironclad */
    val scan: String = "balanced",
    /** v4 | v6 | both */
    val ipVersion: String = "both",
    /** h2 | h3 (MASQUE transport) */
    val transport: String = "h2",
    /** off | chain (psiphon inside the tunnel) | reverse | only */
    val psiphon: String = "off",
    /** auto | cdn | direct */
    val psiphonMode: String = "auto",
    /** Egress country code for Psiphon, e.g. DE; blank = any. */
    val region: String = ""
) {
    val usesPsiphon: Boolean get() = psiphon != "off"

    /** One-line Persian summary for list rows. */
    fun summaryFa(): String {
        val proto = when (protocol) {
            "wg" -> "WireGuard"
            "gool" -> "Gool"
            "mim" -> "MASQUE در MASQUE"
            else -> "MASQUE"
        }
        val parts = mutableListOf(proto)
        if (protocol == "masque" || protocol == "mim") {
            parts.add(if (transport == "h3") "HTTP/3" else "HTTP/2")
        }
        if (endpoint.isNotBlank()) parts.add(endpoint) else parts.add("اسکن خودکار")
        if (usesPsiphon) {
            parts.add("سایفون" + if (region.isNotBlank()) " · $region" else "")
        }
        return parts.joinToString(" · ")
    }

    /** Serialize back to an aether:// link (for sharing / re-import). */
    fun toLink(): String {
        val q = mutableListOf<String>()
        q.add("protocol=$protocol")
        q.add("scan=$scan")
        q.add("ip=$ipVersion")
        if (protocol == "masque" || protocol == "mim") q.add("transport=$transport")
        if (usesPsiphon) {
            q.add("psiphon=$psiphon")
            q.add("psiphon_mode=$psiphonMode")
            if (region.isNotBlank()) q.add("region=$region")
        }
        val host = endpoint.ifBlank { "scan" }
        val frag = URLEncoder.encode(name, "UTF-8").replace("+", "%20")
        return "aether://$host?${q.joinToString("&")}#$frag"
    }

    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name).put("protocol", protocol)
        .put("endpoint", endpoint).put("scan", scan)
        .put("ipVersion", ipVersion).put("transport", transport)
        .put("psiphon", psiphon).put("psiphonMode", psiphonMode)
        .put("region", region)

    /**
     * CLI arguments for the Aether core binary.
     * [socksPort] is the loopback port MahVPN dials (the exit proxy);
     * when Psiphon is chained inside the tunnel, Psiphon's listener
     * takes that port and the tunnel's own SOCKS moves aside.
     */
    fun coreArgs(socksPort: Int, identityPath: String, nativeLibDir: String): List<String> {
        val args = mutableListOf<String>()
        args.add("--config"); args.add(identityPath)
        args.add("--native-lib-dir"); args.add(nativeLibDir)
        args.add("--quick-reconnect")
        when (protocol) {
            "wg" -> args.add("--wg")
            "gool" -> args.add("--gool")
            "mim" -> args.add("--mim")
            else -> args.add("--masque")
        }
        if (protocol == "masque" || protocol == "mim") {
            args.add(if (transport == "h3") "--h3" else "--h2")
        }
        if (endpoint.isNotBlank()) {
            args.add("--peer"); args.add(endpoint.trim())
        } else {
            args.add("--scan"); args.add(scan)
        }
        args.add("--ip"); args.add(ipVersion)
        when (psiphon) {
            "chain" -> {
                args.add("--psiphon")
                args.add("--bind"); args.add("127.0.0.1:${socksPort + 3}")
                args.add("--psiphon-bind"); args.add("127.0.0.1:$socksPort")
            }
            "reverse" -> {
                args.add("--psiphon-reverse")
                args.add("--bind"); args.add("127.0.0.1:$socksPort")
                args.add("--psiphon-bind"); args.add("127.0.0.1:${socksPort + 3}")
            }
            "only" -> {
                args.add("--psiphon-only")
                args.add("--bind"); args.add("127.0.0.1:$socksPort")
            }
            else -> {
                args.add("--bind"); args.add("127.0.0.1:$socksPort")
            }
        }
        if (usesPsiphon) {
            args.add("--psiphon-mode"); args.add(psiphonMode)
            if (region.isNotBlank()) {
                args.add("--psiphon-region"); args.add(region.trim().uppercase())
            }
        }
        return args
    }

    companion object {
        val PROTOCOLS = listOf("masque", "wg", "gool", "mim")
        val SCAN_MODES = listOf("turbo", "balanced", "thorough", "verified", "ironclad")
        val IP_VERSIONS = listOf("v4", "v6", "both")
        val TRANSPORTS = listOf("h2", "h3")
        val PSIPHON_MODES = listOf("off", "chain", "reverse", "only")
        val PSIPHON_SHAPES = listOf("auto", "cdn", "direct")

        fun fromJson(o: JSONObject): AetherConfig = AetherConfig(
            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = o.optString("name").ifBlank { "اتصال من" },
            protocol = o.optString("protocol", "masque"),
            endpoint = o.optString("endpoint"),
            scan = o.optString("scan", "balanced"),
            ipVersion = o.optString("ipVersion", "both"),
            transport = o.optString("transport", "h2"),
            psiphon = o.optString("psiphon", "off"),
            psiphonMode = o.optString("psiphonMode", "auto"),
            region = o.optString("region")
        )

        /**
         * Parse an aether:// link. Unknown parameters are ignored so
         * links from other clients still import with the fields MahVPN
         * understands. Returns null when the link is not an Aether link.
         */
        fun parseLink(link: String): AetherConfig? {
            val text = link.trim()
            if (!text.startsWith("aether://", ignoreCase = true)) return null
            val rest = text.substring("aether://".length)
            val fragSplit = rest.split("#", limit = 2)
            val name = fragSplit.getOrNull(1)
                ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrNull() }
                ?.trim()?.ifBlank { null } ?: "اتصال واردشده"
            val main = fragSplit[0]
            val qSplit = main.split("?", limit = 2)
            val authority = qSplit[0].trim().trim('/')
            val params = mutableMapOf<String, String>()
            qSplit.getOrNull(1)?.split("&")?.forEach { pair ->
                val kv = pair.split("=", limit = 2)
                if (kv.size == 2) {
                    params[kv[0].lowercase()] =
                        runCatching { URLDecoder.decode(kv[1], "UTF-8") }.getOrDefault(kv[1])
                }
            }
            fun pick(key: String, allowed: List<String>, default: String): String {
                val v = params[key]?.lowercase()?.trim()
                return if (v != null && v in allowed) v else default
            }
            val endpoint = authority.takeUnless {
                it.isBlank() || it.equals("scan", true) || !it.contains(":")
            } ?: ""
            return AetherConfig(
                name = name,
                protocol = pick("protocol", PROTOCOLS, "masque"),
                endpoint = endpoint,
                scan = pick("scan", SCAN_MODES, "balanced"),
                ipVersion = pick("ip", IP_VERSIONS, "both"),
                transport = pick("transport", TRANSPORTS, "h2"),
                psiphon = pick("psiphon", PSIPHON_MODES, "off"),
                psiphonMode = pick("psiphon_mode", PSIPHON_SHAPES, "auto"),
                region = params["region"]?.trim()?.uppercase().orEmpty()
            )
        }

        /** Endpoint must be empty (scan) or ip:port with a valid port. */
        fun endpointValid(endpoint: String): Boolean {
            val e = endpoint.trim()
            if (e.isEmpty()) return true
            val idx = e.lastIndexOf(':')
            if (idx <= 0) return false
            val port = e.substring(idx + 1).toIntOrNull() ?: return false
            return port in 1..65535 && e.substring(0, idx).isNotBlank()
        }
    }
}
