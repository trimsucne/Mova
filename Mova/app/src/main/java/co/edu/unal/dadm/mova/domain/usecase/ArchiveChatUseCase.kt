package co.edu.unal.dadm.mova.domain.usecase

import co.edu.unal.dadm.mova.domain.model.ChatState
import co.edu.unal.dadm.mova.domain.repository.ChatRepository

/** Acciones del historial (§7.3). Eliminar es soft delete; solo [deletePermanently] borra los datos. */
class ArchiveChatUseCase(private val chatRepository: ChatRepository) {
    suspend fun archive(chatId: String) = chatRepository.setState(chatId, ChatState.ARCHIVED)
    suspend fun restore(chatId: String) = chatRepository.setState(chatId, ChatState.ACTIVE)
    suspend fun delete(chatId: String) = chatRepository.setState(chatId, ChatState.DELETED)
    suspend fun deletePermanently(chatId: String) = chatRepository.deletePermanently(chatId)
}
