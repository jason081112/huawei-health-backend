package io.github.jason081112.wristdecode.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object WristColors {
    val Background = Color(0xFF0B0B12)
    val Surface = Color(0xFF15151F)
    val SurfaceGlass = Color(0xFF15151F).copy(alpha = 0.55f)
    val Primary = Color(0xFFB56CFF)
    val Secondary = Color(0xFF6B2CF5)
    val AccentWarm = Color(0xFFFF7A6E)
    val OnSurface = Color(0xFFFFFFFF)
    val OnSurfaceDim = Color.White.copy(alpha = 0.6f)
    val Border = Color.White.copy(alpha = 0.08f)
    val Danger = Color(0xFFFF5C5C)
    val Ok = Color(0xFF5CFF9D)
}

private val DarkColorScheme = darkColorScheme(
    primary = WristColors.Primary,
    onPrimary = Color(0xFF1A0B2E),
    secondary = WristColors.Secondary,
    onSecondary = Color.White,
    background = WristColors.Background,
    onBackground = WristColors.OnSurface,
    surface = WristColors.Surface,
    onSurface = WristColors.OnSurface,
    surfaceVariant = WristColors.Surface,
    onSurfaceVariant = WristColors.OnSurfaceDim,
    error = WristColors.Danger,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun WristDecodeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        shapes = AppShapes,
        content = content,
    )
}
