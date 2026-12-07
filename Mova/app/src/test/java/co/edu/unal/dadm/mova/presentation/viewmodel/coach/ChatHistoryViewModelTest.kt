package co.edu.unal.dadm.mova.presentation.viewmodel.coach

import co.edu.unal.dadm.mova.domain.model.Chat
import co.edu.unal.dadm.mova.domain.model.ChatState
import co.edu.unal.dadm.mova.domain.usecase.ArchiveChatUseCase
import co.edu.unal.dadm.mova.testutil.FakeChatRepository
import co.edu.unal.dadm.mova.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ChatHistoryViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val chats = FakeChatRepository().apply {
        seed(Chat("a", "Cena", ChatState.ACTIVE, Instant.EPOCH, Instant.ofEpochSecond(2)))
        seed(Chat("b", "Rutina", ChatState.ACTIVE, Instant.EPOCH, Instant.ofEpochSecond(5)))
        seed(Chat("c", "Viejo", ChatState.ARCHIVED, Instant.EPOCH, Instant.ofEpochSecond(1)))
    }

    private fun TestScope.vm() =
        ChatHistoryViewModel(chats, ArchiveChatUseCase(chats)).also { it.state.launchIn(backgroundScope) }

    @Test
    fun `muestra los activos del mas reciente al mas antiguo`() = runTest(mainRule.dispatcher) {
        assertEquals(listOf("b", "a"), vm().state.value.chats.map { it.id })
    }

    @Test
    fun `cambiar de pestaña filtra por estado`() = runTest(mainRule.dispatcher) {
        val vm = vm()
        vm.onEvent(ChatHistoryEvent.TabSelected(ChatState.ARCHIVED))
        assertEquals(ChatState.ARCHIVED, vm.state.value.selected)
        assertEquals(listOf("c"), vm.state.value.chats.map { it.id })
    }

    @Test
    fun `archivar, restaurar y eliminar mueven el chat de pestaña`() = runTest(mainRule.dispatcher) {
        val vm = vm()
        vm.onEvent(ChatHistoryEvent.Archive("a"))
        assertEquals(listOf("b"), vm.state.value.chats.map { it.id })

        vm.onEvent(ChatHistoryEvent.TabSelected(ChatState.ARCHIVED))
        vm.onEvent(ChatHistoryEvent.Restore("c"))
        assertEquals(listOf("a"), vm.state.value.chats.map { it.id })

        vm.onEvent(ChatHistoryEvent.Delete("a"))
        vm.onEvent(ChatHistoryEvent.TabSelected(ChatState.DELETED))
        assertEquals(listOf("a"), vm.state.value.chats.map { it.id })
    }

    @Test
    fun `eliminar definitivamente pide confirmacion y luego borra`() = runTest(mainRule.dispatcher) {
        val vm = vm()
        vm.onEvent(ChatHistoryEvent.Delete("a"))
        vm.onEvent(ChatHistoryEvent.TabSelected(ChatState.DELETED))

        vm.onEvent(ChatHistoryEvent.RequestDeletePermanently("a"))
        assertEquals("a", vm.state.value.pendingPermanentDelete)
        vm.onEvent(ChatHistoryEvent.DismissDeletePermanently)
        assertNull(vm.state.value.pendingPermanentDelete)
        assertEquals(1, vm.state.value.chats.size)

        vm.onEvent(ChatHistoryEvent.RequestDeletePermanently("a"))
        vm.onEvent(ChatHistoryEvent.ConfirmDeletePermanently)
        assertTrue(vm.state.value.chats.isEmpty())
        assertTrue("a" !in chats.chats.value)
    }
}
