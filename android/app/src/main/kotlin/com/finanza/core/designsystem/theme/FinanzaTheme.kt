package com.finanza.core.designsystem.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = FinanzaRoyalBlue,
    onPrimary = Color.White,
    primaryContainer = FinanzaIceBlue,
    onPrimaryContainer = FinanzaRoyalBlueDark,
    secondary = FinanzaOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0x1FFF6B00),
    onSecondaryContainer = FinanzaOrange,
    background = FinanzaSurfaceLight,
    onBackground = FinanzaTextDark,
    surface = FinanzaCardLight,
    onSurface = FinanzaTextDark,
    surfaceVariant = FinanzaElevatedLight,
    onSurfaceVariant = FinanzaTextSlate,
    outline = FinanzaBorderLight,
    error = FinanzaExpenseRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = FinanzaRoyalBlueBright,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF182A54),
    onPrimaryContainer = FinanzaTextWhite,
    secondary = FinanzaOrangeBright,
    onSecondary = Color.White,
    background = FinanzaDeepBlack,
    onBackground = FinanzaTextWhite,
    surface = FinanzaSurfaceDark,
    onSurface = FinanzaTextWhite,
    surfaceVariant = FinanzaElevatedDark,
    onSurfaceVariant = FinanzaTextGray,
    outline = FinanzaBorderDark,
    error = Color(0xFFF87171),
    onError = Color.White
)

@Composable
fun FinanzaTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val extendedColors = if (darkTheme) DarkFinanzaColors else LightFinanzaColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insets = WindowCompat.getInsetsController(window, view)
                // Cabeceras azul real en modo claro usan íconos blancos en la barra de estado
                insets.isAppearanceLightStatusBars = false
                insets.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalFinanzaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FinanzaTypography,
            shapes = FinanzaShapes,
            content = content
        )
    }
}

object FinanzaTheme {
    val colors: FinanzaExtendedColors
        @Composable get() = LocalFinanzaColors.current
}
