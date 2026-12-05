package ir.mahvpn.app

import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.config.ShareLinkParser
import ir.mahvpn.app.data.GeoInfo
import ir.mahvpn.app.data.GeoLocator
import ir.mahvpn.app.data.SubscriptionFetcher
import ir.mahvpn.app.model.ConfigStore
import ir.mahvpn.app.model.SavedConfig
import ir.mahvpn.app.ui.theme.Faint
import ir.mahvpn.app.ui.theme.Ink
import ir.mahvpn.app.ui.theme.Line
import ir.mahvpn.app.ui.theme.MahVpnTheme
import ir.mahvpn.app.ui.theme.Mist
import ir.mahvpn.app.ui.theme.SurfaceCard
import ir.mahvpn.app.ui.theme.SurfaceSoft
import ir.mahvpn.app.ui.theme.Teal
import ir.mahvpn.app.ui.theme.TealDeep
import ir.mahvpn.app.vpn.MahVpnService
import ir.mahvpn.app.vpn.TunnelStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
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
            MahVpnTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    HomeScreen(
                        configStore = configStore,
                        onConnect = { name, json -> requestConnect(name, json) },
                        onPause = { startService(MahVpnService.pauseIntent(this)) },
                        onDisconnect = { startService(MahVpnService.disconnectIntent(this)) }
                    )
                }
            }
        }
    }

    private fun requestConnect(name: String, configJson: String) {
        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent != null) {
            pendingConnect = { startTunnel(name, configJson) }
            vpnPermissionLauncher.launch(prepareIntent)
        } else {
            startTunnel(name, configJson)
        }
    }

    private fun startTunnel(name: String, configJson: String) {
        startForegroundService(MahVpnService.connectIntent(this, name, configJson))
    }
}

private enum class Tab { Home, Servers, Speed, Settings }

@Composable
private fun HomeScreen(
    configStore: ConfigStore,
    onConnect: (String, String) -> Unit,
    onPause: () -> Unit,
    onDisconnect: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val connected by MahVpnService.connected.collectAsState()
    val paused by MahVpnService.paused.collectAsState()
    val stats by MahVpnService.stats.collectAsState()
    val connectedSince by MahVpnService.connectedSince.collectAsState()
    val lastError by MahVpnService.lastError.collectAsState()
    val savedName by configStore.savedName.collectAsState(initial = "")
    val savedJson by configStore.savedText.collectAsState(initial = "")
    val servers by configStore.servers.collectAsState(initial = emptyList())
    val subUrl by configStore.subUrl.collectAsState(initial = ConfigStore.DEFAULT_SUB_URL)
    val lastUpdate by configStore.lastUpdate.collectAsState(initial = "")

    var tab by remember { mutableStateOf(Tab.Home) }
    var fetching by remember { mutableStateOf(false) }
    var fetchError by remember { mutableStateOf<String?>(null) }
    var subUrlInput by remember(subUrl) { mutableStateOf(subUrl) }
    var importText by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf<String?>(null) }

    val pings = remember { mutableStateMapOf<String, Long?>() }
    val geos = remember { mutableStateMapOf<String, GeoInfo>() }

    fun refresh() {
        if (fetching) return
        fetching = true
        fetchError = null
        scope.launch {
            SubscriptionFetcher.fetch(subUrlInput.trim()).onSuccess { list ->
                if (list.isEmpty()) {
                    fetchError = "سروری از این اشتراک پیدا نشد"
                } else {
                    val label = SimpleDateFormat("HH:mm — dd MMMM", Locale("fa"))
                        .format(Date())
                    configStore.saveServers(list, label)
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

    // First launch: pull the subscription automatically.
    LaunchedEffect(Unit) { if (servers.isEmpty()) refresh() }

    // Measure server pings + resolve locations progressively.
    LaunchedEffect(servers) {
        for (server in servers) {
            if (server.json !in pings) {
                pings[server.json] = tcpPing(server.host, server.port)
            }
            if (extractFlag(server.name) == null && server.host !in geos) {
                GeoLocator.lookup(server.host)?.let { geos[server.host] = it }
            }
        }
    }

    Box(
        Modifier.fillMaxSize().background(Ink)
    ) {
        // very soft ambient light at the top
        Box(
            Modifier.fillMaxWidth().height(340.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Teal.copy(alpha = 0.055f), Color.Transparent)
                    )
                )
        )
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        (fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 14 })
                            .togetherWith(fadeOut(tween(180)))
                    },
                    label = "tab"
                ) { current ->
                    when (current) {
                        Tab.Home -> HomeTab(
                            connected = connected,
                            paused = paused,
                            stats = stats,
                            connectedSince = connectedSince,
                            configName = savedName,
                            canConnect = savedJson.isNotBlank(),
                            lastError = lastError,
                            onToggle = {
                                when {
                                    connected -> onDisconnect()
                                    paused -> onConnect(
                                        savedName.ifBlank { "ماه‌وی‌پی‌ان" }, savedJson
                                    )
                                    savedJson.isNotBlank() -> onConnect(
                                        savedName.ifBlank { "ماه‌وی‌پی‌ان" }, savedJson
                                    )
                                }
                            },
                            onPause = onPause,
                            onOpenServers = { tab = Tab.Servers }
                        )
                        Tab.Servers -> ServersTab(
                            servers = servers,
                            savedJson = savedJson,
                            pings = pings,
                            geos = geos,
                            fetching = fetching,
                            fetchError = fetchError,
                            lastUpdate = lastUpdate,
                            onRefresh = { refresh() },
                            onSelect = { server ->
                                scope.launch { configStore.save(server.name, server.json) }
                                tab = Tab.Home
                            }
                        )
                        Tab.Speed -> SpeedTab(connected = connected, stats = stats)
                        Tab.Settings -> SettingsTab(
                            subUrlInput = subUrlInput,
                            onSubUrlChange = { subUrlInput = it },
                            onSaveSubUrl = {
                                scope.launch { configStore.setSubUrl(subUrlInput.trim()) }
                                refresh()
                            },
                            importText = importText,
                            onImportChange = { importText = it; importError = null },
                            importError = importError,
                            onImport = {
                                val parsed = ShareLinkParser.parse(importText)
                                if (parsed == null) {
                                    importError = "این لینک قابل خوندن نیست"
                                } else {
                                    scope.launch {
                                        configStore.save(parsed.name, parsed.configJson)
                                    }
                                    importText = ""
                                    tab = Tab.Home
                                }
                            }
                        )
                    }
                }
            }
            BottomNav(tab = tab, onSelect = { tab = it })
        }
    }
}

