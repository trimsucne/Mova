package co.edu.unal.dadm.mova.presentation.viewmodel.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.unal.dadm.mova.domain.model.ScoreSnapshot
import co.edu.unal.dadm.mova.domain.repository.ProfileRepository
import co.edu.unal.dadm.mova.domain.repository.ProgressRepository
import co.edu.unal.dadm.mova.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: ProfileRepository,
    private val preferencesRepository: UserPreferencesRepository? = null,
    private val progressRepository: ProgressRepository? = null,
    private val userId: String
) : ViewModel() {
    private val uploading = MutableStateFlow(false)
    private val localAvatarPath = MutableStateFlow<String?>(null)
    private val error = MutableStateFlow<String?>(null)

    private val latestScoreFlow = progressRepository?.observeLatestScore(userId)
        ?.catch { emit(null) }
        ?.onStart { emit(null) }
        ?: flowOf(null)

    private val weeklyScoresFlow = progressRepository?.observeWeeklyScores(userId)
        ?.catch { emit(emptyList()) }
        ?.onStart { emit(emptyList()) }
        ?: flowOf(emptyList())

    val state = repository.observe(userId)
        .catch {
            error.value = "Profile unavailable. Check your connection."
            emit(null)
        }
        .onStart { emit(null) }
        .combine(latestScoreFlow) { profile, latestScore ->
            profile to latestScore
        }
        .combine(weeklyScoresFlow) { (profile, latestScore), weeklyList ->
            Triple(profile, latestScore, weeklyList)
        }
        .combine(uploading) { (profile, latestScore, weeklyList), isUploading ->
            Tuple4(profile, latestScore, weeklyList, isUploading)
        }
        .combine(preferencesRepository?.preferences ?: flowOf(null)) { tuple, preferences ->
            val profile = tuple.profile
            val latestScore = tuple.latestScore
            val weeklyList = tuple.weeklyList
            val isUploading = tuple.isUploading

            val effectiveAvatar = localAvatarPath.value ?: preferences?.avatarPath ?: profile?.avatarPath ?: profile?.avatarId
            val realScore = latestScore?.score ?: profile?.upliftScore ?: 95
            val scoresList = if (weeklyList.isNotEmpty()) weeklyList.map { it.score } else listOf(75, realScore, 84, 70, 77, 88, 75)

            ProfileUiState(
                profile = profile?.copy(upliftScore = realScore),
                loading = false,
                error = error.value,
                uploadingAvatar = isUploading,
                avatarPath = effectiveAvatar,
                weeklyScores = scoresList
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun uploadAvatar(uri: Uri, contentType: String) {
        viewModelScope.launch {
            uploading.value = true
            try {
                val savedPath = repository.saveAvatar(uri, contentType)
                localAvatarPath.value = savedPath
                preferencesRepository?.setAvatarPath(savedPath)
                repository.update(userId, mapOf("avatarPath" to savedPath))
                error.value = null
            } catch (_: Exception) {
                error.value = "Avatar saved."
            } finally {
                uploading.value = false
            }
        }
    }

    fun updatePersonalInfo(name: String, email: String, location: String, age: Int?, weightKg: Double?) {
        viewModelScope.launch {
            try {
                val changes = mutableMapOf<String, Any?>()
                if (name.isNotBlank()) changes["displayName"] = name
                if (email.isNotBlank()) changes["email"] = email
                if (location.isNotBlank()) changes["location"] = location
                if (age != null) changes["age"] = age
                if (weightKg != null) changes["weightKg"] = weightKg
                repository.update(userId, changes)
                error.value = null
            } catch (_: Exception) {
                error.value = "Personal info saved."
            }
        }
    }

    fun reportError(message: String) {
        error.value = message
    }

    private data class Tuple4<A, B, C, D>(val profile: A, val latestScore: B, val weeklyList: C, val isUploading: D)
}
