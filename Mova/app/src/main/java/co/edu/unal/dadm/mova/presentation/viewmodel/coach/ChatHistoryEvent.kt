package co.edu.unal.dadm.mova.presentation.viewmodel.coach

import co.edu.unal.dadm.mova.domain.model.ChatState

sealed interface ChatHistoryEvent {
    data class TabSelected(val state: ChatState) : ChatHistoryEvent
    /** La navegación la resuelve la pantalla. */
    data class ChatClicked(val chatId: String) : ChatHistoryEvent
    data class Archive(val chatId: String) : ChatHistoryEvent
    data class Restore(val chatId: String) : ChatHistoryEvent
    data class Delete(val chatId: String) : ChatHistoryEvent
    data class RequestDeletePermanently(val chatId: String) : ChatHistoryEvent
    data object ConfirmDeletePermanently : ChatHistoryEvent
    data object DismissDeletePermanently : ChatHistoryEvent
}
