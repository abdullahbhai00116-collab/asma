package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AsmaDarkColorScheme = darkColorScheme(
    primary = RoyalViolet,
    onPrimary = TextWhite,
    primaryContainer = SelectedPillPlum,
    onPrimaryContainer = TextWhite,
    secondary = ActiveOrange,
    onSecondary = VoidPlum,
    secondaryContainer = ElevatedPlum,
    onSecondaryContainer = TextWhite,
    tertiary = OrbPink,
    onTertiary = VoidPlum,
    background = DeepPlum,
    onBackground = TextWhite,
    surface = SurfacePlum,
    onSurface = TextWhite,
    surfaceVariant = ContainerPlum,
    onSurfaceVariant = TextGrey,
    outline = OutlinePurple,
    outlineVariant = SubtleDivider,
    error = GuardAlert,
    onError = TextWhite
)

val AsmaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AsmaAITheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AsmaDarkColorScheme,
        typography = AsmaTypography,
        shapes = AsmaShapes,
        content = content
    )
}
