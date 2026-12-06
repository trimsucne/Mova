package co.edu.unal.dadm.mova.presentation.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import co.edu.unal.dadm.mova.presentation.screen.coach.ChatHistoryRoute
import co.edu.unal.dadm.mova.presentation.screen.coach.ChatRoute
import co.edu.unal.dadm.mova.presentation.screen.coach.CoachIntroRoute

/** Destinos del Coach de IA: intro, chat e historial. */
fun NavGraphBuilder.coachGraph(navController: NavHostController) {
    composable(CoachRoutes.Intro) {
        CoachIntroRoute(
            onStart = {
                navController.navigate(CoachRoutes.chat()) {
                    launchSingleTop = true
                    popUpTo(CoachRoutes.Intro) { inclusive = true }
                }
            },
            onBack = { navController.popBackStack() }
        )
    }
    composable(
        CoachRoutes.Chat,
        arguments = listOf(navArgument("chatId") { type = NavType.StringType; nullable = true; defaultValue = null })
    ) { entry ->
        ChatRoute(
            chatId = entry.arguments?.getString("chatId"),
            onBack = { navController.popBackStack() },
            onOpenHistory = { navController.navigate(CoachRoutes.History) { launchSingleTop = true } },
            onGymClick = { gymId -> navController.navigate(FitnessRoutes.directions(gymId)) }
        )
    }
    composable(CoachRoutes.History) {
        // Abrir un chat desde el historial reemplaza el chat anterior en la pila: Home -> Chat elegido.
        val openChat: (String?) -> Unit = { id ->
            navController.navigate(CoachRoutes.chat(id)) { popUpTo(CoachRoutes.Chat) { inclusive = true } }
        }
        ChatHistoryRoute(
            onBack = { navController.popBackStack() },
            onOpenChat = { openChat(it) },
            onNewChat = { openChat(null) }
        )
    }
}
