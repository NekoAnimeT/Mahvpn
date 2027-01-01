package ir.mahvpn.app.config

import org.json.JSONArray
import org.json.JSONObject

/**
 * Builds and normalizes full Xray JSON configs.
 *
 * Whatever the source (pasted JSON or a share link), [prepare] guarantees the
 * pieces the app relies on:
 *  - a **TUN inbound**: AndroidLibXrayLite passes the VpnService TUN fd to the
 *    core (env `xray.tun.fd`), and only a `tun` protocol inbound reads packets
 *    from it. Without it the core starts but no traffic ever flows.
 *  - stats + policy enabled, so the core reports traffic counters
 *  - the first outbound tagged "proxy", so stats queries have a stable target
 *  - `direct` (freedom) and `block` (blackhole) fallback outbounds
 *  - a built-in DNS section so the core can resolve server hostnames
 *  - a local SOCKS inbound (debugging / future per-app proxying)
 */
object XrayConfig {

    const val MAIN_TAG = "proxy"

    fun wrap(outbound: JSONObject): JSONObject {
        val root = JSONObject()
        root.put("log", JSONObject().put("loglevel", "warning"))
        root.put(
            "inbounds", JSONArray()
                .put(tunInbound())
                .put(socksInbound())
        )
        root.put("outbounds", JSONArray().put(outbound))
        return prepare(root)
    }

    fun prepare(raw: JSONObject): JSONObject {
        if (!raw.has("stats")) raw.put("stats", JSONObject())
        val policy = raw.optJSONObject("policy") ?: JSONObject().also { raw.put("policy", it) }
        val system = policy.optJSONObject("system") ?: JSONObject().also { policy.put("system", it) }
        system.put("statsOutboundUplink", true)
        system.put("statsOutboundDownlink", true)

        // Inbounds: make sure the TUN inbound exists (raw imported configs
        // usually only carry socks/http inbounds for tun2socks setups).
        val inbounds = raw.optJSONArray("inbounds") ?: JSONArray().also { raw.put("inbounds", it) }
        var hasTun = false
        for (i in 0 until inbounds.length()) {
            if (inbounds.getJSONObject(i).optString("protocol") == "tun") { hasTun = true; break }
        }
        if (!hasTun) inbounds.put(tunInbound())

        // Outbounds: tag the first one "proxy"; add direct/block fallbacks.
        val outbounds = raw.optJSONArray("outbounds")
        if (outbounds != null && outbounds.length() > 0) {
            val first = outbounds.getJSONObject(0)
            if (!first.has("tag")) first.put("tag", MAIN_TAG)
            val tags = (0 until outbounds.length()).map { outbounds.getJSONObject(it).optString("tag") }
            if ("direct" !in tags) {
                outbounds.put(JSONObject().put("tag", "direct").put("protocol", "freedom"))
            }
            if ("block" !in tags) {
                outbounds.put(JSONObject().put("tag", "block").put("protocol", "blackhole"))
            }
        }

        if (!raw.has("dns")) {
            raw.put(
                "dns", JSONObject()
                    .put("servers", JSONArray().put("1.1.1.1").put("8.8.8.8"))
                    .put("queryStrategy", "UseIPv4")
            )
        }

        // Iran-friendly routing: Iranian and private/LAN destinations go
        // direct, everything else
        // through the proxy. Only added when the config brings no routing
        // of its own — and each geo rule is added ONLY when its database
        // is actually usable on this device (see GeoAssets). An optional
        // routing rule must never be able to kill the whole config, which
        // is exactly what happened in v0.9–v1.1 ("failed to open
        // geoip.dat", then a truncated geosite.dat -> "EOF").
        if (!raw.has("routing")) {
            val rules = JSONArray()
            if (ir.mahvpn.app.data.GeoAssets.geoIpOk) {
                rules.put(
                    JSONObject()
                        .put("type", "field")
                        .put("ip", JSONArray().put("geoip:private"))
                        .put("outboundTag", "direct")
                )
                rules.put(
                    JSONObject()
                        .put("type", "field")
                        .put("ip", JSONArray().put("geoip:ir"))
                        .put("outboundTag", "direct")
                )
            }
            if (ir.mahvpn.app.data.GeoAssets.geoSiteOk) {
                // The code is "category-ir", NOT "ir": no standard
                // geosite.dat ships a bare IR list (verified by parsing
                // the bundled file, Loyalsoldier's and v2fly's dlc.dat).
                // Asking the core for a missing code fails the whole
                // config with a misleading "EOF" error.
                rules.put(
                    JSONObject()
                        .put("type", "field")
                        .put("domain", JSONArray().put("geosite:category-ir"))
                        .put("outboundTag", "direct")
                )
            }
            if (rules.length() > 0) {
                raw.put(
                    "routing", JSONObject()
                        .put("domainStrategy", "IPIfNonMatch")
                        .put("rules", rules)
                )
            }
        }
        return raw
    }

