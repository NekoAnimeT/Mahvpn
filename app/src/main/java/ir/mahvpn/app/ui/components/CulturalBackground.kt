package ir.mahvpn.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import ir.mahvpn.app.R
import ir.mahvpn.app.ui.theme.CulturalStyle
import ir.mahvpn.app.ui.theme.LocalMahColors
import kotlin.random.Random

@Composable
fun CulturalBackground(
    style: CulturalStyle,
    modifier: Modifier = Modifier
) {
    if (style == CulturalStyle.NONE) return

    val colors = LocalMahColors.current
    val res = when (style) {
        CulturalStyle.PERSEPOLIS -> R.drawable.bg_persepolis
        CulturalStyle.ISFAHAN -> R.drawable.bg_isfahan
        CulturalStyle.YAZD -> R.drawable.bg_yazd
        CulturalStyle.HAFEZIEH -> R.drawable.bg_hafezieh
        CulturalStyle.PATTERN -> R.drawable.bg_persian_pattern
        CulturalStyle.AUTO -> {
            // stable random per process: pick one of the main monuments
            val options = listOf(
                R.drawable.bg_persepolis,
                R.drawable.bg_isfahan,
                R.drawable.bg_yazd,
                R.drawable.bg_hafezieh
            )
            options[Random(System.currentTimeMillis() / 60000).nextInt(options.size)]
        }
        else -> return
    }

    Box(modifier.fillMaxSize()) {
        Image(
            painter = painterResource(res),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (colors.isDark) 0.11f else 0.07f)
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.background.copy(alpha = 0.75f),
                            colors.background.copy(alpha = 0.40f),
                            colors.background.copy(alpha = 0.88f)
                        )
                    )
                )
        )
    }
}
