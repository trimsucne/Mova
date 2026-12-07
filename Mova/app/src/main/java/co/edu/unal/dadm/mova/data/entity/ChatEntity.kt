package co.edu.unal.dadm.mova.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "chats", indices = [Index("userId")])
data class ChatEntity(
    @PrimaryKey val id: String,
    val title: String,
    /** Nombre del enum ChatState. */
    val state: String,
    val createdAt: Long,
    val updatedAt: Long,
    val lastMessagePreview: String,
    /** Dueño del chat. Vacío en chats creados antes de la versión 2 de la base; ver ChatDao.claimOrphans. */
    @ColumnInfo(defaultValue = "") val userId: String
)
