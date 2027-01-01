package ir.mahvpn.app.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import androidx.core.app.NotificationCompat
import ir.mahvpn.app.MainActivity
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
import kotlinx.coroutines.flow.first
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
    private val store by lazy { ir.mahvpn.app.model.ConfigStore(applicationContext) }
    private val engine: XrayEngine by lazy {
        LibXrayEngine(applicationContext) { msg ->
            _coreStatus.value = msg
            logEvent("core: $msg")
        }
    }

    private val aetherEngine by lazy { AetherEngine(applicationContext) }
    private var lastAetherJson: String = ""
    private var tun: ParcelFileDescriptor? = null
    private var statsJob: Job? = null
    private var lastName: String = "MahVPN"
    private var lastConfig: String = ""
    private var recovering = false

    /**
     * Set synchronously the moment the USER asks to stop (pause /
     * disconnect / revoke), before any teardown. The watchdog must never
     * resurrect a session the user ended — in v1.2.0 it could race the
     * teardown and reconnect, which looked like "the VPN won't turn off".
     */
    @Volatile
    private var userStop = false

    @Volatile
    private var screenOn = true

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenOn = false
                }
                Intent.ACTION_SCREEN_ON -> {
                    screenOn = true
                    // refresh notification once when screen comes back
                    if (_connected.value) {
                        val s = _stats.value
                        startForeground(
                            NOTIFICATION_ID,
                            buildLiveNotification(
                                lastName,
                                formatSpeed(s.downloadSpeedBps),
                                formatSpeed(s.uploadSpeedBps),
                                formatBytes(s.downloadTotalBytes + s.uploadTotalBytes)
                            )
                        )
                    }
                }
            }
        }
    }

    /** Incremented on every connect and every stop; stats loops capture
     *  their generation and go silent once it no longer matches. */
    @Volatile
    private var sessionGen = 0

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CONNECT -> {
                val name = intent.getStringExtra(EXTRA_NAME) ?: "MahVPN"
                val configJson = intent.getStringExtra(EXTRA_CONFIG).orEmpty()
                val aetherJson = intent.getStringExtra(EXTRA_AETHER).orEmpty()
                startForeground(NOTIFICATION_ID, buildNotification("Connecting…"))
                connect(name, configJson, aetherJson)
            }
            ACTION_PAUSE -> pause()
            ACTION_DISCONNECT -> disconnect()
            null -> maybeAutoReconnect()
        }
        return START_STICKY
    }

    /** After a process restart (START_STICKY), restore the session if the
     *  user had one running and auto-reconnect is on. */
    private fun maybeAutoReconnect() {
        scope.launch {
            val was = store.wasConnected.first()
            val auto = store.autoReconnect.first()
            if (was && auto && !_connected.value) {
                val name = store.savedName.first()
                val text = store.savedText.first()
                val aetherJson = store.aetherActiveJson.first()
                if (text.isNotBlank() || aetherJson.isNotBlank()) {
                    logEvent("auto-reconnect after restart")
                    startForeground(NOTIFICATION_ID, buildNotification("Reconnecting…"))
                    connect(name.ifBlank { "MahVPN" }, text, aetherJson)
                }
            }
        }
    }

    private fun connect(name: String, configJson: String, aetherJson: String = "") {
        lastName = name
        lastConfig = configJson
        lastAetherJson = aetherJson
        userStop = false
        val gen = ++sessionGen
        scope.launch {
            try {
                _connecting.value = true
                _phase.value = "در حال اتصال به سرور"
                logEvent("connect: $name")
                val fragment = store.fragmentEnabled.first()
                val excluded = store.excludedApps.first()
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
                // Per-app split tunneling: user-chosen apps bypass the VPN.
                excluded.filter { it != packageName }.forEach { pkg ->
                    runCatching { builder.addDisallowedApplication(pkg) }
                }
                val pfd = builder.establish()
                    ?: error("Could not establish the TUN interface")
                tun = pfd
                _phase.value = "برقراری تونل"
                // Runtime config hardening: strip geo rules whose database
                // is unavailable; optionally add anti-DPI fragmentation.
                // Aether mode: bring the Aether core up first; Xray then
                // dials its loopback SOCKS proxy as the main outbound.
                val effectiveJson = if (aetherJson.isNotBlank()) {
                    val profile = ir.mahvpn.app.model.AetherConfig.fromJson(
                        org.json.JSONObject(aetherJson)
                    )
                    _phase.value = "در حال اتصال Aether"
                    withContext(Dispatchers.IO) {
                        aetherEngine.start(profile, AetherEngine.SOCKS_PORT) { line ->
                            logEvent("aether: $line")
                        }
                    }
                    store.setAetherActive(aetherJson)
                    ir.mahvpn.app.config.XrayConfig
                        .buildAetherConfig(AetherEngine.SOCKS_PORT)
                } else {
                    store.setAetherActive("")
                    configJson
                }
                val prepared = ir.mahvpn.app.config.XrayConfig
                    .finalizeForConnect(effectiveJson, fragment)
                withContext(Dispatchers.IO) { engine.start(prepared, pfd.fd) }
                _connected.value = true
                _connecting.value = false
                _connectedSince.value = System.currentTimeMillis()
                _paused.value = false
                _lastError.value = null
                store.setWasConnected(true)
                logEvent("tunnel up")
                startForeground(NOTIFICATION_ID, buildNotification("Connected — $name"))
                try {
                    registerReceiver(screenReceiver, IntentFilter().apply {
                        addAction(Intent.ACTION_SCREEN_ON)
                        addAction(Intent.ACTION_SCREEN_OFF)
                    })
                } catch (_: Exception) { }
                startStatsLoop(gen)
                // Self-diagnostics: split "core cannot reach the server" from
                // "server reached but the TUN path is broken" so a failure is
                // visible in the UI instead of a silent dead tunnel.
                _phase.value = "بررسی نهایی اتصال"
                scope.launch(Dispatchers.IO) {
                    _diag.value = "در حال آزمایش اتصال…"
                    delay(1200)
                    val d = engine.measureDelay(PING_URL)
                    _diag.value = if (d >= 0) {
                        "سرور پاسخ می‌دهد · پینگ $d ms"
                    } else {
                        "سرور پاسخ نمی‌دهد؛ سرور دیگری را امتحان کنید"
                    }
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
                    _phase.value = null
                }
            } catch (e: Exception) {
                _connected.value = false
                _connecting.value = false
                _phase.value = null
                _lastError.value = e.message
                logEvent("connect failed: ${e.message}")
                scope.launch(Dispatchers.IO) { aetherEngine.stop() }
                stopSelf()
            }
        }
    }

    /** Pause: tunnel down but the session is remembered; UI offers Resume. */
    private fun pause() {
        userStop = true
        sessionGen++
        teardown()
        _paused.value = true
        scope.launch { store.setWasConnected(false) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun disconnect() {
        userStop = true
        sessionGen++
        teardown()
        _paused.value = false
        scope.launch { store.setWasConnected(false) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun teardown() {
        try { unregisterReceiver(screenReceiver) } catch (_: Exception) { }
        statsJob?.cancel()
        scope.launch(Dispatchers.IO) { engine.stop(); aetherEngine.stop() }
        runCatching { tun?.close() }
        tun = null
        _connected.value = false
        _connecting.value = false
        _phase.value = null
        _connectedSince.value = 0L
        _stats.value = TunnelStats()
        _diag.value = null
    }

    /**
     * The core died while the session was up (not a user action). With the
     * kill switch on, traffic must not leak: bring the TUN back with a
     * block-all config. With auto-reconnect on, retry the real session.
     */
    private fun onUnexpectedDrop() {
        // A user-initiated stop is never a "drop".
        if (userStop || !_connected.value || recovering) return
        recovering = true
        logEvent("core stopped unexpectedly")
        scope.launch {
            val kill = store.killSwitch.first()
            val auto = store.autoReconnect.first()
            teardown()
            when {
                auto && (lastConfig.isNotBlank() || lastAetherJson.isNotBlank()) -> {
                    delay(3000)
                    recovering = false
                    logEvent("auto-reconnecting")
                    connect(lastName, lastConfig, lastAetherJson)
                }
                kill -> {
                    val blockConfig = ir.mahvpn.app.config.XrayConfig.wrap(
                        org.json.JSONObject()
                            .put("protocol", "blackhole")
                            .put("tag", "proxy")
                    ).toString()
                    recovering = false
                    connect("Kill Switch", blockConfig)
                    // set after the block tunnel's own self-test settles
                    scope.launch {
                        delay(4000)
                        if (lastName == "Kill Switch" && _connected.value) {
                            _diag.value = "تونل قطع شد؛ کیل‌سوییچ فعال است و ترافیک مسدود است"
                        }
                    }
                }
                else -> {
                    recovering = false
                    _lastError.value = "اتصال قطع شد"
                    stopSelf()
                }
            }
        }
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
        // pause() already tears the tunnel down. Do not clear the paused UI state
        // as stopSelf() destroys the service; a later connect clears it.
        if (!_paused.value) disconnect()
        super.onDestroy()
    }

    /** 1s stats polling: the core reports per-interval deltas; speeds are the
     *  deltas themselves, totals accumulate. Ping every 5s. */
    private fun startStatsLoop(gen: Int) {
        statsJob?.cancel()
        statsJob = scope.launch(Dispatchers.IO) {
            var totalUp = 0L
            var totalDown = 0L
            var tick = 0
            while (isActive) {
                delay(1000)
                // A stale loop from an older session goes silent.
                if (gen != sessionGen || userStop) return@launch
                // Watchdog: the core stopping on its own is a drop, not a
                // disconnect — hand it to the kill-switch/reconnect logic.
                if (!engine.isRunning()) {
                    onUnexpectedDrop()
                    return@launch
                }
                val (upDelta, downDelta) = engine.pollTrafficDelta()
                totalUp += upDelta
                totalDown += downDelta
                val ping = if (tick % 5 == 0) engine.measureDelay(PING_URL) else _stats.value.pingMs
                val newStats = _stats.value.copy(
                    pingMs = ping,
                    downloadSpeedBps = downDelta.coerceAtLeast(0),
                    uploadSpeedBps = upDelta.coerceAtLeast(0),
                    downloadTotalBytes = totalDown,
                    uploadTotalBytes = totalUp
                )
                _stats.value = newStats
                // Live notification only while screen is on (battery friendly)
                if (screenOn && tick % 2 == 0) {
                    try {
                        startForeground(
                            NOTIFICATION_ID,
                            buildLiveNotification(
                                lastName,
                                formatSpeed(newStats.downloadSpeedBps),
                                formatSpeed(newStats.uploadSpeedBps),
                                formatBytes(newStats.downloadTotalBytes + newStats.uploadTotalBytes)
                            )
                        )
                    } catch (_: Exception) { }
                }
                tick++
            }
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "وضعیت اتصال وی‌پی‌ان",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "نمایش سرعت لحظه‌ای و وضعیت تونل"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        ensureChannel()
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val disconnectPi = PendingIntent.getService(
            this, 2,
            disconnectIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("MahVPN")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openApp)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "قطع اتصال", disconnectPi)
            .build()
    }

    private fun buildLiveNotification(
        serverName: String,
        downSpeed: String,
        upSpeed: String,
        totalTraffic: String
    ): Notification {
        ensureChannel()
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val disconnectPi = PendingIntent.getService(
            this, 2,
            disconnectIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("متصل به $serverName")
            .setContentText("↓ $downSpeed  ·  ↑ $upSpeed  ($totalTraffic)")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openApp)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "قطع اتصال", disconnectPi)
            .build()
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = listOf("KB", "MB", "GB")
        var v = bytes.toDouble()
        var u = "B"
        for (unit in units) {
            v /= 1024.0
            u = unit
            if (v < 1024) break
        }
        return String.format("%.1f %s", v, u)
    }

    private fun formatSpeed(bps: Long): String = "${formatBytes(bps)}/s"


    companion object {
        const val ACTION_CONNECT = "ir.mahvpn.app.action.CONNECT"
        const val ACTION_PAUSE = "ir.mahvpn.app.action.PAUSE"
        const val ACTION_DISCONNECT = "ir.mahvpn.app.action.DISCONNECT"
        private const val EXTRA_NAME = "extra_name"
        private const val EXTRA_CONFIG = "extra_config"
        private const val EXTRA_AETHER = "extra_aether"
        private const val CHANNEL_ID = "mahvpn_status"
        private const val NOTIFICATION_ID = 1
        private const val VPN_ADDRESS = "10.0.0.2"
        private const val PING_URL = "https://www.gstatic.com/generate_204"

        private val _connected = MutableStateFlow(false)
        val connected: StateFlow<Boolean> = _connected

        /** True while the VPN tunnel is up (for Quick Settings Tile). */
        val isServiceRunning: Boolean get() = _connected.value

        private val _connecting = MutableStateFlow(false)
        val connecting: StateFlow<Boolean> = _connecting

        /** Current connection phase label (Persian), shown while connecting. */
        private val _phase = MutableStateFlow<String?>(null)
        val phase: StateFlow<String?> = _phase

        /** Rolling service + core log, newest last, for the diagnostics card. */
        private val _logLines = MutableStateFlow<List<String>>(emptyList())
        val logLines: StateFlow<List<String>> = _logLines

        private val timeFormat = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US)

        fun logEvent(message: String) {
            val line = "${timeFormat.format(java.util.Date())}  $message"
            _logLines.value = (_logLines.value + line).takeLast(60)
        }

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

        fun connectIntent(
            context: Context,
            name: String,
            configJson: String,
            aetherJson: String = ""
        ): Intent =
            Intent(context, MahVpnService::class.java).apply {
                action = ACTION_CONNECT
                putExtra(EXTRA_NAME, name)
                putExtra(EXTRA_CONFIG, configJson)
                putExtra(EXTRA_AETHER, aetherJson)
            }

        fun pauseIntent(context: Context): Intent =
            Intent(context, MahVpnService::class.java).apply { action = ACTION_PAUSE }

        fun disconnectIntent(context: Context): Intent =
            Intent(context, MahVpnService::class.java).apply { action = ACTION_DISCONNECT }
    }
}
