package co.edu.unal.dadm.mova.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Tokens de color con nombre semántico que usan Home, Notificaciones y Uplift Score (PR #5).
 * Reutilizan la paleta de MovaColor.kt donde existe un equivalente; el resto son tintes claros
 * tomados del diseño original de PR #5.
 */
object MovaColor {
    val PrimaryOrange = MovaOrange
    val PrimaryOrangeDark: Color
        @Composable get() = MaterialTheme.colorScheme.onPrimaryContainer
    val PrimaryOrangeLight: Color
        @Composable get() = MaterialTheme.colorScheme.primaryContainer

    val BackgroundWhite: Color
        @Composable get() = MaterialTheme.colorScheme.surface
    val CardLightGray: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant
    val CardBorder: Color
        @Composable get() = MaterialTheme.colorScheme.outline

    val TextBlack: Color
        @Composable get() = MaterialTheme.colorScheme.onSurface
    val TextDarkGray: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
    val TextSecondary: Color
        @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

    val HydrationBlue = MovaBlueIcon
    val HydrationBlueLight: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant

    val CalorieRed = MovaError
    val CalorieLight: Color
        @Composable get() = MaterialTheme.colorScheme.errorContainer

    val ScoreGreen = Color(0xFF10B981)
    val ScoreGreenLight: Color
        @Composable get() = MaterialTheme.colorScheme.surfaceVariant
}
