package uk.checkinsos.app.navigation

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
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
import uk.checkinsos.app.feature.lovedones.add.AddLovedOneScreen
import uk.checkinsos.app.feature.lovedones.list.LovedOnesScreen
import uk.checkinsos.app.feature.lovedones.status.StatusScreen
import uk.checkinsos.app.feature.lovedones.timeline.TimelineScreen
import uk.checkinsos.app.feature.home.HomeScreen
import uk.checkinsos.app.feature.aboutme.checkin.CheckInScreen
import uk.checkinsos.app.feature.aboutme.invite.InviteScreen
import uk.checkinsos.app.feature.aboutme.myfamily.MyFamilyScreen
import uk.checkinsos.app.feature.aboutme.score.ScoreScreen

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
            HomeScreen(viewModel { container.makeHome() }) { navController.navigate(Routes.forCard(it)) }
        }

        // About me
        themed<Routes.CheckIn>(AppFlow.ABOUT_ME) {
            CheckInScreen(
                viewModel { container.makeCheckIn() },
                onBack = back,
                // Score takes the place of Check-in, so Back goes Home.
                onSubmitted = {
                    navController.navigate(Routes.Score(it.score, it.familyNotified)) {
                        popUpTo<Routes.CheckIn> { inclusive = true }
                    }
                },
            )
        }
        themed<Routes.Score>(AppFlow.ABOUT_ME) { entry ->
            val route = entry.toRoute<Routes.Score>()
            ScoreScreen(
                viewModel { container.makeScore(route.score, route.familyNotified) },
                onBack = back,
                onAddFamily = { navController.navigate(Routes.Family) },
                onDone = { navController.popBackStack<Routes.Home>(inclusive = false) },
            )
        }
        themed<Routes.Family>(AppFlow.ABOUT_ME) {
            MyFamilyScreen(viewModel { container.makeMyFamily() }, onBack = back) { navController.navigate(Routes.Invite) }
        }
        themed<Routes.Invite>(AppFlow.ABOUT_ME) {
            val context = LocalContext.current
            InviteScreen(viewModel { container.makeInvite() }, onBack = back, onShare = context::shareText)
        }

        // Loved ones
        themed<Routes.LovedOnes>(AppFlow.LOVED_ONES) {
            LovedOnesScreen(
                viewModel { container.makeLovedOnes() },
                onBack = back,
                onAdd = { navController.navigate(Routes.AddLovedOne) },
                onSelect = { navController.navigate(Routes.Status(it)) },
            )
        }
        themed<Routes.AddLovedOne>(AppFlow.LOVED_ONES) {
            AddLovedOneScreen(
                viewModel { container.makeAddLovedOne() },
                onBack = back,
                // Current status takes the place of this screen, so Back goes to Loved ones.
                onFollowed = {
                    navController.navigate(Routes.Status(it)) { popUpTo<Routes.AddLovedOne> { inclusive = true } }
                },
            )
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

/** Opens the system share sheet. */
private fun Context.shareText(text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, null))
}

/** A destination in the colours of [flow] (docs/screens.md, "Flow themes"). */
private inline fun <reified T : Any> NavGraphBuilder.themed(
    flow: AppFlow,
    crossinline content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable<T> { entry -> FlowTheme(flow) { content(entry) } }
}