    /**
     * Last-mile transforms applied by the VPN service right before the
     * config is handed to the core:
     *  - strip geoip:/geosite: rules whose database is unavailable on this
     *    device (covers configs saved by older versions and raw imported
     *    JSON that carries its own routing);
     *  - optionally add FinalMask TCP fragmentation (anti-DPI) to the
     *    main outbound's TLS/Reality handshake.
     */
    fun finalizeForConnect(rawJson: String, fragment: Boolean): String {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return rawJson

        // Sanitize: Xray v26 removed "allowInsecure" and rejects configs
        // that carry it anywhere (older saved configs, raw imports).
        sanitize(root)

        runCatching {
            val routing = root.optJSONObject("routing")
            val rules = routing?.optJSONArray("rules")
            if (routing != null && rules != null) {
                val kept = JSONArray()
                for (i in 0 until rules.length()) {
                    val rule = rules.getJSONObject(i)
                    val text = rule.toString()
                    val needsIp = "geoip:" in text
                    val needsSite = "geosite:" in text
                    if (needsIp && !ir.mahvpn.app.data.GeoAssets.geoIpOk) continue
                    if (needsSite && !ir.mahvpn.app.data.GeoAssets.geoSiteOk) continue
                    // Heal configs saved by <= v1.2: geosite:ir does not
                    // exist in any geosite.dat; category-ir does.
                    for (field in listOf("domain", "ip")) {
                        val arr = rule.optJSONArray(field) ?: continue
                        for (j in 0 until arr.length()) {
                            if (arr.optString(j) == "geosite:ir") {
                                arr.put(j, "geosite:category-ir")
                            }
                        }
                    }
                    kept.put(rule)
                }
                routing.put("rules", kept)
            }
        }

        if (fragment) {
            runCatching {
                val outbounds = root.optJSONArray("outbounds") ?: return@runCatching
                for (i in 0 until outbounds.length()) {
                    val ob = outbounds.getJSONObject(i)
                    if (ob.optString("tag") != MAIN_TAG) continue
                    val stream = ob.optJSONObject("streamSettings") ?: return@runCatching
                    val security = stream.optString("security")
                    if ((security == "tls" || security == "reality") &&
                        !stream.has("finalmask")
                    ) {
                        stream.put(
                            "finalmask", JSONObject().put(
                                "tcp", JSONArray().put(
                                    JSONObject()
                                        .put("type", "fragment")
                                        .put(
                                            "settings", JSONObject()
                                                .put("packets", "tlshello")
                                                .put("lengths", JSONArray().put("10-20"))
                                                .put("delays", JSONArray().put("10-20"))
                                        )
                                )
                            )
                        )
                    }
                    break
                }
            }
        }
        return root.toString()
    }

    /** Recursively removes keys the current core no longer accepts. */
    private fun sanitize(node: Any) {
        when (node) {
            is JSONObject -> {
                node.remove("allowInsecure")
                val keys = node.keys()
                while (keys.hasNext()) {
                    runCatching { sanitize(node.get(keys.next())) }
                }
            }
            is JSONArray -> {
                for (i in 0 until node.length()) {
                    runCatching { sanitize(node.get(i)) }
                }
            }
        }
    }

    fun prepare(rawJson: String): String = prepare(JSONObject(rawJson)).toString()

    private fun tunInbound(): JSONObject = JSONObject()
        .put("tag", "tun")
        .put("protocol", "tun")
        .put(
            "settings", JSONObject()
                .put("name", "mahvpn0")
                .put("mtu", 1500)
                // Gateway is what gives Xray's own TUN stack a local address:
                // the stack takes the first IPv4 gateway + 1, i.e. 10.0.0.2 —
                // exactly the address VpnService.Builder assigns to the TUN
                // interface in MahVpnService. Without it, the official docs
                // say Xray assigns no address on Linux/Android, so the core
                // starts and the SOCKS inbound works, but no packet coming
                // in through the TUN fd can ever be answered — the "connected
                // but no site opens" symptom seen in v0.7–v1.0.0.
                .put("gateway", org.json.JSONArray().put("10.0.0.1/30"))
        )
        .put(
            "sniffing", JSONObject()
                .put("enabled", true)
                .put("destOverride", JSONArray().put("http").put("tls").put("quic"))
                .put("routeOnly", true)
        )

    /**
     * Aether mode: TUN traffic exits through the Aether core's loopback
     * SOCKS5 proxy. DNS is resolved inside the tunnel (socks5h style via
     * Xray's own DNS), Iranian/private destinations keep the usual
     * direct routing added by [prepare].
     */
    fun buildAetherConfig(socksPort: Int): String {
        val outbound = JSONObject()
            .put("tag", MAIN_TAG)
            .put("protocol", "socks")
            .put(
                "settings",
                JSONObject().put(
                    "servers",
                    JSONArray().put(
                        JSONObject()
                            .put("address", "127.0.0.1")
                            .put("port", socksPort)
                    )
                )
            )
        return wrap(outbound).toString()
    }

