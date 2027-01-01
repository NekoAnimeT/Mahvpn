package ir.mahvpn.app

import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.config.ShareLinkParser
import ir.mahvpn.app.config.WarpProfile
import ir.mahvpn.app.data.GeoInfo
import ir.mahvpn.app.data.GeoLocator
import ir.mahvpn.app.data.SubscriptionFetcher
import ir.mahvpn.app.model.ConfigStore
import ir.mahvpn.app.model.SavedConfig
import ir.mahvpn.app.ui.theme.Faint
import ir.mahvpn.app.ui.theme.Ink
import ir.mahvpn.app.ui.theme.Line
import ir.mahvpn.app.ui.theme.MahVpnTheme
import ir.mahvpn.app.ui.theme.ThemeMode
import ir.mahvpn.app.ui.components.SplashScreen
import ir.mahvpn.app.ui.theme.LocalMahColors

import ir.mahvpn.app.ui.theme.Mist
import ir.mahvpn.app.ui.theme.SurfaceCard
import ir.mahvpn.app.ui.theme.SurfaceSoft
import ir.mahvpn.app.ui.theme.Teal
import ir.mahvpn.app.ui.theme.TealDeep
import ir.mahvpn.app.ui.theme.Accent
import ir.mahvpn.app.ui.theme.AccentSoft
import ir.mahvpn.app.ui.theme.SurfaceElev
import ir.mahvpn.app.ui.theme.Muted
import ir.mahvpn.app.ui.components.GlassCard
import ir.mahvpn.app.ui.components.PowerDial
import ir.mahvpn.app.ui.screens.HomeScreen as NewHomeScreen
import ir.mahvpn.app.ui.components.UnifiedBottomNav
import ir.mahvpn.app.ui.components.BottomNavItem
import ir.mahvpn.app.ui.screens.RoutingScreen
import ir.mahvpn.app.ui.screens.ProtocolsScreen
import ir.mahvpn.app.model.ProtocolMode
import ir.mahvpn.app.ui.components.cleanServerName
import ir.mahvpn.app.ui.components.formatDuration as fmtDuration
import ir.mahvpn.app.ui.components.formatSpeed as fmtSpeed
import ir.mahvpn.app.ui.components.extractCountryCode

import ir.mahvpn.app.vpn.MahVpnService
import ir.mahvpn.app.vpn.TunnelStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class MainActivity : ComponentActivity() {

    private lateinit var configStore: ConfigStore
    private var pendingConnect: (() -> Unit)? = null

    private val vpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) pendingConnect?.invoke()
            pendingConnect = null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configStore = ConfigStore(applicationContext)
        setContent {
            val themeModeStr by configStore.themeMode.collectAsState(initial = "SYSTEM")
            var showSplash by remember { mutableStateOf(true) }

            val themeMode = when (themeModeStr) {
                "DARK" -> ThemeMode.DARK
                "LIGHT" -> ThemeMode.LIGHT
                else -> ThemeMode.SYSTEM
            }
            MahVpnTheme(themeMode = themeMode) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    if (showSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else {
                        HomeScreen(
                            configStore = configStore,
                            onConnect = { name, json, aether -> requestConnect(name, json, aether) },
                            onPause = { startService(MahVpnService.pauseIntent(this@MainActivity)) },
                            onDisconnect = { startService(MahVpnService.disconnectIntent(this@MainActivity)) }
                        )
                    }
                }
            }
        }
    }

    private fun requestConnect(name: String, configJson: String, aetherJson: String = "") {
        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent != null) {
            pendingConnect = { startTunnel(name, configJson, aetherJson) }
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            startTunnel(name, configJson, aetherJson)
        }
    }

    private fun startTunnel(name: String, configJson: String, aetherJson: String = "") {
        startForegroundService(MahVpnService.connectIntent(this, name, configJson, aetherJson))
    }
}

private enum class Tab { Home, Servers, Routing, Settings }

