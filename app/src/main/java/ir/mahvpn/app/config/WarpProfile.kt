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
 * Note on verification: `allowInsecure` is set because the MASQUE edge
 * uses a self-signed certificate whose public key could not be pinned
 * from our build environment; with allowInsecure on, Xray skips the
 * endpoint-key pin (see transport/internet/masque/warp.go in Xray-core:
 * "if tlsConfig.InsecureSkipVerify == true { return nil }"). The device
 * key authentication (mTLS) still applies. Pin the edge key in a future
 * update to remove this tradeoff.
 */
object WarpProfile {

    const val ENDPOINT_HOST = "162.159.198.2"
    const val ENDPOINT_PORT = 443

    // Enrolled WARP device (P-256, tunnel_type=masque).
    private const val PRIVATE_KEY_PKCS8_B64 =
        "MIGHAgEAMBMGByqGSM49AgEGCCqGSM49AwEHBG0wawIBAQQgJc2blyHvwYfOj/Y61WQ7om6PoGbMCppu+ZvldbQd8KShRANCAAQurWLiGPlRKpmwbNxTaW33jHmC9OwNjn5iLcN+cnjOP/F+qtemdiDmKdldp+WMyusuUJVKS/6gNAuebmtHmfOd"
    private const val ADDRESS_V4 = "172.16.0.2/32"
    private const val ADDRESS_V6 = "2606:4700:110:8809:d246:50da:5449:2cc5/128"

    /** The WARP/MASQUE entry shown pinned at the top of the server list. */
    fun asSavedConfig(): SavedConfig {
        val stream = JSONObject()
            .put("network", "masque")
            .put("method", "masque")
            .put(
                "masqueSettings", JSONObject().put(
                    "warp", JSONObject()
                        .put("privateKey", PRIVATE_KEY_PKCS8_B64)
                        .put(
                            "address", JSONArray()
                                .put(ADDRESS_V4)
                                .put(ADDRESS_V6)
                        )
                )
            )
            .put("security", "tls")
            .put(
                "tlsSettings", JSONObject()
                    .put("serverName", "consumer-masque.cloudflareclient.com")
                    .put("alpn", JSONArray().put("h2"))
                    .put("allowInsecure", true)
            )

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
