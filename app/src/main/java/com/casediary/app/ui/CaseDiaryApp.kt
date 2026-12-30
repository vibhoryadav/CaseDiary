package com.casediary.app.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.casediary.app.di.AppContainer
import com.casediary.app.ui.cases.CaseDetailScreen
import com.casediary.app.ui.cases.CaseDetailViewModel
import com.casediary.app.ui.cases.CaseFormScreen
import com.casediary.app.ui.cases.CaseFormViewModel
import com.casediary.app.ui.home.HomeScreen
import com.casediary.app.ui.home.HomeViewModel

private object CaseDiaryRoutes {
    const val HOME = "cases"
    const val CASE_DETAIL = "cases/{caseId}"
    const val CASE_FORM_ADD = "case_form/new"
    const val CASE_FORM_EDIT = "case_form/edit/{caseId}"

    fun detail(caseId: Long): String = "cases/$caseId"
    fun edit(caseId: Long): String = "case_form/edit/$caseId"
}

private fun NavBackStackEntry.canPerformNavigation(navController: NavHostController): Boolean {
    return navController.currentBackStackEntry == this &&
        lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
}

@Composable
fun CaseDiaryApp(
    appContainer: AppContainer,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = CaseDiaryRoutes.HOME,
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
                ),
            )
            CaseDetailScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.popBackStack()
                    }
                },
                onEditCaseClick = { id ->
                    if (backStackEntry.canPerformNavigation(navController)) {
                        navController.navigate(CaseDiaryRoutes.edit(id)) {
                            launchSingleTop = true
                        }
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
    }
}
