package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MedxDarkColorScheme = darkColorScheme(
    primary = MedxElectricBlue,
    onPrimary = Color(0xFF041326),
    primaryContainer = Color(0xFF1A2B5E),
    onPrimaryContainer = MedxTextPrimary,
    secondary = MedxRoyalViolet,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF2B1D52),
    onSecondaryContainer = Color(0xFFE9D5FF),
    tertiary = MedxEmerald,
    onTertiary = Color(0xFF041E14),
    tertiaryContainer = Color(0xFF0F3B2E),
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = MedxNavyDeep,
    onBackground = MedxTextPrimary,
    surface = MedxNavySurface,
    onSurface = MedxTextPrimary,
    surfaceVariant = MedxNavyElevated,
    onSurfaceVariant = MedxTextSecondary,
    surfaceContainerLowest = Color(0xFF050814),
    surfaceContainerLow = MedxNavySurface,
    surfaceContainer = MedxNavyElevated,
    surfaceContainerHigh = MedxNavyCard,
    surfaceContainerHighest = Color(0xFF1E2C54),
    outline = MedxNavyStroke,
    outlineVariant = Color(0xFF1D2849),
    error = MedxRose,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF4C1123),
    onErrorContainer = Color(0xFFFFD6DF)
)

private val MedxShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MedxAliulTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MedxDarkColorScheme,
        typography = MedxTypography,
        shapes = MedxShapes,
        content = content
    )
}
