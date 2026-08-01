package com.lumenote.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lumenote.app.data.preferences.ThemeMode

val LumePurple = Color(0xFF6750A4)
val LumePurpleDark = Color(0xFFD0BCFF)
val LumeBlue = Color(0xFF527FD1)
val LumeSuccess = Color(0xFF16B86B)
val LumeWarning = Color(0xFFFFC13D)
val LumeWarningText = Color(0xFFE29A00)
val LumeDanger = Color(0xFFC94B4B)

private val LightColors = lightColorScheme(
    primary = LumePurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8DEF8),
    onSecondaryContainer = Color(0xFF1D192B),
    tertiary = LumeWarningText,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEBD5),
    onTertiaryContainer = Color(0xFF472900),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFE2E0),
    onErrorContainer = Color(0xFF5F1010),
    background = Color(0xFFF7F7FA),
    onBackground = Color(0xFF1D1B20),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1D1B20),
    surfaceVariant = Color(0xFFF0EDF4),
    onSurfaceVariant = Color(0xFF6F6A78),
    outline = Color(0xFF8B8692),
    outlineVariant = Color(0xFFE4E1E7),
)

private val DarkColors = darkColorScheme(
    primary = LumePurpleDark,
    onPrimary = Color(0xFF241052),
    primaryContainer = Color(0xFF332951),
    onPrimaryContainer = Color(0xFFE9E0FF),
    secondary = Color(0xFF9BB7FF),
    onSecondary = Color(0xFF0F2C65),
    secondaryContainer = Color(0xFF26365C),
    onSecondaryContainer = Color(0xFFDCE5FF),
    tertiary = Color(0xFFFFB75E),
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = Color(0xFF4D3825),
    onTertiaryContainer = Color(0xFFFFE5C6),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5A2528),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF121216),
    onBackground = Color(0xFFE7E1E8),
    surface = Color(0xFF1E1E24),
    onSurface = Color(0xFFE7E1E8),
    surfaceVariant = Color(0xFF2A2830),
    onSurfaceVariant = Color(0xFFC9C3CE),
    outline = Color(0xFF8E91A5),
    outlineVariant = Color(0xFF3D3D4F),
)

private val LumeTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.sp,
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.sp,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
    ),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp, letterSpacing = 0.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, letterSpacing = 0.sp),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
    ),
)

val LocalLumeDarkTheme = staticCompositionLocalOf { false }

@Composable
fun LumeNoteTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalLumeDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = LumeTypography,
            content = content,
        )
    }
}
