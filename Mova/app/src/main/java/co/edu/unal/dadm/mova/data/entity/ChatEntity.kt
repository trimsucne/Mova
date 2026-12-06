package co.edu.unal.dadm.mova.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey val id: String,
    val title: String,
    /** Nombre del enum ChatState. */
    val state: String,
    val createdAt: Long,
    val updatedAt: Long,
    val lastMessagePreview: String
)
