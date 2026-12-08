package ir.mahvpn.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ir.mahvpn.app.ui.theme.LocalMahColors

/**
 * "Moonlight" glass card: a softly lit surface with a gradient hairline
 * border. When [borderColor] is given (e.g. selection), the border becomes
 * an accent→violet gradient instead of a flat line.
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

    val surfaceBrush = Brush.verticalGradient(
        listOf(
            androidx.compose.ui.graphics.lerp(c.surface, c.surfaceElev, 0.22f),
            c.surface
        )
    )
    val borderBrush = if (borderColor != null) {
        Brush.linearGradient(
            listOf(borderColor.copy(alpha = 0.85f), c.accent2.copy(alpha = 0.55f), borderColor.copy(alpha = 0.35f))
        )
    } else {
        Brush.verticalGradient(
            listOf(c.line.copy(alpha = 0.95f), c.line.copy(alpha = 0.35f))
        )
    }

    var m = modifier
        .clip(shape)
        .background(surfaceBrush, shape)
        .border(1.dp, borderBrush, shape)

    if (onClick != null) {
        m = if (interactionSource != null) {
            m.clickable(interactionSource = interactionSource, indication = null) { onClick() }
        } else {
            m.clickable { onClick() }
        }
    }
    Box(m) { content() }
}