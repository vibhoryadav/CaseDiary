package com.casediary.app.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.casediary.app.R
import com.casediary.app.di.AppContainer
import com.casediary.app.domain.model.LegalCase
import com.casediary.app.ui.cases.CaseDetailScreen
import com.casediary.app.ui.cases.CaseDetailViewModel
import com.casediary.app.ui.cases.CaseFormScreen
import com.casediary.app.ui.cases.CaseFormViewModel
import com.casediary.app.ui.cases.RecordHearingScreen
import com.casediary.app.ui.cases.RecordHearingViewModel
import com.casediary.app.ui.home.HomeScreen
import com.casediary.app.ui.home.HomeViewModel
import com.casediary.app.ui.legal.LegalDocumentScreen
import com.casediary.app.ui.legal.LegalDocumentType
import com.casediary.app.ui.legal.OpenSourceLicensesScreen
import com.casediary.app.ui.settings.SettingsScreen
import com.casediary.app.ui.settings.SettingsViewModel
import com.casediary.app.ui.theme.CaseDiaryMotion
import com.casediary.app.util.WhatsAppLaunchResult

private object CaseDiaryRoutes {
    const val HOME = "cases"
    const val CASE_DETAIL = "cases/{caseId}"
    const val CASE_FORM_ADD = "case_form/new"
    const val CASE_FORM_EDIT = "case_form/edit/{caseId}"
    const val RECORD_HEARING = "cases/{caseId}/hearing"
    const val SETTINGS = "settings"
    const val PRIVACY_POLICY = "legal/privacy"
    const val TERMS_OF_USE = "legal/terms"
    const val OPEN_SOURCE_LICENSES = "legal/licenses"

    fun detail(caseId: Long): String = "cases/$caseId"
    fun edit(caseId: Long): String = "case_form/edit/$caseId"
    fun recordHearing(caseId: Long): String = "cases/$caseId/hearing"
}

private const val KEY_DETAIL_FEEDBACK_RES = "detail_feedback_message_res"

private fun NavBackStackEntry.canPerformNavigation(navController: NavHostController): Boolean {
    return navController.currentBackStackEntry == this &&
        lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
}

