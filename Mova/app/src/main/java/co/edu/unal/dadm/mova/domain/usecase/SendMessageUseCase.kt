package co.edu.unal.dadm.mova.domain.usecase

import co.edu.unal.dadm.mova.domain.model.Chat
import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.CoachErrorKind
import co.edu.unal.dadm.mova.domain.model.CoachEvent
import co.edu.unal.dadm.mova.domain.model.MessageRole
import co.edu.unal.dadm.mova.domain.model.MessageStatus
import co.edu.unal.dadm.mova.domain.repository.ChatRepository
import co.edu.unal.dadm.mova.domain.repository.CoachRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Instant
import java.util.UUID

/**
 * Envía un mensaje al coach (§3): guarda el mensaje del usuario, transmite los eventos del modelo
 * y, al terminar, guarda una sola respuesta del asistente o marca el mensaje como fallido.
 * Si quien recolecta cancela el flujo, no se guarda ninguna respuesta.
 */
class SendMessageUseCase(
    private val chatRepository: ChatRepository,
    private val coachRepository: CoachRepository,
    private val buildContext: suspend () -> String,
    private val clock: () -> Instant = Instant::now,
    private val newId: () -> String = { UUID.randomUUID().toString() }
) {
    suspend fun startChat(firstText: String): Chat = chatRepository.createChat(titleFrom(firstText))

    operator fun invoke(chatId: String, text: String, retryMessageId: String? = null): Flow<CoachEvent> = flow {
        val userMessageId = retryMessageId ?: newId()
        if (retryMessageId == null) {
            chatRepository.addMessage(ChatMessage(userMessageId, chatId, MessageRole.USER, text, createdAt = clock()))
        } else {
            chatRepository.setMessageStatus(retryMessageId, MessageStatus.SENT)
        }

        // Se pide el doble porque el mensaje actual y los fallidos se descartan antes de recortar a 20.
        val history = chatRepository.recentMessages(chatId, HISTORY_LIMIT * 2)
            .filter { it.id != userMessageId && it.status == MessageStatus.SENT && it.text.isNotBlank() }
            .takeLast(HISTORY_LIMIT)

        val reply = StringBuilder()
        val gymIds = mutableListOf<String>()
        var failed = false
        coachRepository.stream(buildContext(), history, text).collect { event ->
            when (event) {
                is CoachEvent.TextDelta -> reply.append(event.text)
                is CoachEvent.GymSuggestion -> gymIds += event.gyms.map { it.id }
                is CoachEvent.Error -> failed = true
                CoachEvent.Done -> Unit
            }
            if (event == CoachEvent.Done && reply.isBlank() && gymIds.isEmpty()) {
                failed = true
                emit(CoachEvent.Error(CoachErrorKind.UNKNOWN))
            } else {
                emit(event)
            }
        }

        if (failed) {
            chatRepository.setMessageStatus(userMessageId, MessageStatus.FAILED)
        } else {
            val replyText = reply.toString().trim().ifBlank { GYMS_FALLBACK_TEXT }
            chatRepository.addMessage(
                ChatMessage(newId(), chatId, MessageRole.ASSISTANT, replyText, gymIds = gymIds, createdAt = clock())
            )
        }
    }

    companion object {
        const val HISTORY_LIMIT = 20
        const val TITLE_LENGTH = 40
        const val GYMS_FALLBACK_TEXT = "Estos gimnasios están cerca de ti."

        fun titleFrom(text: String): String {
            val clean = text.trim()
            return if (clean.length <= TITLE_LENGTH) clean else clean.take(TITLE_LENGTH).trimEnd() + "…"
        }
    }
}
