package co.edu.unal.dadm.mova.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import co.edu.unal.dadm.mova.data.entity.ChatMessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE chatId = :chatId ORDER BY createdAt ASC")
    fun observeByChat(chatId: String): Flow<List<ChatMessageEntity>>

    @Query(
        "SELECT * FROM (SELECT * FROM chat_messages WHERE chatId = :chatId ORDER BY createdAt DESC LIMIT :limit) " +
            "ORDER BY createdAt ASC"
    )
    suspend fun lastN(chatId: String, limit: Int): List<ChatMessageEntity>

    @Insert
    suspend fun insert(message: ChatMessageEntity)

    @Query("UPDATE chat_messages SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)
}
