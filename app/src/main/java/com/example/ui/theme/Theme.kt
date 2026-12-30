package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

val GalleryLightColorScheme = lightColorScheme(
    primary = ObsidianInk,
    onPrimary = PurePaper,
    primaryContainer = WarmStone,
    onPrimaryContainer = ObsidianInk,
    secondary = OpticalVermilion,
    onSecondary = PurePaper,
    secondaryContainer = SoftLinen,
    onSecondaryContainer = CharcoalText,
    tertiary = MutedSlate,
    onTertiary = PurePaper,
    background = AlabasterCanvas,
    onBackground = ObsidianInk,
    surface = AlabasterCanvas,
    onSurface = ObsidianInk,
    surfaceVariant = WarmStone,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = PurePaper,
    surfaceContainerLow = AlabasterCanvas,
    surfaceContainer = WarmStone,
    surfaceContainerHigh = SoftLinen,
    outline = HairlineLight,
    outlineVariant = SoftLinen,
    error = OpticalVermilion,
    onError = PurePaper
)

val DarkroomColorScheme = darkColorScheme(
    primary = ChalkText,
    onPrimary = ObsidianStage,
    primaryContainer = ElevatedGraphite,
    onPrimaryContainer = ChalkText,
    secondary = OpticalVermilion,
    onSecondary = ChalkText,
    secondaryContainer = OpticalVermilionSoft,
    onSecondaryContainer = ChalkText,
    tertiary = PewterMeta,
    onTertiary = ObsidianStage,
    background = ObsidianStage,
    onBackground = ChalkText,
    surface = MatteCarbon,
    onSurface = ChalkText,
    surfaceVariant = ElevatedGraphite,
    onSurfaceVariant = PewterMeta,
    surfaceContainerLowest = ObsidianStage,
    surfaceContainerLow = MatteCarbon,
    surfaceContainer = ElevatedGraphite,
    surfaceContainerHigh = GraphiteHighlight,
    outline = HairlineDark,
    outlineVariant = ElevatedGraphite,
    error = OpticalVermilion,
    onError = ChalkText
)

val ViewfinderShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun ViewfinderTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkroomColorScheme else GalleryLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ViewfinderTypography,
        shapes = ViewfinderShapes,
        content = content
    )
}