// ---------------------------------------------------------------- home tab

@Composable
private fun HomeTab(
    connected: Boolean,
    paused: Boolean,
    stats: TunnelStats,
    connectedSince: Long,
    configName: String,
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

        PowerDial(connected = connected, enabled = canConnect || connected || paused) {
            onToggle()
        }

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
        }

        // selected-server glass card
        ServerSummaryCard(configName = configName, onClick = onOpenServers)

        if (connected) {
            MiniStats(stats)
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun PowerDial(connected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "dial")
    val rotation by infinite.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(60000, easing = LinearEasing)),
        label = "rotation"
    )
    val breath by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(2800, easing = LinearEasing), RepeatMode.Reverse
        ),
        label = "breath"
    )
    val buttonScale by animateFloatAsState(
        targetValue = if (connected) 1f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "buttonScale"
    )

    // soft particle burst when the tunnel comes up
    val burst = remember { Animatable(1f) }
    LaunchedEffect(connected) {
        if (connected) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(1800, easing = LinearEasing))
        }
    }
    val particles = remember {
        List(16) {
            val angle = Random(42 + it).nextFloat() * 360f
            val dist = 120f + Random(7 + it).nextFloat() * 90f
            Triple(angle, dist, 1.5f + Random(13 + it).nextFloat() * 2f)
        }
    }

    Box(
        Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(252.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2
                val cy = size.height / 2
                // breathing halo
                drawCircle(
                    color = Teal.copy(alpha = 0.05f + breath * 0.05f),
                    radius = (104f + breath * 7f).dp.toPx(),
                    center = Offset(cx, cy)
                )
                // thin static ring
                drawCircle(
                    color = Line,
                    radius = 112.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )
                // slowly rotating dashed ring
                withTransform({ rotate(rotation, Offset(cx, cy)) }) {
                    drawCircle(
                        color = Teal.copy(alpha = if (connected) 0.5f else 0.28f),
                        radius = 96.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(2.dp.toPx(), 13.dp.toPx())
                            )
                        )
                    )
                }
                // particles on connect
                if (burst.value < 1f) {
                    val t = burst.value
                    val ease = 1f - (1f - t) * (1f - t)
                    particles.forEach { (angle, dist, r) ->
                        val rad = Math.toRadians(angle.toDouble())
                        val d = (dist * ease).dp.toPx()
                        drawCircle(
                            color = Teal.copy(alpha = (1f - t) * 0.55f),
                            radius = r.dp.toPx(),
                            center = Offset(
                                cx + (cos(rad) * d).toFloat(),
                                cy + (sin(rad) * d).toFloat()
                            )
                        )
                    }
                }
            }
            // center button
            Box(
                Modifier.size(118.dp).scale(buttonScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(SurfaceSoft, SurfaceCard)
                        )
                    )
                    .border(
                        1.dp,
                        if (connected) Teal.copy(alpha = 0.65f) else Line,
                        CircleShape
                    )
                    .clickable(enabled = enabled) { onClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.PowerSettingsNew,
                    contentDescription = "اتصال",
                    tint = if (connected) Teal else Mist,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
    }
}

