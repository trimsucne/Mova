package co.edu.unal.dadm.mova.domain.model

import java.time.Instant

enum class MessageStatus { SENT, FAILED }

data class ChatMessage(
    val id: String,
    val chatId: String,
    val role: MessageRole,
    val text: String,
    val status: MessageStatus = MessageStatus.SENT,
    /** Gimnasios sugeridos por la herramienta del modelo (§6.1); vacío si no hubo sugerencia. */
    val gymIds: List<String> = emptyList(),
    val createdAt: Instant
)
