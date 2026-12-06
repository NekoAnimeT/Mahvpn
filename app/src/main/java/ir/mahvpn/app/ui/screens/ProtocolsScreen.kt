package ir.mahvpn.app.ui.screens

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.model.ProtocolMode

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
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "روش اتصال",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            "هر روش برای شرایط شبکهٔ متفاوت طراحی شده است؛ همه روی هستهٔ Xray اجرا می‌شوند.",
            fontSize = 12.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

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
        if (selected == ProtocolMode.MASQUE) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    if (hasWarpRegistration) {
                        "حساب شخصی ماسک روی این دستگاه ساخته شده و اتصال با همان انجام می‌شود."
                    } else {
                        "برای اتصال ماسک، یک حساب شخصی روی همین دستگاه ساخته می‌شود؛ کلید خصوصی هرگز از گوشی خارج نمی‌شود."
                    },
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                warpMessage?.let {
                    Text(
                        it,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (!hasWarpRegistration) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable(enabled = !warpRegistering) { onCreateWarpRegistration() }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(
                            if (warpRegistering) "در حال ساخت…" else "ساخت حساب شخصی ماسک",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }
        ProtocolCard(
            mode = ProtocolMode.MIMET,
            icon = Icons.Rounded.TravelExplore,
            selected = selected == ProtocolMode.MIMET,
            badge = "Fake SNI",
            onClick = { onSelect(ProtocolMode.MIMET) }
        )
        if (selected == ProtocolMode.MIMET) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "دامنهٔ تمیز (SNI و Host روی همین دامنه تنظیم می‌شود):",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.material3.OutlinedTextField(
                    value = mimetDomain,
                    onValueChange = onMimetDomainChange,
                    placeholder = {
                        Text(
                            "example.com",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "اگر خالی بماند، کانفیگ بدون تغییر وصل می‌شود.",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        ProtocolCard(
            mode = ProtocolMode.LANTERN,
            icon = Icons.Rounded.Hub,
            selected = selected == ProtocolMode.LANTERN,
            badge = "فعال",
            onClick = { onSelect(ProtocolMode.LANTERN) }
        )
        ProtocolCard(
            mode = ProtocolMode.SERVERLESS,
            icon = Icons.Rounded.Language,
            selected = selected == ProtocolMode.SERVERLESS,
            badge = "بدون سرور",
            onClick = { onSelect(ProtocolMode.SERVERLESS) }
        )
        ProtocolCard(
            mode = ProtocolMode.MITM,
            icon = Icons.Rounded.Shield,
            selected = selected == ProtocolMode.MITM,
            badge = "مرورگر",
            onClick = { onSelect(ProtocolMode.MITM) }
        )

        Spacer(Modifier.height(8.dp))
        Text(
            "سرورلس و MITM کانفیگ‌های کامل و آماده‌اند؛ از آن‌ها تست پینگ گرفته نمی‌شود، چون نتیجهٔ تست ربطی به کارکردنشان ندارد.",
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
    val borderColor by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
        label = "border"
    )
    val container by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surface,
        label = "container"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(container)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    mode.titleFa,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.size(8.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(badge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Text(
                mode.subtitleFa,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Icon(
                Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
