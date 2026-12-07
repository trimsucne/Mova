package co.edu.unal.dadm.mova.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import co.edu.unal.dadm.mova.core.di.CoachContainer
import co.edu.unal.dadm.mova.core.di.NutritionContainer
import co.edu.unal.dadm.mova.data.preferences.UserPreferencesImpl
import co.edu.unal.dadm.mova.data.repository.ProfileRepositoryImpl
import co.edu.unal.dadm.mova.domain.repository.AssessmentRepository
import co.edu.unal.dadm.mova.domain.repository.AuthRepository
import co.edu.unal.dadm.mova.domain.model.StartDestination
import co.edu.unal.dadm.mova.domain.usecase.ResolveStartDestinationUseCase
import co.edu.unal.dadm.mova.presentation.screen.auth.ResetMethodScreen
import co.edu.unal.dadm.mova.presentation.screen.auth.ResetPasswordScreen
import co.edu.unal.dadm.mova.presentation.screen.auth.ResetSentScreen
import co.edu.unal.dadm.mova.presentation.screen.auth.SignInScreen
import co.edu.unal.dadm.mova.presentation.screen.auth.SignUpScreen
import co.edu.unal.dadm.mova.presentation.screen.auth.WelcomeScreen
import co.edu.unal.dadm.mova.presentation.screen.home.HomeScreenRoute
import co.edu.unal.dadm.mova.presentation.screen.home.NotificationsScreenRoute
import co.edu.unal.dadm.mova.presentation.screen.onboarding.AssessmentScreen
import co.edu.unal.dadm.mova.presentation.screen.onboarding.AvatarStep
import co.edu.unal.dadm.mova.presentation.screen.onboarding.IntroPagerScreen
import co.edu.unal.dadm.mova.presentation.screen.profile.AccountSettingsScreen
import co.edu.unal.dadm.mova.presentation.screen.profile.CoachContactScreen
import co.edu.unal.dadm.mova.presentation.screen.profile.LinkedDevicesScreen
import co.edu.unal.dadm.mova.presentation.screen.profile.MainSecurityScreen
import co.edu.unal.dadm.mova.presentation.screen.profile.NotificationSettingsScreen
import co.edu.unal.dadm.mova.presentation.screen.profile.PersonalInfoScreen
import co.edu.unal.dadm.mova.presentation.screen.profile.PremiumScreen
import co.edu.unal.dadm.mova.presentation.screen.profile.ProfileScreen
import co.edu.unal.dadm.mova.presentation.screen.progress.UpliftScoreScreenRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun MovaNavHost(authRepository: AuthRepository, assessmentRepository: AssessmentRepository) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profileRepository = ProfileRepositoryImpl(context)
    val preferencesRepository = remember(context) { UserPreferencesImpl(context) }
    val nutritionContainer = remember(context) { NutritionContainer.get(context) }
    val resolveStart = remember(preferencesRepository, assessmentRepository) {
        ResolveStartDestinationUseCase(preferencesRepository, assessmentRepository)
    }

    // La intro del coach se muestra solo hasta que el usuario pulsa «Empezar» (spec coach §3).
    val openCoach: () -> Unit = {
        scope.launch {
            val seen = CoachContainer.preferences.introSeen.first()
            navController.navigate(if (seen) CoachRoutes.chat() else CoachRoutes.Intro) { launchSingleTop = true }
        }
    }

    // La ruta inicial se decide una sola vez y antes de dibujar el NavHost: la marca local de
    // onboarding puede faltar y entonces hay que preguntarle a Firestore (ver ResolveStartDestinationUseCase).
    var startDestination by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        startDestination = resolveStart(authRepository.currentUser.value?.id).toRoute()
    }
    val start = startDestination ?: return

    NavHost(navController = navController, startDestination = start) {
        composable(Routes.Welcome) {
            WelcomeScreen(
                onGetStarted = { navController.navigate(Routes.SignUp) },
                onSignIn = { navController.navigate(Routes.SignIn) }
            )
        }
        composable(Routes.SignIn) {
            SignInScreen(
                repository = authRepository,
                onBack = { navController.popBackStack() },
                onSignUp = { navController.navigate(Routes.SignUp) },
                onForgotPassword = { navController.navigate(Routes.ResetMethod) },
                onAuthenticated = {
                    scope.launch {
                        // El listener de Firebase puede emitir el usuario un instante después del login.
                        val userId = withTimeoutOrNull(5_000) { authRepository.currentUser.filterNotNull().first() }?.id
                        val dest = resolveStart(userId).toRoute()
                        navController.navigate(dest) { popUpTo(navController.graph.id) { inclusive = true } }
                    }
                }
            )
        }
        composable(Routes.ResetMethod) {
            ResetMethodScreen(
                onEmailSelected = { navController.navigate(Routes.ResetPassword) },
                onGoogleSelected = { navController.navigate(Routes.ResetPassword) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SignUp) {
            SignUpScreen(
                repository = authRepository,
                onBack = { navController.popBackStack() },
                onSignIn = { navController.navigate(Routes.SignIn) },
                onAuthenticated = {
                    navController.navigate(Routes.Onboarding) { popUpTo(navController.graph.id) { inclusive = true } }
                }
            )
        }
        composable(Routes.ResetPassword) {
            ResetPasswordScreen(
                repository = authRepository,
                onBack = { navController.popBackStack() },
                onSent = { navController.navigate(Routes.ResetSent) }
            )
        }
        composable(Routes.ResetSent) {
            ResetSentScreen(onBackToSignIn = {
                navController.navigate(Routes.SignIn) {
                    popUpTo(Routes.Welcome)
                }
            })
        }
        composable(Routes.Onboarding) {
            IntroPagerScreen(onFinished = { navController.navigate(Routes.Assessment) })
        }
        composable(Routes.Assessment) {
            AssessmentScreen(
                authRepository = authRepository,
                assessmentRepository = assessmentRepository,
                onComplete = {
                    scope.launch {
                        preferencesRepository.setOnboardingCompleted(true)
                    }
                    navController.navigate(Routes.Main) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }
        composable(Routes.Main) {
            val userId = authRepository.currentUser.value?.id ?: "demo_user_id"
            HomeScreenRoute(
                userId = userId,
                onNavigateToNotifications = { navController.navigate(Routes.Notifications) },
                onNavigateToSearch = { query -> navController.navigate(Routes.search(query)) },
                onNavigateToScore = { navController.navigate(Routes.UpliftScore) },
                onNavigateToProfile = { navController.navigate(Routes.Profile) },
                onNavigateToCalories = { navController.navigate(Routes.NutritionIntake) },
                onNavigateToMeals = { navController.navigate(Routes.nutritionMyMeals()) },
                onNavigateToWorkout = { workoutId -> navController.navigate(FitnessRoutes.workoutDetail(workoutId)) },
                onNavigateToWorkouts = { navController.navigate(FitnessRoutes.Hub) },
                onNavigateToActivities = { navController.navigate(FitnessRoutes.ActivityStatus) },
                onNavigateToTab = { route ->
                    when (route) {
                        "profile" -> navController.navigate(Routes.Profile)
                        "uplift_score" -> navController.navigate(Routes.UpliftScore)
                        "notifications" -> navController.navigate(Routes.Notifications)
                    }
                },
                onNavigateToCoach = openCoach
            )
        }
        composable(Routes.Notifications) {
            val userId = authRepository.currentUser.value?.id ?: "demo_user_id"
            NotificationsScreenRoute(
                userId = userId,
                onNavigateTab = { route ->
                    when (route) {
                        "home" -> navController.navigate(Routes.Main)
                        "uplift_score" -> navController.navigate(Routes.UpliftScore)
                        "profile" -> navController.navigate(Routes.Profile)
                    }
                }
            )
        }
        composable(Routes.UpliftScore) {
            val userId = authRepository.currentUser.value?.id ?: "demo_user_id"
            UpliftScoreScreenRoute(
                userId = userId,
                onNavigateTab = { route ->
                    when (route) {
                        "home" -> navController.navigate(Routes.Main)
                        "profile" -> navController.navigate(Routes.Profile)
                        "notifications" -> navController.navigate(Routes.Notifications)
                    }
                }
            )
        }
        composable(Routes.Profile) {
            val userId = authRepository.currentUser.value?.id ?: "demo_user_id"
            ProfileScreen(
                repository = profileRepository,
                userId = userId,
                onSettings = { navController.navigate(Routes.Settings) },
                onAvatarPicker = { navController.navigate(Routes.AvatarPicker) },
                onSignOut = {
                    authRepository.signOut()
                    // La marca de onboarding es del teléfono, no de la cuenta: la siguiente cuenta se
                    // resuelve de nuevo contra Firestore al iniciar sesión.
                    scope.launch { preferencesRepository.setOnboardingCompleted(false) }
                    navController.navigate(Routes.Welcome) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
                onNavigateTab = { route ->
                    when (route) {
                        "home" -> navController.navigate(Routes.Main)
                        "uplift_score" -> navController.navigate(Routes.UpliftScore)
                        "notifications" -> navController.navigate(Routes.Notifications)
                    }
                },
                onPremiumFeature = { navController.navigate(Routes.Premium) }
            )
        }
        composable(Routes.AvatarPicker) {
            val userId = authRepository.currentUser.value?.id ?: "demo_user_id"
            AvatarStep(
                selected = "avatar_2",
                onSelected = { chosenAvatar ->
                    CoroutineScope(Dispatchers.IO).launch {
                        if (chosenAvatar.startsWith("content://")) {
                            val uri = android.net.Uri.parse(chosenAvatar)
                            val savedPath = profileRepository.saveAvatar(uri, "image/jpeg")
                            profileRepository.update(userId, mapOf("avatarPath" to savedPath))
                        } else {
                            profileRepository.update(userId, mapOf("avatarPath" to chosenAvatar))
                        }
                    }
                    navController.popBackStack()
                },
                onContinue = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.Settings) {
            AccountSettingsScreen(
                repository = preferencesRepository,
                onBack = { navController.popBackStack() },
                onNotifications = { navController.navigate(Routes.SettingsNotifications) },
                onPersonalInfo = { navController.navigate(Routes.SettingsPersonalInfo) },
                onCoachContact = { navController.navigate(Routes.SettingsCoachContact) },
                onLinkedDevices = { navController.navigate(Routes.SettingsLinkedDevices) },
                onMainSecurity = { navController.navigate(Routes.SettingsMainSecurity) }
            )
        }
        composable(Routes.SettingsNotifications) {
            NotificationSettingsScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SettingsPersonalInfo) {
            val userId = authRepository.currentUser.value?.id ?: "demo_user_id"
            PersonalInfoScreen(
                repository = profileRepository,
                userId = userId,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.SettingsCoachContact) {
            CoachContactScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SettingsLinkedDevices) {
            LinkedDevicesScreen(onBack = { navController.popBackStack() })
        }
        composable(Routes.SettingsMainSecurity) {
            MainSecurityScreen(repository = authRepository, onBack = { navController.popBackStack() })
        }
        composable(Routes.Premium) {
            PremiumScreen(
                onPurchase = { },
                onBack = { navController.popBackStack() }
            )
        }

        // Module sub-graphs
        fitnessGraph(navController)
        nutritionGraph(navController, nutritionContainer)
        searchGraph(navController)
        coachGraph(navController)
    }
}

private fun StartDestination.toRoute(): String = when (this) {
    StartDestination.WELCOME -> Routes.Welcome
    StartDestination.ONBOARDING -> Routes.Onboarding
    StartDestination.HOME -> Routes.Main
}
