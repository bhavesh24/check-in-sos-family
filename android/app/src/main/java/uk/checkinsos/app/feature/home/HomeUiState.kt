package uk.checkinsos.app.feature.home

import uk.checkinsos.app.designsystem.AppFlow

data class HomeOption(val flow: AppFlow, val title: String, val description: String, val testTag: String)

/** The Home cards, in the order shown. */
data class HomeUiState(val options: List<HomeOption>)
