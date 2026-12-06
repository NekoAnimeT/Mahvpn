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
 * MahVPN Design System — Iranian heritage palette
 * Light: limestone of Persepolis + turquoise
 * Dark: desert night + lapis / soft turquoise
 * No neon. No pure black.
 */

val Danger  = Color(0xFFC45B55)
val Warning = Color(0xFFD97706)
val Success = Color(0xFF0F766E)

object LightTokens {
    val Background  = Color(0xFFF7F4EF) // cream / marble
    val Surface     = Color(0xFFFFFFFF)
    val SurfaceSoft = Color(0xFFEFECE6) // soft adobe
    val SurfaceElev = Color(0xFFE8E4DC)
    val Primary     = Color(0xFF0F766E) // authentic turquoise green
    val PrimaryDeep = Color(0xFF0D5F58)
    val PrimarySoft = Color(0xFFD0E8E4)
    val Secondary   = Color(0xFFB45309) // terracotta / henna gold
    val OnPrimary   = Color(0xFFFFFFFF)
    val OnBg        = Color(0xFF1C1917) // warm charcoal
    val Faint       = Color(0xFF78716C)
    val Muted       = Color(0xFFA8A29E)
    val Line        = Color(0xFFE7E5E0)
    val LineGold    = Color(0xFFD97706).copy(alpha = 0.22f)
}

object DarkTokens {
    val Background  = Color(0xFF12151C) // deep navy / lapis night
    val Surface     = Color(0xFF1B202B) // matte dark stone
    val SurfaceSoft = Color(0xFF242A36)
    val SurfaceElev = Color(0xFF2C3340)
    val Primary     = Color(0xFF2DD4BF) // soft readable turquoise at night
    val PrimaryDeep = Color(0xFF14B8A6)
    val PrimarySoft = Color(0xFF1A3A38)
    val Secondary   = Color(0xFFD97706) // warm Achaemenid gold
    val OnPrimary   = Color(0xFF042F2E)
    val OnBg        = Color(0xFFF5F5F4) // bone white
    val Faint       = Color(0xFFA1A1AA)
    val Muted       = Color(0xFF71717A)
    val Line        = Color(0xFF2E3440)
    val LineGold    = Color(0xFFD97706).copy(alpha = 0.28f)
}

data class MahColors(
    val background: Color,
    val surface: Color,
    val surfaceSoft: Color,
    val surfaceElev: Color,
    val primary: Color,
    val primaryDeep: Color,
    val primarySoft: Color,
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

enum class ThemeMode { SYSTEM, DARK, LIGHT }

enum class CulturalStyle {
    AUTO, PERSEPOLIS, ISFAHAN, YAZD, HAFEZIEH, PATTERN, NONE
}

private val DarkScheme = darkColorScheme(
    primary = DarkTokens.Primary,
    onPrimary = DarkTokens.OnPrimary,
    primaryContainer = DarkTokens.PrimarySoft,
    onPrimaryContainer = DarkTokens.OnBg,
    secondary = DarkTokens.Secondary,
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
    secondary = LightTokens.Secondary,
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

    CompositionLocalProvider(LocalMahColors provides tokens) {
        MaterialTheme(
            colorScheme = if (useDark) DarkScheme else LightScheme,
            typography = VazirTypography,
            content = content
        )
    }
}
