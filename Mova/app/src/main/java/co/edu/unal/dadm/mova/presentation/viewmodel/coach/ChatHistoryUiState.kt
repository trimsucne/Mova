package co.edu.unal.dadm.mova.presentation.viewmodel.coach

import co.edu.unal.dadm.mova.domain.model.Chat
import co.edu.unal.dadm.mova.domain.model.ChatState

data class ChatHistoryUiState(
    val selected: ChatState = ChatState.ACTIVE,
    val chats: List<Chat> = emptyList(),
    /** Chat que espera confirmación de borrado definitivo; null si no hay diálogo. */
    val pendingPermanentDelete: String? = null
)
