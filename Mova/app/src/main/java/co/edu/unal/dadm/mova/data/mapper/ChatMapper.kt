package co.edu.unal.dadm.mova.data.mapper

import co.edu.unal.dadm.mova.data.entity.ChatEntity
import co.edu.unal.dadm.mova.domain.model.Chat
import co.edu.unal.dadm.mova.domain.model.ChatState
import java.time.Instant

fun ChatEntity.toDomain() = Chat(
    id = id,
    title = title,
    state = ChatState.valueOf(state),
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    lastMessagePreview = lastMessagePreview
)

fun Chat.toEntity(userId: String) = ChatEntity(
    id = id,
    title = title,
    state = state.name,
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
    lastMessagePreview = lastMessagePreview,
    userId = userId
)
