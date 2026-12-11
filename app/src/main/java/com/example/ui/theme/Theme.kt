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

private val SpanDamaDarkColorScheme = darkColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainerDark,
    onPrimaryContainer = TerracottaContainerLight,
    secondary = AntiqueGold,
    onSecondary = DarkWalnutText,
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = GoldContainerLight,
    tertiary = SageEmerald,
    onTertiary = Color.White,
    background = EspressoBg,
    onBackground = WarmIvoryText,
    surface = EspressoSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = EspressoSurfaceHigh,
    onSurfaceVariant = WarmTaupeText,
    surfaceContainerLowest = EspressoBg,
    surfaceContainerLow = EspressoSurface,
    surfaceContainer = EspressoSurfaceHigh,
    surfaceContainerHigh = EspressoSurfaceHighest,
    outline = SubtleOutlineDark,
    outlineVariant = Color(0xFF332722),
    error = Color(0xFFF26D5B),
    onError = Color.White
)

private val SpanDamaLightColorScheme = lightColorScheme(
    primary = TerracottaPrimaryDark,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainerLight,
    onPrimaryContainer = Color(0xFF3D0C06),
    secondary = AntiqueGoldMuted,
    onSecondary = Color.White,
    secondaryContainer = GoldContainerLight,
    onSecondaryContainer = Color(0xFF3A2802),
    tertiary = SageEmerald,
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = DarkWalnutText,
    surface = AlabasterSurface,
    onSurface = DarkWalnutText,
    surfaceVariant = AlabasterSurfaceLow,
    onSurfaceVariant = MutedWalnutText,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = AlabasterBg,
    surfaceContainer = AlabasterSurfaceLow,
    surfaceContainerHigh = Color(0xFFE9DED1),
    outline = SubtleOutlineLight,
    outlineVariant = Color(0xFFE7DCD0),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

val SpanDamaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SpanDamaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SpanDamaDarkColorScheme else SpanDamaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SpanDamaTypography,
        shapes = SpanDamaShapes,
        content = content
    )
}
