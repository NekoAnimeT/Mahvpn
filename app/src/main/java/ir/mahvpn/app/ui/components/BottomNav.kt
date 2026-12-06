package ir.mahvpn.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.ui.theme.LocalMahColors

enum class AppTab { Home, Servers, Routing, Settings }

data class NavItem(
    val tab: AppTab,
    val label: String,
    val icon: ImageVector
)

val DefaultNavItems = listOf(
    NavItem(AppTab.Home, "اتصال", Icons.Outlined.Home),
    NavItem(AppTab.Servers, "سرورها", Icons.Outlined.Public),
    NavItem(AppTab.Routing, "مسیریابی", Icons.Outlined.Route),
    NavItem(AppTab.Settings, "تنظیمات", Icons.Outlined.Settings)
)

/**
 * Floating pill bottom navigation — gold-tinted border, turquoise selected capsule.
 */
@Composable
fun FloatingBottomNav(
    selected: AppTab,
    onSelect: (AppTab) -> Unit,
    items: List<NavItem> = DefaultNavItems,
    modifier: Modifier = Modifier
) {
    val c = LocalMahColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(32.dp),
                    ambientColor = Color.Black.copy(alpha = if (c.isDark) 0.4f else 0.08f),
                    spotColor = Color.Black.copy(alpha = if (c.isDark) 0.5f else 0.12f)
                )
                .background(c.surface.copy(alpha = 0.96f), RoundedCornerShape(32.dp))
                .border(1.dp, c.secondary.copy(alpha = 0.28f), RoundedCornerShape(32.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = item.tab == selected
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) c.primarySoft else Color.Transparent,
                    animationSpec = tween(280),
                    label = "pill"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) c.primary else c.faint,
                    animationSpec = tween(280),
                    label = "content"
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillColor)
                        .clickable { onSelect(item.tab) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    if (isSelected) {
                        Text(
                            text = item.label,
                            color = contentColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/** Legacy 3-tab helper used by older MainActivity call sites. */
@Composable
fun PremiumBottomNav(
    current: AppTab,
    onSelect: (AppTab) -> Unit
) {
    FloatingBottomNav(selected = current, onSelect = onSelect)
}
