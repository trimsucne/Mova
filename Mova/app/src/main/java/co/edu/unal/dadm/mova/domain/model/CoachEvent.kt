package co.edu.unal.dadm.mova.domain.model

/** Lo que emite el coach mientras responde. El stream termina después de [Done] o [Error]. */
sealed interface CoachEvent {
    data class TextDelta(val text: String) : CoachEvent
    data class GymSuggestion(val gyms: List<Gym>) : CoachEvent
    data object Done : CoachEvent
    data class Error(val kind: CoachErrorKind) : CoachEvent
}

enum class CoachErrorKind { NETWORK, BLOCKED, QUOTA, UNKNOWN }
