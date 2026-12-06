package ir.mahvpn.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.R
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    var startAnim by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (startAnim) 1.09f else 1.0f,
        animationSpec = tween(durationMillis = 5200, easing = LinearOutSlowInEasing),
        label = "splashScale"
    )

    val textAlpha by animateFloatAsState(
        targetValue = if (startAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 1200, delayMillis = 300),
        label = "textAlpha"
    )

    val slideUp by animateDpAsState(
        targetValue = if (startAnim) 0.dp else 28.dp,
        animationSpec = tween(durationMillis = 1200, delayMillis = 300, easing = FastOutSlowInEasing),
        label = "slideUp"
    )

    LaunchedEffect(Unit) {
        startAnim = true
        delay(5000L) // تغییر به ۵ ثانیه
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1117))
    ) {
        Image(
            painter = painterResource(id = R.drawable.splash_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(scale)
        )

        // گرادینت سینمایی برای خوانایی کامل لوگو
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.15f),
                            Color.Black.copy(alpha = 0.55f),
                            Color(0xFF0E1117).copy(alpha = 0.96f)
                        ),
                        startY = 350f
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 72.dp, start = 24.dp, end = 24.dp)
                .alpha(textAlpha)
                .offset(y = slideUp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // لوگوی تایپوگرافی MahVPN با گرادینت طلایی و سایه لوکس
            Text(
                text = "MahVPN",
                style = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 46.sp,
                    letterSpacing = 3.sp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFF3C4), // طلایی روشن
                            Color(0xFFF59E0B), // طلایی کهربایی
                            Color(0xFFD97706)  // طلایی عمیق
                        )
                    ),
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.75f),
                        offset = Offset(0f, 6f),
                        blurRadius = 14f
                    )
                ),
                textAlign = TextAlign.Center
            )

            // خط تزیینی فیروزه‌ای-طلایی زیر لوگو
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(96.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFF2DD4BF),
                                Color(0xFFF59E0B),
                                Color.Transparent
                            )
                        )
                    )
            )

            Text(
                text = "مـاه وی‌پی‌ان",
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    letterSpacing = 1.5.sp,
                    color = Color(0xFFF5F5F4)
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "پرسرعت  •  امن  •  متن‌باز",
                style = TextStyle(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = Color(0xFF2DD4BF)
                ),
                textAlign = TextAlign.Center
            )

            Text(
                text = "FAST  •  SECURE  •  OPEN-SOURCE",
                style = TextStyle(
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp,
                    color = Color(0xFF9CA3AF)
                ),
                modifier = Modifier.padding(top = 4.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}
