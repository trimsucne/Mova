package co.edu.unal.dadm.mova.presentation.screen.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.unal.dadm.mova.core.di.CoachContainer
import co.edu.unal.dadm.mova.core.di.FitnessContainer
import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.CoachErrorKind
import co.edu.unal.dadm.mova.domain.model.MessageRole
import co.edu.unal.dadm.mova.domain.model.MessageStatus
import co.edu.unal.dadm.mova.presentation.components.ChatBubble
import co.edu.unal.dadm.mova.presentation.components.TopBarBack
import co.edu.unal.dadm.mova.presentation.screen.coach.components.GymSuggestionCard
import co.edu.unal.dadm.mova.presentation.screen.coach.components.VoiceInputButton
import co.edu.unal.dadm.mova.presentation.theme.MovaError
import co.edu.unal.dadm.mova.presentation.theme.MovaMuted
import co.edu.unal.dadm.mova.presentation.theme.MovaOrange
import co.edu.unal.dadm.mova.presentation.theme.MovaTheme
import co.edu.unal.dadm.mova.presentation.viewmodel.coach.ChatEvent
import co.edu.unal.dadm.mova.presentation.viewmodel.coach.ChatMessageUi
import co.edu.unal.dadm.mova.presentation.viewmodel.coach.ChatUiState
import co.edu.unal.dadm.mova.presentation.viewmodel.coach.ChatViewModel
import kotlinx.coroutines.launch
import java.time.Instant

@Composable
fun ChatRoute(chatId: String?, onBack: () -> Unit, onOpenHistory: () -> Unit, onGymClick: (String) -> Unit) {
    val viewModel: ChatViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ChatViewModel(chatId, CoachContainer.chatRepository, CoachContainer.sendMessage, FitnessContainer.placesRepository.observeGyms())
            }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.error) {
        val kind = state.error ?: return@LaunchedEffect
        snackbar.showSnackbar(errorMessage(kind))
        viewModel.onEvent(ChatEvent.ErrorShown)
    }

    ChatScreen(
        state = state,
        snackbarHostState = snackbar,
        onBack = onBack,
        onOpenHistory = onOpenHistory,
        onMicDenied = { scope.launch { snackbar.showSnackbar("Microphone permission is needed to dictate.") } },
        onEvent = { event ->
            if (event is ChatEvent.GymClicked) onGymClick(event.gymId)
            viewModel.onEvent(event)
        }
    )
}

private fun errorMessage(kind: CoachErrorKind) = when (kind) {
    CoachErrorKind.NETWORK -> "No connection. Check your internet and try again."
    CoachErrorKind.BLOCKED -> "I can't help with that one. Try asking another way."
    CoachErrorKind.QUOTA -> "The coach is busy right now. Try again in a minute."
    CoachErrorKind.UNKNOWN -> "Something went wrong. Try again."
}

@Composable
fun ChatScreen(
    state: ChatUiState,
    onEvent: (ChatEvent) -> Unit,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onMicDenied: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopBarBack(onBack = onBack, title = "Uplift AI Coach", modifier = Modifier.weight(1f))
                IconButton(onClick = onOpenHistory) {
                    Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Chat history")
                }
            }
        },
        bottomBar = { ChatInputBar(state, onEvent, onMicDenied) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            reverseLayout = true,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.streamingText?.let { partial ->
                item(key = "streaming") {
                    ChatBubble(text = partial.ifEmpty { "escribiendo…" }, isUser = false, isPending = partial.isEmpty())
                }
            }
            items(state.messages.asReversed(), key = { it.message.id }) { ui -> MessageItem(ui, onEvent) }
            if (state.messages.isEmpty() && state.streamingText == null) {
                item(key = "empty") {
                    Text(
                        "Ask Uplift about your meals, workouts or where to train today.",
                        color = MovaMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageItem(ui: ChatMessageUi, onEvent: (ChatEvent) -> Unit) {
    val message = ui.message
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ChatBubble(text = message.text, isUser = message.role == MessageRole.USER)
        if (message.status == MessageStatus.FAILED) {
            TextButton(onClick = { onEvent(ChatEvent.Retry(message.id)) }, modifier = Modifier.align(Alignment.End)) {
                Text("No pude responder · Reintentar", color = MovaError)
            }
        }
        if (ui.gyms.isNotEmpty()) {
            GymSuggestionCard(ui.gyms, onGymClick = { onEvent(ChatEvent.GymClicked(it)) })
        }
    }
}

@Composable
private fun ChatInputBar(state: ChatUiState, onEvent: (ChatEvent) -> Unit, onMicDenied: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).navigationBarsPadding().imePadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        if (state.suggestions.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                items(state.suggestions) { suggestion ->
                    SuggestionChip(onClick = { onEvent(ChatEvent.SuggestionClicked(suggestion)) }, label = { Text(suggestion) })
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = state.input,
                onValueChange = { onEvent(ChatEvent.InputChanged(it)) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask Uplift anything…") },
                shape = RoundedCornerShape(24.dp),
                maxLines = 4
            )
            VoiceInputButton(
                isListening = state.isListening,
                onListeningChange = { onEvent(ChatEvent.ListeningChanged(it)) },
                onResult = { onEvent(ChatEvent.VoiceResult(it)) },
                onPermissionDenied = onMicDenied
            )
            IconButton(onClick = { onEvent(ChatEvent.Send) }, enabled = state.canSend) {
                Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = if (state.canSend) MovaOrange else MovaMuted
                )
            }
        }
    }
}

private val previewState = ChatUiState(
    chatId = "c1",
    messages = listOf(
        ChatMessageUi(ChatMessage("1", "c1", MessageRole.USER, "¿Qué ceno hoy?", createdAt = Instant.EPOCH)),
        ChatMessageUi(ChatMessage("2", "c1", MessageRole.ASSISTANT, "Te faltan 40 g de proteína: prueba tofu salteado con arroz.", createdAt = Instant.EPOCH))
    ),
    suggestions = emptyList()
)

@Preview(name = "Light", showBackground = true)
@Composable
private fun ChatScreenLightPreview() = MovaTheme(darkTheme = false) { ChatScreen(previewState, {}, {}, {}, {}) }

@Preview(name = "Dark", showBackground = true)
@Composable
private fun ChatScreenDarkPreview() = MovaTheme(darkTheme = true) { ChatScreen(ChatUiState(), {}, {}, {}, {}) }