@Composable
private fun HomeScreen(
    configStore: ConfigStore,
    onConnect: (String, String, String) -> Unit,
    onPause: () -> Unit,
    onDisconnect: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val appContext = LocalContext.current.applicationContext
    val connected by MahVpnService.connected.collectAsState()
    val connecting by MahVpnService.connecting.collectAsState()
    val phase by MahVpnService.phase.collectAsState()
    val paused by MahVpnService.paused.collectAsState()
    val stats by MahVpnService.stats.collectAsState()
    val connectedSince by MahVpnService.connectedSince.collectAsState()
    val lastError by MahVpnService.lastError.collectAsState()
    val diag by MahVpnService.diag.collectAsState()
    val logLines by MahVpnService.logLines.collectAsState()
    val fragmentEnabled by configStore.fragmentEnabled.collectAsState(initial = false)
    val killSwitch by configStore.killSwitch.collectAsState(initial = false)
    val autoReconnect by configStore.autoReconnect.collectAsState(initial = false)
    val excludedApps by configStore.excludedApps.collectAsState(initial = emptySet())
    val warpRegJson by configStore.warpRegistration.collectAsState(initial = "")
    val serverHealth by configStore.serverHealth.collectAsState(initial = emptyMap())
    val savedName by configStore.savedName.collectAsState(initial = "")
    val savedJson by configStore.savedText.collectAsState(initial = "")
    val servers by configStore.servers.collectAsState(initial = emptyList())
    val subUrl by configStore.subUrl.collectAsState(initial = "")
    val lastUpdate by configStore.lastUpdate.collectAsState(initial = "")
    val themeModeStr by configStore.themeMode.collectAsState(initial = "SYSTEM")
    val protocolModeStr by configStore.protocolMode.collectAsState(initial = "GENERAL")
    val mode = ProtocolMode.fromId(protocolModeStr)
    val mimetDomain by configStore.mimetDomain.collectAsState(initial = "")
    val lanternServers by configStore.lanternServers.collectAsState(initial = emptyList())
    val serverlessServers by configStore.serverlessServers.collectAsState(initial = emptyList())
    val mitmServers by configStore.mitmServers.collectAsState(initial = emptyList())
    val aetherConfigs by configStore.aetherConfigs.collectAsState(initial = emptyList())
    val aetherSelectedId by configStore.aetherSelectedId.collectAsState(initial = "")
    val selectedAether = aetherConfigs.firstOrNull { it.id == aetherSelectedId }
        ?: aetherConfigs.firstOrNull()

    var tab by remember { mutableStateOf(Tab.Home) }
    var fetching by remember { mutableStateOf(false) }
    var fetchError by remember { mutableStateOf<String?>(null) }

    val pings = remember { mutableStateMapOf<String, Long?>() }
    val geos = remember { mutableStateMapOf<String, GeoInfo>() }

    // Server delay is measured through the Xray core itself (a throwaway
    // core instance per config), falling back to a plain TCP connect
    // when the core cannot run (e.g. while a tunnel is already up).
    val pingEngine = remember { ir.mahvpn.app.vpn.LibXrayEngine(appContext) }
    suspend fun xrayPing(server: SavedConfig): Long? {
        if (connected) return tcpPing(server.host, server.port)
        val d = withContext(Dispatchers.IO) {
            pingEngine.measureConfigDelay(
                server.json, "https://www.gstatic.com/generate_204"
            )
        }
        return if (d >= 0) d else tcpPing(server.host, server.port)
    }

    // The list the user sees depends on the connection mode: each mode
    // has its own feed. MASQUE has no list — its single target is the
    // WARP profile (shown on Home, not in the server list).
    // Amir's on-device serverless config (Freedom + Fragment, no feed):
    // a permanent first entry of the Serverless list, built locally.
    val localServerless = remember {
        SavedConfig(
            name = "سرورلس · Freedom + Fragment",
            json = ir.mahvpn.app.config.XrayConfig.buildServerlessConfig(),
            host = "",
            port = 0,
            protocol = "LOCAL"
        )
    }
    val displayServers: List<SavedConfig> = when (mode) {
        ProtocolMode.LANTERN -> lanternServers
        ProtocolMode.SERVERLESS -> listOf(localServerless) + serverlessServers
        ProtocolMode.MITM -> mitmServers
        ProtocolMode.MASQUE -> emptyList()
        ProtocolMode.AETHER -> emptyList()
        ProtocolMode.MIMET -> servers
        ProtocolMode.GENERAL -> servers
    }

    fun refresh() {
        if (fetching) return
        fetching = true
        fetchError = null
        scope.launch {
            // The subscription sources are built in; they are not shown in the UI.
            // No built-in subscription: GENERAL/MIMET use configs the
            // user added, AETHER/MASQUE need no feed at all.
            val url = when (mode) {
                ProtocolMode.LANTERN -> ConfigStore.LANTERN_SUB_URL
                ProtocolMode.SERVERLESS -> ConfigStore.SERVERLESS_SUB_URL
                ProtocolMode.MITM -> ConfigStore.MITM_SUB_URL
                else -> ""
            }
            if (url.isBlank()) {
                fetching = false
                return@launch
            }
            SubscriptionFetcher.fetch(url).onSuccess { list ->
                if (list.isEmpty()) {
                    fetchError = "سروری از این منبع پیدا نشد"
                } else {
                    val label = SimpleDateFormat("HH:mm — dd MMMM", Locale("fa"))
                        .format(Date())
                    when (mode) {
                        ProtocolMode.LANTERN -> configStore.saveLanternServers(list)
                        ProtocolMode.SERVERLESS -> configStore.saveServerlessServers(list)
                        ProtocolMode.MITM -> configStore.saveMitmServers(list)
                        else -> configStore.saveServers(list, label)
                    }
                    if (savedJson.isBlank()) {
                        list.firstOrNull()?.let { configStore.save(it.name, it.json) }
                    }
                }
            }.onFailure {
                fetchError = "به‌روزرسانی ناموفق بود؛ اینترنتت رو چک کن"
            }
            fetching = false
        }
    }

    // First launch: extract/verify the geo databases (config parsing
    // gates its geo rules on them), then pull the subscription.
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            ir.mahvpn.app.data.GeoAssets.ensure(appContext)
        }
        configStore.ensureDefaultsV21()
        if (displayServers.isEmpty() && mode.isFullConfigFeed) refresh()
    }
    LaunchedEffect(mode) {
        if (displayServers.isEmpty() && mode.isFullConfigFeed && !fetching) {
            refresh()
        }
    }

    // Ping every server (in parallel) whenever the list changes, resolve
    // locations, and when the round completes: present servers sorted by
    // ping with unreachable ones removed, and auto-select the fastest
    // alive server when the current selection is gone or dead.
    var pingsDone by remember { mutableStateOf(false) }
    LaunchedEffect(displayServers, mode) {
        // Full-config feeds (Serverless / MITM) are never ping-tested:
        // their projects state the test result says nothing about
        // whether the config works. All entries stay visible, in feed
        // order, with no ping filtering or sorting.
        if (mode.isFullConfigFeed || mode == ProtocolMode.AETHER) {
            pingsDone = true
            return@LaunchedEffect
        }
        if (displayServers.isEmpty()) {
            pingsDone = false
            return@LaunchedEffect
        }
        pingsDone = false
        coroutineScope {
            displayServers.map { server ->
                async(Dispatchers.IO) {
                    if (server.json !in pings) {
                        pings[server.json] = xrayPing(server)
                    }
                }
            }.awaitAll()
        }
        for (server in displayServers) {
            if (extractCountryCode(server.name) == null && server.host !in geos) {
                GeoLocator.lookup(server.host)?.let { geos[server.host] = it }
            }
        }
        pingsDone = true
    }
    // Live traffic history for the sparkline (down/up bytes per second).
    val speedHistory = remember { mutableStateListOf<Pair<Float, Float>>() }
    LaunchedEffect(stats) {
        if (connected) {
            speedHistory.add(
                stats.downloadSpeedBps.toFloat() to stats.uploadSpeedBps.toFloat()
            )
            while (speedHistory.size > 48) speedHistory.removeAt(0)
        } else if (speedHistory.isNotEmpty()) {
            speedHistory.clear()
        }
    }
    // Built-in Cloudflare WARP over MASQUE (the pinned server), using the
    // user's own device registration when they created one in Settings.
    val warpServer = remember(warpRegJson) {
        WarpProfile.asSavedConfig(WarpProfile.registrationFromJson(warpRegJson))
    }
    LaunchedEffect(warpServer) {
        if (warpServer.json !in pings) {
            pings[warpServer.json] = xrayPing(warpServer)
        }
    }
    LaunchedEffect(pingsDone, displayServers, savedJson, mode) {
        if (mode == ProtocolMode.MASQUE || mode == ProtocolMode.AETHER) return@LaunchedEffect
        if (pingsDone && displayServers.isNotEmpty()) {
            if (mode.isFullConfigFeed) {
                // No ping verdicts exist for these: keep the selection
                // if it is in the list, otherwise take the first entry.
                if (displayServers.none { it.json == savedJson }) {
                    displayServers.firstOrNull()
                        ?.let { configStore.save(it.name, it.json) }
                }
            } else {
                val currentAlive = savedJson == warpServer.json || displayServers.any {
                    it.json == savedJson && (pings[it.json] ?: -1L) >= 0
                }
                if (!currentAlive) {
                    displayServers.filter { (pings[it.json] ?: -1L) >= 0 }
                        .minByOrNull { pings[it.json] ?: Long.MAX_VALUE }
                        ?.let { configStore.save(it.name, it.json) }
                }
            }
        }
    }
    val aliveServers = displayServers
        .filter { (pings[it.json] ?: -1L) >= 0 }
        .sortedBy { pings[it.json] ?: Long.MAX_VALUE }
    val pendingServers =
        if (pingsDone) emptyList() else displayServers.filter { it.json !in pings }
    val visibleServers = when {
        mode == ProtocolMode.MASQUE || mode == ProtocolMode.AETHER -> emptyList()
        mode.isFullConfigFeed -> displayServers
        else -> aliveServers + pendingServers
    }

    // WARP connects through a personal device registration: create it
    // automatically on first use (key never leaves the phone, edge pins
    // captured on-device), then connect with the personalized config.
    var preparingWarp by remember { mutableStateOf(false) }
    var warpCreatedNotice by remember { mutableStateOf(false) }
    var pendingFeedMode by remember { mutableStateOf<ProtocolMode?>(null) }
    var protoWarpRegistering by remember { mutableStateOf(false) }
    var protoWarpMessage by remember { mutableStateOf<String?>(null) }
    /** Mode transforms applied to a config right before connecting. */
    fun effectiveConfig(name: String, rawJson: String): Pair<String, String> =
        if (mode == ProtocolMode.MIMET) {
            name to ir.mahvpn.app.config.XrayConfig
                .applyMimetSni(rawJson, mimetDomain)
        } else {
            name to rawJson
        }
    fun connectSelected() {
        if (mode == ProtocolMode.AETHER) {
            val cfg = selectedAether
            if (cfg != null) {
                onConnect(cfg.name, "", cfg.toJson().toString())
            } else {
                tab = Tab.Servers
            }
            return
        }
        val targetIsWarp = mode == ProtocolMode.MASQUE || savedJson == warpServer.json
        if (targetIsWarp && warpRegJson.isBlank() && !preparingWarp) {
            preparingWarp = true
            scope.launch {
                val reg = ir.mahvpn.app.data.WarpRegistrar.register()
                preparingWarp = false
                if (reg != null) {
                    configStore.setWarpRegistration(
                        WarpProfile.registrationToJson(reg)
                    )
                    val personal = WarpProfile.asSavedConfig(reg)
                    configStore.save(personal.name, personal.json)
                    // Tell the user their personal MASQUE account now
                    // exists (shown as a notice on Home).
                    warpCreatedNotice = true
                    onConnect(personal.name, personal.json, "")
                } else if (mode == ProtocolMode.MASQUE) {
                    onConnect(warpServer.name, warpServer.json, "")
                } else {
                    onConnect(savedName.ifBlank { "ماه‌وی‌پی‌ان" }, savedJson, "")
                }
            }
        } else if (targetIsWarp) {
            onConnect(warpServer.name, warpServer.json, "")
        } else {
            val (n, j) = effectiveConfig(
                savedName.ifBlank { "ماه‌وی‌پی‌ان" }, savedJson
            )
            onConnect(n, j, "")
        }
    }


    // Mark a server healthy once it provably carried traffic (real exit
    // IP seen through it) — shown as a badge in the server list.
    LaunchedEffect(stats.publicIp, connected) {
        if (connected && stats.publicIp != null && savedName.isNotBlank()) {
            configStore.markServerOk(savedName)
        }
    }

    // Auto-fallback: a failed connection automatically tries the next
    // fastest alive server (max 3 attempts), instead of a dead end.
    val triedJsons = remember { mutableStateListOf<String>() }
    var fallbackNotice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(connecting) {
        if (!connecting && !connected && lastError != null && savedJson.isNotBlank()) {
            if (savedJson !in triedJsons) triedJsons.add(savedJson)
            if (triedJsons.size <= 3) {
                val next = aliveServers.firstOrNull { it.json !in triedJsons }
                if (next != null) {
                    fallbackNotice = "سرور پاسخ نداد؛ تلاش با سرور بعدی…"
                    configStore.save(next.name, next.json)
                    val (n, j) = effectiveConfig(next.name, next.json)
                    onConnect(n, j, "")
                } else if (triedJsons.size > 1) {
                    fallbackNotice = "چند سرور امتحان شد؛ هیچ‌کدام پاسخ ندادند"
                }
            }
        }
    }
    LaunchedEffect(connected) {
        if (connected) {
            triedJsons.clear()
            fallbackNotice = null
        }
    }

    Box(
        Modifier.fillMaxSize().background(Ink)
    ) {
        if (warpCreatedNotice) {
            AlertDialog(
                onDismissRequest = { warpCreatedNotice = false },
                title = { Text("ماسک") },
                text = {
                    Text("حساب شخصی ماسک ساخته شد؛ از این به بعد اتصال ماسک با حساب خودتان انجام می‌شود.")
                },
                confirmButton = {
                    TextButton(onClick = { warpCreatedNotice = false }) {
                        Text("باشه")
                    }
                }
            )
        }
        pendingFeedMode?.let { picked ->
            AlertDialog(
                onDismissRequest = { pendingFeedMode = null },
                title = { Text(picked.titleFa) },
                text = {
                    Text(
                        if (picked == ProtocolMode.MIMET) {
                            "میمت، SNI و Host کانفیگ انتخابی را با دامنهٔ تمیزی که خودتان وارد می‌کنید جایگزین می‌کند تا هندشیک شبیه ترافیک عادی یک سایت معمولی شود. اگر دامنه مناسب نباشد یا سرور SNI را سخت‌گیرانه بررسی کند، اتصال برقرار نمی‌شود؛ در آن صورت دامنه را عوض کنید یا به حالت عمومی برگردید."
                        } else if (picked == ProtocolMode.SERVERLESS) {
                            "این کانفیگ‌ها بدون سرور واسط، مستقیم به وب‌سایت‌ها وصل می‌شوند و بیشتر سایت‌ها را باز می‌کنند؛ اما تلگرام و سایت‌های تحریم‌شده با آن‌ها باز نمی‌شوند. کانفیگ fragA مخصوص اینترنت ایرانسل و کانفیگ oob مخصوص همراه اول ساخته شده است. از این کانفیگ‌ها تست پینگ گرفته نمی‌شود، چون نتیجهٔ تست ربطی به کارکردن یا نکردنشان ندارد."
                        } else {
                            "این روش از سرورلس کامل‌تر است و سایت‌های بیشتری را باز می‌کند، اما تلگرام و سایت‌های تحریم‌شده با آن هم باز نمی‌شوند. در اندروید فقط داخل مرورگرها کار می‌کند و برای کارکرد کامل، یک بار باید سرتیفیکیت آن نصب شود که مراحلش در صفحهٔ پروژه آمده است. کانفیگ fragA مخصوص اینترنت ایرانسل و oob مخصوص همراه اول است و از این کانفیگ‌ها تست پینگ گرفته نمی‌شود."
                        }
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingFeedMode = null
                        scope.launch { configStore.setProtocolMode(picked.id) }
                    }) {
                        Text("متوجه شدم")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingFeedMode = null }) {
                        Text("انصراف")
                    }
                }
            )
        }
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        (fadeIn(tween(380)) + slideInVertically(tween(420, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 12 })
                            .togetherWith(fadeOut(tween(160)))
                    },
                    label = "tab"
                ) { current ->
                    when (current) {
                        Tab.Home -> {
                            var now by remember { mutableStateOf(System.currentTimeMillis()) }
                            LaunchedEffect(connected) {
                                while (connected) {
                                    now = System.currentTimeMillis()
                                    delay(1000)
                                }
                            }
                            val duration = if (connected && connectedSince > 0)
                                formatDuration(now - connectedSince) else "00:00:00"
                            NewHomeScreen(
                                isConnected = connected,
                                isConnecting = connecting || preparingWarp,
                                isPaused = paused,
                                phase = phase,
                                error = lastError,
                                notice = fallbackNotice,
                                diagnostic = diag,
                                downloaded = formatBytes(stats.downloadTotalBytes),
                                uploaded = formatBytes(stats.uploadTotalBytes),
                                onPause = onPause,
                                durationText = duration,
                                downSpeed = formatSpeed(stats.downloadSpeedBps),
                                upSpeed = formatSpeed(stats.uploadSpeedBps),
                                currentIp = stats.publicIp.orEmpty(),
                                serverName = when (mode) {
                                    ProtocolMode.MASQUE -> warpServer.name
                                    ProtocolMode.AETHER -> selectedAether?.name ?: ""
                                    else -> savedName
                                },
                                exitCountryCode = stats.exitCountryCode.orEmpty(),
                                exitCity = stats.exitCity.orEmpty(),
                                exitCountry = stats.exitCountry.orEmpty(),
                                protocolTag = when (mode) {
                                    ProtocolMode.MIMET -> "MIMET"
                                    ProtocolMode.MASQUE -> "MASQUE"
                                    ProtocolMode.LANTERN -> "Lantern"
                                    ProtocolMode.SERVERLESS -> "Serverless"
                                    ProtocolMode.MITM -> "MITM"
                                    ProtocolMode.GENERAL -> "Xray"
                                    ProtocolMode.AETHER -> "Aether"
                                },
                                pingMs = stats.pingMs.takeIf { it >= 0 }?.toInt(),
                                speedHistory = speedHistory.toList(),
                                themeMode = themeModeStr,
                                onToggleTheme = {
                                    val next = when (themeModeStr) {
                                        "DARK" -> "LIGHT"
                                        "LIGHT" -> "SYSTEM"
                                        else -> "DARK"
                                    }
                                    scope.launch { configStore.setThemeMode(next) }
                                },
                                onToggleConnect = {
                                    when {
                                        connected -> onDisconnect()
                                        paused -> connectSelected()
                                        savedJson.isNotBlank() ||
                                            mode == ProtocolMode.MASQUE ||
                                            (mode == ProtocolMode.AETHER &&
                                                selectedAether != null) ->
                                            connectSelected()
                                        else -> tab = Tab.Servers
                                    }
                                },
                                onOpenServers = { tab = Tab.Servers }
                            )
                        }
                        Tab.Servers -> if (mode == ProtocolMode.AETHER) {
                            ir.mahvpn.app.ui.screens.AetherTab(
                                configs = aetherConfigs,
                                selectedId = selectedAether?.id ?: "",
                                onSelect = { cfg ->
                                    scope.launch { configStore.setAetherSelected(cfg.id) }
                                },
                                onSave = { cfg ->
                                    scope.launch {
                                        val updated = if (aetherConfigs.any { it.id == cfg.id }) {
                                            aetherConfigs.map { if (it.id == cfg.id) cfg else it }
                                        } else {
                                            aetherConfigs + cfg
                                        }
                                        configStore.saveAetherConfigs(updated)
                                        configStore.setAetherSelected(cfg.id)
                                    }
                                },
                                onDelete = { cfg ->
                                    scope.launch {
                                        configStore.saveAetherConfigs(
                                            aetherConfigs.filter { it.id != cfg.id }
                                        )
                                    }
                                }
                            )
                        } else ServersTab(
                            servers = visibleServers,
                            pinnedServer = if (mode == ProtocolMode.GENERAL) {
                                warpServer
                            } else {
                                null
                            },
                            totalCount = displayServers.size,
                            noPing = mode.isFullConfigFeed,
                            pingsDone = pingsDone,
                            savedJson = savedJson,
                            pings = pings,
                            geos = geos,
                            fetching = fetching,
                            fetchError = fetchError,
                            lastUpdate = lastUpdate,
                            serverHealth = serverHealth,
                            onRefresh = { refresh() },
                            onSelect = { server ->
                                triedJsons.clear()
                                fallbackNotice = null
                                scope.launch { configStore.save(server.name, server.json) }
                                tab = Tab.Home
                            }
                        )
                        Tab.Routing -> ProtocolsScreen(
                            selected = mode,
                            onSelect = { picked ->
                                if (picked.needsWarning && picked != mode) {
                                    // These two modes carry a warning the
                                    // user must see before switching.
                                    pendingFeedMode = picked
                                } else {
                                    scope.launch {
                                        configStore.setProtocolMode(picked.id)
                                    }
                                }
                            },
                            mimetDomain = mimetDomain,
                            onMimetDomainChange = { d ->
                                scope.launch { configStore.setMimetDomain(d) }
                            },
                            hasWarpRegistration = warpRegJson.isNotBlank(),
                            warpRegistering = protoWarpRegistering,
                            warpMessage = protoWarpMessage,
                            onCreateWarpRegistration = {
                                if (!protoWarpRegistering) {
                                    protoWarpRegistering = true
                                    protoWarpMessage = null
                                    scope.launch {
                                        val reg = ir.mahvpn.app.data
                                            .WarpRegistrar.register()
                                        protoWarpRegistering = false
                                        if (reg != null) {
                                            configStore.setWarpRegistration(
                                                WarpProfile.registrationToJson(reg)
                                            )
                                            protoWarpMessage =
                                                "حساب شخصی ماسک ساخته شد"
                                            warpCreatedNotice = true
                                        } else {
                                            protoWarpMessage =
                                                "ساخت حساب ناموفق بود؛ اینترنت را چک کنید"
                                        }
                                    }
                                }
                            }
                        )
                        Tab.Settings -> SettingsTab(
                            fragmentEnabled = fragmentEnabled,
                            onFragmentChange = {
                                scope.launch { configStore.setFragment(it) }
                            },
                            killSwitch = killSwitch,
                            onKillSwitchChange = {
                                scope.launch { configStore.setKillSwitch(it) }
                            },
                            autoReconnect = autoReconnect,
                            onAutoReconnectChange = {
                                scope.launch { configStore.setAutoReconnect(it) }
                            },
                            excludedApps = excludedApps,
                            onExcludedAppsChange = {
                                scope.launch { configStore.setExcludedApps(it) }
                            },
                            hasPersonalWarp = warpRegJson.isNotBlank(),
                            onWarpRegistered = { json ->
                                scope.launch { configStore.setWarpRegistration(json) }
                            },
                            diag = diag,
                            logLines = logLines,
                            themeMode = themeModeStr,
                            onThemeModeChange = { scope.launch { configStore.setThemeMode(it) } }
                        )
                    }
                }
            }
            val navItems = listOf(
                BottomNavItem("home", "خانه", Icons.Rounded.Home),
                BottomNavItem("servers", "سرورها", Icons.Rounded.Public),
                BottomNavItem("protocols", "پروتکل", Icons.Rounded.AltRoute),
                BottomNavItem("settings", "تنظیمات", Icons.Rounded.Settings)
            )
            val route = when (tab) {
                Tab.Home -> "home"
                Tab.Servers -> "servers"
                Tab.Routing -> "protocols"
                Tab.Settings -> "settings"
            }
            UnifiedBottomNav(
                items = navItems,
                currentRoute = route,
                onSelect = { r ->
                    tab = when (r) {
                        "servers" -> Tab.Servers
                        "protocols" -> Tab.Routing
                        "settings" -> Tab.Settings
                        else -> Tab.Home
                    }
                }
            )
        }
    }
}

