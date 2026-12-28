package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LedgerDarkColorScheme = darkColorScheme(
    primary = CivicSapphire,
    onPrimary = InkPrimary,
    primaryContainer = CivicSapphireSoft,
    onPrimaryContainer = CivicSapphireBright,
    secondary = RiskElevated,
    onSecondary = Surface0,
    secondaryContainer = RiskElevatedContainer,
    onSecondaryContainer = RiskElevated,
    tertiary = RiskCleared,
    onTertiary = Surface0,
    tertiaryContainer = RiskClearedContainer,
    onTertiaryContainer = RiskCleared,
    error = RiskCritical,
    onError = InkPrimary,
    errorContainer = RiskCriticalContainer,
    onErrorContainer = RiskCritical,
    background = Surface0,
    onBackground = InkPrimary,
    surface = Surface1,
    onSurface = InkPrimary,
    surfaceVariant = Surface2,
    onSurfaceVariant = InkSecondary,
    outline = OutlineBright,
    outlineVariant = OutlineSubtle,
    surfaceContainerLowest = Surface0,
    surfaceContainerLow = Surface1,
    surfaceContainer = Surface2,
    surfaceContainerHigh = Surface3,
    surfaceContainerHighest = OutlineSubtle
)

val LedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LedgerWatchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LedgerDarkColorScheme,
        typography = LedgerTypography,
        shapes = LedgerShapes,
        content = content
    )
}
