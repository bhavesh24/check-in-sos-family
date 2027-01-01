package uk.checkinsos.app.feature.home

import uk.checkinsos.app.feature.shared.FlowViewModel

/** Home: one card for each thing the user can do. */
class HomeViewModel : FlowViewModel<HomeUiState, HomeViewModel.Event>(
    HomeUiState(HomeCard.entries.map { HomeOption(it, title(it), description(it), testTag(it)) }),
) {
    data class Event(val card: HomeCard)

    fun select(card: HomeCard) = send(Event(card))

    private companion object {
        fun title(card: HomeCard): String = when (card) {
            HomeCard.CHECK_IN -> "Check in"
            HomeCard.FAMILY -> "My family"
            HomeCard.LOVED_ONES -> "Loved ones"
        }

        fun description(card: HomeCard): String = when (card) {
            HomeCard.CHECK_IN -> "Do your daily check-in"
            HomeCard.FAMILY -> "Choose who is told if you need help"
            HomeCard.LOVED_ONES -> "See how your loved ones are doing"
        }

        fun testTag(card: HomeCard): String = when (card) {
            HomeCard.CHECK_IN -> "home.checkIn"
            HomeCard.FAMILY -> "home.family"
            HomeCard.LOVED_ONES -> "home.lovedOnes"
        }
    }
}
