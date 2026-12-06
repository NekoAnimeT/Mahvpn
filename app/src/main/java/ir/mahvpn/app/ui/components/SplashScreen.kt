package ir.mahvpn.app.ui.components

import androidx.compose.animation.core.EaseOutQuad
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.R
import kotlinx.coroutines.delay

/**
 * Cinematic entry splash (uNetwork-style).
 * Uses only the user-provided Persepolis reconstruction.
 * 3 seconds → gentle zoom + fade/slide of title → enter app.
 */
@Composable
fun AnimatedSplashScreen(
    onInitializationComplete: () -> Unit
) {
    var startAnimation by remember { mutableStateOf(false) }

    val bgScale by animateFloatAsState(
        targetValue = if (startAnimation) 1.08f else 1.0f,
        animationSpec = tween(durationMillis = 3500, easing = LinearOutSlowInEasing),
        label = "bgScale"
    )

    val contentAlpha by animateFloatAsState(
        targetValue = if (startAnimation) 1f else 0f,
        animationSpec = tween(durationMillis = 1200, delayMillis = 400, easing = EaseOutQuad),
        label = "contentAlpha"
    )
    val contentOffsetY by animateDpAsState(
        targetValue = if (startAnimation) 0.dp else 40.dp,
        animationSpec = tween(durationMillis = 1200, delayMillis = 400, easing = EaseOutQuad),
        label = "contentOffsetY"
    )

    LaunchedEffect(Unit) {
        startAnimation = true
        delay(3000)
        onInitializationComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF12151C))
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_bg),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .scale(bgScale),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.4f),
                            Color.Black.copy(alpha = 0.9f)
                        ),
                        startY = 400f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .offset(y = (-60).dp)
                .padding(horizontal = 24.dp)
                .alpha(contentAlpha)
                .offset(y = contentOffsetY),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "mahvpn",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 42.sp,
                    color = Color(0xFFFDE68A)
                ),
                textAlign = TextAlign.Center
            )

            Text(
                text = "ماه‌وی‌پی‌ان",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 26.sp,
                    color = Color(0xFFEFECE6)
                ),
                modifier = Modifier.padding(top = 4.dp),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "پرسرعت · امن · متن‌باز",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color(0xFF2DD4BF)
                ),
                textAlign = TextAlign.Center
            )

            Text(
                text = "Fast · Secure · Open-Source",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    color = Color(0xFFA8A29E)
                ),
                modifier = Modifier.padding(top = 4.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Backward-compatible alias used by older call sites. */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    AnimatedSplashScreen(onInitializationComplete = onFinished)
}
