package ir.mahvpn.app.vpn

import android.content.Context
import android.provider.Settings
import android.util.Base64
import go.Seq
import libv2ray.CoreCallbackHandler
import libv2ray.CoreController
import libv2ray.Libv2ray

/**
 * Abstraction over the Xray core so the rest of the app never talks to the
 * native library directly. The production implementation is [LibXrayEngine].
 */
interface XrayEngine {
    /** Start the core with a full Xray JSON config and the TUN file descriptor. */
    fun start(configJson: String, tunFd: Int)
    fun stop()
    fun isRunning(): Boolean

    /** Round-trip delay in ms to [url] through the tunnel, or -1 on failure. */
    fun measureDelay(url: String): Long

    /**
     * Traffic through the main outbound since the previous call, as
     * (uplinkBytes, downlinkBytes). The core resets its counters on every
     * query, so callers accumulate the deltas into session totals.
     */
    fun pollTrafficDelta(): Pair<Long, Long>
}

/**
 * Binding to AndroidLibXrayLite (libXray.aar in app/libs), the same library
 * v2rayNG uses — verified against the v26.12.2 AAR and v2rayNG's own usage.
 * If a future AAR release changes a signature, this is the only file that
 * needs to change.
 */
class LibXrayEngine(
    private val context: Context,
    private val onStatus: (String) -> Unit = {}
) : XrayEngine {

    private var controller: CoreController? = null

    override fun start(configJson: String, tunFd: Int) {
        initEnvOnce()
        val c = Libv2ray.newCoreController(object : CoreCallbackHandler {
            override fun startup(): Long = 0
            override fun shutdown(): Long = 0
            override fun onEmitStatus(code: Long, msg: String?): Long {
                if (!msg.isNullOrBlank()) onStatus(msg)
                return 0
            }
        })
        controller = c
        c.startLoop(configJson, tunFd)
    }

    override fun stop() {
        runCatching { controller?.stopLoop() }
        controller = null
    }

    override fun isRunning(): Boolean = controller?.isRunning == true

    override fun measureDelay(url: String): Long =
        runCatching { controller?.measureDelay(url) ?: -1L }.getOrDefault(-1L)

    override fun pollTrafficDelta(): Pair<Long, Long> {
        val payload = runCatching { controller?.queryAllOutboundTrafficStats() }
            .getOrNull().orEmpty()
        var up = 0L
        var down = 0L
        // Go side format: "tag,direction,value;tag,direction,value;"
        for (entry in payload.split(';')) {
            if (entry.isBlank()) continue
            val parts = entry.split(',', limit = 3)
            if (parts.size != 3 || parts[0] != MAIN_OUTBOUND_TAG) continue
            val value = parts[2].toLongOrNull() ?: continue
            when (parts[1]) {
                "uplink" -> up += value
                "downlink" -> down += value
            }
        }
        return up to down
    }

    private fun initEnvOnce() {
        if (envInitialized) return
        Seq.setContext(context.applicationContext)
        ensureGeoAssets()
        Libv2ray.initCoreEnv(context.filesDir.absolutePath, xudpBaseKey())
        envInitialized = true
    }

    /**
     * The core looks for geoip.dat / geosite.dat in the directory passed to
     * initCoreEnv (the app's filesDir), but nothing extracts them there:
     * the files sit in the APK's assets (merged from the core AAR). Without
     * this copy, any config that references geoip:/geosite: rules fails to
     * parse with "failed to open geoip.dat: no such file or directory" and
     * the tunnel never starts. Copy them once, before the core initializes.
     */
    private fun ensureGeoAssets() {
        for (name in listOf("geoip.dat", "geosite.dat")) {
            val dest = java.io.File(context.filesDir, name)
            if (dest.exists() && dest.length() > 0) continue
            runCatching {
                context.assets.open(name).use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
    }

    /**
     * The Xray core requires its XUDP base key to be exactly 32 bytes.
     * Same recipe v2rayNG uses: the ANDROID_ID bytes zero-padded to 32,
     * base64url-encoded without padding. Passing the raw ANDROID_ID makes
     * core init fail with "xray.xudp.basekey: invalid value".
     */
    private fun xudpBaseKey(): String {
        val rawId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().ifBlank { "mahvpn-device" }
        val padded = rawId.toByteArray(Charsets.UTF_8).copyOf(32)
        return Base64.encodeToString(padded, Base64.NO_PADDING or Base64.URL_SAFE)
    }

    companion object {
        const val MAIN_OUTBOUND_TAG = "proxy"
        @Volatile private var envInitialized = false
    }
}
