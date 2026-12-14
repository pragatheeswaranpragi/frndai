package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SaathiLightColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = ForestOnPrimary,
    primaryContainer = MintPrimaryContainer,
    onPrimaryContainer = ForestOnPrimaryContainer,
    secondary = SkySecondary,
    onSecondary = SkyOnSecondary,
    secondaryContainer = SkySecondaryContainer,
    onSecondaryContainer = SkyOnSecondaryContainer,
    tertiary = SageTertiary,
    onTertiary = SageOnTertiary,
    tertiaryContainer = SageTertiaryContainer,
    onTertiaryContainer = SageOnTertiaryContainer,
    background = PaperBackground,
    onBackground = ForestInkOnBackground,
    surface = PureWhiteSurface,
    onSurface = ForestInkOnBackground,
    surfaceVariant = SageMistSurfaceVariant,
    onSurfaceVariant = MutedSageOnSurfaceVariant,
    surfaceContainerLowest = SurfaceContainerLowest,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    outline = SageOutline,
    outlineVariant = SageOutlineVariant,
    error = CrisisError,
    onError = CrisisOnError,
    errorContainer = CrisisErrorContainer,
    onErrorContainer = CrisisOnErrorContainer
)

private val SaathiDarkColorScheme = darkColorScheme(
    primary = DarkForestPrimary,
    onPrimary = DarkForestOnPrimary,
    primaryContainer = DarkMintContainer,
    onPrimaryContainer = DarkMintOnContainer,
    secondary = DarkSkySecondary,
    onSecondary = DarkSkyOnSecondary,
    secondaryContainer = DarkSkyContainer,
    onSecondaryContainer = DarkSkyOnContainer,
    tertiary = DarkSageTertiary,
    onTertiary = DarkSageOnTertiary,
    tertiaryContainer = DarkSageContainer,
    onTertiaryContainer = DarkSageOnContainer,
    background = DarkForestBackground,
    onBackground = DarkSnowOnBackground,
    surface = DarkForestSurface,
    onSurface = DarkSnowOnBackground,
    surfaceVariant = DarkSageSurfaceVariant,
    onSurfaceVariant = DarkSageOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

val SaathiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SaathiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SaathiDarkColorScheme else SaathiLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SaathiTypography,
        shapes = SaathiShapes,
        content = content
    )
}
