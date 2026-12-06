package ir.mahvpn.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ir.mahvpn.app.ui.theme.LocalMahColors

/**
 * Matte card with fine gold-tinted border (architectural frame feel).
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    borderColor: Color? = null,
    content: @Composable () -> Unit
) {
    val c = LocalMahColors.current
    val shape = RoundedCornerShape(20.dp)
    val stroke = borderColor ?: c.lineGold

    var m = modifier
        .shadow(
            elevation = if (c.isDark) 14.dp else 10.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = if (c.isDark) 0.35f else 0.08f),
            spotColor = Color.Black.copy(alpha = if (c.isDark) 0.45f else 0.10f)
        )
        .background(c.surface, shape)
        .border(1.dp, stroke, shape)

    if (onClick != null) {
        m = if (interactionSource != null) {
            m.clickable(interactionSource = interactionSource, indication = null) { onClick() }
        } else {
            m.clickable { onClick() }
        }
    }
    Box(m) { content() }
}
