package com.rahabi.ytdownloader.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val RahabiDarkBg = Color(0xFF0A0F1E)
val RahabiDarkSurface = Color(0xFF0F172A)
val RahabiDarkSurfaceVar = Color(0xFF162038)
val RahabiCyan = Color(0xFF06D6A0)
val RahabiBlue = Color(0xFF3B82F6)
val RahabiError = Color(0xFFF87171)

private val DarkColors = darkColorScheme(
    primary = RahabiCyan,
    onPrimary = Color(0xFF07131E),
    secondary = RahabiBlue,
    onSecondary = Color.White,
    background = RahabiDarkBg,
    onBackground = Color(0xFFE2E8F0),
    surface = RahabiDarkSurface,
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = RahabiDarkSurfaceVar,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF2B3A55),
    error = RahabiError
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color.White,
    secondary = Color(0xFF2563EB),
    onSecondary = Color.White,
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626)
)

@Composable
fun RahabiYtTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
