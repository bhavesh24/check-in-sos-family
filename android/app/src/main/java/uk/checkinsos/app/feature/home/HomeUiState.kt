package uk.checkinsos.app.feature.home

import uk.checkinsos.app.designsystem.AppFlow

/** The cards on Home, in the order shown. [flow] is the flow the card opens; its badge takes that colour. */
enum class HomeCard(val flow: AppFlow) {
    CHECK_IN(AppFlow.ABOUT_ME),
    FAMILY(AppFlow.ABOUT_ME),
    LOVED_ONES(AppFlow.LOVED_ONES),
}

data class HomeOption(val card: HomeCard, val title: String, val description: String, val testTag: String)

data class HomeUiState(val options: List<HomeOption>)
