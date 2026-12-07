package co.edu.unal.dadm.mova.presentation.viewmodel.coach

sealed interface ChatEvent {
    data class InputChanged(val text: String) : ChatEvent
    data object Send : ChatEvent
    data class SuggestionClicked(val text: String) : ChatEvent
    data class Retry(val messageId: String) : ChatEvent
    data class VoiceResult(val text: String) : ChatEvent
    data class ListeningChanged(val listening: Boolean) : ChatEvent
    /** La navegación la resuelve la pantalla; el ViewModel lo ignora. */
    data class GymClicked(val gymId: String) : ChatEvent
    /** La pantalla ya mostró el snackbar de [ChatUiState.error]. */
    data object ErrorShown : ChatEvent
}
