package co.edu.unal.dadm.mova.data.mapper

import co.edu.unal.dadm.mova.data.entity.ChatMessageEntity
import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.MessageRole
import co.edu.unal.dadm.mova.domain.model.MessageStatus
import java.time.Instant

fun ChatMessageEntity.toDomain() = ChatMessage(
    id = id,
    chatId = chatId,
    role = MessageRole.valueOf(role),
    text = text,
    status = MessageStatus.valueOf(status),
    gymIds = if (gymIds.isBlank()) emptyList() else gymIds.split(","),
    createdAt = Instant.ofEpochMilli(createdAt)
)

fun ChatMessage.toEntity() = ChatMessageEntity(
    id = id,
    chatId = chatId,
    role = role.name,
    text = text,
    status = status.name,
    gymIds = gymIds.joinToString(","),
    createdAt = createdAt.toEpochMilli()
)
