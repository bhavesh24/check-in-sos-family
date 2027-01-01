package uk.checkinsos.app.feature.olderadult.score

import uk.checkinsos.app.feature.shared.FlowViewModel

class ScoreViewModel(score: Int, familyNotified: Boolean) :
    FlowViewModel<ScoreUiState, ScoreViewModel.Event>(ScoreUiState(score, familyNotified)) {

    data object Event

    fun done() = send(Event)
}
