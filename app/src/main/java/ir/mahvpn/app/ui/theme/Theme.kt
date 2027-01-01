package ir.mahvpn.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import ir.mahvpn.app.R

/**
 * MahVPN design tokens, aligned with the Kaman app: warm off-white
 * surfaces, near-black primary, white cards with hairline borders,
 * green/amber/red only for connection state. Dark theme is the same
 * language in warm charcoal.
 */

val Danger  = Color(0xFFDC2626)
val Warning = Color(0xFFD97706)
val Success = Color(0xFF16A34A)

object LightTokens {
    val Background  = Color(0xFFF6F6F4)
    val Surface     = Color(0xFFFFFFFF)
    val SurfaceSoft = Color(0xFFF0F0ED)
    val SurfaceElev = Color(0xFFE9E9E4)
    val Primary     = Color(0xFF111111)
    val PrimaryDeep = Color(0xFF000000)
    val PrimarySoft = Color(0xFFEDEDEA)
    val Accent2     = Color(0xFF3C3C3A)
    val Secondary   = Color(0xFF787873)
    val OnPrimary   = Color(0xFFFFFFFF)
    val OnBg        = Color(0xFF111111)
    val Faint       = Color(0xFF3C3C3A)
    val Muted       = Color(0xFF787873)
    val Line        = Color(0xFFE1E1DC)
    val LineGold    = Color(0xFF111111).copy(alpha = 0.14f)
}

object DarkTokens {
    val Background  = Color(0xFF121211)
    val Surface     = Color(0xFF1C1C1B)
    val SurfaceSoft = Color(0xFF242423)
    val SurfaceElev = Color(0xFF2E2E2C)
    val Primary     = Color(0xFFF6F6F4)
    val PrimaryDeep = Color(0xFFFFFFFF)
    val PrimarySoft = Color(0xFF2A2A28)
    val Accent2     = Color(0xFFC9C9C4)
    val Secondary   = Color(0xFFA3A39E)
    val OnPrimary   = Color(0xFF111111)
    val OnBg        = Color(0xFFF2F2EF)
    val Faint       = Color(0xFFC9C9C4)
    val Muted       = Color(0xFF96968F)
    val Line        = Color(0xFF333331)
    val LineGold    = Color(0xFFF6F6F4).copy(alpha = 0.16f)
}

data class MahColors(
    val background: Color,
    val surface: Color,
    val surfaceSoft: Color,
    val surfaceElev: Color,
    val primary: Color,
    val primaryDeep: Color,
    val primarySoft: Color,
    val accent2: Color,
    val secondary: Color,
    val onPrimary: Color,
    val onBg: Color,
    val faint: Color,
    val muted: Color,
    val line: Color,
    val lineGold: Color,
    val isDark: Boolean
)

val LocalMahColors = staticCompositionLocalOf {
    MahColors(
        background = DarkTokens.Background,
        surface = DarkTokens.Surface,
        surfaceSoft = DarkTokens.SurfaceSoft,
        surfaceElev = DarkTokens.SurfaceElev,
        primary = DarkTokens.Primary,
        primaryDeep = DarkTokens.PrimaryDeep,
        primarySoft = DarkTokens.PrimarySoft,
        accent2 = DarkTokens.Accent2,
        secondary = DarkTokens.Secondary,
        onPrimary = DarkTokens.OnPrimary,
        onBg = DarkTokens.OnBg,
        faint = DarkTokens.Faint,
        muted = DarkTokens.Muted,
        line = DarkTokens.Line,
        lineGold = DarkTokens.LineGold,
        isDark = true
    )
}

// Legacy aliases so existing UI keeps compiling
var Ink: Color = DarkTokens.Background
var SurfaceCard: Color = DarkTokens.Surface
var SurfaceSoft: Color = DarkTokens.SurfaceSoft
var SurfaceElev: Color = DarkTokens.SurfaceElev
var Accent: Color = DarkTokens.Primary
var AccentDeep: Color = DarkTokens.PrimaryDeep
var AccentSoft: Color = DarkTokens.PrimarySoft
var OnAccent: Color = DarkTokens.OnPrimary
var Mist: Color = DarkTokens.OnBg
var Faint: Color = DarkTokens.Faint
var Muted: Color = DarkTokens.Muted
var Line: Color = DarkTokens.Line
var LineStrong: Color = DarkTokens.Line
var Teal: Color = Accent
var TealDeep: Color = AccentDeep
var Mint: Color = Accent
var Accent2: Color = DarkTokens.Accent2

