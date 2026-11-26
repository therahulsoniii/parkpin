package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.DisplayMode

private val ColorOutlineLight = androidx.compose.ui.graphics.Color(0xFFC4CCD6)

private val SunlightHighContrastColorScheme = lightColorScheme(
    primary = UberBlack,
    onPrimary = UberPureWhite,
    primaryContainer = UberSurfaceGray,
    onPrimaryContainer = UberBlack,
    secondary = ParkAmber,
    onSecondary = UberPureWhite,
    secondaryContainer = ParkAmberTintLight,
    onSecondaryContainer = UberBlack,
    tertiary = UberRouteBlue,
    onTertiary = UberPureWhite,
    tertiaryContainer = ParkOpenTintLight,
    onTertiaryContainer = ParkOpenGreen,
    background = UberOffWhite,
    onBackground = UberBlack,
    surface = UberPureWhite,
    onSurface = UberBlack,
    surfaceVariant = UberSurfaceGray,
    onSurfaceVariant = OutdoorSlateInk,
    outline = UberLightBorder,
    outlineVariant = ColorOutlineLight,
    error = ParkFullRed,
    onError = UberPureWhite,
    errorContainer = ParkFullTintLight,
    onErrorContainer = ParkFullRed
)

private val DuskDarkColorScheme = darkColorScheme(
    primary = UberPureWhite,
    onPrimary = UberBlack,
    primaryContainer = UberDarkSurface,
    onPrimaryContainer = UberPureWhite,
    secondary = ParkAmberBright,
    onSecondary = UberBlack,
    secondaryContainer = ParkAmberTintDark,
    onSecondaryContainer = ParkAmberBright,
    tertiary = UberRouteBlueLight,
    onTertiary = UberBlack,
    tertiaryContainer = ParkOpenTintDark,
    onTertiaryContainer = ParkOpenGreenBright,
    background = UberObsidian,
    onBackground = UberPureWhite,
    surface = UberCharcoal,
    onSurface = UberPureWhite,
    surfaceVariant = UberDarkSurface,
    onSurfaceVariant = DuskMutedInk,
    outline = UberDarkBorder,
    outlineVariant = UberDarkBorder,
    error = ParkFullRedBright,
    onError = UberBlack,
    errorContainer = ParkFullTintDark,
    onErrorContainer = ParkFullRedBright
)

val ParkPinShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ParkPinTheme(
    displayMode: DisplayMode = DisplayMode.SUNLIGHT,
    content: @Composable () -> Unit
) {
    val useDark = when (displayMode) {
        DisplayMode.SUNLIGHT -> false
        DisplayMode.DUSK -> true
        DisplayMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) DuskDarkColorScheme else SunlightHighContrastColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ParkPinTypography,
        shapes = ParkPinShapes,
        content = content
    )
}
