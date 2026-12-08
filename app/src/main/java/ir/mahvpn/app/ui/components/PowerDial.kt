package ir.mahvpn.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ir.mahvpn.app.ui.theme.LocalMahColors
import kotlin.math.cos
import kotlin.math.sin

/**
 * The "Moonlight" power dial: a tick-marked instrument ring with a rotating
 * gradient comet while connecting, and a breathing aurora halo + expanding
 * ripples once connected. The core button is a mint→violet gradient orb.
 */
@Composable
fun PowerDial(isConnected: Boolean, isConnecting: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val c = LocalMahColors.current
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) .92f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "dialPress"
    )
    val t = rememberInfiniteTransition(label = "dialMotion")
    val comet by t.animateFloat(
        0f, 360f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "comet"
    )
    val counter by t.animateFloat(
        360f, 0f, infiniteRepeatable(tween(2300, easing = LinearEasing)), label = "counterComet"
    )
    val slow by t.animateFloat(
        0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "slowRing"
    )
    val breath by t.animateFloat(
        .55f, 1f,
        infiniteRepeatable(tween(2300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haloBreath"
    )
    val ripple by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing)), label = "ripple"
    )
    val glowAlpha by animateFloatAsState(
        when {
            isConnected -> 1f
            isConnecting -> .55f
            else -> .18f
        }, tween(600), label = "glowAlpha"
    )
    val iconColor by animateColorAsState(
        if (isConnected) colors.onPrimary else colors.primary, tween(450), label = "dialIcon"
    )
    val mint = colors.primary
    val violet = c.accent2
    val line = colors.outline
    val tickIdle = c.muted

    Box(modifier.size(216.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val center = Offset(cx, cy)
            val outer = size.minDimension * .485f

            // breathing aurora halo behind everything
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        mint.copy(alpha = .20f * breath * glowAlpha),
                        violet.copy(alpha = .10f * breath * glowAlpha),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outer
                ),
                radius = outer,
                center = center
            )

            // instrument tick marks
            val tickR1 = size.minDimension * .452f
            val tickR2 = size.minDimension * .472f
            for (i in 0 until 60) {
                val a = Math.toRadians((i * 6).toDouble())
                val dx = cos(a).toFloat()
                val dy = sin(a).toFloat()
                val major = i % 5 == 0
                var alpha = if (major) .5f else .25f
                var color = tickIdle
                if (isConnecting) {
                    val head = ((comet % 360f) + 360f) % 360f
                    val here = ((i * 6f) - head + 360f) % 360f
                    if (here < 90f) {
                        val k = 1f - here / 90f
                        color = androidx.compose.ui.graphics.lerp(mint, violet, k)
                        alpha = .3f + .7f * k
                    }
                } else if (isConnected) {
                    color = androidx.compose.ui.graphics.lerp(mint, violet, i / 60f)
                    alpha = (.25f + .35f * breath) * (if (major) 1f else .6f)
                }
                drawLine(
                    color = color.copy(alpha = alpha),
                    start = Offset(cx + dx * tickR1, cy + dy * tickR1),
                    end = Offset(cx + dx * (if (major) tickR2 else tickR2 - 3.dp.toPx()), cy + dy * (if (major) tickR2 else tickR2 - 3.dp.toPx())),
                    strokeWidth = (if (major) 1.6f else 1f).dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // hairline base ring
            drawCircle(line.copy(alpha = .6f), radius = size.minDimension * .42f, center = center, style = Stroke(1.dp.toPx()))

            if (isConnecting) {
                // two counter-rotating gradient comets
                val r1 = size.minDimension * .42f
                withTransform({ rotate(comet, center) }) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0f to Color.Transparent,
                            .18f to mint.copy(alpha = .9f),
                            .30f to violet,
                            .38f to Color.Transparent,
                            1f to Color.Transparent,
                            center = Offset(r1, r1)
                        ),
                        startAngle = 0f, sweepAngle = 140f, useCenter = false,
                        topLeft = Offset(cx - r1, cy - r1),
                        size = androidx.compose.ui.geometry.Size(r1 * 2f, r1 * 2f),
                        style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                val r2 = size.minDimension * .365f
                withTransform({ rotate(counter, center) }) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0f to Color.Transparent,
                            .12f to violet.copy(alpha = .55f),
                            .22f to Color.Transparent,
                            1f to Color.Transparent,
                            center = Offset(r2, r2)
                        ),
                        startAngle = 0f, sweepAngle = 80f, useCenter = false,
                        topLeft = Offset(cx - r2, cy - r2),
                        size = androidx.compose.ui.geometry.Size(r2 * 2f, r2 * 2f),
                        style = Stroke(1.5f.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            if (isConnected) {
                // slow aurora ring
                val rr = size.minDimension * .42f
                withTransform({ rotate(slow, center) }) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(mint.copy(alpha = .55f), violet.copy(alpha = .55f), mint.copy(alpha = .12f), mint.copy(alpha = .55f)),
                            center = Offset(rr, rr)
                        ),
                        radius = rr,
                        center = center,
                        style = Stroke(1.6f.dp.toPx())
                    )
                }
                // two expanding ripples, half a phase apart
                for (phase in listOf(ripple, (ripple + .5f) % 1f)) {
                    drawCircle(
                        color = mint.copy(alpha = (1f - phase) * .22f),
                        radius = size.minDimension * (.30f + .17f * phase),
                        center = center,
                        style = Stroke(1.2f.dp.toPx())
                    )
                }
            }
        }

        // core orb
        val orbBrush = if (isConnected) {
            Brush.linearGradient(listOf(mint, violet))
        } else {
            Brush.verticalGradient(listOf(c.surfaceElev, c.surface))
        }
        Box(
            Modifier.size(128.dp).scale(scale).clip(CircleShape).background(orbBrush)
                .border(
                    width = 1.dp,
                    brush = if (isConnected) Brush.linearGradient(listOf(mint, violet))
                    else Brush.verticalGradient(listOf(line.copy(alpha = .9f), line.copy(alpha = .3f))),
                    shape = CircleShape
                )
                .clickable(interactionSource = interaction, indication = null, enabled = !isConnecting,
                    role = Role.Button, onClickLabel = if (isConnected) "قطع اتصال" else "اتصال") {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            contentAlignment = Alignment.Center
        ) {
            // glass top-highlight
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = if (isConnected) .18f else .05f), Color.Transparent),
                        startY = 0f, endY = size.height * .6f
                    ),
                    radius = size.minDimension / 2f
                )
            }
            AnimatedContent(
                targetState = isConnected,
                transitionSpec = {
                    (fadeIn(tween(320)) + scaleIn(tween(320), initialScale = .6f))
                        .togetherWith(fadeOut(tween(180)) + scaleOut(tween(180), targetScale = .6f))
                },
                label = "dialIconSwap"
            ) { on ->
                Icon(
                    Icons.Rounded.PowerSettingsNew, contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}