package uk.checkinsos.app.feature.family.status

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.service.TimeProvider
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import uk.checkinsos.domain.usecase.GetScoreHistory
import java.time.ZoneId

/** Reloads on every appearance. */
class StatusViewModel(
    private val olderAdultId: String,
    private val getStatus: GetLovedOneStatus,
    private val getScoreHistory: GetScoreHistory,
    private val time: TimeProvider,
    private val zone: ZoneId,
) : FlowViewModel<StatusUiState, StatusViewModel.Event>(StatusUiState()) {

    /** Open the Timeline of [olderAdultId]. */
    data class Event(val olderAdultId: String)

    fun load() {
        viewModelScope.launch {
            try {
                val adult = getStatus(olderAdultId)
                val history = getScoreHistory(olderAdultId)
                val lastCheckIn = DisplayText.lastCheckIn(adult.lastCheckIn, time.now(), zone)
                setState { it.copy(adult = adult, history = history, lastCheckInText = lastCheckIn, errorMessage = null) }
            } catch (e: Exception) {
                setState { it.copy(errorMessage = DisplayText.GENERIC_ERROR) }
            }
        }
    }

    fun openTimeline() = send(Event(olderAdultId))
}