    private fun socksInbound(): JSONObject = JSONObject()
        .put("tag", "socks-in")
        .put("listen", "127.0.0.1")
        .put("port", 10808)
        .put("protocol", "socks")
        .put("settings", JSONObject().put("udp", true))
        .put(
            "sniffing", JSONObject()
                .put("enabled", true)
                .put("destOverride", JSONArray().put("http").put("tls"))
        )
    /**
     * Serverless mode: Freedom main outbound dials through a fragment outbound
     * so TLS ClientHello is split (anti-DPI) without a remote VLESS/VMess server.
     */
    fun buildServerlessOutbounds(
        fragmentPackets: String = "tlshello",
        fragmentLength: String = "10-20",
        fragmentInterval: String = "10-20"
    ): JSONArray {
        val outbounds = JSONArray()

        val freedomMain = JSONObject()
            .put("tag", MAIN_TAG)
            .put("protocol", "freedom")
            .put(
                "settings",
                JSONObject().put("domainStrategy", "UseIP")
            )
            .put(
                "streamSettings",
                JSONObject().put(
                    "sockopt",
                    JSONObject()
                        .put("dialerProxy", "fragment-out")
                        .put("tcpNoDelay", true)
                )
            )

        val fragmentOut = JSONObject()
            .put("tag", "fragment-out")
            .put("protocol", "freedom")
            .put(
                "settings",
                JSONObject().put(
                    "fragment",
                    JSONObject()
                        .put("packets", fragmentPackets)
                        .put("length", fragmentLength)
                        .put("interval", fragmentInterval)
                )
            )
            .put(
                "streamSettings",
                JSONObject().put(
                    "sockopt",
                    JSONObject().put("tcpNoDelay", true)
                )
            )

        outbounds.put(freedomMain)
        outbounds.put(fragmentOut)
        // fallbacks
        outbounds.put(JSONObject().put("tag", "direct").put("protocol", "freedom"))
        outbounds.put(JSONObject().put("tag", "block").put("protocol", "blackhole"))
        return outbounds
    }

    /** Full serverless config with DoH so DNS is not resolved on the system path. */
    fun buildServerlessConfig(): String {
        val root = JSONObject()
        root.put("log", JSONObject().put("loglevel", "warning"))
        root.put(
            "inbounds",
            JSONArray().put(tunInbound()).put(socksInbound())
        )
        root.put("outbounds", buildServerlessOutbounds())
        root.put(
            "dns",
            JSONObject()
                .put(
                    "servers",
                    JSONArray()
                        .put("https://1.1.1.1/dns-query")
                        .put("https://8.8.8.8/dns-query")
                )
                .put("queryStrategy", "UseIP")
        )
        root.put(
            "routing",
            JSONObject()
                .put("domainStrategy", "AsIs")
                .put(
                    "rules",
                    JSONArray().put(
                        JSONObject()
                            .put("type", "field")
                            .put("outboundTag", MAIN_TAG)
                            .put("network", "tcp,udp")
                    )
                )
        )
        return prepare(root).toString()
    }

    /**
     * Apply user Mimet / Fake SNI onto an existing outbound streamSettings:
     * tls serverName + WS/XHTTP Host stay in sync.
     */
    fun applyMimetSni(configJson: String, userMimetDomain: String?): String {
        if (userMimetDomain.isNullOrBlank()) return configJson
        return runCatching {
            val root = JSONObject(configJson)
            val outbounds = root.optJSONArray("outbounds") ?: return configJson
            for (i in 0 until outbounds.length()) {
                val ob = outbounds.getJSONObject(i)
                if (ob.optString("tag") != MAIN_TAG && i != 0) continue
                val stream = ob.optJSONObject("streamSettings") ?: continue
                val security = stream.optString("security")
                if (security == "tls" || security == "reality") {
                    val tlsKey = if (security == "reality") "realitySettings" else "tlsSettings"
                    val tls = stream.optJSONObject(tlsKey) ?: JSONObject().also { stream.put(tlsKey, it) }
                    tls.put("serverName", userMimetDomain.trim())
                    if (!tls.has("fingerprint")) tls.put("fingerprint", "chrome")
                }
                when (stream.optString("network")) {
                    "ws" -> {
                        val ws = stream.optJSONObject("wsSettings") ?: JSONObject().also { stream.put("wsSettings", it) }
                        val headers = ws.optJSONObject("headers") ?: JSONObject().also { ws.put("headers", it) }
                        headers.put("Host", userMimetDomain.trim())
                    }
                    "xhttp", "splithttp", "httpupgrade" -> {
                        val key = when (stream.optString("network")) {
                            "httpupgrade" -> "httpupgradeSettings"
                            else -> "xhttpSettings"
                        }
                        val x = stream.optJSONObject(key) ?: JSONObject().also { stream.put(key, it) }
                        x.put("host", userMimetDomain.trim())
                    }
                    "h2", "http" -> {
                        val h = stream.optJSONObject("httpSettings") ?: JSONObject().also { stream.put("httpSettings", it) }
                        h.put("host", JSONArray().put(userMimetDomain.trim()))
                    }
                }
            }
            prepare(root).toString()
        }.getOrDefault(configJson)
    }
}
