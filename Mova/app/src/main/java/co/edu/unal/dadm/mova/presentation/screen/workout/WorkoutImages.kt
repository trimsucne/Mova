package co.edu.unal.dadm.mova.presentation.screen.workout

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import co.edu.unal.dadm.mova.R

/** Resuelve la clave de imagen del dominio a un drawable (domain no conoce Android). */
@DrawableRes
fun workoutImage(key: String): Int = when (key) {
    "female_athlete" -> R.drawable.img_female_athlete
    "female_athlete_flip" -> R.drawable.img_workout_athlete_flip
    "female_athlete_upper" -> R.drawable.img_workout_athlete_upper
    "female_athlete_legs" -> R.drawable.img_workout_athlete_legs
    "male_runner_flip" -> R.drawable.img_workout_runner_flip
    "male_runner_upper" -> R.drawable.img_workout_runner_upper
    "male_runner_legs" -> R.drawable.img_workout_runner_legs
    else -> R.drawable.img_male_runner
}

/** Color de fondo suave por imagen, para variar las tarjetas sin cambiar el diseno. */
fun workoutTint(key: String): Color = when (key) {
    "female_athlete" -> Color(0xFFFFE3D3)
    "female_athlete_flip" -> Color(0xFFE6DAFF)
    "female_athlete_upper" -> Color(0xFFFFD9E4)
    "female_athlete_legs" -> Color(0xFFD7F0E4)
    "male_runner_flip" -> Color(0xFFD9ECFF)
    "male_runner_upper" -> Color(0xFFFFF0C9)
    "male_runner_legs" -> Color(0xFFDDEBD0)
    else -> Color(0xFFFFE9CC)
}