@Composable
fun CaseDiaryApp(
    appContainer: AppContainer,
    navController: NavHostController = rememberNavController(),
    onMessageClient: ((LegalCase) -> WhatsAppLaunchResult)? = null,
    onRequestNotificationPermission: (((Boolean) -> Unit) -> Unit)? = null,
) {
    NavHost(
        navController = navController,
        startDestination = CaseDiaryRoutes.HOME,
        enterTransition = {
            fadeIn(CaseDiaryMotion.shortTween()) +
                slideInHorizontally(CaseDiaryMotion.slideTween()) { fullWidth -> fullWidth / 10 }
        },
        exitTransition = {
            fadeOut(CaseDiaryMotion.exitTween()) +
                slideOutHorizontally(CaseDiaryMotion.slideTween()) { fullWidth -> -fullWidth / 20 }
        },
        popEnterTransition = {
            fadeIn(CaseDiaryMotion.shortTween()) +
                slideInHorizontally(CaseDiaryMotion.slideTween()) { fullWidth -> -fullWidth / 20 }
        },
        popExitTransition = {
            fadeOut(CaseDiaryMotion.exitTween()) +
                slideOutHorizontally(CaseDiaryMotion.slideTween()) { fullWidth -> fullWidth / 10 }
        },
    ) {
        composable(route = CaseDiaryRoutes.HOME) { backStackEntry ->
            val viewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.factory(
                    caseRepository = appContainer.caseRepository,
                    clock = appContainer.clock,
                ),
            )
            HomeScreen(
                viewModel = viewModel,
                onAddCaseClick = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.navigate(CaseDiaryRoutes.CASE_FORM_ADD) {
                            launchSingleTop = true
                        }
                    }
                },
                onCaseClick = { caseId ->
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.navigate(CaseDiaryRoutes.detail(caseId)) {
                            launchSingleTop = true
                        }
                    }
                },
                onSettingsClick = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.navigate(CaseDiaryRoutes.SETTINGS) {
                            launchSingleTop = true
                        }
                    }
                },
            )
        }

        composable(
            route = CaseDiaryRoutes.CASE_DETAIL,
            arguments = listOf(
                navArgument("caseId") { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val caseId = backStackEntry.arguments?.getLong("caseId") ?: -1L
            val viewModel: CaseDetailViewModel = viewModel(
                factory = CaseDetailViewModel.factory(
                    caseId = caseId,
                    caseRepository = appContainer.caseRepository,
                    clock = appContainer.clock,
                ),
            )
            val externalFeedbackRes by backStackEntry.savedStateHandle
                .getStateFlow<Int?>(KEY_DETAIL_FEEDBACK_RES, null)
                .collectAsStateWithLifecycle()

            CaseDetailScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.popBackStack()
                    }
                },
                onRecordHearingClick = { id ->
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.navigate(CaseDiaryRoutes.recordHearing(id)) {
                            launchSingleTop = true
                        }
                    }
                },
                onEditCaseClick = { id ->
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.navigate(CaseDiaryRoutes.edit(id)) {
                            launchSingleTop = true
                        }
                    }
                },
                externalFeedbackMessageRes = externalFeedbackRes,
                onExternalFeedbackShown = {
                    backStackEntry.savedStateHandle[KEY_DETAIL_FEEDBACK_RES] = null
                },
                onMessageClient = onMessageClient,
            )
        }

        composable(
            route = CaseDiaryRoutes.RECORD_HEARING,
            arguments = listOf(
                navArgument("caseId") { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val caseId = backStackEntry.arguments?.getLong("caseId") ?: -1L
            val viewModel: RecordHearingViewModel = viewModel(
                factory = RecordHearingViewModel.factory(
                    caseId = caseId,
                    caseRepository = appContainer.caseRepository,
                    clock = appContainer.clock,
                ),
            )
            RecordHearingScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.popBackStack()
                    }
                },
                onHearingSaved = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set(KEY_DETAIL_FEEDBACK_RES, R.string.feedback_hearing_saved)
                        navController.popBackStack()
                    }
                },
            )
        }

        composable(route = CaseDiaryRoutes.CASE_FORM_ADD) { backStackEntry ->
            val viewModel: CaseFormViewModel = viewModel(
                factory = CaseFormViewModel.factory(
                    isEditMode = false,
                    caseId = null,
                    caseRepository = appContainer.caseRepository,
                    clock = appContainer.clock,
                ),
            )
            CaseFormScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.popBackStack()
                    }
                },
                onCaseSaved = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.popBackStack()
                    }
                },
            )
        }

        composable(
            route = CaseDiaryRoutes.CASE_FORM_EDIT,
            arguments = listOf(
                navArgument("caseId") { type = NavType.LongType },
            ),
        ) { backStackEntry ->
            val rawId = backStackEntry.arguments?.getLong("caseId") ?: -1L
            val viewModel: CaseFormViewModel = viewModel(
                factory = CaseFormViewModel.factory(
                    isEditMode = true,
                    caseId = rawId,
                    caseRepository = appContainer.caseRepository,
                    clock = appContainer.clock,
                ),
            )
            CaseFormScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.popBackStack()
                    }
                },
                onCaseSaved = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.popBackStack()
                    }
                },
            )
        }

        composable(route = CaseDiaryRoutes.SETTINGS) { backStackEntry ->
            val viewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.factory(
                    caseRepository = appContainer.caseRepository,
                    reminderPreferences = appContainer.reminderPreferences,
                    reminderScheduler = appContainer.reminderScheduler,
                    languageController = appContainer.languageController,
                    areNotificationsAllowed = appContainer::areNotificationsAllowed,
                ),
            )
            SettingsScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.popBackStack()
                    }
                },
                onRequestPermissionOverride = onRequestNotificationPermission,
                onPrivacyPolicyClick = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.navigate(CaseDiaryRoutes.PRIVACY_POLICY) {
                            launchSingleTop = true
                        }
                    }
                },
                onTermsOfUseClick = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.navigate(CaseDiaryRoutes.TERMS_OF_USE) {
                            launchSingleTop = true
                        }
                    }
                },
                onLicensesClick = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.navigate(CaseDiaryRoutes.OPEN_SOURCE_LICENSES) {
                            launchSingleTop = true
                        }
                    }
                },
            )
        }

        composable(route = CaseDiaryRoutes.PRIVACY_POLICY) { backStackEntry ->
            LegalDocumentScreen(
                documentType = LegalDocumentType.PRIVACY_POLICY,
                onNavigateBack = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.popBackStack()
                    }
                },
            )
        }

        composable(route = CaseDiaryRoutes.TERMS_OF_USE) { backStackEntry ->
            LegalDocumentScreen(
                documentType = LegalDocumentType.TERMS_OF_USE,
                onNavigateBack = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.popBackStack()
                    }
                },
            )
        }

        composable(route = CaseDiaryRoutes.OPEN_SOURCE_LICENSES) { backStackEntry ->
            OpenSourceLicensesScreen(
                onNavigateBack = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.popBackStack()
                    }
                },
            )
        }
    }
}
