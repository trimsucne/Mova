package co.edu.unal.dadm.mova.presentation.viewmodel.coach

import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.CoachErrorKind
import co.edu.unal.dadm.mova.domain.model.Gym

/** Textos literales del spec (§7.1). */
val DEFAULT_SUGGESTIONS = listOf("¿Qué ceno hoy?", "Rutina de 20 min en casa", "¿Cómo voy hoy?", "Gimnasios cerca")

data class ChatMessageUi(val message: ChatMessage, val gyms: List<Gym> = emptyList())

data class ChatUiState(
    val chatId: String? = null,
    val messages: List<ChatMessageUi> = emptyList(),
    /** null = no hay respuesta en curso; "" = esperando el primer fragmento. */
    val streamingText: String? = null,
    val isSending: Boolean = false,
    val input: String = "",
    /** Visibles solo con el chat vacío. */
    val suggestions: List<String> = DEFAULT_SUGGESTIONS,
    val isListening: Boolean = false,
    val error: CoachErrorKind? = null
) {
    val canSend: Boolean get() = input.isNotBlank() && !isSending
}
