package co.edu.unal.dadm.mova.presentation.viewmodel.coach

sealed interface CoachIntroEvent {
    data object Start : CoachIntroEvent
    data object Back : CoachIntroEvent
}
