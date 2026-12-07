package co.edu.unal.dadm.mova.domain.repository

import co.edu.unal.dadm.mova.domain.model.Chat
import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.ChatState
import co.edu.unal.dadm.mova.domain.model.MessageStatus
import kotlinx.coroutines.flow.Flow

/** Historial local de conversaciones (Room, §4.2). */
interface ChatRepository {
    /** Chats en [state], del más reciente al más antiguo. */
    fun observeChats(state: ChatState): Flow<List<Chat>>
    /** Mensajes del chat, del más antiguo al más reciente. */
    fun observeMessages(chatId: String): Flow<List<ChatMessage>>
    suspend fun createChat(title: String): Chat
    /** Guarda el mensaje y actualiza `updatedAt` y `lastMessagePreview` del chat. */
    suspend fun addMessage(message: ChatMessage)
    /** Los últimos [limit] mensajes del chat, del más antiguo al más reciente. */
    suspend fun recentMessages(chatId: String, limit: Int): List<ChatMessage>
    suspend fun setMessageStatus(messageId: String, status: MessageStatus)
    suspend fun setState(chatId: String, state: ChatState)
    /** Borra el chat y sus mensajes. */
    suspend fun deletePermanently(chatId: String)
}
