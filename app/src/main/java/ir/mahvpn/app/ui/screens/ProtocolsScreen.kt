package ir.mahvpn.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.model.ProtocolMode
import ir.mahvpn.app.ui.components.EnterAnimated
import ir.mahvpn.app.ui.components.GlassCard
import ir.mahvpn.app.ui.theme.LocalMahColors

@Composable
fun ProtocolsScreen(
    selected: ProtocolMode,
    onSelect: (ProtocolMode) -> Unit,
    hasWarpRegistration: Boolean = false,
    warpRegistering: Boolean = false,
    warpMessage: String? = null,
    onCreateWarpRegistration: () -> Unit = {},
    mimetDomain: String = "",
    onMimetDomainChange: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EnterAnimated(0) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "روش اتصال",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.onBackground
                )
                Text(
                    "هر روش برای شرایط شبکهٔ متفاوت طراحی شده است؛ همه روی هستهٔ Xray اجرا می‌شوند.",
                    fontSize = 12.5.sp,
                    color = c.onSurfaceVariant
                )
            }
        }

        EnterAnimated(1) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProtocolCard(
                    mode = ProtocolMode.GENERAL,
                    icon = Icons.Rounded.Public,
                    selected = selected == ProtocolMode.GENERAL,
                    badge = "فعال",
                    onClick = { onSelect(ProtocolMode.GENERAL) }
                )
                ProtocolCard(
                    mode = ProtocolMode.MASQUE,
                    icon = Icons.Rounded.Layers,
                    selected = selected == ProtocolMode.MASQUE,
                    badge = "WARP",
                    onClick = { onSelect(ProtocolMode.MASQUE) }
                )
                AnimatedVisibility(
                    visible = selected == ProtocolMode.MASQUE,
                    enter = fadeIn(tween(320)) + expandVertically(tween(360)),
                    exit = fadeOut(tween(200)) + shrinkVertically(tween(260))
                ) {
                    DetailPanel {
                        Text(
                            if (hasWarpRegistration) {
                                "حساب شخصی ماسک روی این دستگاه ساخته شده و اتصال با همان انجام می‌شود."
                            } else {
                                "برای اتصال ماسک، یک حساب شخصی روی همین دستگاه ساخته می‌شود؛ کلید خصوصی هرگز از گوشی خارج نمی‌شود."
                            },
                            fontSize = 12.5.sp,
                            color = c.onSurfaceVariant
                        )
                        warpMessage?.let {
                            Text(it, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = c.primary)
                        }
                        if (!hasWarpRegistration) {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(c.primary.copy(alpha = .25f), LocalMahColors.current.accent2.copy(alpha = .20f))
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        Brush.linearGradient(listOf(c.primary.copy(alpha = .5f), LocalMahColors.current.accent2.copy(alpha = .35f))),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable(enabled = !warpRegistering) { onCreateWarpRegistration() }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    if (warpRegistering) "در حال ساخت…" else "ساخت حساب شخصی ماسک",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        EnterAnimated(2) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProtocolCard(
                    mode = ProtocolMode.MIMET,
                    icon = Icons.Rounded.TravelExplore,
                    selected = selected == ProtocolMode.MIMET,
                    badge = "Fake SNI",
                    onClick = { onSelect(ProtocolMode.MIMET) }
                )
                AnimatedVisibility(
                    visible = selected == ProtocolMode.MIMET,
                    enter = fadeIn(tween(320)) + expandVertically(tween(360)),
                    exit = fadeOut(tween(200)) + shrinkVertically(tween(260))
                ) {
                    DetailPanel {
                        Text(
                            "دامنهٔ تمیز (SNI و Host روی همین دامنه تنظیم می‌شود):",
                            fontSize = 12.5.sp,
                            color = c.onSurfaceVariant
                        )
                        androidx.compose.material3.OutlinedTextField(
                            value = mimetDomain,
                            onValueChange = onMimetDomainChange,
                            placeholder = {
                                Text("example.com", fontSize = 12.5.sp, color = c.onSurfaceVariant)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "اگر خالی بماند، کانفیگ بدون تغییر وصل می‌شود.",
                            fontSize = 11.5.sp,
                            color = c.onSurfaceVariant
                        )
                    }
                }
            }
        }

        EnterAnimated(3) {
            ProtocolCard(
                mode = ProtocolMode.LANTERN,
                icon = Icons.Rounded.Hub,
                selected = selected == ProtocolMode.LANTERN,
                badge = "فعال",
                onClick = { onSelect(ProtocolMode.LANTERN) }
            )
        }
        EnterAnimated(4) {
            ProtocolCard(
                mode = ProtocolMode.SERVERLESS,
                icon = Icons.Rounded.Language,
                selected = selected == ProtocolMode.SERVERLESS,
                badge = "بدون سرور",
                onClick = { onSelect(ProtocolMode.SERVERLESS) }
            )
        }
        EnterAnimated(5) {
            ProtocolCard(
                mode = ProtocolMode.MITM,
                icon = Icons.Rounded.Shield,
                selected = selected == ProtocolMode.MITM,
                badge = "مرورگر",
                onClick = { onSelect(ProtocolMode.MITM) }
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "سرورلس و MITM کانفیگ‌های کامل و آماده‌اند؛ از آن‌ها تست پینگ گرفته نمی‌شود، چون نتیجهٔ تست ربطی به کارکردنشان ندارد.",
            fontSize = 11.5.sp,
            color = c.onSurfaceVariant
        )
    }
}

@Composable
private fun DetailPanel(content: @Composable () -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { content() }
    }
}

@Composable
private fun ProtocolCard(
    mode: ProtocolMode,
    icon: ImageVector,
    selected: Boolean,
    badge: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val c = MaterialTheme.colorScheme
    val m = LocalMahColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(
        if (pressed) .975f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "protoPress"
    )
    val iconTint by animateColorAsState(
        if (selected) c.primary else c.onSurfaceVariant, tween(300), label = "protoIcon"
    )
    val checkScale by animateFloatAsState(
        if (selected) 1f else 0f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "protoCheck"
    )

    GlassCard(
        modifier = Modifier.fillMaxWidth().scale(press),
        onClick = if (enabled) onClick else null,
        interactionSource = interaction,
        borderColor = if (selected) c.primary else null
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) Brush.linearGradient(listOf(c.primary.copy(alpha = .28f), m.accent2.copy(alpha = .22f)))
                        else Brush.linearGradient(listOf(c.surfaceVariant, c.surfaceVariant))
                    )
                    .border(
                        1.dp,
                        if (selected) Brush.linearGradient(listOf(c.primary.copy(alpha = .5f), m.accent2.copy(alpha = .35f)))
                        else Brush.linearGradient(listOf(c.outline.copy(alpha = .5f), c.outline.copy(alpha = .2f))),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        mode.titleFa,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = c.onSurface
                    )
                    Spacer(Modifier.size(8.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(c.secondaryContainer)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(badge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = c.onSecondaryContainer)
                    }
                }
                Text(
                    mode.subtitleFa,
                    fontSize = 12.sp,
                    color = c.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                if (checkScale > 0.01f) {
                    Box(
                        Modifier.size(26.dp).scale(checkScale).clip(RoundedCornerShape(9.dp))
                            .background(Brush.linearGradient(listOf(c.primary, m.accent2))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(16.dp))
                    }
                } else {
                    Icon(
                        Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = c.onSurfaceVariant.copy(alpha = 0.30f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}