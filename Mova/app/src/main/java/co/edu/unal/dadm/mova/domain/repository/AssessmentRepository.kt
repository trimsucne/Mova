package co.edu.unal.dadm.mova.domain.repository

import co.edu.unal.dadm.mova.domain.model.OnboardingDraft

interface AssessmentRepository {
    suspend fun save(userId: String, draft: OnboardingDraft)

    /** Si el usuario ya terminó el assessment, según el servidor. Lanza excepción si no se puede saber. */
    suspend fun isCompleted(userId: String): Boolean
}
