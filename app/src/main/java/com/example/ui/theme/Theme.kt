package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val PersianNightColorScheme = darkColorScheme(
    primary = PersianTurquoise,
    onPrimary = Color(0xFF042228),
    primaryContainer = DeepTurquoise,
    onPrimaryContainer = SoftCream,
    secondary = SaffronGold,
    onSecondary = Color(0xFF281900),
    secondaryContainer = Color(0xFF53390E),
    onSecondaryContainer = SaffronGold,
    tertiary = BrickTerracotta,
    onTertiary = SoftCream,
    background = NightLapis,
    onBackground = SoftCream,
    surface = DuskSlate,
    onSurface = SoftCream,
    surfaceVariant = CardSlate,
    onSurfaceVariant = MutedSand,
    surfaceContainerHigh = CardElevated,
    outline = Color(0xFF335E7A),
    outlineVariant = Color(0xFF24455B),
    error = PomegranateRed,
    onError = Color.White,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = PersianNightColorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
