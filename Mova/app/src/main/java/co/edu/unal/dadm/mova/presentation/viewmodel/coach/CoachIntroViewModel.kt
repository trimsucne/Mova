package co.edu.unal.dadm.mova.presentation.viewmodel.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.unal.dadm.mova.domain.repository.CoachPreferencesRepository
import kotlinx.coroutines.launch

class CoachIntroViewModel(private val preferences: CoachPreferencesRepository) : ViewModel() {
    /** Guarda que la intro ya se vio (§3) y luego llama a [onDone]. */
    fun start(onDone: () -> Unit) {
        viewModelScope.launch {
            preferences.markIntroSeen()
            onDone()
        }
    }
}
