package co.edu.unal.dadm.mova.presentation.screen.coach

import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import co.edu.unal.dadm.mova.core.di.CoachContainer
import co.edu.unal.dadm.mova.domain.model.Chat
import co.edu.unal.dadm.mova.domain.model.ChatState
import co.edu.unal.dadm.mova.presentation.components.EmptyState
import co.edu.unal.dadm.mova.presentation.components.SegmentedTabs
import co.edu.unal.dadm.mova.presentation.components.TopBarBack
import co.edu.unal.dadm.mova.presentation.theme.MovaError
import co.edu.unal.dadm.mova.presentation.theme.MovaTheme
import co.edu.unal.dadm.mova.presentation.viewmodel.coach.ChatHistoryEvent
import co.edu.unal.dadm.mova.presentation.viewmodel.coach.ChatHistoryUiState
import co.edu.unal.dadm.mova.presentation.viewmodel.coach.ChatHistoryViewModel
import java.time.Instant

private val TABS = listOf(ChatState.ACTIVE to "AI", ChatState.ARCHIVED to "Archived", ChatState.DELETED to "Deleted")

@Composable
fun ChatHistoryRoute(onBack: () -> Unit, onOpenChat: (String) -> Unit, onNewChat: () -> Unit) {
    val viewModel: ChatHistoryViewModel = viewModel(
        factory = viewModelFactory { initializer { ChatHistoryViewModel(CoachContainer.chatRepository, CoachContainer.archiveChat) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChatHistoryScreen(state, onBack = onBack, onNewChat = onNewChat) { event ->
        if (event is ChatHistoryEvent.ChatClicked) onOpenChat(event.chatId) else viewModel.onEvent(event)
    }
}

@Composable
fun ChatHistoryScreen(
    state: ChatHistoryUiState,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onEvent: (ChatHistoryEvent) -> Unit
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TopBarBack(onBack = onBack, title = "My AI Chats", modifier = Modifier.weight(1f))
            IconButton(onClick = onNewChat) { Icon(Icons.Filled.Add, contentDescription = "New chat") }
        }
        SegmentedTabs(
            tabs = TABS.map { it.second },
            selectedTabIndex = TABS.indexOfFirst { it.first == state.selected },
            onTabSelected = { onEvent(ChatHistoryEvent.TabSelected(TABS[it].first)) },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        if (state.chats.isEmpty()) {
            EmptyState("No chats here yet", message = if (state.selected == ChatState.ACTIVE) "Start a conversation with Uplift." else null)
        } else {
            LazyColumn {
                items(state.chats, key = { it.id }) { chat ->
                    ChatRow(chat, state.selected, onEvent)
                    HorizontalDivider()
                }
            }
        }
    }

    state.pendingPermanentDelete?.let {
        AlertDialog(
            onDismissRequest = { onEvent(ChatHistoryEvent.DismissDeletePermanently) },
            title = { Text("Delete forever?") },
            text = { Text("This chat and its messages will be removed from this device.") },
            confirmButton = {
                TextButton(onClick = { onEvent(ChatHistoryEvent.ConfirmDeletePermanently) }) { Text("Delete", color = MovaError) }
            },
            dismissButton = { TextButton(onClick = { onEvent(ChatHistoryEvent.DismissDeletePermanently) }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ChatRow(chat: Chat, tab: ChatState, onEvent: (ChatHistoryEvent) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    ListItem(
        modifier = Modifier.clickable { onEvent(ChatHistoryEvent.ChatClicked(chat.id)) },
        headlineContent = { Text(chat.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(chat.lastMessagePreview, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(DateUtils.getRelativeTimeSpanString(chat.updatedAt.toEpochMilli()).toString())
                Box {
                    IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Chat actions") }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        actionsFor(tab, chat.id).forEach { (label, event) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { menuOpen = false; onEvent(event) })
                        }
                    }
                }
            }
        }
    )
}

private fun actionsFor(tab: ChatState, id: String): List<Pair<String, ChatHistoryEvent>> = when (tab) {
    ChatState.ACTIVE -> listOf("Archive" to ChatHistoryEvent.Archive(id), "Delete" to ChatHistoryEvent.Delete(id))
    ChatState.ARCHIVED -> listOf("Restore" to ChatHistoryEvent.Restore(id), "Delete" to ChatHistoryEvent.Delete(id))
    ChatState.DELETED -> listOf("Restore" to ChatHistoryEvent.Restore(id), "Delete forever" to ChatHistoryEvent.RequestDeletePermanently(id))
}

private val previewChats = listOf(
    Chat("a", "¿Qué ceno hoy?", ChatState.ACTIVE, Instant.EPOCH, Instant.now(), "Prueba tofu salteado con arroz."),
    Chat("b", "Rutina de 20 min en casa", ChatState.ACTIVE, Instant.EPOCH, Instant.now().minusSeconds(86_400), "Calentamiento de 3 minutos…")
)

@Preview(name = "Light", showBackground = true)
@Composable
private fun ChatHistoryLightPreview() = MovaTheme(darkTheme = false) { ChatHistoryScreen(ChatHistoryUiState(chats = previewChats), {}, {}, {}) }

@Preview(name = "Dark", showBackground = true)
@Composable
private fun ChatHistoryDarkPreview() = MovaTheme(darkTheme = true) { ChatHistoryScreen(ChatHistoryUiState(selected = ChatState.DELETED), {}, {}, {}) }
