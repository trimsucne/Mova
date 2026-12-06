package co.edu.unal.dadm.mova.domain.usecase

import co.edu.unal.dadm.mova.domain.model.ActivityLog
import co.edu.unal.dadm.mova.domain.model.Diet
import co.edu.unal.dadm.mova.domain.model.FitnessLevel
import co.edu.unal.dadm.mova.domain.model.Gender
import co.edu.unal.dadm.mova.domain.model.Goal
import co.edu.unal.dadm.mova.domain.model.MealLog
import co.edu.unal.dadm.mova.domain.model.UserProfile
import co.edu.unal.dadm.mova.domain.repository.ActivityRepository
import co.edu.unal.dadm.mova.domain.repository.MealRepository
import co.edu.unal.dadm.mova.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

/**
 * Resumen del día que acompaña cada mensaje al coach (§6.2). Cada línea solo aparece si tiene datos;
 * si un repositorio falla, su línea se omite. Sin ningún dato devuelve "".
 */
class BuildCoachContextUseCase(
    private val profileRepository: ProfileRepository,
    private val mealRepository: MealRepository,
    private val activityRepository: ActivityRepository,
    private val currentUserId: () -> String,
    private val today: () -> LocalDate = { LocalDate.now() },
    private val zone: ZoneId = ZoneId.systemDefault()
) {
    suspend operator fun invoke(): String {
        val userId = currentUserId()
        val date = today()
        val lines = listOfNotNull(
            safely { profileRepository.observe(userId).first() }?.let(::profileLine),
            safely { mealRepository.observeLogs(userId, date).first() }?.let { mealsLine(date, it) },
            safely { activityRepository.observeAll().first() }?.let { activityLines(date, it) }
        ).flatMap { it.lines() }.filter { it.isNotBlank() }
        return if (lines.isEmpty()) "" else (listOf(HEADER) + lines).joinToString("\n")
    }

    private fun profileLine(p: UserProfile?): String? {
        if (p == null) return null
        val parts = listOfNotNull(
            p.age?.let { "$it años" },
            p.gender?.let(::genderLabel),
            p.weightKg?.let { "${number(it)} kg" },
            p.heightCm?.let { "$it cm" },
            p.goal?.let { "objetivo: ${goalLabel(it)}" },
            p.fitnessLevel?.let { "nivel: ${levelLabel(it)}" },
            p.diet?.let { "dieta: ${dietLabel(it)}" }
        )
        return if (parts.isEmpty()) null else "Perfil: " + parts.joinToString(", ")
    }

    private fun mealsLine(date: LocalDate, logs: List<MealLog>): String? {
        if (logs.isEmpty()) return null
        val kcal = logs.sumOf { it.kcal }
        val p = logs.sumOf { it.macros.proteinG }.roundToInt()
        val c = logs.sumOf { it.macros.carbsG }.roundToInt()
        val g = logs.sumOf { it.macros.fatG }.roundToInt()
        val count = if (logs.size == 1) "1 comida" else "${logs.size} comidas"
        return "Hoy ($date): $kcal kcal consumidas · P $p g · C $c g · G $g g · $count"
    }

    private fun activityLines(date: LocalDate, logs: List<ActivityLog>): String? {
        val week = logs.filter { dayOf(it) in date.minusDays(6)..date }
        if (week.isEmpty()) return null
        val todayLogs = week.filter { dayOf(it) == date }
        val todayLine = if (todayLogs.isEmpty()) null else "Actividad hoy: " + todayLogs.joinToString("; ") { a ->
            listOfNotNull(
                "${a.title} ${duration(a.durationSec)}",
                if (a.distanceMeters > 0) "${number(a.distanceMeters / 1000.0)} km" else null,
                "${a.kcal} kcal"
            ).joinToString(", ")
        }
        val count = if (week.size == 1) "1 actividad" else "${week.size} actividades"
        val weekLine = "Últimos 7 días: $count, ${duration(week.sumOf { it.durationSec })} en total"
        return listOfNotNull(todayLine, weekLine).joinToString("\n")
    }

    private fun dayOf(log: ActivityLog): LocalDate = Instant.ofEpochMilli(log.startedAt).atZone(zone).toLocalDate()

    private fun duration(seconds: Int): String {
        val totalMin = seconds / 60
        val h = totalMin / 60
        val m = totalMin % 60
        return if (h > 0) "$h h $m min" else "$m min"
    }

    private fun number(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.1f", value)

    private fun goalLabel(goal: Goal) = when (goal) {
        Goal.LOSE_WEIGHT -> "perder peso"
        Goal.AI_COACH -> "entrenar con un coach de IA"
        Goal.GAIN_MUSCLE -> "ganar músculo"
        Goal.IMPROVE_ENDURANCE -> "mejorar resistencia"
        Goal.EXPLORE -> "explorar"
    }

    private fun levelLabel(level: FitnessLevel) = when (level) {
        FitnessLevel.BEGINNER -> "principiante"
        FitnessLevel.NOVICE -> "novato"
        FitnessLevel.INTERMEDIATE -> "intermedio"
        FitnessLevel.ADVANCED -> "avanzado"
        FitnessLevel.ATHLETE -> "atleta"
    }

    private fun dietLabel(diet: Diet) = when (diet) {
        Diet.VEGAN -> "vegana"
        Diet.VEGETARIAN -> "vegetariana"
        Diet.CARNIVORE -> "carnívora"
    }

    private fun genderLabel(gender: Gender) = when (gender) {
        Gender.MALE -> "hombre"
        Gender.FEMALE -> "mujer"
        Gender.PREFER_NOT_TO_SAY -> null
    }

    private suspend fun <T> safely(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private companion object {
        const val HEADER = "[Contexto del usuario]"
    }
}
