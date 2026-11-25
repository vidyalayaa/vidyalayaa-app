package com.vidyalayaa.app.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Exact design tokens from D:\AI\vidyalayaa\apps\web\src\theme.css
val Ink = Color(0xFF171B16)
val Lime = Color(0xFFC7F55B)
val LimeDark = Color(0xFF47651B)
val Cream = Color(0xFFF6F7F3)
val Moss = Color(0xFF202A1E)
val Clay = Color(0xFFA23430)

@Immutable
data class BrandPalette(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val surfaceHover: Color,
    val line: Color,
    val lineStrong: Color,
    val ink: Color,
    val textSecondary: Color,
    val muted: Color,
    val action: Color,
    val onAction: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val accentActive: Color,
    val accentLine: Color,
    val accentInk: Color,
    val hero: Color,
    val heroInk: Color,
    val heroMuted: Color,
    val heroLine: Color,
    val inverse: Color,
    val inverseRaised: Color,
    val inverseInk: Color,
    val inverseMuted: Color,
    val inverseLine: Color,
    val successSoft: Color,
    val successLine: Color,
    val successInk: Color,
    val warningSoft: Color,
    val warningLine: Color,
    val warningInk: Color,
    val dangerSoft: Color,
    val dangerLine: Color,
    val dangerInk: Color,
    val infoSoft: Color,
    val infoInk: Color,
    val violetSoft: Color,
    val violetLine: Color,
    val violetInk: Color,
    val chartPrimary: Color,
    val chartSecondary: Color,
    val artWall: Color,
    val artTrim: Color,
    val artDetail: Color,
    val artShadow: Color,
    val exploreAiBackground: Color,
    val exploreAiSurface: Color,
    val exploreAiLine: Color,
)

private val LightBrandPalette = BrandPalette(
    isDark = false,
    canvas = Color(0xFFF6F7F3),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFF0F3EB),
    surfaceHover = Color(0xFFE9EDE2),
    line = Color(0xFFE0E5DA),
    lineStrong = Color(0xFFC8D0C2),
    ink = Color(0xFF171B16),
    textSecondary = Color(0xFF414D3A),
    muted = Color(0xFF59674F),
    action = Color(0xFF242C20),
    onAction = Color(0xFFF8FAF5),
    accent = Color(0xFFC7F55B),
    onAccent = Color(0xFF1C2810),
    accentSoft = Color(0xFFEDF5DD),
    accentActive = Color(0xFFE3EFC9),
    accentLine = Color(0xFFB6CA96),
    accentInk = Color(0xFF47651B),
    hero = Color(0xFFC7F55B),
    heroInk = Color(0xFF1C2810),
    heroMuted = Color(0xFF465A28),
    heroLine = Color(0xFF8CAF3C),
    inverse = Color(0xFF202A1E),
    inverseRaised = Color(0xFF303E2B),
    inverseInk = Color(0xFFF2F7EB),
    inverseMuted = Color(0xFFBDCBB3),
    inverseLine = Color(0xFF58694E),
    successSoft = Color(0xFFE6F3E9),
    successLine = Color(0xFFB7D7BD),
    successInk = Color(0xFF256240),
    warningSoft = Color(0xFFFFF2D8),
    warningLine = Color(0xFFDDC28C),
    warningInk = Color(0xFF785011),
    dangerSoft = Color(0xFFFBEDEB),
    dangerLine = Color(0xFFE7B7B0),
    dangerInk = Color(0xFFA23430),
    infoSoft = Color(0xFFE7EFFA),
    infoInk = Color(0xFF28618D),
    violetSoft = Color(0xFFEEE8F6),
    violetLine = Color(0xFFD8C7E5),
    violetInk = Color(0xFF634880),
    chartPrimary = Color(0xFF759A21),
    chartSecondary = Color(0xFF587681),
    artWall = Color(0xFFEDFFD0),
    artTrim = Color(0xFF263C17),
    artDetail = Color(0xFF4C6A2D),
    artShadow = Color(0xFFA1D742),
    exploreAiBackground = Color(0xFF181818),
    exploreAiSurface = Color(0xFF242424),
    exploreAiLine = Color(0xFF414141),
)

