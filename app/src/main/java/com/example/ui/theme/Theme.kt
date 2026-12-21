package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = MonoPrimaryLight,
    onPrimary = OnMonoPrimaryLight,
    primaryContainer = MonoPrimaryContainerLight,
    onPrimaryContainer = OnMonoPrimaryContainerLight,
    secondary = MonoSecondaryLight,
    onSecondary = OnMonoSecondaryLight,
    secondaryContainer = MonoSecondaryContainerLight,
    onSecondaryContainer = OnMonoSecondaryContainerLight,
    tertiary = MonoTertiaryLight,
    onTertiary = OnMonoTertiaryLight,
    tertiaryContainer = MonoTertiaryContainerLight,
    onTertiaryContainer = OnMonoTertiaryContainerLight,
    background = CanvasBackgroundLight,
    onBackground = OnCanvasBackgroundLight,
    surface = CanvasSurfaceLight,
    onSurface = OnCanvasBackgroundLight,
    surfaceVariant = SurfaceContainerLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = SemanticErrorLight,
    errorContainer = SemanticErrorContainerLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = MonoPrimaryDark,
    onPrimary = OnMonoPrimaryDark,
    primaryContainer = MonoPrimaryContainerDark,
    onPrimaryContainer = OnMonoPrimaryContainerDark,
    secondary = MonoSecondaryDark,
    onSecondary = OnMonoSecondaryDark,
    secondaryContainer = MonoSecondaryContainerDark,
    onSecondaryContainer = OnMonoSecondaryContainerDark,
    tertiary = MonoTertiaryDark,
    onTertiary = OnMonoTertiaryDark,
    tertiaryContainer = MonoTertiaryContainerDark,
    onTertiaryContainer = OnMonoTertiaryContainerDark,
    background = CanvasBackgroundDark,
    onBackground = OnCanvasBackgroundDark,
    surface = CanvasSurfaceDark,
    onSurface = OnCanvasBackgroundDark,
    surfaceVariant = SurfaceContainerDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = SemanticErrorDark,
    errorContainer = SemanticErrorContainerDark,
)

@Immutable
data class ExtendedColors(
    val isDark: Boolean,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val error: Color,
    val errorContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val formulaCardBackground: Color,
    val formulaBorder: Color,
)

private val LightExtendedColors = ExtendedColors(
    isDark = false,
    success = SemanticSuccessLight,
    successContainer = SemanticSuccessContainerLight,
    warning = SemanticWarningLight,
    warningContainer = SemanticWarningContainerLight,
    error = SemanticErrorLight,
    errorContainer = SemanticErrorContainerLight,
    info = SemanticInfoLight,
    infoContainer = SemanticInfoContainerLight,
    formulaCardBackground = SurfaceContainerLowLight,
    formulaBorder = OutlineVariantLight,
)

private val DarkExtendedColors = ExtendedColors(
    isDark = true,
    success = SemanticSuccessDark,
    successContainer = SemanticSuccessContainerDark,
    warning = SemanticWarningDark,
    warningContainer = SemanticWarningContainerDark,
    error = SemanticErrorDark,
    errorContainer = SemanticErrorContainerDark,
    info = SemanticInfoDark,
    infoContainer = SemanticInfoContainerDark,
    formulaCardBackground = SurfaceContainerLowDark,
    formulaBorder = OutlineVariantDark,
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun OrganicNameCardsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

object OrganicTheme {
    val extendedColors: ExtendedColors
        @Composable get() = LocalExtendedColors.current
}
