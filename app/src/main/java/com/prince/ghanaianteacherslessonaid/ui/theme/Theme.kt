package com.prince.ghanaianteacherslessonaid.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = BrandBlueLight,
    onPrimary = Color.White,
    secondary = BrandGreen,
    onSecondary = Color.White,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = Color(0xFF242D44),
    onSurface = Color(0xFFE8ECF7),
    onSurfaceVariant = Color(0xFF9AA5C0)
)

private val LightColorScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    secondary = BrandGreen,
    onSecondary = Color.White,
    background = LightBackground,
    surface = LightSurface,
    surfaceVariant = Color(0xFFE6ECFA),
    onSurface = TextDark,
    onSurfaceVariant = TextMuted
)

@Composable
fun GhanaianTeachersLessonAidTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Status-bar styling is handled by enableEdgeToEdge() in MainActivity: every screen has a
    // blue header that draws behind the status bar.
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
