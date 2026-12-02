package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = Color.White,
    primaryContainer = ForestPrimaryContainer,
    onPrimaryContainer = OnForestPrimaryContainer,
    secondary = TerracottaSecondary,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = OnAmberContainer,
    background = CreamBackground,
    onBackground = CharcoalOnSurface,
    surface = LinenSurface,
    onSurface = CharcoalOnSurface,
    surfaceVariant = LinenSurfaceVariant,
    onSurfaceVariant = StoneOnSurfaceVariant,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = ErrorRed,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = SagePrimaryDark,
    onPrimary = OnSageDark,
    primaryContainer = ForestContainerDark,
    onPrimaryContainer = Color.White,
    secondary = CoralSecondaryDark,
    onSecondary = Color(0xFF4A150B),
    secondaryContainer = Color(0xFF6B2415),
    onSecondaryContainer = TerracottaContainer,
    tertiary = AmberTertiaryDark,
    onTertiary = Color(0xFF3E2200),
    tertiaryContainer = Color(0xFF5C3400),
    onTertiaryContainer = AmberContainer,
    background = DeepForestBackground,
    onBackground = WarmIvoryText,
    surface = DeepForestSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = DeepForestSurfaceVariant,
    onSurfaceVariant = MutedSageText,
    outline = DarkOutline,
    outlineVariant = Color(0xFF28362D),
    error = ErrorRedDark
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MenuKuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
