package co.edu.unal.dadm.mova.data.mapper

import co.edu.unal.dadm.mova.domain.model.Chat
import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.ChatState
import co.edu.unal.dadm.mova.domain.model.MessageRole
import co.edu.unal.dadm.mova.domain.model.MessageStatus
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class ChatMappersTest {
    private val at = Instant.ofEpochMilli(1_765_000_000_000)

    @Test
    fun `chat ida y vuelta`() {
        val chat = Chat("c1", "Cena", ChatState.ARCHIVED, at, at.plusSeconds(60), "Prueba una ensalada")
        val entity = chat.toEntity(userId = "u1")
        assertEquals("ARCHIVED", entity.state)
        assertEquals("u1", entity.userId)
        assertEquals(chat, entity.toDomain())
    }

    @Test
    fun `mensaje con gimnasios ida y vuelta`() {
        val msg = ChatMessage("m1", "c1", MessageRole.ASSISTANT, "Mira estos", MessageStatus.SENT, listOf("g1", "g2"), at)
        val entity = msg.toEntity()
        assertEquals("g1,g2", entity.gymIds)
        assertEquals(msg, entity.toDomain())
    }

    @Test
    fun `mensaje sin gimnasios guarda texto vacio y vuelve como lista vacia`() {
        val msg = ChatMessage("m2", "c1", MessageRole.USER, "Hola", MessageStatus.FAILED, emptyList(), at)
        val entity = msg.toEntity()
        assertEquals("", entity.gymIds)
        assertEquals(msg, entity.toDomain())
    }
}