private val DarkBrandPalette = LightBrandPalette.copy(
    isDark = true,
    canvas = Color(0xFF000000),
    surface = Color(0xFF0A0A0A),
    surfaceMuted = Color(0xFF101010),
    surfaceHover = Color(0xFF202020),
    line = Color(0xFF363636),
    lineStrong = Color(0xFF525252),
    ink = Color(0xFFF2F2F2),
    textSecondary = Color(0xFFDEDEDE),
    muted = Color(0xFFBDBDBD),
    accentSoft = Color(0xFF252E13),
    accentActive = Color(0xFF303D18),
    accentLine = Color(0xFF9FCE3D),
    accentInk = Color(0xFFC7F55B),
    successSoft = Color(0xFF1C3022),
    successLine = Color(0xFF56946A),
    successInk = Color(0xFF80E39D),
    warningSoft = Color(0xFF3E3322),
    warningLine = Color(0xFF846841),
    warningInk = Color(0xFFF0CC8D),
    dangerSoft = Color(0xFF402A2B),
    dangerLine = Color(0xFF8B5456),
    dangerInk = Color(0xFFF4B1AD),
    infoSoft = Color(0xFF253544),
    infoInk = Color(0xFFA1C8EA),
    violetSoft = Color(0xFF372C43),
    violetLine = Color(0xFF756088),
    violetInk = Color(0xFFD5BCE9),
    exploreAiBackground = Color(0xFF000000),
    exploreAiSurface = Color(0xFF101010),
    exploreAiLine = Color(0xFF363636),
)

val LocalBrandColors = staticCompositionLocalOf { LightBrandPalette }

val MaterialTheme.brand: BrandPalette
    @Composable get() = LocalBrandColors.current

private val LightColors = lightColorScheme(
    primary = Color(0xFF242C20),
    onPrimary = Color(0xFFF8FAF5),
    primaryContainer = Lime,
    onPrimaryContainer = Color(0xFF1C2810),
    secondary = LimeDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDF5DD),
    onSecondaryContainer = Color(0xFF1C2810),
    tertiary = Moss,
    onTertiary = Color.White,
    background = Cream,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0F3EB),
    onSurfaceVariant = Color(0xFF59674F),
    outline = Color(0xFF7B8773),
    outlineVariant = Color(0xFFE0E5DA),
    error = Clay,
    onError = Color.White,
    errorContainer = Color(0xFFFBEDEB),
    onErrorContainer = Color(0xFFA23430),
)

private val DarkColors = darkColorScheme(
    primary = Lime,
    onPrimary = Color(0xFF1C2810),
    primaryContainer = Color(0xFF303D18),
    onPrimaryContainer = Lime,
    secondary = Color(0xFF9FCE3D),
    onSecondary = Color(0xFF1C2810),
    secondaryContainer = Color(0xFF252E13),
    onSecondaryContainer = Lime,
    tertiary = Color(0xFFD5BCE9),
    onTertiary = Color(0xFF2B1D3A),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F2F2),
    surface = Color(0xFF0A0A0A),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF101010),
    onSurfaceVariant = Color(0xFFBDBDBD),
    outline = Color(0xFF525252),
    outlineVariant = Color(0xFF363636),
    error = Color(0xFFF4B1AD),
    onError = Color(0xFF402A2B),
    errorContainer = Color(0xFF402A2B),
    onErrorContainer = Color(0xFFF4B1AD),
)

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-1.2).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 27.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.9).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.4.sp,
    ),
)

@Composable
fun VidyalayaaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeMode: String = "system",
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> darkTheme
    }
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> DarkColors
        else -> LightColors
    }
    val palette = if (dark) DarkBrandPalette else LightBrandPalette
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity()
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(LocalBrandColors provides palette) {
        MaterialTheme(colorScheme = colors, typography = AppTypography, content = content)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
