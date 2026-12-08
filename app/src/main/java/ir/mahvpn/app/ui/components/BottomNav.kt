package ir.mahvpn.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.ui.theme.LocalMahColors

data class BottomNavItem(val route: String, val label: String, val icon: ImageVector)

/**
 * Floating nav bar with a spring-sliding gradient pill that travels between
 * tabs (RTL-aware), plus a bouncy icon settle on selection.
 */
@Composable
fun UnifiedBottomNav(items: List<BottomNavItem>, currentRoute: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val c = LocalMahColors.current
    Surface(modifier = modifier.fillMaxWidth(), color = colors.background) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
            shape = RoundedCornerShape(24.dp), color = colors.surface,
            border = androidx.compose.foundation.BorderStroke(
                1.dp, Brush.verticalGradient(listOf(c.line.copy(alpha = .9f), c.line.copy(alpha = .3f)))
            ),
            shadowElevation = 10.dp
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(6.dp)) {
                val count = items.size.coerceAtLeast(1)
                val itemWidth = maxWidth / count
                val index = items.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
                val pillX by animateDpAsState(
                    itemWidth * index,
                    spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                    label = "navPill"
                )
                // sliding gradient pill (offset is layout-direction aware)
                Box(
                    Modifier.offset(x = pillX).width(itemWidth).height(54.dp).padding(2.dp)
                ) {
                    Box(
                        Modifier.fillMaxSize().clip(RoundedCornerShape(17.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(colors.primary.copy(alpha = .20f), c.accent2.copy(alpha = .16f))
                                )
                            )
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(colors.primary.copy(alpha = .45f), c.accent2.copy(alpha = .30f))
                                ),
                                RoundedCornerShape(17.dp)
                            )
                    )
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    items.forEach { item ->
                        val selected = item.route == currentRoute
                        val foreground by animateColorAsState(
                            if (selected) colors.primary else colors.onSurfaceVariant,
                            tween(250), label = "navForeground"
                        )
                        val iconScale by animateFloatAsState(
                            if (selected) 1.12f else 1f,
                            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                            label = "navIconScale"
                        )
                        Column(
                            Modifier.weight(1f).height(54.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(item.route) }),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                item.icon, contentDescription = null, tint = foreground,
                                modifier = Modifier.size(22.dp).scale(iconScale)
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                item.label, fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = foreground, maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}