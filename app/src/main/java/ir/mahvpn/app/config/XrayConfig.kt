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

        // Iran-friendly routing (the same idea as MahsaNG's bypass mode):
        // Iranian and private/LAN destinations go direct, everything else
        // through the proxy. Uses the geoip/geosite assets bundled in the
        // core. Only added when the config brings no routing of its own.
        if (!raw.has("routing")) {
            raw.put(
                "routing", JSONObject()
                    .put("domainStrategy", "IPIfNonMatch")
                    .put(
                        "rules", JSONArray()
                            .put(
                                JSONObject()
                                    .put("type", "field")
                                    .put("ip", JSONArray().put("geoip:private"))
                                    .put("outboundTag", "direct")
                            )
                            .put(
                                JSONObject()
                                    .put("type", "field")
                                    .put("ip", JSONArray().put("geoip:ir"))
                                    .put("outboundTag", "direct")
                            )
                            .put(
                                JSONObject()
                                    .put("type", "field")
                                    .put("domain", JSONArray().put("geosite:ir"))
                                    .put("outboundTag", "direct")
                            )
                    )
            )
        }
        return raw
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
}
