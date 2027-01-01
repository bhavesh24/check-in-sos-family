package uk.checkinsos.app.feature.home

import uk.checkinsos.app.designsystem.AppFlow
import uk.checkinsos.app.feature.shared.FlowViewModel

/** Home: one card for each flow. */
class HomeViewModel : FlowViewModel<HomeUiState, HomeViewModel.Event>(
    HomeUiState(AppFlow.entries.map { HomeOption(it, title(it), description(it), testTag(it)) }),
) {
    data class Event(val flow: AppFlow)

    fun select(flow: AppFlow) = send(Event(flow))

    companion object {
        fun testTag(flow: AppFlow): String = when (flow) {
            AppFlow.ABOUT_ME -> "home.role.olderAdult"
            AppFlow.LOVED_ONES -> "home.role.family"
        }

        fun title(flow: AppFlow): String = when (flow) {
            AppFlow.ABOUT_ME -> "Old age adult"
            AppFlow.LOVED_ONES -> "Concerned family"
        }

        fun description(flow: AppFlow): String = when (flow) {
            AppFlow.ABOUT_ME -> "Do your daily check-in"
            AppFlow.LOVED_ONES -> "See how your loved ones are doing"
        }
    }
}
