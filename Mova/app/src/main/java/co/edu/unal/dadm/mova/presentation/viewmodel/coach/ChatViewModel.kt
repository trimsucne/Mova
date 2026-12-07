package co.edu.unal.dadm.mova.presentation.viewmodel.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.unal.dadm.mova.domain.model.CoachErrorKind
import co.edu.unal.dadm.mova.domain.model.CoachEvent
import co.edu.unal.dadm.mova.domain.model.Gym
import co.edu.unal.dadm.mova.domain.repository.ChatRepository
import co.edu.unal.dadm.mova.domain.usecase.SendMessageUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    initialChatId: String?,
    private val chatRepository: ChatRepository,
    private val sendMessage: SendMessageUseCase,
    gyms: Flow<List<Gym>>
) : ViewModel() {

    private data class Local(
        val input: String = "",
        val streamingText: String? = null,
        val isSending: Boolean = false,
        val isListening: Boolean = false,
        val error: CoachErrorKind? = null
    )

    private val chatId = MutableStateFlow(initialChatId)
    private val local = MutableStateFlow(Local())
    private val messages = chatId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else chatRepository.observeMessages(id)
    }

    val state: StateFlow<ChatUiState> = combine(chatId, messages, gyms, local) { id, msgs, allGyms, l ->
        val byId = allGyms.associateBy { it.id }
        ChatUiState(
            chatId = id,
            messages = msgs.map { m -> ChatMessageUi(m, m.gymIds.mapNotNull(byId::get)) },
            streamingText = l.streamingText,
            isSending = l.isSending,
            input = l.input,
            suggestions = if (msgs.isEmpty() && !l.isSending) DEFAULT_SUGGESTIONS else emptyList(),
            isListening = l.isListening,
            error = l.error
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ChatUiState(chatId = initialChatId))

    fun onEvent(event: ChatEvent) {
        when (event) {
            is ChatEvent.InputChanged -> local.update { it.copy(input = event.text) }
            ChatEvent.Send -> send(local.value.input, clearInput = true)
            is ChatEvent.SuggestionClicked -> send(event.text, clearInput = false)
            is ChatEvent.Retry -> {
                val failed = state.value.messages.firstOrNull { it.message.id == event.messageId }?.message ?: return
                send(failed.text, clearInput = false, retryMessageId = failed.id)
            }
            is ChatEvent.VoiceResult -> local.update { it.copy(input = event.text, isListening = false) }
            is ChatEvent.ListeningChanged -> local.update { it.copy(isListening = event.listening) }
            is ChatEvent.GymClicked -> Unit
            ChatEvent.ErrorShown -> local.update { it.copy(error = null) }
        }
    }

    private fun send(text: String, clearInput: Boolean, retryMessageId: String? = null) {
        val clean = text.trim()
        if (clean.isEmpty() || local.value.isSending) return
        local.update {
            it.copy(input = if (clearInput) "" else it.input, isSending = true, streamingText = "", error = null)
        }
        viewModelScope.launch {
            try {
                val id = chatId.value ?: sendMessage.startChat(clean).id.also { chatId.value = it }
                sendMessage(id, clean, retryMessageId).collect { event ->
                    when (event) {
                        is CoachEvent.TextDelta ->
                            local.update { it.copy(streamingText = (it.streamingText ?: "") + event.text) }
                        is CoachEvent.Error -> local.update { it.copy(error = event.kind) }
                        else -> Unit
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                local.update { it.copy(error = CoachErrorKind.UNKNOWN) }
            } finally {
                local.update { it.copy(isSending = false, streamingText = null) }
            }
        }
    }
}
