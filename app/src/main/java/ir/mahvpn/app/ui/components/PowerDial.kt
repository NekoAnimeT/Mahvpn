package ir.mahvpn.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

@Composable
fun PowerDial(
    isConnected: Boolean,
    isConnecting: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surface = MaterialTheme.colorScheme.surface

    // انیمیشن فشرده شدن فنری هنگام لمس دکمه
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "pressScale"
    )

    // انیمیشن تنفسی بسیار ملایم روی خود دکمه وقتی متصل است (بدون هیچ دایره اضافه دور آن)
    val infiniteTransition = rememberInfiniteTransition(label = "breathAnim")
    val connectedBreath by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "connectedBreath"
    )

    // انیمیشن چرخش فقط برای حالت "در حال اتصال"
    val spinnerAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinnerAngle"
    )

    val buttonBg by animateColorAsState(
        targetValue = when {
            isConnected -> primary
            isConnecting -> secondary
            else -> surface
        },
        animationSpec = tween(400),
        label = "buttonBg"
    )

    val iconTint by animateColorAsState(
        targetValue = if (isConnected || isConnecting) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(400),
        label = "iconTint"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(180.dp)
    ) {
        // حلقه بیرونی فقط وقتی نمایش داده می‌شود که VPN خاموش یا در حال اتصال است
        // به محض روشن شدن (isConnected = true) کاملاً حذف می‌شود
        AnimatedVisibility(
            visible = !isConnected,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(300))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 2.5.dp.toPx()
                if (isConnecting) {
                    // کمان چرخان در زمان اتصال
                    drawArc(
                        color = secondary,
                        startAngle = spinnerAngle,
                        sweepAngle = 110f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                } else {
                    // حلقه راهنمای ساده در حالت خاموش
                    drawCircle(
                        color = primary.copy(alpha = 0.22f),
                        radius = size.minDimension * 0.44f,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
        }

        // دکمه مرکزی تمیز و بدون حاشیه اضافه در حالت روشن
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(128.dp)
                .scale(pressScale * if (isConnected) connectedBreath else 1f)
                .shadow(
                    elevation = if (isConnected) 16.dp else 6.dp,
                    shape = CircleShape,
                    ambientColor = if (isConnected) primary else Color.Black,
                    spotColor = if (isConnected) primary else Color.Black
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = if (isConnected || isConnecting) {
                            listOf(buttonBg, buttonBg.copy(alpha = 0.85f))
                        } else {
                            listOf(surface, MaterialTheme.colorScheme.surfaceVariant)
                        }
                    )
                )
                .then(
                    if (!isConnected) {
                        Modifier.border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                    } else Modifier
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    }
                )
        ) {
            Icon(
                imageVector = Icons.Rounded.PowerSettingsNew,
                contentDescription = "روشن و خاموش",
                tint = iconTint,
                modifier = Modifier.size(52.dp)
            )
        }
    }
}