enum class ThemeMode { SYSTEM, DARK, LIGHT }

private val DarkScheme = darkColorScheme(
    primary = DarkTokens.Primary,
    onPrimary = DarkTokens.OnPrimary,
    primaryContainer = DarkTokens.PrimarySoft,
    onPrimaryContainer = DarkTokens.OnBg,
    secondary = DarkTokens.Accent2,
    onSecondary = Color(0xFF171233),
    secondaryContainer = Color(0xFF2A2647),
    onSecondaryContainer = Color(0xFFD9D0FF),
    background = DarkTokens.Background,
    onBackground = DarkTokens.OnBg,
    surface = DarkTokens.Surface,
    onSurface = DarkTokens.OnBg,
    surfaceVariant = DarkTokens.SurfaceSoft,
    onSurfaceVariant = DarkTokens.Faint,
    outline = DarkTokens.Line,
    error = Danger,
    onError = DarkTokens.OnBg
)

private val LightScheme = lightColorScheme(
    primary = LightTokens.Primary,
    onPrimary = LightTokens.OnPrimary,
    primaryContainer = LightTokens.PrimarySoft,
    onPrimaryContainer = LightTokens.OnBg,
    secondary = LightTokens.Accent2,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9E4FF),
    onSecondaryContainer = Color(0xFF3F3380),
    background = LightTokens.Background,
    onBackground = LightTokens.OnBg,
    surface = LightTokens.Surface,
    onSurface = LightTokens.OnBg,
    surfaceVariant = LightTokens.SurfaceSoft,
    onSurfaceVariant = LightTokens.Faint,
    outline = LightTokens.Line,
    error = Danger,
    onError = LightTokens.OnBg
)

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
fun MahVpnTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val tokens = if (useDark) {
        MahColors(
            background = DarkTokens.Background,
            surface = DarkTokens.Surface,
            surfaceSoft = DarkTokens.SurfaceSoft,
            surfaceElev = DarkTokens.SurfaceElev,
            primary = DarkTokens.Primary,
            primaryDeep = DarkTokens.PrimaryDeep,
            primarySoft = DarkTokens.PrimarySoft,
            accent2 = DarkTokens.Accent2,
            secondary = DarkTokens.Secondary,
            onPrimary = DarkTokens.OnPrimary,
            onBg = DarkTokens.OnBg,
            faint = DarkTokens.Faint,
            muted = DarkTokens.Muted,
            line = DarkTokens.Line,
            lineGold = DarkTokens.LineGold,
            isDark = true
        )
    } else {
        MahColors(
            background = LightTokens.Background,
            surface = LightTokens.Surface,
            surfaceSoft = LightTokens.SurfaceSoft,
            surfaceElev = LightTokens.SurfaceElev,
            primary = LightTokens.Primary,
            primaryDeep = LightTokens.PrimaryDeep,
            primarySoft = LightTokens.PrimarySoft,
            accent2 = LightTokens.Accent2,
            secondary = LightTokens.Secondary,
            onPrimary = LightTokens.OnPrimary,
            onBg = LightTokens.OnBg,
            faint = LightTokens.Faint,
            muted = LightTokens.Muted,
            line = LightTokens.Line,
            lineGold = LightTokens.LineGold,
            isDark = false
        )
    }

    Ink = tokens.background
    SurfaceCard = tokens.surface
    SurfaceSoft = tokens.surfaceSoft
    SurfaceElev = tokens.surfaceElev
    Accent = tokens.primary
    AccentDeep = tokens.primaryDeep
    AccentSoft = tokens.primarySoft
    OnAccent = tokens.onPrimary
    Mist = tokens.onBg
    Faint = tokens.faint
    Muted = tokens.muted
    Line = tokens.line
    LineStrong = tokens.line
    Teal = tokens.primary
    TealDeep = tokens.primaryDeep
    Mint = tokens.primary
    Accent2 = tokens.accent2

    CompositionLocalProvider(LocalMahColors provides tokens) {
        MaterialTheme(
            colorScheme = if (useDark) DarkScheme else LightScheme,
            typography = VazirTypography,
            content = content
        )
    }
}
