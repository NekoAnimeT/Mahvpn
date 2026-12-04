package ir.mahvpn.app.config

import org.json.JSONArray
import org.json.JSONObject

/**
 * Builds and normalizes full Xray JSON configs.
 *
 * Whatever the source (pasted JSON or a share link), [prepare] guarantees the
 * pieces the app relies on:
 *  - stats + policy enabled, so the core reports traffic counters
 *  - the first outbound tagged "proxy", so stats queries have a stable target
 *  - a local SOCKS inbound (used by the TUN plumbing / debugging)
 */
object XrayConfig {

    const val MAIN_TAG = "proxy"

    fun wrap(outbound: JSONObject): JSONObject {
        val root = JSONObject()
        root.put("log", JSONObject().put("loglevel", "warning"))
        root.put(
            "inbounds", JSONArray().put(
                JSONObject()
                    .put("tag", "socks-in")
                    .put("listen", "127.0.0.1")
                    .put("port", 10808)
                    .put("protocol", "socks")
                    .put("settings", JSONObject().put("udp", true))
            )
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

        val outbounds = raw.optJSONArray("outbounds")
        if (outbounds != null && outbounds.length() > 0) {
            val first = outbounds.getJSONObject(0)
            if (!first.has("tag")) first.put("tag", MAIN_TAG)
        }
        return raw
    }

    fun prepare(rawJson: String): String = prepare(JSONObject(rawJson)).toString()
}
