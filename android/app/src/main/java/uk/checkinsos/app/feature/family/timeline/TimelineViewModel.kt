package uk.checkinsos.app.feature.family.timeline

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.service.TimeProvider
import uk.checkinsos.domain.usecase.GetTimeline
import java.time.ZoneId

class TimelineViewModel(
    private val personId: String,
    private val getTimeline: GetTimeline,
    private val time: TimeProvider,
    private val zone: ZoneId,
) : FlowViewModel<TimelineUiState, TimelineViewModel.Event>(TimelineUiState()) {

    sealed interface Event {
        /** The user no longer follows this person. */
        data object Unlinked : Event
    }

    fun load() {
        setState { it.copy(isLoading = !it.isLoaded || it.errorMessage != null, errorMessage = null) }
        viewModelScope.launch {
            try {
                val rows = getTimeline(personId).mapIndexed { index, event ->
                    TimelineRowState(
                        event.id, index, event.kind.title, DisplayText.checkIn(event.date, time.now(), zone),
                        event.kind.severity, event.kind,
                    )
                }
                setState { it.copy(rows = rows, isLoaded = true, isLoading = false) }
            } catch (e: DomainException.NotFound) {
                setState { it.copy(isLoading = false) }
                send(Event.Unlinked)
            } catch (e: Exception) {
                setState { it.copy(isLoading = false, errorMessage = DisplayText.error(e)) }
            }
        }
    }
}
