package ir.mahvpn.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.R
import ir.mahvpn.app.ui.theme.LocalMahColors
import kotlinx.coroutines.delay

/**
 * Cinematic splash: aurora backdrop, spring-settled logo inside expanding
 * rings, gradient brand text and three breathing loading dots.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val c = LocalMahColors.current
    var shown by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        when {
            leaving -> 0f
            shown -> 1f
            else -> 0f
        }, tween(if (leaving) 380 else 550), label = "splashAlpha"
    )
    val logoScale by animateFloatAsState(
        if (shown) 1f else .55f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "splashScale"
    )
    val ring by animateFloatAsState(
        if (shown) 1f else 0f, tween(1100, easing = FastOutSlowInEasing), label = "splashRing"
    )
    val t = rememberInfiniteTransition(label = "splashDots")
    val dotPhase by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "dotPhase"
    )
    LaunchedEffect(Unit) {
        shown = true
        delay(1650)
        leaving = true
        delay(400)
        onFinished()
    }
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        AuroraBackdrop(Modifier.fillMaxSize(), intensity = 1.4f)
        Column(
            Modifier.alpha(alpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.size(168.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        color = c.primary.copy(alpha = .35f * ring),
                        radius = size.minDimension * (.30f + .18f * ring),
                        center = center, style = Stroke(1.dp.toPx())
                    )
                    drawCircle(
                        color = c.accent2.copy(alpha = .25f * ring),
                        radius = size.minDimension * (.24f + .14f * ring),
                        center = center, style = Stroke(1.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(c.primary.copy(alpha = .16f * ring), Color.Transparent),
                            center = center, radius = size.minDimension * .5f
                        ),
                        radius = size.minDimension * .5f, center = center
                    )
                }
                Image(
                    painterResource(R.drawable.logo), contentDescription = null,
                    modifier = Modifier.size(88.dp).scale(logoScale).clip(RoundedCornerShape(24.dp))
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "ماه وی‌پی‌ان",
                style = androidx.compose.ui.text.TextStyle(
                    brush = Brush.horizontalGradient(listOf(c.primary, c.accent2)),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "اتصال امن، زیر نور ماه",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp
            )
            Spacer(Modifier.height(26.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                for (i in 0 until 3) {
                    val phase = (dotPhase + i * 0.22f) % 1f
                    val k = if (phase < .5f) phase * 2f else (1f - phase) * 2f
                    Box(
                        Modifier.size(7.dp).scale(.7f + .5f * k).clip(CircleShape)
                            .background(
                                androidx.compose.ui.graphics.lerp(c.primary, c.accent2, i / 2f)
                                    .copy(alpha = .45f + .55f * k)
                            )
                    )
                }
            }
        }
        Text(
            "MahVPN",
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp).alpha(alpha),
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, letterSpacing = 2.sp
        )
    }
}