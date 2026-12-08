package ir.mahvpn.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.mahvpn.app.ui.theme.LocalMahColors
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * "Moonlight" motion toolkit: drifting aurora backdrop, staggered entrances,
 * shimmer skeletons and pulsing status dots. All animations are pure Compose
 * (no extra dependencies) and respect light/dark tokens.
 */

/** Slowly drifting aurora orbs behind the whole app. */
@Composable
fun AuroraBackdrop(modifier: Modifier = Modifier, intensity: Float = 1f) {
    val c = LocalMahColors.current
    val base = if (c.isDark) 0.16f else 0.10f
    val a = base * intensity
    val t = rememberInfiniteTransition(label = "aurora")
    val p1 by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Reverse),
        label = "auroraP1"
    )
    val p2 by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(34000, easing = LinearEasing), RepeatMode.Reverse),
        label = "auroraP2"
    )
    val p3 by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(21000, easing = LinearEasing), RepeatMode.Reverse),
        label = "auroraP3"
    )
    val mint = c.primary
    val violet = c.accent2
    val deep = c.primaryDeep
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        fun orb(cx: Float, cy: Float, r: Float, color: Color, alpha: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
        }
        val ang1 = p1 * 2f * Math.PI.toFloat()
        val ang2 = p2 * 2f * Math.PI.toFloat()
        val ang3 = p3 * 2f * Math.PI.toFloat()
        orb(w * (0.18f + 0.10f * cos(ang1)), h * (0.06f + 0.05f * sin(ang1)), w * 0.85f, violet, a)
        orb(w * (0.85f + 0.08f * cos(ang2)), h * (0.16f + 0.06f * sin(ang2)), w * 0.75f, mint, a * 0.9f)
        orb(w * (0.50f + 0.16f * cos(ang3)), h * (0.42f + 0.05f * sin(ang3)), w * 0.95f, deep, a * 0.45f)
    }
}

/** Staggered entrance: fade + rise + subtle settle-scale, delayed per index. */
@Composable
fun EnterAnimated(
    index: Int = 0,
    delayPerItem: Int = 70,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((index * delayPerItem).toLong())
        progress.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    Box(
        Modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 44f
            val s = 0.97f + 0.03f * progress.value
            scaleX = s
            scaleY = s
        }
    ) { content() }
}

/** Animated shimmer brush for skeleton placeholders. */
@Composable
fun shimmerBrush(): Brush {
    val c = LocalMahColors.current
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(
        -1f, 2f,
        infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "shimmerX"
    )
    val base = c.surfaceSoft
    val hi = c.surfaceElev
    return Brush.linearGradient(
        colors = listOf(base, hi, base),
        start = Offset(x * 600f, 0f),
        end = Offset(x * 600f + 600f, 300f)
    )
}

/** Skeleton block with rounded shimmer fill. */
@Composable
fun ShimmerBlock(modifier: Modifier = Modifier, corner: Dp = 8.dp) {
    Box(modifier.clip(RoundedCornerShape(corner)).background(shimmerBrush()))
}

/** Breathing status dot with an expanding ripple ring. */
@Composable
fun PulseDot(color: Color, size: Dp = 9.dp, active: Boolean = true) {
    val t = rememberInfiniteTransition(label = "pulseDot")
    val ripple by t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing)),
        label = "dotRipple"
    )
    val breath by t.animateFloat(
        0.75f, 1f,
        infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dotBreath"
    )
    val corePx = with(androidx.compose.ui.platform.LocalDensity.current) { size.toPx() } / 2f
    Box(Modifier.size(size * 3), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            if (active) {
                drawCircle(
                    color = color.copy(alpha = (1f - ripple) * 0.35f),
                    radius = corePx + ripple * corePx * 2f
                )
            }
            drawCircle(
                color = color.copy(alpha = if (active) breath else 0.85f),
                radius = corePx
            )
        }
    }
}