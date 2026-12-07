package co.edu.unal.dadm.mova.domain.usecase

import co.edu.unal.dadm.mova.domain.model.StartDestination
import co.edu.unal.dadm.mova.domain.repository.AssessmentRepository
import co.edu.unal.dadm.mova.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.first

/**
 * Decide la ruta inicial: Welcome sin sesión, Home si el onboarding está hecho y Onboarding si no.
 *
 * La marca local `onboardingCompleted` puede faltar aunque el usuario ya hizo el assessment
 * (cuentas anteriores a la marca, otro teléfono o datos borrados). En ese caso se consulta el
 * servidor y, si confirma, se guarda la marca. Si el servidor no responde se entra a Home sin
 * guardarla, para no obligar a un usuario existente a repetir el onboarding por estar sin red.
 */
class ResolveStartDestinationUseCase(
    private val preferences: UserPreferencesRepository,
    private val assessments: AssessmentRepository
) {
    suspend operator fun invoke(userId: String?): StartDestination {
        if (userId == null) return StartDestination.WELCOME
        if (preferences.preferences.first().onboardingCompleted) return StartDestination.HOME
        val completed = try {
            assessments.isCompleted(userId)
        } catch (e: Exception) {
            return StartDestination.HOME
        }
        if (!completed) return StartDestination.ONBOARDING
        preferences.setOnboardingCompleted(true)
        return StartDestination.HOME
    }
}
