package co.edu.unal.dadm.mova.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import co.edu.unal.dadm.mova.data.entity.ChatEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chats WHERE userId = :userId AND state = :state ORDER BY updatedAt DESC")
    fun observeByState(userId: String, state: String): Flow<List<ChatEntity>>

    /** Asigna a [userId] los chats sin dueño (anteriores a la versión 2 de la base). */
    @Query("UPDATE chats SET userId = :userId WHERE userId = ''")
    suspend fun claimOrphans(userId: String)

    @Upsert
    suspend fun upsert(chat: ChatEntity)

    @Query("UPDATE chats SET state = :state WHERE id = :id")
    suspend fun updateState(id: String, state: String)

    @Query("UPDATE chats SET updatedAt = :updatedAt, lastMessagePreview = :preview WHERE id = :id")
    suspend fun touch(id: String, updatedAt: Long, preview: String)

    @Query("DELETE FROM chats WHERE id = :id")
    suspend fun delete(id: String)
}
