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
import uk.checkinsos.app.designsystem.CheckInTheme
import uk.checkinsos.app.designsystem.RoleTheme
import uk.checkinsos.app.feature.family.lovedones.LovedOnesScreen
import uk.checkinsos.app.feature.family.status.StatusScreen
import uk.checkinsos.app.feature.family.timeline.TimelineScreen
import uk.checkinsos.app.feature.home.HomeScreen
import uk.checkinsos.app.feature.olderadult.assessment.AssessmentScreen
import uk.checkinsos.app.feature.olderadult.score.ScoreScreen
import uk.checkinsos.domain.model.Role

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
    NavHost(navController, startDestination = Routes.Home) {
        composable<Routes.Home> {
            HomeScreen(viewModel { container.makeHome() }) { navController.navigate(Routes.forRole(it)) }
        }

        // Older adult
        themed<Routes.Assessment>(Role.OLDER_ADULT) {
            AssessmentScreen(
                viewModel { container.makeAssessment() },
                onBack = back,
                onSubmitted = { navController.navigate(Routes.Score(it.score, it.familyNotified)) },
            )
        }
        themed<Routes.Score>(Role.OLDER_ADULT) { entry ->
            val route = entry.toRoute<Routes.Score>()
            ScoreScreen(viewModel { container.makeScore(route.score, route.familyNotified) }, onBack = back) {
                navController.popBackStack<Routes.Home>(inclusive = false)
            }
        }

        // Family
        themed<Routes.LovedOnes>(Role.FAMILY) {
            LovedOnesScreen(viewModel { container.makeLovedOnes() }, onBack = back) {
                navController.navigate(Routes.Status(it))
            }
        }
        themed<Routes.Status>(Role.FAMILY) { entry ->
            val id = entry.toRoute<Routes.Status>().olderAdultId
            StatusScreen(
                viewModel { container.makeStatus(id) },
                onBack = back,
                onTimeline = { navController.navigate(Routes.Timeline(it)) },
            )
        }
        themed<Routes.Timeline>(Role.FAMILY) { entry ->
            val id = entry.toRoute<Routes.Timeline>().olderAdultId
            TimelineScreen(viewModel { container.makeTimeline(id) }, onBack = back)
        }
    }
}

/** A destination themed in [role]'s Home card colour (docs/screens.md, "Flow themes"). */
private inline fun <reified T : Any> NavGraphBuilder.themed(
    role: Role,
    crossinline content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable<T> { entry -> RoleTheme(role) { content(entry) } }
}
