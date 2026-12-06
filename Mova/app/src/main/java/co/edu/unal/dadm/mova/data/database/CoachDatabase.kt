package co.edu.unal.dadm.mova.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import co.edu.unal.dadm.mova.data.dao.ChatDao
import co.edu.unal.dadm.mova.data.dao.ChatMessageDao
import co.edu.unal.dadm.mova.data.entity.ChatEntity
import co.edu.unal.dadm.mova.data.entity.ChatMessageEntity

/** Base Room del Coach de IA (§4.2), separada de las demás para no acoplar módulos. */
@Database(entities = [ChatEntity::class, ChatMessageEntity::class], version = 1, exportSchema = false)
abstract class CoachDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun chatMessageDao(): ChatMessageDao
}
