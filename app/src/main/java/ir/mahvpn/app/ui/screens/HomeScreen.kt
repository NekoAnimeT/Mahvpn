package ir.mahvpn.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.ui.components.AuroraBackdrop
import ir.mahvpn.app.ui.components.EnterAnimated
import ir.mahvpn.app.ui.components.GlassCard
import ir.mahvpn.app.ui.components.PowerDial
import ir.mahvpn.app.ui.components.PulseDot
import ir.mahvpn.app.ui.components.cleanServerName
import ir.mahvpn.app.ui.theme.LocalMahColors
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    isConnected: Boolean,
    isConnecting: Boolean,
    durationText: String,
    downSpeed: String,
    upSpeed: String,
    currentIp: String,
    exitCountryCode: String = "",
    exitCity: String = "",
    exitCountry: String = "",
    serverName: String,
    protocolTag: String,
    pingMs: Int?,
    themeMode: String,
    onToggleTheme: () -> Unit,
    onToggleConnect: () -> Unit,
    onOpenServers: () -> Unit,
    modifier: Modifier = Modifier,
    isPaused: Boolean = false,
    phase: String? = null,
    error: String? = null,
    notice: String? = null,
    diagnostic: String? = null,
    downloaded: String = "—",
    uploaded: String = "—",
    speedHistory: List<Pair<Float, Float>> = emptyList(),
    onPause: () -> Unit = {}
) {
    val c = MaterialTheme.colorScheme
    val m = LocalMahColors.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var confirmPause by remember { mutableStateOf(false) }
    LaunchedEffect(copied) { if (copied) { delay(2200); copied = false } }
    if (confirmPause && isConnected) {
        AlertDialog(
            onDismissRequest = { confirmPause = false },
            title = { Text("توقف اتصال؟") },
            text = { Text("با توقف، تونل بسته می‌شود و ممکن است ترافیک از اینترنت معمولی عبور کند. آمار این نوبت اتصال هم پاک می‌شود.") },
            confirmButton = { TextButton(onClick = { confirmPause = false; onPause() }) { Text("توقف اتصال") } },
            dismissButton = { TextButton(onClick = { confirmPause = false }) { Text("انصراف") } }
        )
    }
    val state = when {
        isConnected -> "connected"
        isConnecting -> "connecting"
        isPaused -> "paused"
        else -> "disconnected"
    }
    val statusColor by animateColorAsState(
        when (state) {
            "connected" -> c.primary
            "connecting" -> m.accent2
            "paused" -> m.secondary
            else -> c.onSurfaceVariant
        },
        animationSpec = tween(400), label = "statusColor"
    )

    Box(modifier.fillMaxSize().background(c.background)) {
        AuroraBackdrop(Modifier.fillMaxSize(), intensity = if (isConnected) 1.25f else .8f)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // HEADER
            EnterAnimated(0) { HeaderRow(themeMode, onToggleTheme) }

            // HERO
            EnterAnimated(1) {
                HeroCard(
                    state = state,
                    statusColor = statusColor,
                    phase = phase,
                    isConnected = isConnected,
                    isConnecting = isConnecting,
                    durationText = durationText,
                    onToggleConnect = onToggleConnect,
                    onPause = { confirmPause = true }
                )
            }

            // ERROR / NOTICE / DIAGNOSTIC
            AnimatedVisibility(
                visible = !error.isNullOrBlank() && !isConnected && !isConnecting,
                enter = fadeIn(tween(300)) + expandVertically(tween(350)),
                exit = fadeOut(tween(200)) + shrinkVertically(tween(250))
            ) {
                Surface(shape = RoundedCornerShape(18.dp), color = c.errorContainer) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("اتصال ناموفق بود", color = c.onErrorContainer, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(error.orEmpty(), color = c.onErrorContainer, fontSize = 13.sp)
                        TextButton(onClick = onToggleConnect) { Text("تلاش دوباره") }
                    }
                }
            }
            if (!notice.isNullOrBlank() && !isConnected) Text(notice, color = c.onSurfaceVariant, fontSize = 13.sp)
            if (isConnected && !diagnostic.isNullOrBlank()) {
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Info, null, tint = c.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(diagnostic, color = c.onSurface, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    }
                }
            }

            // SERVER PICKER
            EnterAnimated(2) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeading("مسیر اتصال", "انتخاب سرور و روش")
                    ServerPickerCard(serverName, protocolTag, pingMs, onOpenServers)
                }
            }

            // STATS
            EnterAnimated(3) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeading("آمار اتصال", "در همین نوبت")
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SpeedCard("دریافت", if (isConnected) downSpeed else "—", if (isConnected) downloaded else "—", Icons.Rounded.SouthWest, Modifier.weight(1f))
                        SpeedCard("ارسال", if (isConnected) upSpeed else "—", if (isConnected) uploaded else "—", Icons.Rounded.NorthEast, Modifier.weight(1f))
                    }
                    AnimatedVisibility(
                        visible = isConnected && speedHistory.size > 1,
                        enter = fadeIn(tween(400)) + expandVertically(tween(450)),
                        exit = fadeOut(tween(250)) + shrinkVertically(tween(300))
                    ) {
                        TrafficChart(speedHistory)
                    }
                }
            }

            // EXIT IP
            AnimatedVisibility(
                visible = isConnected,
                enter = fadeIn(tween(400)) + expandVertically(tween(450)),
                exit = fadeOut(tween(250)) + shrinkVertically(tween(300))
            ) {
                EnterAnimated(4) {
                    val place = listOf(exitCity, exitCountry).filter { it.isNotBlank() }.joinToString(" · ")
                    GlassCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                GradientIconTile(Icons.Rounded.Language, 40.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("آی‌پی خروجی", fontSize = 12.sp, color = c.onSurfaceVariant)
                                    Text(currentIp.ifBlank { "هنوز دریافت نشده" }, fontSize = 15.sp, color = c.onSurface, fontWeight = FontWeight.SemiBold)
                                }
                                if (currentIp.isNotBlank()) {
                                    TextButton(onClick = { clipboard.setText(AnnotatedString(currentIp)); copied = true }) {
                                        Text(if (copied) "کپی شد" else "کپی")
                                    }
                                }
                            }
                            if (place.isNotBlank()) Text("موقعیت تقریبی: $place", color = c.onSurfaceVariant, fontSize = 12.sp)
                            Text("آی‌پی از مسیر پروکسی بررسی می‌شود، نه لزوماً همهٔ برنامه‌ها.", color = c.onSurfaceVariant, fontSize = 12.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun HeaderRow(themeMode: String, onToggleTheme: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val m = LocalMahColors.current
    val themeRotation by animateFloatAsState(
        when (themeMode) {
            "DARK" -> 0f
            "LIGHT" -> 180f
            else -> 360f
        }, spring(dampingRatio = 0.7f), label = "themeSpin"
    )
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(listOf(c.primary.copy(alpha = .25f), m.accent2.copy(alpha = .22f))))
                .border(1.dp, Brush.linearGradient(listOf(c.primary.copy(alpha = .5f), m.accent2.copy(alpha = .35f))), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Shield, null, tint = c.primary, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("ماه وی‌پی‌ان", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = c.onBackground)
            Text("اتصال امن، زیر نور ماه", fontSize = 12.sp, color = c.onSurfaceVariant)
        }
        IconButton(onClick = onToggleTheme, modifier = Modifier.size(48.dp)) {
            Icon(
                if (themeMode == "DARK") Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = "تغییر حالت رنگ", tint = c.onSurfaceVariant,
                modifier = Modifier.rotate(themeRotation)
            )
        }
    }
}

