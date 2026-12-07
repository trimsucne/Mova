package co.edu.unal.dadm.mova.data.repository

import androidx.room.withTransaction
import co.edu.unal.dadm.mova.data.database.CoachDatabase
import co.edu.unal.dadm.mova.data.mapper.toDomain
import co.edu.unal.dadm.mova.data.mapper.toEntity
import co.edu.unal.dadm.mova.domain.model.Chat
import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.ChatState
import co.edu.unal.dadm.mova.domain.model.MessageStatus
import co.edu.unal.dadm.mova.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID

class ChatRepositoryImpl(
    private val db: CoachDatabase,
    /** Usuario con sesión: el historial y los chats nuevos son suyos. */
    private val currentUserId: () -> String,
    private val clock: () -> Instant = Instant::now,
    private val newId: () -> String = { UUID.randomUUID().toString() }
) : ChatRepository {
    private val chatDao = db.chatDao()
    private val messageDao = db.chatMessageDao()

    override fun observeChats(state: ChatState): Flow<List<Chat>> = flow {
        val userId = currentUserId()
        chatDao.claimOrphans(userId)
        emitAll(chatDao.observeByState(userId, state.name).map { list -> list.map { it.toDomain() } })
    }

    override fun observeMessages(chatId: String): Flow<List<ChatMessage>> =
        messageDao.observeByChat(chatId).map { list -> list.map { it.toDomain() } }

    override suspend fun createChat(title: String): Chat {
        val now = clock()
        val chat = Chat(newId(), title, ChatState.ACTIVE, now, now)
        val userId = currentUserId()
        chatDao.claimOrphans(userId)
        chatDao.upsert(chat.toEntity(userId))
        return chat
    }

    override suspend fun addMessage(message: ChatMessage) = db.withTransaction {
        messageDao.insert(message.toEntity())
        chatDao.touch(message.chatId, message.createdAt.toEpochMilli(), message.text.take(PREVIEW_LENGTH))
    }

    override suspend fun recentMessages(chatId: String, limit: Int): List<ChatMessage> =
        messageDao.lastN(chatId, limit).map { it.toDomain() }

    override suspend fun setMessageStatus(messageId: String, status: MessageStatus) =
        messageDao.updateStatus(messageId, status.name)

    override suspend fun setState(chatId: String, state: ChatState) = chatDao.updateState(chatId, state.name)

    /** Los mensajes se borran en cascada (ForeignKey.CASCADE). */
    override suspend fun deletePermanently(chatId: String) = chatDao.delete(chatId)

    private companion object {
        const val PREVIEW_LENGTH = 80
    }
}
