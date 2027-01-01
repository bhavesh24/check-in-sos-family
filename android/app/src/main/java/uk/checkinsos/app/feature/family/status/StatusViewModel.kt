package uk.checkinsos.app.feature.family.status

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.service.TimeProvider
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import java.time.ZoneId

/** Reloads on every appearance. */
class StatusViewModel(
    private val personId: String,
    private val getStatus: GetLovedOneStatus,
    private val time: TimeProvider,
    private val zone: ZoneId,
) : FlowViewModel<StatusUiState, StatusViewModel.Event>(StatusUiState()) {

    /** Open the Timeline of [personId]. */
    data class Event(val personId: String)

    fun load() {
        viewModelScope.launch {
            try {
                val status = getStatus(personId)
                val lastCheckIn = DisplayText.lastCheckIn(status.lovedOne.lastCheckIn?.date, time.now(), zone)
                setState { it.copy(status = status, lastCheckInText = lastCheckIn, errorMessage = null) }
            } catch (e: Exception) {
                setState { it.copy(errorMessage = DisplayText.GENERIC_ERROR) }
            }
        }
    }

    fun openTimeline() = send(Event(personId))
}
