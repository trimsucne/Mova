package co.edu.unal.dadm.mova.data.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import co.edu.unal.dadm.mova.data.database.CoachDatabase
import co.edu.unal.dadm.mova.data.entity.ChatEntity
import co.edu.unal.dadm.mova.data.repository.ChatRepositoryImpl
import co.edu.unal.dadm.mova.domain.model.ChatState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Prueba de Room en memoria: requiere dispositivo o emulador. */
@RunWith(AndroidJUnit4::class)
class CoachDatabaseTest {
    private lateinit var db: CoachDatabase
    private var userId = "ana"

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, CoachDatabase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    private fun repository() = ChatRepositoryImpl(db, currentUserId = { userId })

    @Test
    fun cada_usuario_ve_solo_sus_chats() = runBlocking {
        userId = "ana"
        repository().createChat("Chat de Ana")
        userId = "beto"
        repository().createChat("Chat de Beto")

        assertEquals(listOf("Chat de Beto"), repository().observeChats(ChatState.ACTIVE).first().map { it.title })
        userId = "ana"
        assertEquals(listOf("Chat de Ana"), repository().observeChats(ChatState.ACTIVE).first().map { it.title })
    }

    @Test
    fun los_chats_sin_dueno_pasan_al_primer_usuario_que_abre_el_coach() = runBlocking {
        // Chat guardado antes de la migración: userId vacío.
        db.chatDao().upsert(ChatEntity("viejo", "Chat viejo", ChatState.ACTIVE.name, 1, 1, "", userId = ""))

        userId = "ana"
        assertEquals(listOf("Chat viejo"), repository().observeChats(ChatState.ACTIVE).first().map { it.title })
        userId = "beto"
        assertEquals(emptyList<String>(), repository().observeChats(ChatState.ACTIVE).first().map { it.title })
    }
}
