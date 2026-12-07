package co.edu.unal.dadm.mova.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import co.edu.unal.dadm.mova.data.dao.ChatDao
import co.edu.unal.dadm.mova.data.dao.ChatMessageDao
import co.edu.unal.dadm.mova.data.entity.ChatEntity
import co.edu.unal.dadm.mova.data.entity.ChatMessageEntity

/** Base Room del Coach de IA (§4.2), separada de las demás para no acoplar módulos. */
@Database(entities = [ChatEntity::class, ChatMessageEntity::class], version = 2, exportSchema = false)
abstract class CoachDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        /** v2: cada chat guarda su dueño. Los chats existentes quedan sin dueño hasta que alguien los reclama. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chats ADD COLUMN userId TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_chats_userId ON chats(userId)")
            }
        }
    }
}
