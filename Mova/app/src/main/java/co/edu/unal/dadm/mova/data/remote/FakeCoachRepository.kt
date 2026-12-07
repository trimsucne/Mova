package co.edu.unal.dadm.mova.data.remote

import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.CoachEvent
import co.edu.unal.dadm.mova.domain.repository.CoachRepository
import co.edu.unal.dadm.mova.domain.repository.PlacesRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

/** Respuestas simuladas para demos y pruebas manuales sin red (§7.5, `CoachContainer.useFakeCoach`). */
class FakeCoachRepository(private val placesRepository: PlacesRepository) : CoachRepository {
    override fun stream(context: String, history: List<ChatMessage>, userText: String): Flow<CoachEvent> = flow {
        val wantsGyms = listOf("gimnasio", "gym").any { userText.contains(it, ignoreCase = true) }
        val reply = if (wantsGyms) {
            emit(CoachEvent.GymSuggestion(placesRepository.observeGyms().first().take(CoachConfig.DEFAULT_GYMS)))
            "These gyms are close to you. Tap one to see how to get there."
        } else {
            "Demo mode: I'm Uplift. Turn on Firebase AI Logic to get real answers about \"$userText\"."
        }
        reply.split(" ").forEach { word ->
            emit(CoachEvent.TextDelta("$word "))
            delay(40)
        }
        emit(CoachEvent.Done)
    }
}
