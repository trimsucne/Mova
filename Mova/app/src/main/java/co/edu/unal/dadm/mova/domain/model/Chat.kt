package co.edu.unal.dadm.mova.domain.model

import java.time.Instant

data class Chat(
    val id: String,
    val title: String,
    val state: ChatState,
    val createdAt: Instant,
    /** Fecha del último mensaje; ordena el historial. */
    val updatedAt: Instant,
    val lastMessagePreview: String = ""
)
