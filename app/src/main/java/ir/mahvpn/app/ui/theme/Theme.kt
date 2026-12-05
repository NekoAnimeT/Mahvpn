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

/**
 * Premium dark theme for MahVPN — ultra-modern, calm, luxurious.
 * No neon, no electronic glow. Soft depth, refined contrast, quiet elegance.
 *
 * Palette philosophy:
 * - Deep charcoal / near-black backgrounds for immersion
 * - Soft elevated surfaces with subtle elevation
 * - One muted, sophisticated accent (soft sage)
 * - High-quality secondary text that never shouts
 */

// Primary surfaces
val Ink          = Color(0xFF0C0E11)   // deepest background
val SurfaceCard  = Color(0xFF161A1F)   // elevated cards
val SurfaceSoft  = Color(0xFF1E242B)   // secondary raised elements
val SurfaceElev  = Color(0xFF252C35)   // higher elevation / pressed

// Accent — muted sage, calm and premium (never neon)
val Accent       = Color(0xFF7A9E8E)   // primary accent
val AccentDeep   = Color(0xFF5C7A6C)   // deeper for gradients / pressed
val AccentSoft   = Color(0xFF2A3832)   // very soft accent background
val OnAccent     = Color(0xFF0C0E11)   // text on accent

// Text
val Mist         = Color(0xFFE8ECF0)   // primary text (soft white)
val Faint        = Color(0xFF8B95A1)   // secondary text
val Muted        = Color(0xFF5C6670)   // tertiary / disabled

// Borders & lines
val Line         = Color(0xFF2A313A)   // hairline borders
val LineStrong   = Color(0xFF3A434E)   // stronger borders

// Semantic
val Danger       = Color(0xFFC45B55)
val Warning      = Color(0xFFC9A46A)
val Success      = Color(0xFF6B9E7F)

// Backwards-compatible aliases used across the codebase
val Teal         = Accent
val TealDeep     = AccentDeep
val Mint         = Accent

private val MahColorScheme = darkColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Mist,
    background = Ink,
    onBackground = Mist,
    surface = SurfaceCard,
    onSurface = Mist,
    surfaceVariant = SurfaceSoft,
    onSurfaceVariant = Faint,
    outline = Line,
    error = Danger,
    onError = Mist
)

/** Vazirmatn — clean modern Persian typeface (bundled). Falls back gracefully if missing. */
val Vazir = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_bold, FontWeight.SemiBold)
)

private val defaultTypography = Typography()
val VazirTypography = Typography(
    displayLarge  = defaultTypography.displayLarge.copy(fontFamily = Vazir),
    displayMedium = defaultTypography.displayMedium.copy(fontFamily = Vazir),
    displaySmall  = defaultTypography.displaySmall.copy(fontFamily = Vazir),
    headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = Vazir),
    headlineMedium= defaultTypography.headlineMedium.copy(fontFamily = Vazir),
    headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = Vazir),
    titleLarge    = defaultTypography.titleLarge.copy(fontFamily = Vazir),
    titleMedium   = defaultTypography.titleMedium.copy(fontFamily = Vazir),
    titleSmall    = defaultTypography.titleSmall.copy(fontFamily = Vazir),
    bodyLarge     = defaultTypography.bodyLarge.copy(fontFamily = Vazir),
    bodyMedium    = defaultTypography.bodyMedium.copy(fontFamily = Vazir),
    bodySmall     = defaultTypography.bodySmall.copy(fontFamily = Vazir),
    labelLarge    = defaultTypography.labelLarge.copy(fontFamily = Vazir),
    labelMedium   = defaultTypography.labelMedium.copy(fontFamily = Vazir),
    labelSmall    = defaultTypography.labelSmall.copy(fontFamily = Vazir)
)

@Composable
fun MahVpnTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MahColorScheme,
        typography = VazirTypography,
        content = content
    )
}
