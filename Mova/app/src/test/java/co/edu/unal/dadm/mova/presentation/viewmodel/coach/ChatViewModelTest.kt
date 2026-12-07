package co.edu.unal.dadm.mova.presentation.viewmodel.coach

import co.edu.unal.dadm.mova.domain.model.Chat
import co.edu.unal.dadm.mova.domain.model.CoachErrorKind
import co.edu.unal.dadm.mova.domain.model.CoachEvent
import co.edu.unal.dadm.mova.domain.model.Gym
import co.edu.unal.dadm.mova.domain.model.MessageRole
import co.edu.unal.dadm.mova.domain.model.MessageStatus
import co.edu.unal.dadm.mova.domain.repository.ChatRepository
import co.edu.unal.dadm.mova.domain.usecase.SendMessageUseCase
import co.edu.unal.dadm.mova.testutil.FakeChatRepository
import co.edu.unal.dadm.mova.testutil.MainDispatcherRule
import co.edu.unal.dadm.mova.testutil.ScriptedCoachRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val chats = FakeChatRepository()
    private var tick = 0L
    private val gym = Gym("g1", "Bodytech", "Calle 1", 0.0, 0.0)

    private fun TestScope.vm(coach: ScriptedCoachRepository, chatId: String? = null): ChatViewModel {
        val send = SendMessageUseCase(chats, coach, { "" }, clock = { Instant.ofEpochSecond(++tick) })
        return ChatViewModel(chatId, chats, send, flowOf(listOf(gym))).also { it.state.launchIn(backgroundScope) }
    }

    @Test
    fun `streamingText crece con cada fragmento y se limpia al terminar`() = runTest(mainRule.dispatcher) {
        val coach = ScriptedCoachRepository()
        val vm = vm(coach)
        vm.onEvent(ChatEvent.InputChanged("Hola"))
        vm.onEvent(ChatEvent.Send)

        assertEquals("", vm.state.value.streamingText)
        assertTrue(vm.state.value.isSending)
        assertEquals("", vm.state.value.input)

        coach.channel.send(CoachEvent.TextDelta("Hola"))
        assertEquals("Hola", vm.state.value.streamingText)
        coach.channel.send(CoachEvent.TextDelta(" Ana"))
        assertEquals("Hola Ana", vm.state.value.streamingText)
        coach.channel.send(CoachEvent.Done)

        val s = vm.state.value
        assertNull(s.streamingText)
        assertFalse(s.isSending)
        assertEquals(listOf(MessageRole.USER, MessageRole.ASSISTANT), s.messages.map { it.message.role })
        assertEquals("Hola Ana", s.messages.last().message.text)
        assertEquals("chat-1", s.chatId)
    }

    @Test
    fun `no envia con el campo vacio`() = runTest(mainRule.dispatcher) {
        val coach = ScriptedCoachRepository(listOf(CoachEvent.TextDelta("x"), CoachEvent.Done))
        val vm = vm(coach)
        vm.onEvent(ChatEvent.InputChanged("   "))

        assertFalse(vm.state.value.canSend)
        vm.onEvent(ChatEvent.Send)

        assertEquals(0, coach.calls)
        assertTrue(chats.messages.value.isEmpty())
    }

    @Test
    fun `los chips desaparecen despues del primer mensaje`() = runTest(mainRule.dispatcher) {
        val vm = vm(ScriptedCoachRepository(listOf(CoachEvent.TextDelta("Prueba avena"), CoachEvent.Done)))
        assertEquals(DEFAULT_SUGGESTIONS, vm.state.value.suggestions)

        vm.onEvent(ChatEvent.SuggestionClicked("¿Qué ceno hoy?"))

        assertTrue(vm.state.value.suggestions.isEmpty())
        assertEquals("¿Qué ceno hoy?", chats.messages.value.first().text)
    }

    @Test
    fun `un error deja el mensaje fallido y Retry lo reenvia`() = runTest(mainRule.dispatcher) {
        val coach = ScriptedCoachRepository()
        val vm = vm(coach)
        vm.onEvent(ChatEvent.InputChanged("Hola"))
        vm.onEvent(ChatEvent.Send)
        coach.channel.send(CoachEvent.Error(CoachErrorKind.NETWORK))

        val failed = vm.state.value.messages.single().message
        assertEquals(MessageStatus.FAILED, failed.status)
        assertEquals(CoachErrorKind.NETWORK, vm.state.value.error)

        vm.onEvent(ChatEvent.ErrorShown)
        assertNull(vm.state.value.error)

        vm.onEvent(ChatEvent.Retry(failed.id))
        coach.channel.send(CoachEvent.TextDelta("Hola!"))
        coach.channel.send(CoachEvent.Done)

        val messages = vm.state.value.messages.map { it.message }
        assertEquals(2, messages.size)
        assertEquals(MessageStatus.SENT, messages.first().status)
        assertEquals(MessageRole.ASSISTANT, messages.last().role)
        assertEquals("Hola!", messages.last().text)
        assertEquals("Hola", coach.lastText)
    }

    @Test
    fun `los gymIds del mensaje se resuelven a gimnasios`() = runTest(mainRule.dispatcher) {
        val vm = vm(ScriptedCoachRepository(listOf(CoachEvent.GymSuggestion(listOf(gym)), CoachEvent.TextDelta("Mira"), CoachEvent.Done)))
        vm.onEvent(ChatEvent.InputChanged("Gimnasios cerca"))
        vm.onEvent(ChatEvent.Send)

        assertEquals(listOf(gym), vm.state.value.messages.last().gyms)
    }

    @Test
    fun `el resultado de voz llena el campo sin enviar`() = runTest(mainRule.dispatcher) {
        val coach = ScriptedCoachRepository(listOf(CoachEvent.Done))
        val vm = vm(coach)
        vm.onEvent(ChatEvent.ListeningChanged(true))
        vm.onEvent(ChatEvent.VoiceResult("rutina de piernas"))

        assertEquals("rutina de piernas", vm.state.value.input)
        assertFalse(vm.state.value.isListening)
        assertEquals(0, coach.calls)
    }

    @Test
    fun `no permite enviar dos veces mientras responde`() = runTest(mainRule.dispatcher) {
        val coach = ScriptedCoachRepository()
        val vm = vm(coach)
        vm.onEvent(ChatEvent.InputChanged("Hola"))
        vm.onEvent(ChatEvent.Send)
        vm.onEvent(ChatEvent.InputChanged("Otra"))
        vm.onEvent(ChatEvent.Send)
        vm.onEvent(ChatEvent.SuggestionClicked("¿Qué ceno hoy?"))

        assertEquals(1, coach.calls)
        assertEquals(1, chats.messages.value.count { it.role == MessageRole.USER })

        coach.channel.send(CoachEvent.Done)
    }

    @Test
    fun `una excepcion al crear el chat se reporta como error desconocido`() = runTest(mainRule.dispatcher) {
        val failing = object : ChatRepository by chats {
            override suspend fun createChat(title: String): Chat = throw IllegalStateException("room")
        }
        val send = SendMessageUseCase(failing, ScriptedCoachRepository(), { "" }, clock = { Instant.ofEpochSecond(++tick) })
        val vm = ChatViewModel(null, failing, send, flowOf(listOf(gym))).also { it.state.launchIn(backgroundScope) }
        vm.onEvent(ChatEvent.InputChanged("Hola"))
        vm.onEvent(ChatEvent.Send)

        val s = vm.state.value
        assertEquals(CoachErrorKind.UNKNOWN, s.error)
        assertFalse(s.isSending)
        assertNull(s.streamingText)
    }
}
