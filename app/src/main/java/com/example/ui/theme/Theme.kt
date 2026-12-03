package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CyberDarkColorScheme = darkColorScheme(
    primary = CyberBlue,
    onPrimary = Color.White,
    primaryContainer = CyberBlueContainer,
    onPrimaryContainer = TextPrimary,
    secondary = CyberEmerald,
    onSecondary = Color(0xFF021F10),
    secondaryContainer = CyberEmeraldContainer,
    onSecondaryContainer = CyberEmerald,
    tertiary = CyberGold,
    onTertiary = Color(0xFF211800),
    tertiaryContainer = CyberGoldContainer,
    onTertiaryContainer = CyberGold,
    error = CyberRed,
    onError = Color.White,
    errorContainer = CyberRedContainer,
    onErrorContainer = Color(0xFFFCA5A5),
    background = CyberBg,
    onBackground = TextPrimary,
    surface = CyberCardBg,
    onSurface = TextPrimary,
    surfaceVariant = CyberCardElevated,
    onSurfaceVariant = TextSecondary,
    outline = CyberBorder,
    outlineVariant = Color(0xFF1E293B),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TheanShieldTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CyberDarkColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}
