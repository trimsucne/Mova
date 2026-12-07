package co.edu.unal.dadm.mova.testutil

import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.CoachEvent
import co.edu.unal.dadm.mova.domain.repository.CoachRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Coach de prueba. Con [script] emite esos eventos de una vez; sin script, emite lo que la prueba
 * mande por [channel] hasta recibir Done o Error (sirve para observar el streaming paso a paso).
 */
class ScriptedCoachRepository(private val script: List<CoachEvent>? = null) : CoachRepository {
    val channel = Channel<CoachEvent>(Channel.UNLIMITED)
    var lastContext: String? = null
    var lastHistory: List<ChatMessage> = emptyList()
    var lastText: String? = null
    var calls = 0

    override fun stream(context: String, history: List<ChatMessage>, userText: String): Flow<CoachEvent> = flow {
        calls++
        lastContext = context
        lastHistory = history
        lastText = userText
        if (script != null) {
            script.forEach { emit(it) }
        } else {
            for (event in channel) {
                emit(event)
                if (event is CoachEvent.Done || event is CoachEvent.Error) break
            }
        }
    }
}
