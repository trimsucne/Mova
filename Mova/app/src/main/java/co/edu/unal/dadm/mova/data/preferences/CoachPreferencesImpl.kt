package co.edu.unal.dadm.mova.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import co.edu.unal.dadm.mova.domain.repository.CoachPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.coachDataStore by preferencesDataStore("coach_preferences")

class CoachPreferencesImpl(context: Context) : CoachPreferencesRepository {
    private val dataStore = context.applicationContext.coachDataStore

    override val introSeen: Flow<Boolean> = dataStore.data.map { it[INTRO_SEEN] ?: false }

    override suspend fun markIntroSeen() {
        dataStore.edit { it[INTRO_SEEN] = true }
    }

    private companion object {
        val INTRO_SEEN = booleanPreferencesKey("coach_intro_seen")
    }
}
