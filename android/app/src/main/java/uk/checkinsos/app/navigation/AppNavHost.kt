package uk.checkinsos.app.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import uk.checkinsos.app.AppContainer
import uk.checkinsos.app.designsystem.AppFlow
import uk.checkinsos.app.designsystem.CheckInTheme
import uk.checkinsos.app.designsystem.FlowTheme
import uk.checkinsos.app.feature.family.lovedones.LovedOnesScreen
import uk.checkinsos.app.feature.family.status.StatusScreen
import uk.checkinsos.app.feature.family.timeline.TimelineScreen
import uk.checkinsos.app.feature.home.HomeScreen
import uk.checkinsos.app.feature.olderadult.assessment.AssessmentScreen
import uk.checkinsos.app.feature.olderadult.score.ScoreScreen

/** The whole app: theme + navigation. Used by MainActivity and by the UI tests (with a test container). */
@Composable
fun CheckInSosRoot(container: AppContainer) {
    CheckInTheme { AppNavHost(container) }
}

/**
 * Maps ViewModel events onto the back stack. ViewModels are scoped to their back-stack entry and
 * built by [AppContainer] factories.
 */
@Composable
fun AppNavHost(container: AppContainer, navController: NavHostController = rememberNavController()) {
    val back: () -> Unit = { navController.navigateUp() }
    val toLovedOnes: () -> Unit = { navController.popBackStack<Routes.LovedOnes>(inclusive = false) }
    NavHost(navController, startDestination = Routes.Home) {
        composable<Routes.Home> {
            HomeScreen(viewModel { container.makeHome() }) { navController.navigate(Routes.forFlow(it)) }
        }

        // About me
        themed<Routes.Assessment>(AppFlow.ABOUT_ME) {
            AssessmentScreen(
                viewModel { container.makeAssessment() },
                onBack = back,
                onSubmitted = { navController.navigate(Routes.Score(it.score, it.familyNotified)) },
            )
        }
        themed<Routes.Score>(AppFlow.ABOUT_ME) { entry ->
            val route = entry.toRoute<Routes.Score>()
            ScoreScreen(viewModel { container.makeScore(route.score, route.familyNotified) }, onBack = back) {
                navController.popBackStack<Routes.Home>(inclusive = false)
            }
        }

        // Loved ones
        themed<Routes.LovedOnes>(AppFlow.LOVED_ONES) {
            LovedOnesScreen(viewModel { container.makeLovedOnes() }, onBack = back) {
                navController.navigate(Routes.Status(it))
            }
        }
        themed<Routes.Status>(AppFlow.LOVED_ONES) { entry ->
            val id = entry.toRoute<Routes.Status>().personId
            StatusScreen(
                viewModel { container.makeStatus(id) },
                onBack = back,
                onTimeline = { navController.navigate(Routes.Timeline(it)) },
                onUnlinked = toLovedOnes,
            )
        }
        themed<Routes.Timeline>(AppFlow.LOVED_ONES) { entry ->
            val id = entry.toRoute<Routes.Timeline>().personId
            TimelineScreen(viewModel { container.makeTimeline(id) }, onBack = back, onUnlinked = toLovedOnes)
        }
    }
}

/** A destination in the colours of [flow] (docs/screens.md, "Flow themes"). */
private inline fun <reified T : Any> NavGraphBuilder.themed(
    flow: AppFlow,
    crossinline content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable<T> { entry -> FlowTheme(flow) { content(entry) } }
}
