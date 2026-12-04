package ir.mahvpn.app.vpn

/** Live tunnel statistics shown on the home screen. Speeds are bytes/second. */
data class TunnelStats(
    val pingMs: Long = -1,
    val downloadSpeedBps: Long = 0,
    val uploadSpeedBps: Long = 0,
    val downloadTotalBytes: Long = 0,
    val uploadTotalBytes: Long = 0,
    val publicIp: String? = null,
    val exitCountry: String? = null,
    val exitCity: String? = null,
    val exitCountryCode: String? = null
)
