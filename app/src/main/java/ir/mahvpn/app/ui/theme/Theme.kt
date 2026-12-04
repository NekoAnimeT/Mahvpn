package ir.mahvpn.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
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

// Calm, deep, premium dark theme (v0.7 redesign): near-black charcoal with
// depth, soft glass surfaces, and one muted slate-blue accent. No neon.
// (Names kept from earlier versions: "Teal" is now the slate accent.)
val Ink = Color(0xFF0A0B0D)         // background
val SurfaceCard = Color(0xFF121519) // glass cards
val SurfaceSoft = Color(0xFF1A1F26) // raised elements
val Teal = Color(0xFF93A9C7)        // muted slate-blue accent
val TealDeep = Color(0xFF5E7597)    // deeper slate (gradients)
val OnTeal = Color(0xFF0B0F16)      // text on accent
val Mist = Color(0xFFEDF1F6)        // primary text
val Faint = Color(0xFF8B95A5)       // secondary text
val Line = Color(0xFF232930)        // hairline borders
val Danger = Color(0xFFFF6B6B)

// Backwards-compatible alias: older code referred to the accent as Mint.
val Mint = Teal

private val MahColorScheme = darkColorScheme(
    primary = Teal,
    onPrimary = Ink,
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
