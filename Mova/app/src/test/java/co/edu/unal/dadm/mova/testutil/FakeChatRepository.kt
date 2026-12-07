package co.edu.unal.dadm.mova.testutil

import co.edu.unal.dadm.mova.domain.model.Chat
import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.ChatState
import co.edu.unal.dadm.mova.domain.model.MessageStatus
import co.edu.unal.dadm.mova.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Instant

class FakeChatRepository : ChatRepository {
    val chats = MutableStateFlow<Map<String, Chat>>(emptyMap())
    val messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private var nextId = 0

    override fun observeChats(state: ChatState): Flow<List<Chat>> =
        chats.map { all -> all.values.filter { it.state == state }.sortedByDescending { it.updatedAt } }

    override fun observeMessages(chatId: String): Flow<List<ChatMessage>> =
        messages.map { all -> all.filter { it.chatId == chatId }.sortedBy { it.createdAt } }

    override suspend fun createChat(title: String): Chat {
        val chat = Chat("chat-${++nextId}", title, ChatState.ACTIVE, Instant.EPOCH, Instant.EPOCH)
        chats.update { it + (chat.id to chat) }
        return chat
    }

    override suspend fun addMessage(message: ChatMessage) {
        messages.update { it + message }
        chats.update { all ->
            val chat = all[message.chatId] ?: return@update all
            all + (chat.id to chat.copy(updatedAt = message.createdAt, lastMessagePreview = message.text))
        }
    }

    override suspend fun recentMessages(chatId: String, limit: Int): List<ChatMessage> =
        messages.value.filter { it.chatId == chatId }.sortedBy { it.createdAt }.takeLast(limit)

    override suspend fun setMessageStatus(messageId: String, status: MessageStatus) =
        messages.update { all -> all.map { if (it.id == messageId) it.copy(status = status) else it } }

    override suspend fun setState(chatId: String, state: ChatState) =
        chats.update { all -> all[chatId]?.let { all + (chatId to it.copy(state = state)) } ?: all }

    override suspend fun deletePermanently(chatId: String) {
        chats.update { it - chatId }
        messages.update { all -> all.filterNot { it.chatId == chatId } }
    }

    /** Agrega un chat ya armado (para pruebas del historial). */
    fun seed(chat: Chat) = chats.update { it + (chat.id to chat) }
}
