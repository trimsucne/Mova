package co.edu.unal.dadm.mova.domain.usecase

import android.net.Uri
import co.edu.unal.dadm.mova.domain.model.ActivityLog
import co.edu.unal.dadm.mova.domain.model.ActivityType
import co.edu.unal.dadm.mova.domain.model.Diet
import co.edu.unal.dadm.mova.domain.model.FitnessLevel
import co.edu.unal.dadm.mova.domain.model.Goal
import co.edu.unal.dadm.mova.domain.model.Macros
import co.edu.unal.dadm.mova.domain.model.MealLog
import co.edu.unal.dadm.mova.domain.model.MealType
import co.edu.unal.dadm.mova.domain.model.UserProfile
import co.edu.unal.dadm.mova.domain.repository.ProfileRepository
import co.edu.unal.dadm.mova.testutil.FakeActivityRepository
import co.edu.unal.dadm.mova.testutil.FakeMealRepository
import co.edu.unal.dadm.mova.testutil.FakeProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class BuildCoachContextUseCaseTest {
    private val today = LocalDate.of(2026, 12, 6)
    private val zone = ZoneOffset.UTC
    private fun millis(iso: String) = Instant.parse(iso).toEpochMilli()

    private val profile = UserProfile(
        userId = "u1", age = 28, weightKg = 72.0, heightCm = 175,
        goal = Goal.LOSE_WEIGHT, fitnessLevel = FitnessLevel.INTERMEDIATE, diet = Diet.VEGETARIAN
    )
    private val meals = listOf(
        MealLog.manual("Bowl", Macros(40.0, 80.0, 20.0), "u1", today, MealType.LUNCH, Instant.EPOCH, id = "m1"),
        MealLog.manual("Pasta", Macros(40.0, 80.0, 25.0), "u1", today, MealType.DINNER, Instant.EPOCH, id = "m2"),
        MealLog.manual("Ayer", Macros(10.0, 10.0, 10.0), "u1", today.minusDays(1), MealType.DINNER, Instant.EPOCH, id = "m3")
    )
    private val activities = listOf(
        ActivityLog("a1", ActivityType.Running, millis("2026-12-06T07:00:00Z"), 1800, 4200.0, 310),
        ActivityLog("a2", ActivityType.Yoga, millis("2026-12-03T18:00:00Z"), 3600, 0.0, 120),
        ActivityLog("a3", ActivityType.Walking, millis("2026-11-20T18:00:00Z"), 600, 800.0, 40)
    )

    private fun useCase(
        profiles: ProfileRepository = FakeProfileRepository(profile),
        mealRepo: FakeMealRepository = FakeMealRepository().apply { logs.value = meals },
        activityRepo: FakeActivityRepository = FakeActivityRepository(activities)
    ) = BuildCoachContextUseCase(profiles, mealRepo, activityRepo, { "u1" }, { today }, zone)

    @Test
    fun `con datos completos arma las cuatro lineas`() = runTest {
        val expected = """
            [Contexto del usuario]
            Perfil: 28 años, 72 kg, 175 cm, objetivo: perder peso, nivel: intermedio, dieta: vegetariana
            Hoy (2026-12-06): 1365 kcal consumidas · P 80 g · C 160 g · G 45 g · 2 comidas
            Actividad hoy: Running 30 min, 4.2 km, 310 kcal
            Últimos 7 días: 2 actividades, 1 h 30 min en total
        """.trimIndent()
        assertEquals(expected, useCase()())
    }

    @Test
    fun `omite las lineas sin datos`() = runTest {
        val partial = UserProfile(userId = "u1", age = 30)
        val result = useCase(
            profiles = FakeProfileRepository(partial),
            mealRepo = FakeMealRepository(),
            activityRepo = FakeActivityRepository()
        )()
        assertEquals("[Contexto del usuario]\nPerfil: 30 años", result)
    }

    @Test
    fun `sin ningun dato devuelve texto vacio`() = runTest {
        val result = useCase(
            profiles = FakeProfileRepository(null),
            mealRepo = FakeMealRepository(),
            activityRepo = FakeActivityRepository()
        )()
        assertEquals("", result)
    }

    @Test
    fun `si un repositorio falla omite su linea y sigue`() = runTest {
        val failing = object : ProfileRepository {
            override fun observe(userId: String): Flow<UserProfile?> = flow { throw IllegalStateException("boom") }
            override suspend fun update(userId: String, changes: Map<String, Any?>) = Unit
            override suspend fun saveAvatar(uri: Uri, contentType: String) = ""
        }
        val result = useCase(profiles = failing)()
        assertEquals(false, result.contains("Perfil:"))
        assertEquals(true, result.contains("Actividad hoy: Running 30 min, 4.2 km, 310 kcal"))
    }

    @Test
    fun `usa singular con una sola comida y una sola actividad`() = runTest {
        val result = useCase(
            mealRepo = FakeMealRepository().apply { logs.value = meals.take(1) },
            activityRepo = FakeActivityRepository(activities.take(1))
        )()
        assertEquals(true, result.contains("· 1 comida\n"))
        assertEquals(true, result.contains("Últimos 7 días: 1 actividad, 30 min en total"))
    }
}