@Composable
private fun ServerSummaryCard(configName: String, onClick: () -> Unit) {
    val flag = extractFlag(configName) ?: "🌐"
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
                    .padding(horizontal = 9.dp, vertical = 7.dp)
            ) {
                Text(flag, fontSize = 22.sp)
            }
            Spacer(Modifier.padding(horizontal = 6.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (configName.isNotBlank()) cleanName(configName) else "سروری انتخاب نشده",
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
    savedJson: String,
    pings: Map<String, Long?>,
    geos: Map<String, GeoInfo>,
    fetching: Boolean,
    fetchError: String?,
    lastUpdate: String,
    onRefresh: () -> Unit,
    onSelect: (SavedConfig) -> Unit
) {
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("سرورها", color = Mist, fontSize = 20.sp, fontWeight = FontWeight.Medium)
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
                        tint = Mist, modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Text(
                        if (fetching) "در حال دریافت" else "به‌روزرسانی",
                        color = Mist, fontSize = 12.sp
                    )
                }
            }
        }
        fetchError?.let {
            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }
        if (servers.isEmpty()) {
            Text(
                if (fetching) "در حال دریافت فهرست سرورها…"
                else "هنوز سروری نیست؛ به‌روزرسانی را بزنید",
                color = Faint, fontSize = 13.sp
            )
        } else {
            servers.forEach { server ->
                ServerCard(
                    server = server,
                    selected = server.json == savedJson,
                    ping = pings[server.json],
                    geo = geos[server.host],
                    onClick = { onSelect(server) }
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun ServerCard(
    server: SavedConfig,
    selected: Boolean,
    ping: Long?,
    geo: GeoInfo?,
    onClick: () -> Unit
) {
    val flag = extractFlag(server.name) ?: geo?.flag ?: "🌐"
    val title = geo?.let { "${it.country} · ${it.city}".trim(' ', '·') }
        ?: cleanName(server.name)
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
        borderColor = if (selected) Teal.copy(alpha = 0.55f) else Line
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.background(SurfaceSoft, RoundedCornerShape(12.dp))
                    .padding(horizontal = 9.dp, vertical = 7.dp)
            ) {
                Text(flag, fontSize = 22.sp)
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
        ping < 300 -> "$ping ms" to Color(0xFFD8B56B)
        else -> "$ping ms" to Color(0xFFD88A8A)
    }
    Box(
        Modifier.border(1.dp, Line, RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

// --------------------------------------------------------------- speed tab

@Composable
private fun SpeedTab(connected: Boolean, stats: TunnelStats) {
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf("") }
    var pingResult by remember { mutableStateOf<String?>(null) }
    var downResult by remember { mutableStateOf<String?>(null) }
    var upResult by remember { mutableStateOf<String?>(null) }

    fun startTest() {
        if (running) return
        running = true
        pingResult = null; downResult = null; upResult = null
        scope.launch {
            phase = "در حال سنجش پینگ…"
            pingResult = if (connected && stats.pingMs >= 0) {
                "${stats.pingMs} ms"
            } else {
                httpsPing(viaProxy = connected)?.let { "$it ms" } ?: "—"
            }
            phase = "در حال سنجش سرعت دانلود…"
            downResult = downloadTest(viaProxy = connected)?.let { formatMbps(it) } ?: "—"
            phase = "در حال سنجش سرعت آپلود…"
            upResult = uploadTest(viaProxy = connected)?.let { formatMbps(it) } ?: "—"
            phase = ""
            running = false
        }
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("تست سرعت", color = Mist, fontSize = 20.sp, fontWeight = FontWeight.Medium)
        Text(
            if (connected) "تست از مسیر تونل فعلی انجام می‌شود"
            else "تونل خاموش است؛ تست روی اتصال مستقیم انجام می‌شود",
            color = Faint, fontSize = 12.sp
        )
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(vertical = 8.dp)) {
                SpeedRow("پینگ", pingResult)
                SpeedRow("دانلود", downResult)
                SpeedRow("آپلود", upResult)
            }
        }
        if (phase.isNotBlank()) {
            Text(phase, color = Faint, fontSize = 12.5.sp)
        }
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (running) SurfaceSoft else Teal)
                .clickable(enabled = !running) { startTest() }
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (running) "در حال انجام تست…" else "شروع تست",
                color = if (running) Faint else OnTealSafe,
                fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}

private val OnTealSafe: Color = Color(0xFFFFFFFF)

@Composable
private fun SpeedRow(label: String, value: String?) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Faint, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        Text(
            value ?: "—", color = Mist, fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ------------------------------------------------------------ settings tab

@Composable
private fun SettingsTab(
    subUrlInput: String,
    onSubUrlChange: (String) -> Unit,
    onSaveSubUrl: () -> Unit,
    importText: String,
    onImportChange: (String) -> Unit,
    importError: String?,
    onImport: () -> Unit
) {
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("تنظیمات", color = Mist, fontSize = 20.sp, fontWeight = FontWeight.Medium)

        GlassCard(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("پیوند اشتراک", color = Mist, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                OutlinedTextField(
                    value = subUrlInput,
                    onValueChange = onSubUrlChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall
                )
                ActionRow("ذخیره و به‌روزرسانی", onSaveSubUrl)
            }
        }

        GlassCard(Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("افزودن کانفیگ دستی", color = Mist, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                OutlinedTextField(
                    value = importText,
                    onValueChange = onImportChange,
                    placeholder = {
                        Text("vmess://… · vless://… · trojan://…", color = Faint, fontSize = 12.sp)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2, maxLines = 4
                )
                importError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
                ActionRow("افزودن", onImport)
            }
        }

        GlassCard(Modifier.fillMaxWidth()) {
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

        Text(
            "نسخه ۰.۸.۰", color = Faint, fontSize = 11.5.sp,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun ActionRow(text: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(SurfaceSoft)
            .clickable { onClick() }
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Mist, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
    }
}

// ------------------------------------------------------------ shared bits

@Composable
private fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    borderColor: Color = Line,
    content: @Composable () -> Unit
) {
    var m = modifier
        .shadow(
            12.dp, RoundedCornerShape(20.dp),
            ambientColor = Color.Black.copy(alpha = 0.05f),
            spotColor = Color.Black.copy(alpha = 0.07f)
        )
        .background(SurfaceCard.copy(alpha = 0.92f), RoundedCornerShape(20.dp))
        .border(1.dp, borderColor, RoundedCornerShape(20.dp))
    if (onClick != null) {
        m = if (interactionSource != null) {
            m.clickable(interactionSource = interactionSource, indication = null) { onClick() }
        } else {
            m.clickable { onClick() }
        }
    }
    Box(m) { content() }
}

@Composable
private fun BottomNav(tab: Tab, onSelect: (Tab) -> Unit) {
    // floating soft bar, detached from the screen edges
    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(
            Modifier.fillMaxWidth()
                .shadow(
                    16.dp, RoundedCornerShape(26.dp),
                    ambientColor = Color.Black.copy(alpha = 0.06f),
                    spotColor = Color.Black.copy(alpha = 0.09f)
                )
                .background(SurfaceCard, RoundedCornerShape(26.dp))
                .border(1.dp, Line, RoundedCornerShape(26.dp))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            NavItem(Icons.Outlined.Home, "خانه", tab == Tab.Home) { onSelect(Tab.Home) }
            NavItem(Icons.Outlined.Public, "سرورها", tab == Tab.Servers) { onSelect(Tab.Servers) }
            NavItem(Icons.Outlined.Speed, "تست سرعت", tab == Tab.Speed) { onSelect(Tab.Speed) }
            NavItem(Icons.Outlined.Settings, "تنظیمات", tab == Tab.Settings) { onSelect(Tab.Settings) }
        }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) { onClick() }
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .background(
                    if (selected) SurfaceSoft else Color.Transparent,
                    RoundedCornerShape(50)
                )
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon, contentDescription = label,
                tint = if (selected) Teal else Faint,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            color = if (selected) Mist else Faint,
            fontSize = 10.5.sp
        )
    }
}

// ---------------------------------------------------------------- helpers

private fun extractFlag(name: String): String? {
    val codePoints = name.codePoints().toArray()
    for (i in 0 until codePoints.size - 1) {
        val a = codePoints[i]
        val b = codePoints[i + 1]
        if (a in 0x1F1E6..0x1F1FF && b in 0x1F1E6..0x1F1FF) {
            return String(Character.toChars(a)) + String(Character.toChars(b))
        }
    }
    return null
}

private fun cleanName(name: String): String {
    var n = name.trim()
    extractFlag(n)?.let { n = n.removePrefix(it).trim() }
    n = n.replace("DailyCfg", "").trim()
    if ("┇" in n) n = n.substringAfterLast("┇").trim()
    return n.ifBlank { name }
}

private fun formatDuration(ms: Long): String {
    if (ms <= 0) return "00:00"
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
    else String.format("%02d:%02d", m, s)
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

private fun formatMbps(bytesPerSec: Double): String =
    String.format(Locale.US, "%.1f Mbps", bytesPerSec * 8 / 1_000_000.0)

private suspend fun tcpPing(host: String, port: Int): Long? = withContext(Dispatchers.IO) {
    runCatching {
        val start = System.nanoTime()
        Socket().use { it.connect(InetSocketAddress(host, port), 3000) }
        (System.nanoTime() - start) / 1_000_000
    }.getOrNull()?.let { it } ?: -1L
}

/** The app itself is excluded from the TUN, so tunnel measurements from
 *  inside the app must go through the core's local SOCKS inbound. */
private fun socksProxy(): java.net.Proxy = java.net.Proxy(
    java.net.Proxy.Type.SOCKS,
    InetSocketAddress("127.0.0.1", 10808)
)

private suspend fun httpsPing(viaProxy: Boolean): Long? = withContext(Dispatchers.IO) {
    runCatching {
        val start = System.currentTimeMillis()
        val url = URL("https://www.gstatic.com/generate_204")
        val conn = (if (viaProxy) url.openConnection(socksProxy())
        else url.openConnection()) as HttpURLConnection
        conn.connectTimeout = 5000
        conn.readTimeout = 5000
        conn.responseCode
        conn.disconnect()
        System.currentTimeMillis() - start
    }.getOrNull()
}

private suspend fun downloadTest(viaProxy: Boolean): Double? = withContext(Dispatchers.IO) {
    runCatching {
        val url = URL("https://speed.cloudflare.com/__down?bytes=8000000")
        val conn = (if (viaProxy) url.openConnection(socksProxy())
        else url.openConnection()) as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 20000
        val start = System.nanoTime()
        var total = 0L
        conn.inputStream.use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                total += n
            }
        }
        conn.disconnect()
        val seconds = (System.nanoTime() - start) / 1e9
        if (seconds > 0) total / seconds else null
    }.getOrNull()
}

private suspend fun uploadTest(viaProxy: Boolean): Double? = withContext(Dispatchers.IO) {
    runCatching {
        val payload = ByteArray(3_000_000) { 65 }
        val url = URL("https://speed.cloudflare.com/__up")
        val conn = (if (viaProxy) url.openConnection(socksProxy())
        else url.openConnection()) as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.connectTimeout = 8000
        conn.readTimeout = 20000
        conn.setFixedLengthStreamingMode(payload.size)
        val start = System.nanoTime()
        conn.outputStream.use { it.write(payload) }
        conn.responseCode
        conn.disconnect()
        val seconds = (System.nanoTime() - start) / 1e9
        if (seconds > 0) payload.size / seconds else null
    }.getOrNull()
}
