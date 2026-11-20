package com.vidyalayaa.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF14201A)
val Lime = Color(0xFFC6F16D)
val LimeDark = Color(0xFF5E8C1B)
val Cream = Color(0xFFF8F8F3)
val Moss = Color(0xFF2C4436)
val Clay = Color(0xFFB0563B)

private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = Lime,
    onPrimaryContainer = Ink,
    secondary = LimeDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F5C9),
    onSecondaryContainer = Ink,
    tertiary = Moss,
    onTertiary = Color.White,
    background = Cream,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEDEFE6),
    onSurfaceVariant = Color(0xFF4A544C),
    outline = Color(0xFFB9C0B4),
    outlineVariant = Color(0xFFDDE2D7),
    error = Clay,
    onError = Color.White,
    errorContainer = Color(0xFFF9DED5),
    onErrorContainer = Color(0xFF5D1A09),
)

private val DarkColors = darkColorScheme(
    primary = Lime,
    onPrimary = Ink,
    primaryContainer = Color(0xFF34471F),
    onPrimaryContainer = Color(0xFFE8FBD0),
    secondary = Color(0xFFB9E07A),
    onSecondary = Ink,
    secondaryContainer = Color(0xFF33421F),
    onSecondaryContainer = Color(0xFFE8FBD0),
    tertiary = Color(0xFF9BC7AB),
    onTertiary = Ink,
    background = Color(0xFF0E1511),
    onBackground = Color(0xFFE4EAE2),
    surface = Color(0xFF141D17),
    onSurface = Color(0xFFE4EAE2),
    surfaceVariant = Color(0xFF243029),
    onSurfaceVariant = Color(0xFFBFC9BE),
    outline = Color(0xFF6C7A6E),
    outlineVariant = Color(0xFF334037),
    error = Color(0xFFFFB4A0),
    onError = Color(0xFF561F0E),
    errorContainer = Color(0xFF732B17),
    onErrorContainer = Color(0xFFFFDBCF),
)

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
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
    MaterialTheme(colorScheme = colors, typography = AppTypography, content = content)
}
