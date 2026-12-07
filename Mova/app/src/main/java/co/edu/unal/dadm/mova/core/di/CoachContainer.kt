package co.edu.unal.dadm.mova.core.di

import android.content.Context
import androidx.room.Room
import co.edu.unal.dadm.mova.data.database.CoachDatabase
import co.edu.unal.dadm.mova.data.preferences.CoachPreferencesImpl
import co.edu.unal.dadm.mova.data.remote.FakeCoachRepository
import co.edu.unal.dadm.mova.data.remote.FirebaseCoachRepository
import co.edu.unal.dadm.mova.data.repository.ChatRepositoryImpl
import co.edu.unal.dadm.mova.domain.repository.ChatRepository
import co.edu.unal.dadm.mova.domain.repository.CoachPreferencesRepository
import co.edu.unal.dadm.mova.domain.repository.CoachRepository
import co.edu.unal.dadm.mova.domain.usecase.ArchiveChatUseCase
import co.edu.unal.dadm.mova.domain.usecase.BuildCoachContextUseCase
import co.edu.unal.dadm.mova.domain.usecase.SendMessageUseCase

/** DI manual del Coach de IA (el proyecto no usa Hilt). Se inicializa en MovaApp, después de FitnessContainer. */
object CoachContainer {
    /** true: respuestas simuladas sin red (demo). Debe fijarse antes del primer uso de [coachRepository]. */
    var useFakeCoach: Boolean = false

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private val nutrition by lazy { NutritionContainer.get(appContext) }

    val database: CoachDatabase by lazy {
        Room.databaseBuilder(appContext, CoachDatabase::class.java, "coach.db")
            .addMigrations(CoachDatabase.MIGRATION_1_2)
            .build()
    }
    val chatRepository: ChatRepository by lazy { ChatRepositoryImpl(database, nutrition.currentUserId) }
    val coachRepository: CoachRepository by lazy {
        if (useFakeCoach) FakeCoachRepository(FitnessContainer.placesRepository)
        else FirebaseCoachRepository(FitnessContainer.placesRepository)
    }
    val preferences: CoachPreferencesRepository by lazy { CoachPreferencesImpl(appContext) }

    private val buildContext by lazy {
        BuildCoachContextUseCase(
            nutrition.profileRepository,
            nutrition.mealRepository,
            FitnessContainer.activityRepository,
            nutrition.currentUserId
        )
    }
    val sendMessage by lazy { SendMessageUseCase(chatRepository, coachRepository, { buildContext() }) }
    val archiveChat by lazy { ArchiveChatUseCase(chatRepository) }
}
