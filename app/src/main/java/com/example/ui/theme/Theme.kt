package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OndaAuraColorScheme = darkColorScheme(
    primary = AuraCyan,
    onPrimary = OnBrightAccent,
    primaryContainer = ColorTokens.PrimaryContainer,
    onPrimaryContainer = LuminousWhite,
    secondary = AuraViolet,
    onSecondary = ObsidianVoid,
    secondaryContainer = ColorTokens.SecondaryContainer,
    onSecondaryContainer = LuminousWhite,
    tertiary = AuraMagenta,
    onTertiary = ObsidianVoid,
    tertiaryContainer = ColorTokens.TertiaryContainer,
    onTertiaryContainer = LuminousWhite,
    background = ObsidianVoid,
    onBackground = LuminousWhite,
    surface = DeepIndigoSurface,
    onSurface = LuminousWhite,
    surfaceVariant = GlassCardSurface,
    onSurfaceVariant = MistSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = DeepIndigoSurface,
    surfaceContainer = GlassCardSurface,
    surfaceContainerHigh = GlassCardElevated,
    surfaceContainerHighest = ColorTokens.SurfaceHighest,
    outline = GlassBorderSubtle,
    outlineVariant = ColorTokens.OutlineVariant,
    error = ErrorRose,
    onError = ObsidianVoid
)

private object ColorTokens {
    val PrimaryContainer = androidx.compose.ui.graphics.Color(0xFF0B3548)
    val SecondaryContainer = androidx.compose.ui.graphics.Color(0xFF281B4F)
    val TertiaryContainer = androidx.compose.ui.graphics.Color(0xFF4B1632)
    val SurfaceHighest = androidx.compose.ui.graphics.Color(0xFF222B4D)
    val OutlineVariant = androidx.compose.ui.graphics.Color(0xFF1E2645)
}

val AuraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun OndaAuraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OndaAuraColorScheme,
        typography = AuraTypography,
        shapes = AuraShapes,
        content = content
    )
}
