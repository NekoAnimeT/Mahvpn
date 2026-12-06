package ir.mahvpn.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun PowerDial(
    isConnected: Boolean,
    isConnecting: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val surface = MaterialTheme.colorScheme.surfaceVariant

    val infiniteTransition = rememberInfiniteTransition(label = "dialAnim")

    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isConnecting) 4000 else 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slowRotation"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val coreColor by animateColorAsState(
        targetValue = when {
            isConnected -> primary
            isConnecting -> secondary
            else -> surface
        },
        animationSpec = tween(450),
        label = "coreColor"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(230.dp)
    ) {
        // لایه ۱: نقوش هندسی شمسه هشت‌پر ایرانی
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .rotate(if (isConnected || isConnecting) slowRotation else 0f)
        ) {
            val stroke = 1.8.dp.toPx()
            val geomColor = when {
                isConnected -> primary.copy(alpha = 0.45f)
                isConnecting -> secondary.copy(alpha = 0.55f)
                else -> secondary.copy(alpha = 0.25f)
            }

            // دایره محیطی ظریف
            drawCircle(
                color = geomColor,
                radius = size.minDimension * 0.47f,
                style = Stroke(width = stroke)
            )

            // مربع اول شمسه
            val side = size.minDimension * 0.65f
            val offset = Offset((size.width - side) / 2f, (size.height - side) / 2f)
            drawRect(
                color = geomColor,
                topLeft = offset,
                size = Size(side, side),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        // لایه ۲: مربع دوم با چرخش معکوس (تکمیل ستاره هشت‌پر)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .rotate(45f - if (isConnected || isConnecting) slowRotation else 0f)
        ) {
            val stroke = 1.8.dp.toPx()
            val geomColor = when {
                isConnected -> primary.copy(alpha = 0.35f)
                isConnecting -> secondary.copy(alpha = 0.4f)
                else -> primary.copy(alpha = 0.2f)
            }

            val side = size.minDimension * 0.65f
            val offset = Offset((size.width - side) / 2f, (size.height - side) / 2f)
            drawRect(
                color = geomColor,
                topLeft = offset,
                size = Size(side, side),
                style = Stroke(width = stroke)
            )
        }

        // لایه ۳: حلقه پالس ملایم هنگام اتصال یا برقراری ارتباط
        if (isConnected || isConnecting) {
            Box(
                modifier = Modifier
                    .size((148 * pulseScale).dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                coreColor.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // دکمه مرکزی سه بعدی با حاشیه فلزی طلایی/فیروزه‌ای
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(126.dp)
                .shadow(elevation = 12.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = if (isConnected || isConnecting) {
                            listOf(coreColor, coreColor.copy(alpha = 0.82f))
                        } else {
                            listOf(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surfaceVariant
                            )
                        }
                    )
                )
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            secondary.copy(alpha = 0.7f),
                            primary.copy(alpha = 0.7f)
                        )
                    ),
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
        ) {
            Icon(
                imageVector = Icons.Rounded.PowerSettingsNew,
                contentDescription = "اتصال",
                tint = if (isConnected || isConnecting) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(50.dp)
            )
        }
    }
}
