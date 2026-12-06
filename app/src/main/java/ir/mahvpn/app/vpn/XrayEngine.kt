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
     * Real delay test of an arbitrary config: spin up a throwaway core
     * instance with the config's outbounds (inbounds stripped, so no
     * port clashes and no TUN is needed) and measure [url] through it.
     * Returns -1 on any failure.
     */
    fun measureConfigDelay(configJson: String, url: String): Long

    /**
     * Traffic through the main outbound since the previous call, as
     * (uplinkBytes, downlinkBytes). The core resets its counters on every
     * query, so callers accumulate the deltas into session totals.
     */
    fun pollTrafficDelta(): Pair<Long, Long>
}

/**
 * Binding to AndroidLibXrayLite (libXray.aar in app/libs), verified
 * against the v26.12.2 AAR. If a future AAR release changes a signature,
 * this is the only file that needs to change.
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

    override fun measureConfigDelay(configJson: String, url: String): Long {
        initEnvOnce()
        return runCatching {
            val probe = runCatching {
                val root = org.json.JSONObject(configJson)
                root.remove("inbounds")
                root.toString()
            }.getOrDefault(configJson)
            val c = Libv2ray.newCoreController(object : CoreCallbackHandler {
                override fun startup(): Long = 0
                override fun shutdown(): Long = 0
                override fun onEmitStatus(code: Long, msg: String?): Long = 0
            })
            try {
                c.startLoop(probe, -1)
                c.measureDelay(url)
            } finally {
                runCatching { c.stopLoop() }
            }
        }.getOrDefault(-1L)
    }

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
        // The core looks for geoip.dat / geosite.dat in the directory
        // passed to initCoreEnv (filesDir), but they live in the APK's
        // assets. GeoAssets extracts them atomically and self-heals
        // truncated copies; without them, configs with geo routing rules
        // fail to parse and the tunnel never starts.
        ir.mahvpn.app.data.GeoAssets.ensure(context)
        Libv2ray.initCoreEnv(context.filesDir.absolutePath, xudpBaseKey())
        envInitialized = true
    }

    /**
     * The Xray core requires its XUDP base key to be exactly 32 bytes:
     * the ANDROID_ID bytes zero-padded to 32, base64url-encoded without
     * padding. Passing the raw ANDROID_ID makes core init fail with
     * "xray.xudp.basekey: invalid value".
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
