package com.rahabi.ytdownloader.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.rahabi.ytdownloader.R

// Obsidian & Emerald Tech Palette — Dark (Default)
val ObsidianBg = Color(0xFF080D11)
val SlateSurface = Color(0xFF101920)
val ElevatedSlate = Color(0xFF16242D)
val EmeraldPrimary = Color(0xFF00E699)
val EmeraldEnd = Color(0xFF00C48C)
val EmeraldDeepText = Color(0xFF041510)
val CyanGlow = Color(0xFF00D4FF)
val SlateTextPrimary = Color(0xFFF1F5F9)
val SlateTextMuted = Color(0xFF8A9BA8)
val DestructiveCoral = Color(0xFFFF5A5F)

// Light Mode Palette
val LightBg = Color(0xFFF4F7F9)
val LightSurface = Color(0xFFFFFFFF)
val LightElevated = Color(0xFFEAF1F5)
val LightEmerald = Color(0xFF00A870)
val LightEmeraldEnd = Color(0xFF008F5E)
val LightCyan = Color(0xFF0284C7)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextMuted = Color(0xFF64748B)
val LightBorder = Color(0xFFE2E8F0)
val LightDestructive = Color(0xFFE11D48)

@Immutable
data class RahabiExtendedColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val elevatedSurface: Color,
    val cardBorder: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val emerald: Color,
    val emeraldEnd: Color,
    val onEmerald: Color,
    val emeraldTint: Color,
    val emeraldBorder: Color,
    val cyanGlow: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val destructive: Color,
    val trackBg: Color
)

private val DarkExtendedColors = RahabiExtendedColors(
    isDark = true,
    background = ObsidianBg,
    surface = SlateSurface,
    elevatedSurface = ElevatedSlate,
    cardBorder = Color.White.copy(alpha = 0.07f),
    glassSurface = Color(0xEB101920),
    glassBorder = Color.White.copy(alpha = 0.10f),
    emerald = EmeraldPrimary,
    emeraldEnd = EmeraldEnd,
    onEmerald = EmeraldDeepText,
    emeraldTint = EmeraldPrimary.copy(alpha = 0.14f),
    emeraldBorder = EmeraldPrimary.copy(alpha = 0.35f),
    cyanGlow = CyanGlow,
    textPrimary = SlateTextPrimary,
    textMuted = SlateTextMuted,
    destructive = DestructiveCoral,
    trackBg = Color(0xFF1A2833)
)

private val LightExtendedColors = RahabiExtendedColors(
    isDark = false,
    background = LightBg,
    surface = LightSurface,
    elevatedSurface = LightElevated,
    cardBorder = LightBorder,
    glassSurface = Color(0xF0FFFFFF),
    glassBorder = LightBorder,
    emerald = LightEmerald,
    emeraldEnd = LightEmeraldEnd,
    onEmerald = Color.White,
    emeraldTint = LightEmerald.copy(alpha = 0.12f),
    emeraldBorder = LightEmerald.copy(alpha = 0.35f),
    cyanGlow = LightCyan,
    textPrimary = LightTextPrimary,
    textMuted = LightTextMuted,
    destructive = LightDestructive,
    trackBg = Color(0xFFE2E8F0)
)

val LocalRahabiColors = staticCompositionLocalOf { DarkExtendedColors }

val MaterialTheme.rahabiColors: RahabiExtendedColors
    @Composable
    get() = LocalRahabiColors.current

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldDeepText,
    primaryContainer = Color(0xFF0E2C24),
    onPrimaryContainer = EmeraldPrimary,
    secondary = CyanGlow,
    onSecondary = EmeraldDeepText,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = SlateTextPrimary,
    tertiary = EmeraldEnd,
    onTertiary = EmeraldDeepText,
    tertiaryContainer = ElevatedSlate,
    onTertiaryContainer = SlateTextPrimary,
    background = ObsidianBg,
    onBackground = SlateTextPrimary,
    surface = SlateSurface,
    onSurface = SlateTextPrimary,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = SlateTextMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = ElevatedSlate,
    surfaceContainerHighest = Color(0xFF1C2D38),
    outline = Color.White.copy(alpha = 0.14f),
    outlineVariant = Color.White.copy(alpha = 0.07f),
    error = DestructiveCoral,
    onError = Color.White,
    errorContainer = Color(0xFF331519),
    onErrorContainer = DestructiveCoral
)

private val LightColorScheme = lightColorScheme(
    primary = LightEmerald,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F7EA),
    onPrimaryContainer = Color(0xFF024D33),
    secondary = LightCyan,
    onSecondary = Color.White,
    secondaryContainer = LightElevated,
    onSecondaryContainer = LightTextPrimary,
    tertiary = LightEmeraldEnd,
    onTertiary = Color.White,
    tertiaryContainer = LightElevated,
    onTertiaryContainer = LightTextPrimary,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightElevated,
    onSurfaceVariant = LightTextMuted,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightElevated,
    surfaceContainerHighest = Color(0xFFDCE5EC),
    outline = LightBorder,
    outlineVariant = Color(0xFFEDF2F7),
    error = LightDestructive,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E8),
    onErrorContainer = LightDestructive
)

val CairoFontFamily = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_medium, FontWeight.Medium),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold)
)

val RahabiTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

val TabularNumberStyle = TextStyle(
    fontFamily = CairoFontFamily,
    fontFeatureSettings = "tnum"
)

@Composable
fun RahabiYtTheme(
    darkTheme: Boolean = true,
    applySystemBars: Boolean = true,
    content: @Composable () -> Unit
) {
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val view = LocalView.current
    if (!view.isInEditMode && applySystemBars) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = extended.background.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = extended.background.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalRahabiColors provides extended) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = RahabiTypography,
            content = content
        )
    }
}
