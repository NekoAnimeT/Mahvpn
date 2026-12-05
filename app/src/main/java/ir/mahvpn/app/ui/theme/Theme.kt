package ir.mahvpn.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import ir.mahvpn.app.R

/** Vazirmatn — a clean, modern Persian font, bundled with the app. */
val Vazir = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_bold, FontWeight.SemiBold)
)

private val defaultTypography = Typography()
val VazirTypography = Typography(
    displayLarge = defaultTypography.displayLarge.copy(fontFamily = Vazir),
    displayMedium = defaultTypography.displayMedium.copy(fontFamily = Vazir),
    displaySmall = defaultTypography.displaySmall.copy(fontFamily = Vazir),
    headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = Vazir),
    headlineMedium = defaultTypography.headlineMedium.copy(fontFamily = Vazir),
    headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = Vazir),
    titleLarge = defaultTypography.titleLarge.copy(fontFamily = Vazir),
    titleMedium = defaultTypography.titleMedium.copy(fontFamily = Vazir),
    titleSmall = defaultTypography.titleSmall.copy(fontFamily = Vazir),
    bodyLarge = defaultTypography.bodyLarge.copy(fontFamily = Vazir),
    bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = Vazir),
    bodySmall = defaultTypography.bodySmall.copy(fontFamily = Vazir),
    labelLarge = defaultTypography.labelLarge.copy(fontFamily = Vazir),
    labelMedium = defaultTypography.labelMedium.copy(fontFamily = Vazir),
    labelSmall = defaultTypography.labelSmall.copy(fontFamily = Vazir)
)

// Light, airy, premium theme (v0.8 redesign): warm porcelain background,
// white soft-glass cards with gentle shadows, one muted olive-sage accent,
// deep ink-green text. Calm and luxurious, no neon anywhere.
// (Names kept from earlier versions: "Ink" is the background, "Mist" the
// primary text, "Teal" the accent.)
val Ink = Color(0xFFF5EFE8)         // background (warm porcelain)
val SurfaceCard = Color(0xFFFFFFFF) // glass cards
val SurfaceSoft = Color(0xFFE9EBE2) // raised elements (sage tint)
val Teal = Color(0xFF687A58)        // muted olive-sage accent
val TealDeep = Color(0xFF4C5B40)    // deeper olive (gradients)
val OnTeal = Color(0xFFFFFFFF)      // text on accent
val Mist = Color(0xFF1E241C)        // primary text
val Faint = Color(0xFF7E8779)       // secondary text
val Line = Color(0xFFDFE2D6)        // hairline borders
val Danger = Color(0xFFC4554D)

// Backwards-compatible alias: older code referred to the accent as Mint.
val Mint = Teal

private val MahColorScheme = lightColorScheme(
    primary = Teal,
    onPrimary = OnTeal,
    background = Ink,
    onBackground = Mist,
    surface = SurfaceCard,
    onSurface = Mist,
    surfaceVariant = SurfaceSoft,
    onSurfaceVariant = Faint,
    error = Danger
)

@Composable
fun MahVpnTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MahColorScheme, typography = VazirTypography, content = content)
}
