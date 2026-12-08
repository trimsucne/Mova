package co.edu.unal.dadm.mova.presentation.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val LightColorScheme = lightColorScheme(
    primary = MovaOrange,
    onPrimary = Color.White,
    primaryContainer = MovaOrangeSoft,
    onPrimaryContainer = MovaOrangeDark,
    secondary = MovaInkBase,
    onSecondary = Color.White,
    background = Color.White,
    onBackground = MovaInkBase,
    surface = Color.White,
    onSurface = MovaInkBase,
    surfaceVariant = MovaFieldBase,
    onSurfaceVariant = MovaMutedBase,
    outline = MovaBorder,
    error = MovaError,
    errorContainer = MovaErrorContainer,
    onError = Color.White
)

val DarkColorScheme = darkColorScheme(
    primary = MovaOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A2818),
    onPrimaryContainer = Color.White,
    secondary = Color.White,
    onSecondary = MovaInkBase,
    background = MovaInkBase,
    onBackground = Color.White,
    surface = Color(0xFF1E1F24),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF2B2C32),
    onSurfaceVariant = Color(0xFFB9BBC5),
    outline = Color(0xFF626570),
    error = MovaError,
    errorContainer = Color(0xFF5C1D1D),
    onError = Color.White
)