// ---------------------------------------------------------------- home tab

@Composable
private fun HomeTab(
    connected: Boolean,
    connecting: Boolean,
    phase: String?,
    speedHistory: List<Pair<Float, Float>>,
    paused: Boolean,
    stats: TunnelStats,
    connectedSince: Long,
    configName: String,
    diag: String?,
    notice: String?,
    canConnect: Boolean,
    lastError: String?,
    onToggle: () -> Unit,
    onPause: () -> Unit,
    onOpenServers: () -> Unit
) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(connected) {
        while (connected) { now = System.currentTimeMillis(); delay(1000) }
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = "MahVPN",
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.padding(horizontal = 6.dp))
            Column {
                Text("ماه‌وی‌پی‌ان", color = Mist, fontSize = 19.sp, fontWeight = FontWeight.Medium)
                Text("اتصال امن و آزاد اینترنت", color = Faint, fontSize = 11.5.sp)
            }
        }

        Spacer(Modifier.height(2.dp))

        // status + timer
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedContent(
                targetState = when {
                    connected -> "on"
                    connecting -> "connecting"
                    paused -> "paused"
                    else -> "off"
                },
                transitionSpec = {
                    (fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 4 })
                        .togetherWith(fadeOut(tween(200)))
                },
                label = "status"
            ) { state ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state == "on") {
                        Box(
                            Modifier.size(20.dp)
                                .border(1.dp, Teal.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Check, contentDescription = null,
                                tint = Teal, modifier = Modifier.size(12.dp)
                            )
                        }
                        Spacer(Modifier.padding(horizontal = 4.dp))
                    }
                    Text(
                        when (state) {
                            "on" -> "شما محافظت می‌شوید"
                            "connecting" -> phase ?: "در حال اتصال…"
                            "paused" -> "اتصال متوقف شده است"
                            else -> "شما محافظت نمی‌شوید"
                        },
                        color = if (state == "on") Mist else Faint,
                        fontSize = 15.sp, fontWeight = FontWeight.Medium
                    )
                }
            }

            if (connected) {
                Text(
                    formatDuration(now - connectedSince),
                    color = Mist, fontSize = 44.sp, fontWeight = FontWeight.Normal
                )
                val loc = listOfNotNull(stats.exitCountry, stats.exitCity)
                    .filter { it.isNotBlank() }.joinToString(" · ")
                if (loc.isNotBlank() || stats.publicIp != null) {
                    Text(
                        listOfNotNull(
                            loc.ifBlank { null },
                            stats.publicIp?.let { "آی‌پی $it" }
                        ).joinToString("   ·   "),
                        color = Faint, fontSize = 12.5.sp
                    )
                }
            }
        }

        PowerDial(
            isConnected = connected,
            isConnecting = connecting,
            onClick = {
                if (canConnect || connected || paused) onToggle()
            }
        )

        Text(
            when {
                connected -> "برای قطع اتصال، دکمه را لمس کنید"
                paused -> "برای ادامه‌ی اتصال، دکمه را لمس کنید"
                canConnect -> "برای اتصال، دکمه را لمس کنید"
                else -> "ابتدا یک سرور انتخاب کنید"
            },
            color = Faint, fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
        )

        if (connected) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.border(1.dp, Line, RoundedCornerShape(50))
                        .clickable { onPause() }
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text("توقف موقت", color = Mist, fontSize = 13.sp)
                }
            }
        }

        lastError?.let {
            Text(
                "خطا: $it", color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            if (!connected && !connecting) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.border(1.dp, Line, RoundedCornerShape(50))
                            .clickable { onToggle() }
                            .padding(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Text("تلاش دوباره", color = Mist, fontSize = 13.sp)
                    }
                }
            }
        }

        if (!connected && notice != null) {
            Text(
                notice, color = Faint, fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // connection self-test verdict (server reachability + exit path)
        if (connected && diag != null) {
            Text(
                diag, color = Faint, fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // selected-server glass card
        ServerSummaryCard(configName = configName, onClick = onOpenServers)

        if (connected) {
            MiniStats(stats)
            if (speedHistory.size > 1) {
                TrafficSparkline(speedHistory)
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

/** Live up/down speed history as two soft polylines. */
@Composable
private fun TrafficSparkline(history: List<Pair<Float, Float>>) {
    val maxValue = (history.maxOf { maxOf(it.first, it.second) }).coerceAtLeast(1f)
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("ترافیک زنده", color = Faint, fontSize = 11.5.sp)
            Spacer(Modifier.height(8.dp))
            Canvas(Modifier.fillMaxWidth().height(46.dp)) {
                fun line(values: List<Float>, color: Color) {
                    if (values.size < 2) return
                    val path = Path()
                    values.forEachIndexed { i, v ->
                        val x = size.width * i / (values.size - 1)
                        val y = size.height - (v / maxValue) * (size.height - 4f) - 2f
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color, style = Stroke(width = 2f))
                }
                line(history.map { it.first }, Teal)
                line(history.map { it.second }, Teal.copy(alpha = 0.45f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("دانلود", color = Teal, fontSize = 10.5.sp)
                Text("آپلود", color = Faint, fontSize = 10.5.sp)
            }
        }
    }
}

@Composable
private fun ServerSummaryCard(configName: String, onClick: () -> Unit) {
    val flag = extractCountryCode(configName) ?: ""
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.background(SurfaceSoft, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    if (flag.isNotBlank()) flag else "—",
                    color = Accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.padding(horizontal = 6.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (configName.isNotBlank()) cleanServerName(configName) else "سروری انتخاب نشده",
                    color = Mist, fontSize = 14.5.sp, fontWeight = FontWeight.Medium
                )
                Text("اتصال هوشمند", color = Teal, fontSize = 11.5.sp)
            }
            Icon(
                Icons.Outlined.ChevronLeft, contentDescription = null,
                tint = Faint, modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun MiniStats(stats: TunnelStats) {
    GlassCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(vertical = 14.dp)) {
            MiniStat("پینگ", if (stats.pingMs >= 0) "${stats.pingMs} ms" else "—", Modifier.weight(1f))
            MiniStat("دانلود", formatSpeed(stats.downloadSpeedBps), Modifier.weight(1f))
            MiniStat("آپلود", formatSpeed(stats.uploadSpeedBps), Modifier.weight(1f))
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Faint, fontSize = 11.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, color = Mist, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
    }
}

// ------------------------------------------------------------- servers tab

@Composable
private fun ServersTab(
    servers: List<SavedConfig>,
    pinnedServer: SavedConfig?,
    noPing: Boolean = false,
    totalCount: Int,
    pingsDone: Boolean,
    savedJson: String,
    pings: Map<String, Long?>,
    geos: Map<String, GeoInfo>,
    fetching: Boolean,
    fetchError: String?,
    lastUpdate: String,
    serverHealth: Map<String, Long>,
    onRefresh: () -> Unit,
    onSelect: (SavedConfig) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val refreshSpin = rememberInfiniteTransition(label = "refreshSpin")
    val spinAngle by refreshSpin.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "refreshAngle"
    )
    val term = query.trim()
    fun matches(server: SavedConfig): Boolean {
        val geo = geos[server.host]
        return term.isBlank() || listOf(server.name, server.host, server.protocol,
            geo?.country.orEmpty(), geo?.city.orEmpty()).any { it.contains(term, ignoreCase = true) }
    }
    val filteredServers = servers.filter(::matches)
    val filteredPinned = pinnedServer?.takeIf(::matches)
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("سرورها", color = Mist, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                if (lastUpdate.isNotBlank()) {
                    Text("آخرین به‌روزرسانی: $lastUpdate", color = Faint, fontSize = 11.sp)
                }
            }
            Box(
                Modifier.border(1.dp, Line, RoundedCornerShape(50))
                    .clickable { onRefresh() }
                    .padding(horizontal = 13.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Refresh, contentDescription = null,
                        tint = Mist,
                        modifier = Modifier.size(15.dp).then(
                            if (fetching) Modifier.graphicsLayer { rotationZ = spinAngle } else Modifier
                        )
                    )
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Text(
                        if (fetching) "در حال دریافت" else "به‌روزرسانی",
                        color = Mist, fontSize = 12.sp
                    )
                }
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            label = { Text("جست‌وجوی سرور") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    androidx.compose.material3.IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "پاک کردن جست‌وجو")
                    }
                }
            }
        )
        fetchError?.let {
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
        // Built-in WARP over MASQUE sits above the list only in General
        // mode; in MASQUE mode it is the connection itself (on Home),
        // and it no longer appears inside the server list.
        if (filteredPinned != null) {
            Text("اتصال داخلی", color = Faint, fontSize = 12.sp)
            ServerCard(
                server = filteredPinned,
                selected = filteredPinned.json == savedJson,
                ping = pings[filteredPinned.json],
                geo = null,
                lastOk = serverHealth[filteredPinned.name],
                onClick = { onSelect(filteredPinned) }
            )
        }
        Text(
            when {
                totalCount == 0 -> ""
                noPing -> "بدون تست پینگ؛ نتیجهٔ تست ربطی به کارکردن این کانفیگ‌ها ندارد"
                !pingsDone -> "در حال سنجش پینگ سرورها با هسته…"
                else -> "مرتب‌شده بر اساس پینگ؛ سرورهای خاموش حذف شدند"
            },
            color = Faint, fontSize = 11.5.sp
        )
        if (term.isNotBlank() && filteredServers.isEmpty() && filteredPinned == null && (servers.isNotEmpty() || pinnedServer != null)) {
            Text("سروری با این عبارت پیدا نشد؛ عبارت دیگری را امتحان کنید.", color = Faint, fontSize = 13.sp)
        } else if (servers.isEmpty() && !(term.isNotBlank() && filteredPinned != null)) {
            if (fetching) {
                // shimmer skeletons while the list loads
                repeat(3) { i ->
                    ir.mahvpn.app.ui.components.EnterAnimated(index = i) {
                        GlassCard(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ir.mahvpn.app.ui.components.ShimmerBlock(
                                    Modifier.size(38.dp), corner = 12.dp
                                )
                                Spacer(Modifier.padding(horizontal = 6.dp))
                                Column(Modifier.weight(1f)) {
                                    ir.mahvpn.app.ui.components.ShimmerBlock(
                                        Modifier.fillMaxWidth(0.55f).height(12.dp), corner = 6.dp
                                    )
                                    Spacer(Modifier.height(7.dp))
                                    ir.mahvpn.app.ui.components.ShimmerBlock(
                                        Modifier.fillMaxWidth(0.35f).height(9.dp), corner = 5.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Text(
                when {
                    fetching -> "در حال دریافت فهرست سرورها…"
                    totalCount > 0 && pingsDone ->
                        "سرور زنده‌ای پیدا نشد؛ به‌روزرسانی را بزنید"
                    else -> "هنوز سروری نیست؛ به‌روزرسانی را بزنید"
                },
                color = Faint, fontSize = 13.sp
            )
        } else {
            filteredServers.forEachIndexed { i, server ->
                ir.mahvpn.app.ui.components.EnterAnimated(index = i.coerceAtMost(8)) {
                    ServerCard(
                        server = server,
                        selected = server.json == savedJson,
                        ping = pings[server.json],
                        geo = geos[server.host],
                        lastOk = serverHealth[server.name],
                        onClick = { onSelect(server) }
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

/** "۲ ساعت پیش"-style relative time in Persian. */
private fun relativeFa(epochMs: Long): String {
    val diffMin = (System.currentTimeMillis() - epochMs) / 60_000
    return when {
        diffMin < 1 -> "همین حالا"
        diffMin < 60 -> "$diffMin دقیقه پیش"
        diffMin < 60 * 24 -> "${diffMin / 60} ساعت پیش"
        else -> "${diffMin / (60 * 24)} روز پیش"
    }
}

@Composable
private fun ServerCard(
    server: SavedConfig,
    selected: Boolean,
    ping: Long?,
    geo: GeoInfo?,
    lastOk: Long? = null,
    onClick: () -> Unit
) {
    val flag = extractCountryCode(server.name) ?: geo?.flag ?: ""
    val title = geo?.let { "${it.country} · ${it.city}".trim(' ', '·') }
        ?: cleanServerName(server.name)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val lift by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "lift"
    )
    GlassCard(
        modifier = Modifier.fillMaxWidth().scale(lift),
        onClick = onClick,
        interactionSource = interaction,
        borderColor = if (selected) Teal.copy(alpha = 0.55f) else null
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Accent.copy(alpha = .18f), ir.mahvpn.app.ui.theme.Accent2.copy(alpha = .14f))
                        )
                    )
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(Accent.copy(alpha = .35f), ir.mahvpn.app.ui.theme.Accent2.copy(alpha = .22f))
                        ),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    if (flag.isNotBlank()) flag else "—",
                    color = Accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.padding(horizontal = 6.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title, color = Mist, fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium, maxLines = 1
                )
                Text(
                    "${server.protocol} · ${server.host}",
                    color = Faint, fontSize = 11.5.sp, maxLines = 1
                )
                if (lastOk != null) {
                    Text(
                        "آخرین اتصال موفق: ${relativeFa(lastOk)}",
                        color = Teal, fontSize = 10.5.sp, maxLines = 1
                    )
                }
            }
            PingBadge(ping)
            if (selected) {
                Spacer(Modifier.padding(horizontal = 4.dp))
                Icon(
                    Icons.Outlined.Check, contentDescription = null,
                    tint = Teal, modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun PingBadge(ping: Long?) {
    val (text, color) = when {
        ping == null -> "…" to Faint
        ping < 0 -> "—" to Faint
        ping < 150 -> "$ping ms" to Teal
        ping < 300 -> "$ping ms" to if (LocalMahColors.current.isDark) Color(0xFFE0C18E) else Color(0xFF815720)
        else -> "$ping ms" to if (LocalMahColors.current.isDark) Color(0xFFE5A9A5) else Color(0xFF9B403C)
    }
    val bars = when {
        ping == null || ping < 0 -> 0
        ping < 80 -> 4
        ping < 150 -> 3
        ping < 300 -> 2
        else -> 1
    }
    Box(
        Modifier.border(1.dp, Line, RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (bars > 0) {
                for (i in 1..4) {
                    Box(
                        Modifier.size(width = 3.dp, height = (3 + i * 2).dp)
                            .background(
                                if (i <= bars) color else color.copy(alpha = 0.22f),
                                RoundedCornerShape(2.dp)
                            )
                    )
                }
                Spacer(Modifier.size(3.dp))
            }
            Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

// ------------------------------------------------------------ settings tab

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Mist, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Faint, fontSize = 11.5.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Teal,
                uncheckedThumbColor = Faint,
                uncheckedTrackColor = SurfaceSoft
            )
        )
    }
}

@Composable
private fun SettingsTab(
    fragmentEnabled: Boolean,
    onFragmentChange: (Boolean) -> Unit,
    killSwitch: Boolean,
    onKillSwitchChange: (Boolean) -> Unit,
    autoReconnect: Boolean,
    onAutoReconnectChange: (Boolean) -> Unit,
    excludedApps: Set<String>,
    onExcludedAppsChange: (Set<String>) -> Unit,
    hasPersonalWarp: Boolean,
    onWarpRegistered: (String) -> Unit,
    diag: String?,
    logLines: List<String>,
    themeMode: String,
    onThemeModeChange: (String) -> Unit
) {
    val settingsScope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val settingsContext = LocalContext.current
    var registeringWarp by remember { mutableStateOf(false) }
    var warpMessage by remember { mutableStateOf<String?>(null) }
    var appsExpanded by remember { mutableStateOf(false) }
    var installedApps by remember {
        mutableStateOf<List<Triple<String, String, androidx.compose.ui.graphics.ImageBitmap>>>(emptyList())
    }
    LaunchedEffect(appsExpanded) {
        if (appsExpanded && installedApps.isEmpty()) {
            installedApps = withContext(Dispatchers.IO) {
                val pm = settingsContext.packageManager
                val intent = android.content.Intent(android.content.Intent.ACTION_MAIN)
                    .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
                runCatching {
                    pm.queryIntentActivities(intent, 0)
                        .map { it.activityInfo.packageName }
                        .distinct()
                        .filter { it != settingsContext.packageName }
                        .sorted()
                        .mapNotNull { pkg ->
                            runCatching {
                                val info = pm.getApplicationInfo(pkg, 0)
                                val label = pm.getApplicationLabel(info).toString()
                                val drawable = pm.getApplicationIcon(info)
                                val bitmap = android.graphics.Bitmap.createBitmap(
                                    72, 72, android.graphics.Bitmap.Config.ARGB_8888
                                )
                                val canvas = android.graphics.Canvas(bitmap)
                                drawable.setBounds(0, 0, 72, 72)
                                drawable.draw(canvas)
                                Triple(pkg, label, bitmap.asImageBitmap())
                            }.getOrNull()
                        }
                }.getOrDefault(emptyList())
            }
        }
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("تنظیمات", color = Mist, fontSize = 22.sp, fontWeight = FontWeight.Bold)

        // —— ظاهر و تم ——
        SettingsCard {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("ظاهر و تم", color = Mist, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text("تم برنامه", color = Faint, fontSize = 12.sp)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "SYSTEM" to "سیستم",
                        "DARK" to "تاریک",
                        "LIGHT" to "روشن"
                    ).forEach { (key, label) ->
                        val selected = themeMode == key
                        val chipBg by animateColorAsState(
                            if (selected) Accent.copy(alpha = 0.20f) else SurfaceSoft,
                            tween(280), label = "themeChipBg"
                        )
                        val chipBorder by animateColorAsState(
                            if (selected) Accent.copy(alpha = 0.6f) else Line,
                            tween(280), label = "themeChipBorder"
                        )
                        val chipScale by animateFloatAsState(
                            if (selected) 1.03f else 1f,
                            spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "themeChipScale"
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .scale(chipScale)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    if (selected) Brush.horizontalGradient(
                                        listOf(Accent.copy(alpha = .22f), ir.mahvpn.app.ui.theme.Accent2.copy(alpha = .18f))
                                    ) else Brush.horizontalGradient(listOf(chipBg, chipBg))
                                )
                                .border(1.dp, chipBorder, RoundedCornerShape(13.dp))
                                .clickable { onThemeModeChange(key) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (selected) Accent else Mist, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }


        SettingsCard {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("اتصال پیشرفته", color = Mist, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                SettingToggleRow(
                    title = "مقاومت در برابر فیلترینگ",
                    subtitle = "تکه‌تکه‌کردن هندشیک TLS (Fragment) برای عبور از فیلترینگ عمیق؛ پیش‌فرض خاموش است",
                    checked = fragmentEnabled,
                    onChange = onFragmentChange
                )
                SettingToggleRow(
                    title = "کیل‌سوییچ",
                    subtitle = "اگر تونل بی‌خبر قطع شد، همه‌ی ترافیک مسدود می‌ماند",
                    checked = killSwitch,
                    onChange = onKillSwitchChange
                )
                SettingToggleRow(
                    title = "اتصال خودکار",
                    subtitle = "بعد از ری‌استارت گوشی یا مرگ پردازش، اتصال برمی‌گردد",
                    checked = autoReconnect,
                    onChange = onAutoReconnectChange
                )
            }
        }

        SettingsCard {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "حساب شخصی WARP (MASQUE)", color = Mist,
                    fontSize = 14.sp, fontWeight = FontWeight.Medium
                )
                Text(
                    if (hasPersonalWarp) {
                        "دستگاه شما رجیستریشن شخصی دارد و کلید و هش سرتیفیکیت سرور کلادفلر هم روی همین دستگاه پین شده است."
                    } else {
                        "رجیستریشن اختصاصی در اولین اتصال به «اتصال داخلی» خودکار روی همین گوشی ساخته می‌شود؛ کلید خصوصی هرگز از گوشی خارج نمی‌شود. از اینجا هم می‌توانید زودتر بسازیدش."
                    },
                    color = Faint, fontSize = 12.5.sp
                )
                warpMessage?.let {
                    Text(it, color = Faint, fontSize = 12.sp)
                }
                ActionRow(
                    if (registeringWarp) "در حال ساخت…" else "ساخت رجیستریشن شخصی"
                ) {
                    if (!registeringWarp) {
                        registeringWarp = true
                        warpMessage = null
                        settingsScope.launch {
                            val reg = ir.mahvpn.app.data.WarpRegistrar.register()
                            registeringWarp = false
                            if (reg != null) {
                                onWarpRegistered(WarpProfile.registrationToJson(reg))
                                warpMessage = "رجیستریشن شخصی ساخته شد"
                            } else {
                                warpMessage = "ساخت رجیستریشن ناموفق بود؛ اینترنت را چک کنید"
                            }
                        }
                    }
                }
            }
        }

        SettingsCard {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "تونل‌بندی برنامه‌ها", color = Mist,
                    fontSize = 14.sp, fontWeight = FontWeight.Medium
                )
                Text(
                    "برنامه‌های انتخاب‌شده خارج از VPN و با اینترنت مستقیم کار می‌کنند (مثلاً بانک‌ها).",
                    color = Faint, fontSize = 12.5.sp
                )
                ActionRow(if (appsExpanded) "بستن فهرست" else "انتخاب برنامه‌ها") {
                    appsExpanded = !appsExpanded
                }
                if (appsExpanded) {
                    if (installedApps.isEmpty()) {
                        Text("در حال خواندن فهرست برنامه‌ها…", color = Faint, fontSize = 12.sp)
                    } else {
                        LazyColumn(Modifier.fillMaxWidth().height(300.dp)) {
                            items(installedApps, key = { it.first }) { (pkg, label, icon) ->
                                Row(
                                    Modifier.fillMaxWidth().clickable {
                                        onExcludedAppsChange(
                                            if (pkg in excludedApps) excludedApps - pkg
                                            else excludedApps + pkg
                                        )
                                    }.padding(vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        bitmap = icon, contentDescription = null,
                                        modifier = Modifier.size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(Modifier.padding(horizontal = 5.dp))
                                    Text(
                                        label, color = Mist, fontSize = 13.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Checkbox(
                                        checked = pkg in excludedApps,
                                        onCheckedChange = { checked ->
                                            onExcludedAppsChange(
                                                if (checked) excludedApps + pkg
                                                else excludedApps - pkg
                                            )
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = Teal,
                                            uncheckedColor = Faint
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SettingsCard {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Lock, contentDescription = null,
                        tint = Teal, modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text(
                        "حریم خصوصی و امنیت", color = Mist,
                        fontSize = 14.sp, fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    "ماه‌وی‌پی‌ان متن‌باز است و هیچ گزارش یا داده‌ای از فعالیت شما جمع‌آوری نمی‌کند؛ ترافیک مستقیم با هسته‌ی Xray رمزنگاری می‌شود.",
                    color = Faint, fontSize = 12.5.sp
                )
                Text(
                    "کد منبع و نسخه‌های امضاشده: github.com/NekoAnimeT/Mahvpn",
                    color = Faint, fontSize = 12.sp
                )
            }
        }

        SettingsCard {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("عیب‌یابی", color = Mist, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(
                    "پایگاه جغرافیایی: " +
                        "geoip ${if (ir.mahvpn.app.data.GeoAssets.geoIpOk) "سالم" else "ناموجود"} · " +
                        "geosite ${if (ir.mahvpn.app.data.GeoAssets.geoSiteOk) "سالم" else "ناموجود"}",
                    color = Faint, fontSize = 12.sp
                )
                diag?.let {
                    Text("نتیجه‌ی خودآزمون: $it", color = Faint, fontSize = 12.sp)
                }
                if (logLines.isNotEmpty()) {
                    Text(
                        logLines.takeLast(8).joinToString("\n"),
                        color = Faint, fontSize = 10.5.sp
                    )
                }
                ActionRow("کپی گزارش عیب‌یابی") {
                    val report = buildString {
                        appendLine("MahVPN 2.2.0")
                        appendLine(
                            "geoip=${ir.mahvpn.app.data.GeoAssets.geoIpOk} " +
                                "geosite=${ir.mahvpn.app.data.GeoAssets.geoSiteOk}"
                        )
                        appendLine("diag=${diag ?: "-"}")
                        logLines.takeLast(30).forEach { appendLine(it) }
                    }
                    clipboard.setText(AnnotatedString(report))
                }
            }
        }

        Text(
            "نسخه ۲.۲.۰", color = Faint, fontSize = 11.5.sp,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    ir.mahvpn.app.ui.components.EnterAnimated {
        GlassCard(Modifier.fillMaxWidth()) { content() }
    }
}

@Composable
private fun ActionRow(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (pressed) .97f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "actionPress"
    )
    Box(
        Modifier.fillMaxWidth()
            .scale(press)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(SurfaceSoft, ir.mahvpn.app.ui.theme.SurfaceElev.copy(alpha = .6f))
                )
            )
            .border(1.dp, Line.copy(alpha = .6f), RoundedCornerShape(12.dp))
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Mist, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
    }
}

// ------------------------------------------------------------ shared bits
// (GlassCard lives in ui/components/GlassCard.kt — imported above.)


// ---------------------------------------------------------------- helpers

private fun formatDuration(ms: Long): String {
    if (ms <= 0) return "00:00:00"
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return String.format("%02d:%02d:%02d", h, m, s)
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = "B"
    for (u in units) {
        value /= 1024.0
        unit = u
        if (value < 1024) break
    }
    return String.format("%.1f %s", value, unit)
}

private fun formatSpeed(bps: Long): String = "${formatBytes(bps)}/s"


private suspend fun tcpPing(host: String, port: Int): Long? = withContext(Dispatchers.IO) {
    runCatching {
        val start = System.nanoTime()
        Socket().use { it.connect(InetSocketAddress(host, port), 3000) }
        (System.nanoTime() - start) / 1_000_000
    }.getOrNull()?.let { it } ?: -1L
}
