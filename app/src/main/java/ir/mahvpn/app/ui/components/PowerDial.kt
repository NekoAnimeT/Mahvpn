package ir.mahvpn.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import ir.mahvpn.app.ui.theme.LocalMahColors
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Connection dial — double geometric ring inspired by girih / stonework.
 * Color shifts from stone gray to turquoise when connected. No neon glow.
 */
@Composable
fun PowerDial(
    connected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val c = LocalMahColors.current
    val infinite = rememberInfiniteTransition(label = "dial")

    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(42000, easing = LinearEasing),
            RepeatMode.Restart
        ),
        label = "rot"
    )
    val breath by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(3400, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "breath"
    )
    val scale by animateFloatAsState(
        targetValue = if (connected) 1f else 0.97f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "scale"
    )
    val burst = remember { Animatable(1f) }
    LaunchedEffect(connected) {
        if (connected) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(2000, easing = LinearEasing))
        }
    }
    val particles = remember {
        List(14) {
            Triple(
                Random(40 + it).nextFloat() * 360f,
                105f + Random(9 + it).nextFloat() * 85f,
                1.1f + Random(11 + it).nextFloat() * 1.8f
            )
        }
    }

    val ringColor = if (connected) c.primary else c.line
    val ringAlpha = if (connected) 0.65f else 0.35f

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f

                // soft breath (very subtle, not neon)
                drawCircle(
                    color = c.primary.copy(alpha = 0.03f + breath * 0.04f),
                    radius = (108f + breath * 8f).dp.toPx(),
                    center = Offset(cx, cy)
                )
                // outer thin stone ring
                drawCircle(
                    color = c.line,
                    radius = 114.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(1.1.dp.toPx())
                )
                // rotating dashed geometric ring
                withTransform({ rotate(rotation, Offset(cx, cy)) }) {
                    drawCircle(
                        color = ringColor.copy(alpha = ringAlpha),
                        radius = 98.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(
                            width = 1.4.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(4.dp.toPx(), 11.dp.toPx())
                            )
                        )
                    )
                }
                // inner solid thin ring
                drawCircle(
                    color = c.line.copy(alpha = 0.8f),
                    radius = 84.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(0.9.dp.toPx())
                )
                // soft particle burst on connect
                if (burst.value < 1f) {
                    val t = burst.value
                    val ease = 1f - (1f - t) * (1f - t)
                    particles.forEach { (angle, dist, r) ->
                        val rad = Math.toRadians(angle.toDouble())
                        val d = (dist * ease).dp.toPx()
                        drawCircle(
                            color = c.primary.copy(alpha = (1f - t) * 0.45f),
                            radius = r.dp.toPx(),
                            center = Offset(
                                cx + (cos(rad) * d).toFloat(),
                                cy + (sin(rad) * d).toFloat()
                            )
                        )
                    }
                }
            }

            Box(
                Modifier
                    .size(120.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(c.surfaceElev, c.surface, c.surfaceSoft)
                        )
                    )
                    .border(
                        1.2.dp,
                        if (connected) c.primary.copy(alpha = 0.7f) else c.line,
                        CircleShape
                    )
                    .clickable(enabled = enabled) { onClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.PowerSettingsNew,
                    contentDescription = "اتصال",
                    tint = if (connected) c.primary else c.onBg,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
    }
}
