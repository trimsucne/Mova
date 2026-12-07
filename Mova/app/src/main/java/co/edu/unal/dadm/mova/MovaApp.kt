package co.edu.unal.dadm.mova

import android.app.Application
import co.edu.unal.dadm.mova.core.di.CoachContainer
import co.edu.unal.dadm.mova.core.di.FitnessContainer
import co.edu.unal.dadm.mova.core.di.NutritionContainer
import co.edu.unal.dadm.mova.core.appcheck.AppCheckSetup
import com.google.firebase.FirebaseApp

class MovaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        AppCheckSetup.install()
        FitnessContainer.init(this)
        CoachContainer.init(this)
        NutritionContainer.get(this).syncCoordinator.start()
    }
}
