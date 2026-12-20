package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = AmberKeyframe,
    onPrimary = StudioObsidian,
    primaryContainer = AmberDim,
    onPrimaryContainer = AmberKeyframe,
    secondary = CyanRig,
    onSecondary = StudioObsidian,
    secondaryContainer = CyanDim,
    onSecondaryContainer = CyanRig,
    tertiary = VioletFx,
    background = StudioObsidian,
    onBackground = TextPrimaryDark,
    surface = StudioSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = StudioPanel,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerHigh = StudioPanelHigh,
    outline = StudioOutline,
    error = CoralRecord
)

private val StudioLightColorScheme = lightColorScheme(
    primary = AmberKeyframe,
    onPrimary = TextPrimaryLight,
    primaryContainer = AmberDim.copy(alpha = 0.14f),
    onPrimaryContainer = TextPrimaryLight,
    secondary = CyanRig,
    onSecondary = TextPrimaryLight,
    secondaryContainer = CyanDim.copy(alpha = 0.16f),
    onSecondaryContainer = TextPrimaryLight,
    tertiary = VioletFx,
    background = LightCanvas,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightPanel,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerHigh = LightPanel,
    outline = LightOutline,
    error = CoralRecord
)

val StudioShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun Msa7StudioTheme(
    darkTheme: Boolean = true,
    arabicMode: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme,
        typography = buildStudioTypography(arabicMode),
        shapes = StudioShapes,
        content = content
    )
}
