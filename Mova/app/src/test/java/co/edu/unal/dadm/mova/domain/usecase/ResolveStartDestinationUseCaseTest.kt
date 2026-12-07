package co.edu.unal.dadm.mova.domain.usecase

import co.edu.unal.dadm.mova.domain.model.OnboardingDraft
import co.edu.unal.dadm.mova.domain.model.StartDestination
import co.edu.unal.dadm.mova.domain.model.UnitSystem
import co.edu.unal.dadm.mova.domain.repository.AssessmentRepository
import co.edu.unal.dadm.mova.domain.repository.UserPreferences
import co.edu.unal.dadm.mova.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResolveStartDestinationUseCaseTest {

    private class FakePreferences(onboardingCompleted: Boolean) : UserPreferencesRepository {
        override val preferences = MutableStateFlow(UserPreferences(onboardingCompleted = onboardingCompleted))
        override suspend fun setDarkMode(enabled: Boolean) = Unit
        override suspend fun setUnitSystem(unitSystem: UnitSystem) = Unit
        override suspend fun setNotificationsEnabled(enabled: Boolean) = Unit
        override suspend fun setAvatarPath(path: String) = Unit
        override suspend fun setOnboardingCompleted(completed: Boolean) {
            preferences.value = preferences.value.copy(onboardingCompleted = completed)
        }
    }

    private class FakeAssessments(private val completed: Boolean?, private val error: Exception? = null) : AssessmentRepository {
        var checks = 0
        override suspend fun save(userId: String, draft: OnboardingDraft) = Unit
        override suspend fun isCompleted(userId: String): Boolean {
            checks++
            error?.let { throw it }
            return completed!!
        }
    }

    @Test
    fun `without a session goes to welcome without asking the server`() = runTest {
        val assessments = FakeAssessments(completed = true)
        val result = ResolveStartDestinationUseCase(FakePreferences(false), assessments)(userId = null)
        assertEquals(StartDestination.WELCOME, result)
        assertEquals(0, assessments.checks)
    }

    @Test
    fun `local flag goes to home without asking the server`() = runTest {
        val assessments = FakeAssessments(completed = false)
        val result = ResolveStartDestinationUseCase(FakePreferences(true), assessments)("u1")
        assertEquals(StartDestination.HOME, result)
        assertEquals(0, assessments.checks)
    }

    @Test
    fun `assessment done on the server goes to home and saves the flag`() = runTest {
        val preferences = FakePreferences(false)
        val result = ResolveStartDestinationUseCase(preferences, FakeAssessments(completed = true))("u1")
        assertEquals(StartDestination.HOME, result)
        assertTrue(preferences.preferences.value.onboardingCompleted)
    }

    @Test
    fun `assessment missing on the server goes to onboarding`() = runTest {
        val preferences = FakePreferences(false)
        val result = ResolveStartDestinationUseCase(preferences, FakeAssessments(completed = false))("u1")
        assertEquals(StartDestination.ONBOARDING, result)
        assertFalse(preferences.preferences.value.onboardingCompleted)
    }

    @Test
    fun `server unreachable goes to home without saving the flag`() = runTest {
        val preferences = FakePreferences(false)
        val assessments = FakeAssessments(completed = null, error = IllegalStateException("offline"))
        val result = ResolveStartDestinationUseCase(preferences, assessments)("u1")
        assertEquals(StartDestination.HOME, result)
        assertFalse(preferences.preferences.value.onboardingCompleted)
    }
}
