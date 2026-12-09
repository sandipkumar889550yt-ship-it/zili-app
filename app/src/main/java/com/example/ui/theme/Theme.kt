package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ZiliDarkColorScheme = darkColorScheme(
    primary = ZiliPurple,
    onPrimary = ZiliTextPrimary,
    primaryContainer = ZiliSurfaceCard,
    onPrimaryContainer = ZiliTextPrimary,
    secondary = ZiliBlue,
    onSecondary = ZiliTextPrimary,
    secondaryContainer = ZiliSurfaceElevated,
    onSecondaryContainer = ZiliTextSecondary,
    tertiary = ZiliCyan,
    onTertiary = ZiliObsidian,
    background = ZiliObsidian,
    onBackground = ZiliTextPrimary,
    surface = ZiliSurfaceDark,
    onSurface = ZiliTextPrimary,
    surfaceVariant = ZiliSurfaceElevated,
    onSurfaceVariant = ZiliTextMuted,
    outline = ZiliOutlineSubtle,
    error = ZiliRose,
    onError = ZiliTextPrimary
)

private val ZiliShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ZiliTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ZiliDarkColorScheme,
        typography = ZiliTypography,
        shapes = ZiliShapes,
        content = content
    )
}
