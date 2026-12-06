package ir.mahvpn.app.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The VPN service: builds the TUN interface with Android's [VpnService] API,
 * hands its file descriptor plus the Xray JSON config to the Xray core, and
 * polls the core every second for traffic stats (totals -> speeds) and every
 * few seconds for ping.
 */
class MahVpnService : VpnService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val engine: XrayEngine by lazy {
        LibXrayEngine(applicationContext) { msg -> _coreStatus.value = msg }
    }

    private var tun: ParcelFileDescriptor? = null
    private var statsJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CONNECT -> {
                val name = intent.getStringExtra(EXTRA_NAME) ?: "MahVPN"
                val configJson = intent.getStringExtra(EXTRA_CONFIG).orEmpty()
                startForeground(NOTIFICATION_ID, buildNotification("Connecting…"))
                connect(name, configJson)
            }
            ACTION_PAUSE -> pause()
            ACTION_DISCONNECT -> disconnect()
        }
        return START_STICKY
    }

    private fun connect(name: String, configJson: String) {
        scope.launch {
            try {
                val builder = Builder()
                    .setSession(name)
                    .setMtu(1500)
                    .addAddress(VPN_ADDRESS, 32)
                    .addRoute("0.0.0.0", 0)
                    .addDnsServer("1.1.1.1")
                    .addDnsServer("8.8.8.8")
                // CRITICAL: exclude our own app from the tunnel. The Xray
                // core's outbound sockets live in this process; if they enter
                // our own TUN they loop forever (core -> TUN -> core), which
                // shows up as phantom max-speed traffic and a dead tunnel.
                // With the app disallowed, core traffic goes direct while all
                // other apps use the tunnel. In-app features that must measure
                // the tunnel (speed test, exit IP) use the local SOCKS inbound.
                runCatching { builder.addDisallowedApplication(packageName) }
                val pfd = builder.establish()
                    ?: error("Could not establish the TUN interface")
                tun = pfd
                withContext(Dispatchers.IO) { engine.start(configJson, pfd.fd) }
                _connected.value = true
                _connectedSince.value = System.currentTimeMillis()
                _paused.value = false
                _lastError.value = null
                startForeground(NOTIFICATION_ID, buildNotification("Connected — $name"))
                startStatsLoop()
                // Self-diagnostics: split "core cannot reach the server" from
                // "server reached but the TUN path is broken" so a failure is
                // visible in the UI instead of a silent dead tunnel.
                scope.launch(Dispatchers.IO) {
                    _diag.value = "در حال آزمایش اتصال…"
                    delay(1200)
                    val d = engine.measureDelay(PING_URL)
                    _diag.value = if (d >= 0) {
                        "سرور پاسخ می‌دهد · پینگ $d ms"
                    } else {
                        "سرور پاسخ نمی‌دهد؛ سرور دیگری را امتحان کنید"
                    }
                }
                scope.launch(Dispatchers.IO) {
                    fetchPublicIp()?.let { ip ->
                        val geo = ir.mahvpn.app.data.GeoLocator.lookup(ip)
                        _stats.value = _stats.value.copy(
                            publicIp = ip,
                            exitCountry = geo?.country,
                            exitCity = geo?.city,
                            exitCountryCode = geo?.countryCode
                        )
                        val place = listOfNotNull(geo?.country, geo?.city)
                            .filter { it.isNotBlank() }.joinToString(" · ")
                        // Honest wording: this check goes through the local
                        // SOCKS inbound, so it proves the proxy/server path,
                        // not the TUN path. The real TUN test is still
                        // opening a site in another app (e.g. the browser).
                        _diag.value = "پروکسی برقرار است · خروجی: $place"
                    }
                }
            } catch (e: Exception) {
                _connected.value = false
                _lastError.value = e.message
                stopSelf()
            }
        }
    }

    /** Pause: tunnel down but the session is remembered; UI offers Resume. */
    private fun pause() {
        teardown()
        _paused.value = true
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun disconnect() {
        teardown()
        _paused.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun teardown() {
        statsJob?.cancel()
        scope.launch(Dispatchers.IO) { engine.stop() }
        runCatching { tun?.close() }
        tun = null
        _connected.value = false
        _connectedSince.value = 0L
        _stats.value = TunnelStats()
        _diag.value = null
    }

    /**
     * Best-effort public IP lookup through the tunnel, for the hero card.
     * Our own app is excluded from the TUN (see connect()), so this goes
     * through the core's local SOCKS inbound to measure the real exit IP.
     */
    private fun fetchPublicIp(): String? = runCatching {
        val proxy = java.net.Proxy(
            java.net.Proxy.Type.SOCKS,
            java.net.InetSocketAddress("127.0.0.1", 10808)
        )
        val conn = java.net.URL("https://api.ipify.org").openConnection(proxy)
            as java.net.HttpURLConnection
        conn.connectTimeout = 5000
        conn.readTimeout = 5000
        conn.inputStream.bufferedReader().readText().trim().ifBlank { null }
    }.getOrNull()

    override fun onRevoke() {
        disconnect()
        super.onRevoke()
    }

    override fun onDestroy() {
        disconnect()
        super.onDestroy()
    }

    /** 1s stats polling: the core reports per-interval deltas; speeds are the
     *  deltas themselves, totals accumulate. Ping every 5s. */
    private fun startStatsLoop() {
        statsJob?.cancel()
        statsJob = scope.launch(Dispatchers.IO) {
            var totalUp = 0L
            var totalDown = 0L
            var tick = 0
            while (isActive) {
                delay(1000)
                val (upDelta, downDelta) = engine.pollTrafficDelta()
                totalUp += upDelta
                totalDown += downDelta
                val ping = if (tick % 5 == 0) engine.measureDelay(PING_URL) else _stats.value.pingMs
                _stats.value = _stats.value.copy(
                    pingMs = ping,
                    downloadSpeedBps = downDelta.coerceAtLeast(0),
                    uploadSpeedBps = upDelta.coerceAtLeast(0),
                    downloadTotalBytes = totalDown,
                    uploadTotalBytes = totalUp
                )
                tick++
            }
        }
    }

    private fun buildNotification(text: String): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "VPN status", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("MahVPN")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_CONNECT = "ir.mahvpn.app.action.CONNECT"
        const val ACTION_PAUSE = "ir.mahvpn.app.action.PAUSE"
        const val ACTION_DISCONNECT = "ir.mahvpn.app.action.DISCONNECT"
        private const val EXTRA_NAME = "extra_name"
        private const val EXTRA_CONFIG = "extra_config"
        private const val CHANNEL_ID = "mahvpn_status"
        private const val NOTIFICATION_ID = 1
        private const val VPN_ADDRESS = "10.0.0.2"
        private const val PING_URL = "https://www.gstatic.com/generate_204"

        private val _connected = MutableStateFlow(false)
        val connected: StateFlow<Boolean> = _connected

        private val _paused = MutableStateFlow(false)
        val paused: StateFlow<Boolean> = _paused

        private val _connectedSince = MutableStateFlow(0L)
        val connectedSince: StateFlow<Long> = _connectedSince

        private val _stats = MutableStateFlow(TunnelStats())
        val stats: StateFlow<TunnelStats> = _stats

        private val _lastError = MutableStateFlow<String?>(null)
        val lastError: StateFlow<String?> = _lastError

        /** Last status line emitted by the Xray core itself. */
        private val _coreStatus = MutableStateFlow<String?>(null)
        val coreStatus: StateFlow<String?> = _coreStatus

        /** Human-readable connection self-test result for the Home tab. */
        private val _diag = MutableStateFlow<String?>(null)
        val diag: StateFlow<String?> = _diag

        fun connectIntent(context: Context, name: String, configJson: String): Intent =
            Intent(context, MahVpnService::class.java).apply {
                action = ACTION_CONNECT
                putExtra(EXTRA_NAME, name)
                putExtra(EXTRA_CONFIG, configJson)
            }

        fun pauseIntent(context: Context): Intent =
            Intent(context, MahVpnService::class.java).apply { action = ACTION_PAUSE }

        fun disconnectIntent(context: Context): Intent =
            Intent(context, MahVpnService::class.java).apply { action = ACTION_DISCONNECT }
    }
}
