package co.edu.unal.dadm.mova.domain.repository

import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.CoachEvent
import kotlinx.coroutines.flow.Flow

/** Modelo de IA del coach. [context] puede ser vacío; [history] no incluye el mensaje actual. */
interface CoachRepository {
    fun stream(context: String, history: List<ChatMessage>, userText: String): Flow<CoachEvent>
}
