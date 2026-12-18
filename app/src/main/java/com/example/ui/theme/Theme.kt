package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorBorderSubtle = androidx.compose.ui.graphics.Color(0xFFE5F2E9)

private val GramConnectColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = PureWhite,
    primaryContainer = SoftGreenTint,
    onPrimaryContainer = ForestGreenDark,
    secondary = FreshGreen,
    onSecondary = PureWhite,
    secondaryContainer = LightGreenWash,
    onSecondaryContainer = ForestGreen,
    tertiary = ForestGreenMedium,
    onTertiary = PureWhite,
    background = MintSurface,
    onBackground = TextPrimary,
    surface = PureWhite,
    onSurface = TextPrimary,
    surfaceVariant = LightGreenWash,
    onSurfaceVariant = TextSecondary,
    outline = SoftGreenBorder,
    outlineVariant = ColorBorderSubtle,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorBg,
    onErrorContainer = StatusRejectedFg
)

val GramConnectShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun GramConnectTheme(
    isKannada: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GramConnectColorScheme,
        typography = gramConnectTypography(isKannada),
        shapes = GramConnectShapes,
        content = content
    )
}
