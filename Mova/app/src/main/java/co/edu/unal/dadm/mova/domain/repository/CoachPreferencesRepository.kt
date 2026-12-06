package co.edu.unal.dadm.mova.domain.repository

import kotlinx.coroutines.flow.Flow

interface CoachPreferencesRepository {
    /** true cuando el usuario ya pulsó «Empezar» en la intro (§3). */
    val introSeen: Flow<Boolean>
    suspend fun markIntroSeen()
}
