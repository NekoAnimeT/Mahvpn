package ir.mahvpn.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.model.ProtocolMode
import ir.mahvpn.app.ui.theme.LocalMahColors
import ir.mahvpn.app.ui.theme.Success

/**
 * Connection methods, Kaman-style compact rows. Fits one screen,
 * no scrolling; the selected method's detail sits under the list.
 */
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
        modifier.fillMaxSize().background(c.background)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text("روش اتصال", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.onBackground)
        Text(
            "هر روش برای شرایط شبکهٔ متفاوت است",
            fontSize = 12.sp, color = c.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        val rows = listOf(
            Triple(ProtocolMode.AETHER, Icons.Rounded.Hub, "Aether"),
            Triple(ProtocolMode.GENERAL, Icons.Rounded.Public, "Xray"),
            Triple(ProtocolMode.MASQUE, Icons.Rounded.Layers, "WARP"),
            Triple(ProtocolMode.MIMET, Icons.Rounded.TravelExplore, "Fake SNI"),
            Triple(ProtocolMode.LANTERN, Icons.Rounded.LightMode, "Lantern"),
            Triple(ProtocolMode.SERVERLESS, Icons.Rounded.Language, "بدون سرور"),
            Triple(ProtocolMode.MITM, Icons.Rounded.Shield, "مرورگر")
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { (mode, icon, badge) ->
                ProtocolRow(
                    mode = mode, icon = icon, badge = badge,
                    selected = selected == mode,
                    onClick = { onSelect(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        // Detail area with fixed height so layout never scrolls
        Box(Modifier.fillMaxWidth().height(64.dp)) {
            when (selected) {
                ProtocolMode.MASQUE -> Column {
                    Text(
                        if (hasWarpRegistration)
                            "حساب شخصی ماسک روی این دستگاه ساخته شده است."
                        else
                            "برای ماسک، حساب شخصی روی همین دستگاه ساخته می‌شود؛ کلید از گوشی خارج نمی‌شود.",
                        fontSize = 12.sp, color = c.onSurfaceVariant
                    )
                    warpMessage?.let {
                        Text(it, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Success)
                    }
                    if (!hasWarpRegistration) {
                        TextButton(
                            onClick = onCreateWarpRegistration,
                            enabled = !warpRegistering,
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(if (warpRegistering) "در حال ساخت…" else "ساخت حساب شخصی ماسک", fontSize = 12.5.sp)
                        }
                    }
                }
                ProtocolMode.MIMET -> OutlinedTextField(
                    value = mimetDomain,
                    onValueChange = onMimetDomainChange,
                    label = { Text("دامنهٔ تمیز برای SNI و Host", fontSize = 12.sp) },
                    placeholder = { Text("example.com", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                ProtocolMode.AETHER -> Text(
                    "کانفیگ را در بخش سرورها خودتان بسازید یا لینک aether:// وارد کنید.",
                    fontSize = 12.sp, color = c.onSurfaceVariant
                )
                else -> Text(
                    "سرورلس و MITM تست پینگ ندارند؛ نتیجهٔ تست ربطی به کارکردنشان ندارد.",
                    fontSize = 12.sp, color = c.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ProtocolRow(
    mode: ProtocolMode,
    icon: ImageVector,
    badge: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    val m = LocalMahColors.current
    Surface(
        shape = RoundedCornerShape(16.dp), color = c.surface,
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) c.primary else m.line
        ),
        modifier = modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (selected) c.primary else m.surfaceSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon, null,
                    tint = if (selected) c.onPrimary else c.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(mode.titleFa, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = c.onSurface)
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.clip(RoundedCornerShape(7.dp))
                            .background(m.surfaceSoft)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(badge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = c.onSurfaceVariant)
                    }
                }
                Text(
                    mode.subtitleFa, fontSize = 11.5.sp, color = c.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Icon(Icons.Rounded.CheckCircle, null, tint = Success, modifier = Modifier.size(22.dp))
            }
        }
    }
}
