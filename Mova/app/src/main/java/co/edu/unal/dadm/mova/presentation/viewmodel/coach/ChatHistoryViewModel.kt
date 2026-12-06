package co.edu.unal.dadm.mova.presentation.viewmodel.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.unal.dadm.mova.domain.model.ChatState
import co.edu.unal.dadm.mova.domain.repository.ChatRepository
import co.edu.unal.dadm.mova.domain.usecase.ArchiveChatUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ChatHistoryViewModel(
    chatRepository: ChatRepository,
    private val archiveChat: ArchiveChatUseCase
) : ViewModel() {
    private val selected = MutableStateFlow(ChatState.ACTIVE)
    private val pendingDelete = MutableStateFlow<String?>(null)

    val state: StateFlow<ChatHistoryUiState> = combine(
        selected,
        selected.flatMapLatest { chatRepository.observeChats(it) },
        pendingDelete
    ) { tab, chats, pending -> ChatHistoryUiState(tab, chats, pending) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ChatHistoryUiState())

    fun onEvent(event: ChatHistoryEvent) {
        when (event) {
            is ChatHistoryEvent.TabSelected -> selected.value = event.state
            is ChatHistoryEvent.ChatClicked -> Unit
            is ChatHistoryEvent.Archive -> viewModelScope.launch { archiveChat.archive(event.chatId) }
            is ChatHistoryEvent.Restore -> viewModelScope.launch { archiveChat.restore(event.chatId) }
            is ChatHistoryEvent.Delete -> viewModelScope.launch { archiveChat.delete(event.chatId) }
            is ChatHistoryEvent.RequestDeletePermanently -> pendingDelete.value = event.chatId
            ChatHistoryEvent.DismissDeletePermanently -> pendingDelete.value = null
            ChatHistoryEvent.ConfirmDeletePermanently -> {
                val id = pendingDelete.value ?: return
                pendingDelete.value = null
                viewModelScope.launch { archiveChat.deletePermanently(id) }
            }
        }
    }
}
