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

private val LightCafeColors = lightColorScheme(
    primary = CafeEspresso,
    onPrimary = Color.White,
    primaryContainer = CafeLatteContainer,
    onPrimaryContainer = CafeEspressoDeep,
    secondary = CafeGold,
    onSecondary = Color.White,
    secondaryContainer = CafeGoldSoft,
    onSecondaryContainer = CafeGoldDark,
    tertiary = CafeSageGreen,
    onTertiary = Color.White,
    tertiaryContainer = CafeSageContainer,
    onTertiaryContainer = CafeSageGreen,
    background = CafeCreamBackground,
    onBackground = CafeCharcoal,
    surface = CafeCreamSurface,
    onSurface = CafeCharcoal,
    surfaceVariant = CafeCreamVariant,
    onSurfaceVariant = CafeWarmGray,
    outline = CafeSandBorder,
    error = CafeTerracotta,
    onError = Color.White,
    errorContainer = CafeTerracottaContainer,
    onErrorContainer = CafeTerracotta
)

private val DarkCafeColors = darkColorScheme(
    primary = CafeDarkPrimary,
    onPrimary = CafeEspressoDeep,
    primaryContainer = CafeRoastMedium,
    onPrimaryContainer = CafeCreamSurface,
    secondary = CafeDarkGold,
    onSecondary = CafeEspressoDeep,
    secondaryContainer = Color(0xFF4A3618),
    onSecondaryContainer = CafeGoldSoft,
    tertiary = Color(0xFF81C7A5),
    onTertiary = Color(0xFF0A2E1E),
    background = CafeDarkBackground,
    onBackground = CafeDarkOnSurface,
    surface = CafeDarkSurface,
    onSurface = CafeDarkOnSurface,
    surfaceVariant = CafeDarkVariant,
    onSurfaceVariant = Color(0xFFCBBBA9),
    outline = Color(0xFF4E3B2E),
    error = Color(0xFFEF9A8A),
    onError = Color(0xFF4D150D)
)

val LifetimeCafeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LifetimeCafeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkCafeColors else LightCafeColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = LifetimeCafeTypography,
        shapes = LifetimeCafeShapes,
        content = content
    )
}
