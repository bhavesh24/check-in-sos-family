package uk.checkinsos.app.feature.aboutme.score

import uk.checkinsos.app.feature.shared.FlowViewModel

class ScoreViewModel(score: Int, familyNotified: Boolean, region: String) :
    FlowViewModel<ScoreUiState, ScoreViewModel.Event>(ScoreUiState(score, familyNotified, region)) {

    sealed interface Event {
        data object Done : Event
        data object AddFamily : Event
    }

    fun done() = send(Event.Done)
    fun addFamily() = send(Event.AddFamily)
}
