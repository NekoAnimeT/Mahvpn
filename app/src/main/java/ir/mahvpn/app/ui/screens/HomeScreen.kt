package ir.mahvpn.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.ui.components.cleanServerName
import ir.mahvpn.app.ui.theme.Danger
import ir.mahvpn.app.ui.theme.LocalMahColors
import ir.mahvpn.app.ui.theme.Success
import ir.mahvpn.app.ui.theme.Warning
import kotlinx.coroutines.delay

/**
 * Home, Kaman-style: warm off-white, black primary circle, white cards
 * with hairline borders. Everything fits on one screen — no scrolling.
 */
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
            text = { Text("با توقف، تونل بسته می‌شود و ممکن است ترافیک از اینترنت معمولی عبور کند.") },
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
    val stateColor by animateColorAsState(
        when (state) {
            "connected" -> Success
            "connecting", "paused" -> Warning
            else -> m.muted
        },
        animationSpec = tween(400), label = "stateColor"
    )

    Column(
        modifier.fillMaxSize().background(c.background)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                    .background(c.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Shield, null, tint = c.onPrimary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("ماه وی‌پی‌ان", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.onBackground)
                Text("اتصال امن، زیر نور ماه", fontSize = 12.sp, color = c.onSurfaceVariant)
            }
            val themeRotation by animateFloatAsState(
                when (themeMode) { "DARK" -> 0f; "LIGHT" -> 180f; else -> 360f },
                spring(dampingRatio = 0.7f), label = "themeSpin"
            )
            IconButton(onClick = onToggleTheme, modifier = Modifier.size(44.dp)) {
                Icon(
                    if (themeMode == "DARK") Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = "تغییر حالت رنگ", tint = c.onSurfaceVariant,
                    modifier = Modifier.rotate(themeRotation)
                )
            }
        }

        Spacer(Modifier.weight(1f))

        // Status pill
        Row(
            Modifier.clip(RoundedCornerShape(50))
                .background(c.surface)
                .border(1.dp, m.line, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(stateColor))
            Text(
                when (state) {
                    "connected" -> "شما محافظت می‌شوید"
                    "connecting" -> phase?.takeIf { it.isNotBlank() } ?: "در حال اتصال"
                    "paused" -> "اتصال متوقف شده"
                    else -> "شما محافظت نمی‌شوید"
                },
                color = c.onSurface, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (isConnected) {
                Icon(Icons.Rounded.Check, null, tint = Success, modifier = Modifier.size(15.dp))
            }
        }

        Spacer(Modifier.height(22.dp))

        // Connect circle (Kaman-style black disc with state ring)
        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val scale by animateFloatAsState(
            if (pressed) 0.96f else 1f,
            spring(dampingRatio = 0.55f, stiffness = 420f), label = "dialScale"
        )
        Box(
            Modifier.size(172.dp).scale(scale)
                .clip(CircleShape)
                .border(3.dp, stateColor.copy(alpha = if (state == "disconnected") 0.45f else 1f), CircleShape)
                .clickable(interactionSource = interaction, indication = null) { onToggleConnect() },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.size(140.dp).clip(CircleShape).background(c.primary),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Rounded.PowerSettingsNew, null,
                        tint = c.onPrimary, modifier = Modifier.size(34.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        when (state) {
                            "connected" -> "قطع اتصال"
                            "connecting" -> "در حال اتصال"
                            "paused" -> "اتصال دوباره"
                            else -> "اتصال"
                        },
                        color = c.onPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                if (isConnected) durationText else "00:00:00",
                fontSize = 26.sp, fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp, color = c.onSurface
            )
        }
        if (isConnected) {
            TextButton(onClick = { confirmPause = true }, contentPadding = PaddingValues(4.dp)) {
                Icon(Icons.Rounded.Pause, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("توقف اتصال", fontSize = 12.5.sp)
            }
        } else {
            Spacer(Modifier.height(30.dp))
        }

        // Error / notice (single line area, never pushes layout to scroll)
        val message = when {
            !error.isNullOrBlank() && !isConnected && !isConnecting -> error
            !notice.isNullOrBlank() && !isConnected -> notice
            isConnected && !diagnostic.isNullOrBlank() -> diagnostic
            else -> null
        }
        Box(Modifier.fillMaxWidth().height(34.dp), contentAlignment = Alignment.Center) {
            if (message != null) {
                Text(
                    message,
                    color = if (!error.isNullOrBlank() && !isConnected) Danger else c.onSurfaceVariant,
                    fontSize = 12.sp, textAlign = TextAlign.Center,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.weight(1f))

        // Server card
        Surface(
            shape = RoundedCornerShape(18.dp), color = c.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, m.line),
            modifier = Modifier.fillMaxWidth().clickable { onOpenServers() }
        ) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Public, null, tint = c.onSurface, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        serverName.takeIf { it.isNotBlank() }?.let { cleanServerName(it) } ?: "کانفیگی انتخاب نشده",
                        color = c.onSurface, fontSize = 14.5.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "$protocolTag · " + if (pingMs != null && pingMs >= 0) "$pingMs ms" else "انتخاب کانفیگ",
                        color = c.onSurfaceVariant, fontSize = 12.sp, maxLines = 1
                    )
                }
                Icon(Icons.Rounded.ChevronLeft, null, tint = c.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Stats row: down / up / exit
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(
                "دریافت", if (isConnected) downSpeed else "—",
                if (isConnected) downloaded else "—", Modifier.weight(1f)
            )
            StatCard(
                "ارسال", if (isConnected) upSpeed else "—",
                if (isConnected) uploaded else "—", Modifier.weight(1f)
            )
            StatCard(
                "خروجی",
                if (isConnected) currentIp.ifBlank { "…" } else "—",
                listOf(exitCity, exitCountry).filter { it.isNotBlank() }
                    .joinToString(" · ").ifBlank { if (isConnected) "در حال دریافت" else "—" },
                Modifier.weight(1.15f),
                onClick = if (isConnected && currentIp.isNotBlank()) {
                    { clipboard.setText(AnnotatedString(currentIp)); copied = true }
                } else null,
                trailing = if (copied) "کپی شد" else null
            )
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: String? = null
) {
    val c = MaterialTheme.colorScheme
    val m = LocalMahColors.current
    Surface(
        shape = RoundedCornerShape(16.dp), color = c.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, m.line),
        modifier = modifier.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = c.onSurfaceVariant, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                if (trailing != null) Text(trailing, color = Success, fontSize = 10.5.sp)
            }
            Spacer(Modifier.height(3.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    value, color = c.onSurface, fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(sub, color = c.onSurfaceVariant, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
