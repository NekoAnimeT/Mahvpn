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
import ir.mahvpn.app.ui.theme.Accent
import ir.mahvpn.app.ui.theme.Ink
import ir.mahvpn.app.ui.theme.Line
import ir.mahvpn.app.ui.theme.Mist
import ir.mahvpn.app.ui.theme.SurfaceCard
import ir.mahvpn.app.ui.theme.SurfaceElev
import ir.mahvpn.app.ui.theme.SurfaceSoft
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Premium central connection dial.
 * Features:
 * - Soft breathing halo
 * - Slowly rotating dashed ring
 * - Particle burst on connect
 * - Spring-based scale feedback
 * - Refined radial gradient button
 * Designed to feel calm, expensive and intentional.
 */
@Composable
fun PowerDial(
    connected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "dial")

    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(48000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val breath by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    val buttonScale by animateFloatAsState(
        targetValue = if (connected) 1.0f else 0.97f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "buttonScale"
    )

    // Soft particle burst when the tunnel comes up
    val burst = remember { Animatable(1f) }
    LaunchedEffect(connected) {
        if (connected) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(2200, easing = LinearEasing))
        }
    }

    val particles = remember {
        List(20) {
            val angle = Random(42 + it).nextFloat() * 360f
            val dist = 110f + Random(7 + it).nextFloat() * 100f
            val radius = 1.2f + Random(13 + it).nextFloat() * 2.4f
            Triple(angle, dist, radius)
        }
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(268.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f

                // Outer breathing halo — very soft
                drawCircle(
                    color = Accent.copy(alpha = 0.04f + breath * 0.06f),
                    radius = (112f + breath * 10f).dp.toPx(),
                    center = Offset(cx, cy)
                )

                // Thin static outer ring
                drawCircle(
                    color = Line,
                    radius = 118.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.1.dp.toPx())
                )

                // Slowly rotating dashed accent ring
                withTransform({ rotate(rotation, Offset(cx, cy)) }) {
                    drawCircle(
                        color = Accent.copy(alpha = if (connected) 0.55f else 0.22f),
                        radius = 100.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(
                            width = 1.35.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(3.dp.toPx(), 14.dp.toPx())
                            )
                        )
                    )
                }

                // Secondary inner thin ring
                drawCircle(
                    color = Line.copy(alpha = 0.7f),
                    radius = 86.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 0.9.dp.toPx())
                )

                // Particle burst on connect
                if (burst.value < 1f) {
                    val t = burst.value
                    val ease = 1f - (1f - t) * (1f - t) // easeOutQuad
                    particles.forEach { (angle, dist, r) ->
                        val rad = Math.toRadians(angle.toDouble())
                        val d = (dist * ease).dp.toPx()
                        drawCircle(
                            color = Accent.copy(alpha = (1f - t) * 0.5f),
                            radius = r.dp.toPx(),
                            center = Offset(
                                cx + (cos(rad) * d).toFloat(),
                                cy + (sin(rad) * d).toFloat()
                            )
                        )
                    }
                }
            }

            // Center power button
            Box(
                modifier = Modifier
                    .size(122.dp)
                    .scale(buttonScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(SurfaceElev, SurfaceCard, SurfaceSoft)
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        color = if (connected) Accent.copy(alpha = 0.7f) else Line,
                        shape = CircleShape
                    )
                    .clickable(enabled = enabled) { onClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PowerSettingsNew,
                    contentDescription = "اتصال",
                    tint = if (connected) Accent else Mist,
                    modifier = Modifier.size(42.dp)
                )
            }
        }
    }
}
