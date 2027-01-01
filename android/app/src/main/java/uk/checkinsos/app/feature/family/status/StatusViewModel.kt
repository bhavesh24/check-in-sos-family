package uk.checkinsos.app.feature.family.status

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.model.DomainException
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

    sealed interface Event {
        data class OpenTimeline(val personId: String) : Event

        /** The user no longer follows this person. */
        data object Unlinked : Event
    }

    fun load() {
        setState { it.copy(isLoading = it.status == null || it.errorMessage != null, errorMessage = null) }
        viewModelScope.launch {
            try {
                val status = getStatus(personId)
                val lastCheckIn = DisplayText.lastCheckIn(status.lovedOne.lastCheckIn?.date, time.now(), zone)
                setState { it.copy(status = status, lastCheckInText = lastCheckIn, isLoading = false) }
            } catch (e: DomainException.NotFound) {
                setState { it.copy(isLoading = false) }
                send(Event.Unlinked)
            } catch (e: Exception) {
                setState { it.copy(isLoading = false, errorMessage = DisplayText.error(e)) }
            }
        }
    }

    fun openTimeline() = send(Event.OpenTimeline(personId))
}
