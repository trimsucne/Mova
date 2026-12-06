package co.edu.unal.dadm.mova.domain.usecase

import co.edu.unal.dadm.mova.domain.model.ChatMessage
import co.edu.unal.dadm.mova.domain.model.CoachErrorKind
import co.edu.unal.dadm.mova.domain.model.CoachEvent
import co.edu.unal.dadm.mova.domain.model.Gym
import co.edu.unal.dadm.mova.domain.model.MessageRole
import co.edu.unal.dadm.mova.domain.model.MessageStatus
import co.edu.unal.dadm.mova.testutil.FakeChatRepository
import co.edu.unal.dadm.mova.testutil.ScriptedCoachRepository
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SendMessageUseCaseTest {
    private val chats = FakeChatRepository()
    private var tick = 0L
    private var ids = 0

    private fun useCase(coach: ScriptedCoachRepository) = SendMessageUseCase(
        chatRepository = chats,
        coachRepository = coach,
        buildContext = { "CTX" },
        clock = { Instant.ofEpochSecond(++tick) },
        newId = { "m${++ids}" }
    )

    @Test
    fun `guarda el mensaje del usuario y una sola respuesta con el texto completo`() = runTest {
        val coach = ScriptedCoachRepository(listOf(CoachEvent.TextDelta("Hola"), CoachEvent.TextDelta(" mundo"), CoachEvent.Done))
        val send = useCase(coach)
        val chat = send.startChat("¿Qué ceno hoy?")

        val events = send(chat.id, "¿Qué ceno hoy?").toList()

        assertEquals(3, events.size)
        val saved = chats.messages.value
        assertEquals(listOf(MessageRole.USER, MessageRole.ASSISTANT), saved.map { it.role })
        assertEquals("Hola mundo", saved[1].text)
        assertEquals("CTX", coach.lastContext)
        assertEquals("¿Qué ceno hoy?", coach.lastText)
    }

    @Test
    fun `guarda los gymIds de la sugerencia en la respuesta`() = runTest {
        val gyms = listOf(Gym("g1", "Bodytech", "Calle 1", 0.0, 0.0), Gym("g2", "Smart Fit", "Calle 2", 0.0, 0.0))
        val coach = ScriptedCoachRepository(listOf(CoachEvent.GymSuggestion(gyms), CoachEvent.TextDelta("Mira estos"), CoachEvent.Done))
        val send = useCase(coach)
        val chat = send.startChat("Gimnasios cerca")

        send(chat.id, "Gimnasios cerca").toList()

        assertEquals(listOf("g1", "g2"), chats.messages.value.last().gymIds)
    }

    @Test
    fun `ante un error marca el mensaje del usuario como fallido y no guarda respuesta`() = runTest {
        val coach = ScriptedCoachRepository(listOf(CoachEvent.TextDelta("Ho"), CoachEvent.Error(CoachErrorKind.NETWORK)))
        val send = useCase(coach)
        val chat = send.startChat("Hola")

        send(chat.id, "Hola").toList()

        val saved = chats.messages.value
        assertEquals(1, saved.size)
        assertEquals(MessageStatus.FAILED, saved[0].status)
    }

    @Test
    fun `una respuesta vacia cuenta como error`() = runTest {
        val coach = ScriptedCoachRepository(listOf(CoachEvent.Done))
        val send = useCase(coach)
        val chat = send.startChat("Hola")

        val events = send(chat.id, "Hola").toList()

        assertEquals(CoachEvent.Error(CoachErrorKind.UNKNOWN), events.last())
        assertEquals(MessageStatus.FAILED, chats.messages.value.single().status)
    }

    @Test
    fun `envia al modelo solo los ultimos 20 mensajes sin el actual ni los fallidos`() = runTest {
        val coach = ScriptedCoachRepository(listOf(CoachEvent.TextDelta("ok"), CoachEvent.Done))
        val send = useCase(coach)
        val chat = send.startChat("Hola")
        repeat(25) { i ->
            chats.addMessage(ChatMessage("old$i", chat.id, MessageRole.USER, "m$i", createdAt = Instant.ofEpochSecond(++tick)))
        }
        chats.addMessage(ChatMessage("bad", chat.id, MessageRole.USER, "falló", MessageStatus.FAILED, createdAt = Instant.ofEpochSecond(++tick)))

        send(chat.id, "nuevo").toList()

        assertEquals(SendMessageUseCase.HISTORY_LIMIT, coach.lastHistory.size)
        assertEquals("m24", coach.lastHistory.last().text)
        assertTrue(coach.lastHistory.none { it.text == "nuevo" || it.status == MessageStatus.FAILED })
    }

    @Test
    fun `reintentar reusa el mensaje fallido y lo pasa a SENT`() = runTest {
        val failing = useCase(ScriptedCoachRepository(listOf(CoachEvent.Error(CoachErrorKind.NETWORK))))
        val chat = failing.startChat("Hola")
        failing(chat.id, "Hola").toList()
        val failedId = chats.messages.value.single().id

        useCase(ScriptedCoachRepository(listOf(CoachEvent.TextDelta("Hola!"), CoachEvent.Done)))(chat.id, "Hola", failedId).toList()

        val saved = chats.messages.value
        assertEquals(2, saved.size)
        assertEquals(MessageStatus.SENT, saved.first { it.id == failedId }.status)
        assertEquals("Hola!", saved.last().text)
    }

    @Test
    fun `una respuesta solo con gimnasios se guarda con el texto de respaldo`() = runTest {
        val gyms = listOf(Gym("g1", "Bodytech", "Calle 1", 0.0, 0.0))
        val send = useCase(ScriptedCoachRepository(listOf(CoachEvent.GymSuggestion(gyms), CoachEvent.Done)))
        val chat = send.startChat("Gimnasios cerca")

        send(chat.id, "Gimnasios cerca").toList()

        val reply = chats.messages.value.last()
        assertEquals(MessageRole.ASSISTANT, reply.role)
        assertEquals(SendMessageUseCase.GYMS_FALLBACK_TEXT, reply.text)
        assertEquals(listOf("g1"), reply.gymIds)
    }

    @Test
    fun `un mensaje en blanco ya guardado nunca llega al historial del modelo`() = runTest {
        val coach = ScriptedCoachRepository(listOf(CoachEvent.TextDelta("ok"), CoachEvent.Done))
        val send = useCase(coach)
        val chat = send.startChat("Hola")
        chats.addMessage(ChatMessage("blank", chat.id, MessageRole.ASSISTANT, "", createdAt = Instant.ofEpochSecond(++tick)))

        send(chat.id, "nuevo").toList()

        assertTrue(coach.lastHistory.none { it.text.isBlank() })
    }

    @Test
    fun `el titulo se trunca a 40 caracteres con puntos suspensivos`() {
        assertEquals("Corto", SendMessageUseCase.titleFrom("  Corto  "))
        val long = "a".repeat(50)
        assertEquals("a".repeat(40) + "…", SendMessageUseCase.titleFrom(long))
    }
}
