package ir.mahvpn.app

import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import ir.mahvpn.app.ui.theme.MahVpnTheme
import ir.mahvpn.app.ui.theme.Mint
import ir.mahvpn.app.ui.theme.Mist
import ir.mahvpn.app.ui.theme.OnTeal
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
import java.net.InetSocketAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = "MahVPN",
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(13.dp))
            )
            Spacer(Modifier.padding(horizontal = 6.dp))
            Column {
                Text("ماه‌وی‌پی‌ان", color = Mist, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("اتصال امن و آزاد اینترنت", color = Faint, fontSize = 12.sp)
            }
            Spacer(Modifier.weight(1f))
            Surface(
                color = SurfaceSoft, shape = RoundedCornerShape(50),
                modifier = Modifier.clickable { refresh() }
            ) {
                Text(
                    if (fetching) "⏳ در حال دریافت…" else "↻ به‌روزرسانی سرورها",
                    color = Mist, fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        if (lastUpdate.isNotBlank()) {
            Text("آخرین به‌روزرسانی: $lastUpdate", color = Faint, fontSize = 11.sp)
        }
        fetchError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }

        HeroCard(
            connected = connected,
            paused = paused,
            configName = savedName,
            stats = stats,
            connectedSince = connectedSince,
            canConnect = savedJson.isNotBlank(),
            onConnect = { onConnect(savedName.ifBlank { "ماه‌وی‌پی‌ان" }, savedJson) },
            onPause = onPause,
            onDisconnect = onDisconnect
        )
        lastError?.let { Text("خطا: $it", color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }

        StatsGrid(stats)

        // Server list
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("سرورها", color = Mist, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (servers.isNotEmpty()) {
                Text("${servers.size} سرور", color = Faint, fontSize = 12.sp)
            }
        }
        if (servers.isEmpty()) {
            Text(
                if (fetching) "در حال دریافت لیست سرورها از اشتراک…" else "هنوز سروری نیست؛ «به‌روزرسانی سرورها» رو بزن",
                color = Faint, fontSize = 13.sp
            )
        } else {
            servers.forEach { server ->
                ServerCard(
                    server = server,
                    selected = server.json == savedJson,
                    ping = pings[server.json],
                    geo = geos[server.host],
                    onClick = { scope.launch { configStore.save(server.name, server.json) } }
                )
            }
        }

        // Subscription settings + manual import
        Surface(color = SurfaceCard, shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("لینک اشتراک", color = Mist, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                OutlinedTextField(
                    value = subUrlInput,
                    onValueChange = { subUrlInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall
                )
                Surface(
                    color = SurfaceSoft, shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().clickable {
                        scope.launch { configStore.setSubUrl(subUrlInput.trim()) }
                        refresh()
                    }
                ) {
                    Text("ذخیره و به‌روزرسانی", color = Mist, fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 10.dp))
                }

                Spacer(Modifier.height(4.dp))
                Text("افزودن کانفیگ دستی", color = Mist, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it; importError = null },
                    placeholder = { Text("vmess://… · vless://… · trojan://…", color = Faint, fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2, maxLines = 4
                )
                importError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                Surface(
                    color = Mint, shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().clickable {
                        val parsed = ShareLinkParser.parse(importText)
                        if (parsed == null) {
                            importError = "این لینک قابل خوندن نیست"
                        } else {
                            scope.launch {
                                configStore.save(parsed.name, parsed.configJson)
                            }
                            importText = ""
                        }
                    }
                ) {
                    Text("افزودن", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 10.dp))
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun HeroCard(
    connected: Boolean,
    paused: Boolean,
    configName: String,
    stats: TunnelStats,
    connectedSince: Long,
    canConnect: Boolean,
    onConnect: () -> Unit,
    onPause: () -> Unit,
    onDisconnect: () -> Unit
) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(connected) {
        while (connected) { now = System.currentTimeMillis(); delay(1000) }
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth()
            .border(
                1.dp,
                Brush.horizontalGradient(listOf(Mint.copy(alpha = 0.65f), TealDeep.copy(alpha = 0.25f))),
                RoundedCornerShape(28.dp)
            )
    ) {
        Box(
            Modifier.background(Brush.verticalGradient(listOf(Teal, TealDeep)))
        ) {
            // logo watermark
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = null,
                modifier = Modifier.align(Alignment.CenterEnd)
                    .offset(x = 46.dp).size(200.dp),
                alpha = 0.14f
            )
            // soft decorative glow circles
            Box(
                Modifier.offset(x = (-40).dp, y = (-50).dp).size(170.dp)
                    .background(OnTeal.copy(alpha = 0.06f), CircleShape)
            )
            Box(
                Modifier.align(Alignment.TopEnd).offset(x = 50.dp, y = 30.dp).size(120.dp)
                    .background(OnTeal.copy(alpha = 0.05f), CircleShape)
            )
            Column(
                Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.border(1.dp, OnTeal.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text("VPN", color = OnTeal, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier.background(
                            if (connected) Ink.copy(alpha = 0.85f) else OnTeal.copy(alpha = 0.15f),
                            RoundedCornerShape(50)
                        ).padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            when { connected -> "● امن" ; paused -> "● متوقف" ; else -> "● ناامن" },
                            color = if (connected) Mint else OnTeal, fontSize = 11.sp
                        )
                    }
                }

                Text(
                    when { connected -> "متصل شدی" ; paused -> "متوقف شده" ; else -> "قطع است" },
                    color = OnTeal, fontSize = 32.sp, fontWeight = FontWeight.Bold
                )

                if (connected) {
                    val loc = listOfNotNull(stats.exitCountry, stats.exitCity)
                        .filter { it.isNotBlank() }.joinToString(" · ")
                    val flag = stats.exitCountryCode?.let { GeoLocator.flagEmoji(it) } ?: "🌐"
                    Text(
                        if (loc.isNotBlank()) "$flag $loc" else configName,
                        color = OnTeal, fontSize = 16.sp, fontWeight = FontWeight.Medium
                    )
                    Text(
                        "آی‌پی: ${stats.publicIp ?: "…"}   ·   مدت اتصال: ${formatDuration(now - connectedSince)}",
                        color = OnTeal.copy(alpha = 0.85f), fontSize = 13.sp
                    )
                } else {
                    Text(
                        if (paused) "اتصال موقتاً متوقف شده؛ هر وقت خواستی ادامه بده"
                        else "اتصالت محافظت‌شده نیست",
                        color = OnTeal.copy(alpha = 0.85f), fontSize = 14.sp
                    )
                    if (configName.isNotBlank()) {
                        Text(
                            "${extractFlag(configName) ?: "🌐"} ${cleanName(configName)}",
                            color = OnTeal, fontSize = 14.sp, fontWeight = FontWeight.Medium
                        )
                    }
                }

                when {
                    connected -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HeroButton("قطع کن", filled = false, Modifier.weight(1f)) { onDisconnect() }
                        HeroButton("توقف", filled = true, Modifier.weight(1f)) { onPause() }
                    }
                    paused -> HeroButton("ادامه بده", filled = true, Modifier.fillMaxWidth()) { onConnect() }
                    else -> HeroButton(
                        if (canConnect) "اتصال" else "اول یه سرور انتخاب کن",
                        filled = true, Modifier.fillMaxWidth()
                    ) { if (canConnect) onConnect() }
                }
            }
        }
    }
}

@Composable
private fun HeroButton(text: String, filled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        color = if (filled) Ink else Teal,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .then(if (filled) Modifier else Modifier.border(1.dp, OnTeal.copy(alpha = 0.5f), RoundedCornerShape(12.dp)))
            .clickable { onClick() }
    ) {
        Text(
            text,
            color = if (filled) Mist else OnTeal,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            modifier = Modifier.padding(vertical = 13.dp)
        )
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
    Surface(
        color = if (selected) SurfaceSoft else SurfaceCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
            .border(
                1.dp,
                if (selected) Mint.copy(alpha = 0.7f) else Color.Transparent,
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.background(SurfaceSoft, RoundedCornerShape(12.dp))
                    .padding(horizontal = 9.dp, vertical = 7.dp)
            ) {
                Text(flag, fontSize = 23.sp)
            }
            Spacer(Modifier.padding(horizontal = 6.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Mist, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                    maxLines = 1)
                Text(
                    "${server.protocol} · ${server.host}:${server.port}",
                    color = Faint, fontSize = 11.sp, maxLines = 1
                )
            }
            PingBadge(ping)
            if (selected) {
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text("✓", color = Mint, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PingBadge(ping: Long?) {
    val (label, color) = when {
        ping == null -> "…" to Faint
        ping < 0 -> "قطع" to MaterialTheme.colorScheme.error
        ping < 150 -> "$ping ms" to Mint
        ping < 350 -> "$ping ms" to Color(0xFFF5C542)
        else -> "$ping ms" to MaterialTheme.colorScheme.error
    }
    Box(
        Modifier.background(SurfaceSoft, RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatsGrid(stats: TunnelStats) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("◉  پینگ", if (stats.pingMs >= 0) "${stats.pingMs} ms" else "—", Modifier.weight(1f))
            StatCard("↓  دانلود", formatSpeed(stats.downloadSpeedBps), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("↑  آپلود", formatSpeed(stats.uploadSpeedBps), Modifier.weight(1f))
            StatCard(
                "⇅  ترافیک مصرفی",
                "${formatBytes(stats.downloadTotalBytes)} · ${formatBytes(stats.uploadTotalBytes)}",
                Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = SurfaceCard, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(Mint, CircleShape))
                Spacer(Modifier.padding(horizontal = 3.dp))
                Text(label, color = Faint, fontSize = 12.sp)
            }
            Spacer(Modifier.height(5.dp))
            Text(value, color = Mist, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

// ---------- helpers ----------

private suspend fun tcpPing(host: String, port: Int): Long? = withContext(Dispatchers.IO) {
    runCatching {
        val start = System.nanoTime()
        Socket().use { it.connect(InetSocketAddress(host, port), 3000) }
        (System.nanoTime() - start) / 1_000_000
    }.getOrNull()?.let { it } ?: -1L
}

/** Extracts a flag emoji (regional-indicator pair) from a config name, if any. */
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

/** "DailyCfg 🇳🇱 ┇ VLESS · Weyro LTD" -> "VLESS · Weyro LTD" */
private fun cleanName(name: String): String {
    var n = name
    extractFlag(n)?.let { n = n.replace(it, "") }
    n = n.replace("DailyCfg", "").trim()
    if ("┇" in n) n = n.substringAfterLast("┇").trim()
    return n.ifBlank { name }
}

private fun formatDuration(ms: Long): String {
    if (ms <= 0) return "۰۰:۰۰"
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
