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
import ir.mahvpn.app.ui.theme.Line
import ir.mahvpn.app.ui.theme.SurfaceCard

/**
 * Soft elevated glass-style card used throughout the premium dark UI.
 * Subtle shadow, thin border, high corner radius.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    borderColor: Color = Line,
    content: @Composable () -> Unit
) {
    var m = modifier
        .shadow(
            elevation = 18.dp,
            shape = RoundedCornerShape(22.dp),
            ambientColor = Color.Black.copy(alpha = 0.35f),
            spotColor = Color.Black.copy(alpha = 0.45f)
        )
        .background(SurfaceCard, RoundedCornerShape(22.dp))
        .border(1.dp, borderColor, RoundedCornerShape(22.dp))

    if (onClick != null) {
        m = if (interactionSource != null) {
            m.clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() }
        } else {
            m.clickable { onClick() }
        }
    }

    Box(m) { content() }
}