@Composable
private fun HeroCard(
    state: String,
    statusColor: androidx.compose.ui.graphics.Color,
    phase: String?,
    isConnected: Boolean,
    isConnecting: Boolean,
    durationText: String,
    onToggleConnect: () -> Unit,
    onPause: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val m = LocalMahColors.current
    GlassCard(
        Modifier.fillMaxWidth(),
        borderColor = if (isConnected) c.primary else if (isConnecting) m.accent2 else null
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // status pill
            Row(
                Modifier.clip(RoundedCornerShape(50))
                    .background(statusColor.copy(alpha = .10f))
                    .border(1.dp, statusColor.copy(alpha = .30f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                PulseDot(statusColor, size = 7.dp, active = isConnected || isConnecting)
                AnimatedContent(
                    targetState = state,
                    transitionSpec = {
                        (fadeIn(tween(280)) + slideInVertically(tween(280)) { it / 2 })
                            .togetherWith(fadeOut(tween(160)))
                    },
                    label = "connectionStatus"
                ) { value ->
                    Text(
                        when (value) {
                            "connected" -> "متصل"
                            "connecting" -> "در حال اتصال"
                            "paused" -> "متوقف شده"
                            else -> "قطع اتصال"
                        },
                        color = statusColor, fontSize = 12.5.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            AnimatedContent(
                targetState = state,
                transitionSpec = {
                    (fadeIn(tween(340)) + slideInVertically(tween(340)) { it / 3 })
                        .togetherWith(fadeOut(tween(180)))
                },
                label = "heroTitle"
            ) { value ->
                Text(
                    when (value) {
                        "connected" -> "اتصال برقرار است"
                        "connecting" -> "در حال برقراری اتصال"
                        "paused" -> "تا اتصال دوباره"
                        else -> "به فضای آزاد خوش آمدید"
                    },
                    fontSize = 21.sp, fontWeight = FontWeight.Bold, color = c.onSurface,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                when (state) {
                    "connected" -> "برای قطع اتصال، دکمه را لمس کنید"
                    "connecting" -> phase?.takeIf { it.isNotBlank() } ?: "لطفاً کمی صبر کنید"
                    "paused" -> "برای اتصال مجدد، دکمه را لمس کنید"
                    else -> "برای شروع، دکمه را لمس کنید"
                },
                fontSize = 13.sp, color = c.onSurfaceVariant, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            PowerDial(isConnected = isConnected, isConnecting = isConnecting, onClick = onToggleConnect)
            Spacer(Modifier.height(6.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    if (isConnected) durationText else "00:00:00", fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp, color = c.onSurface
                )
            }
            Text("مدت این اتصال", fontSize = 12.sp, color = c.onSurfaceVariant)
            AnimatedVisibility(
                visible = isConnected,
                enter = fadeIn(tween(300)) + expandVertically(tween(320)),
                exit = fadeOut(tween(180)) + shrinkVertically(tween(220))
            ) {
                Column {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onPause) {
                        Icon(Icons.Rounded.Pause, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("توقف اتصال")
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerPickerCard(serverName: String, protocolTag: String, pingMs: Int?, onOpenServers: () -> Unit) {
    val c = MaterialTheme.colorScheme
    GlassCard(Modifier.fillMaxWidth(), onClick = onOpenServers) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            GradientIconTile(Icons.Rounded.Public, 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    serverName.takeIf { it.isNotBlank() }?.let { cleanServerName(it) } ?: "سروری انتخاب نشده",
                    color = c.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    "$protocolTag  ·  " + if (pingMs != null && pingMs >= 0) "$pingMs ms" else "مشاهدهٔ سرورها",
                    color = c.onSurfaceVariant, fontSize = 12.sp, maxLines = 1
                )
            }
            Icon(Icons.Rounded.ChevronLeft, null, tint = c.onSurfaceVariant)
        }
    }
}

@Composable
private fun SpeedCard(label: String, speed: String, total: String, icon: ImageVector, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    GlassCard(modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GradientIconTile(icon, 30.dp, iconSize = 16.dp)
                Spacer(Modifier.width(8.dp))
                Text(label, color = c.onSurfaceVariant, fontSize = 13.sp)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                AnimatedContent(
                    targetState = speed,
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 3 })
                            .togetherWith(fadeOut(tween(140)))
                    },
                    label = "speedValue"
                ) { value ->
                    Text(
                        value, color = c.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text("مجموع: $total", color = c.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Live traffic: smoothed gradient area (download) + violet line (upload). */
@Composable
private fun TrafficChart(history: List<Pair<Float, Float>>) {
    val c = MaterialTheme.colorScheme
    val m = LocalMahColors.current
    val mint = c.primary
    val violet = m.accent2
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ShowChart, null, tint = mint, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
                Text("ترافیک زنده", color = c.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(7.dp).clip(CircleShape).background(mint))
                Spacer(Modifier.width(4.dp))
                Text("دریافت", color = c.onSurfaceVariant, fontSize = 10.5.sp)
                Spacer(Modifier.width(10.dp))
                Box(Modifier.size(7.dp).clip(CircleShape).background(violet))
                Spacer(Modifier.width(4.dp))
                Text("ارسال", color = c.onSurfaceVariant, fontSize = 10.5.sp)
            }
            Spacer(Modifier.height(10.dp))
            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(76.dp)) {
                if (history.size < 2) return@Canvas
                val maxValue = history.maxOf { maxOf(it.first, it.second) }.coerceAtLeast(1f)
                val stepX = size.width / (history.size - 1)
                fun points(values: List<Float>): List<androidx.compose.ui.geometry.Offset> =
                    values.mapIndexed { i, v ->
                        androidx.compose.ui.geometry.Offset(
                            i * stepX,
                            size.height - (v / maxValue) * (size.height - 8f) - 4f
                        )
                    }
                fun smoothPath(pts: List<androidx.compose.ui.geometry.Offset>): androidx.compose.ui.graphics.Path {
                    val path = androidx.compose.ui.graphics.Path()
                    path.moveTo(pts[0].x, pts[0].y)
                    for (i in 1 until pts.size) {
                        val prev = pts[i - 1]
                        val cur = pts[i]
                        val midX = (prev.x + cur.x) / 2f
                        path.cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                    }
                    return path
                }
                val downPts = points(history.map { it.first })
                val upPts = points(history.map { it.second })
                val downLine = smoothPath(downPts)
                val area = androidx.compose.ui.graphics.Path().apply {
                    addPath(downLine)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(
                    area,
                    Brush.verticalGradient(listOf(mint.copy(alpha = .30f), mint.copy(alpha = 0f)))
                )
                drawPath(
                    downLine, mint,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 2.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                )
                drawPath(
                    smoothPath(upPts), violet.copy(alpha = .85f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 1.5f.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                )
                // glowing head dot on the download line
                val head = downPts.last()
                drawCircle(mint.copy(alpha = .25f), radius = 7.dp.toPx(), center = head)
                drawCircle(mint, radius = 3.dp.toPx(), center = head)
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = MaterialTheme.colorScheme.onBackground, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
    }
}

/** Small rounded tile with a mint→violet gradient wash and matching icon. */
@Composable
private fun GradientIconTile(icon: ImageVector, size: androidx.compose.ui.unit.Dp, iconSize: androidx.compose.ui.unit.Dp = 22.dp) {
    val c = MaterialTheme.colorScheme
    val m = LocalMahColors.current
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 3.2f))
            .background(Brush.linearGradient(listOf(c.primary.copy(alpha = .22f), m.accent2.copy(alpha = .18f))))
            .border(1.dp, Brush.linearGradient(listOf(c.primary.copy(alpha = .40f), m.accent2.copy(alpha = .25f))), RoundedCornerShape(size / 3.2f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = c.primary, modifier = Modifier.size(iconSize))
    }
}