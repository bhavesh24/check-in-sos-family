package uk.checkinsos.app.feature.lovedones.timeline

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.TimelineEvent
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

    private var shown = emptyList<TimelineEvent>()

    /** Asks for the events before the oldest one shown. */
    private var before: String? = null

    fun load() {
        setState { it.copy(isLoading = !it.isLoaded || it.canRetry, errorMessage = null, canRetry = false) }
        viewModelScope.launch {
            try {
                val latest = getTimeline(personId)
                // Keep earlier pages that are already shown, as long as they still join up with the latest one.
                val join = shown.indexOfFirst { it.id == latest.events.firstOrNull()?.id }
                if (join >= 0) {
                    shown = shown.take(join) + latest.events
                } else {
                    shown = latest.events
                    before = latest.before
                }
                setState { it.copy(rows = rows(), canShowEarlier = before != null, isLoaded = true, isLoading = false) }
            } catch (e: DomainException.NotFound) {
                setState { it.copy(isLoading = false) }
                send(Event.Unlinked)
            } catch (e: Exception) {
                setState { it.copy(isLoading = false, errorMessage = DisplayText.error(e), errorCount = it.errorCount + 1, canRetry = true) }
            }
        }
    }

    fun showEarlier() {
        if (before == null || currentState.isLoadingEarlier) return
        setState { it.copy(isLoadingEarlier = true, errorMessage = null, canRetry = false) }
        viewModelScope.launch {
            try {
                val page = getTimeline(personId, before)
                shown = page.events + shown
                before = page.before
                setState { it.copy(rows = rows(), canShowEarlier = before != null, isLoadingEarlier = false) }
            } catch (e: DomainException.NotFound) {
                setState { it.copy(isLoadingEarlier = false) }
                send(Event.Unlinked)
            } catch (e: Exception) {
                setState { it.copy(isLoadingEarlier = false, errorMessage = DisplayText.error(e), errorCount = it.errorCount + 1) }
            }
        }
    }

    private fun rows() = shown.mapIndexed { index, event ->
        TimelineRowState(
            event.id, index, event.kind.title, DisplayText.checkIn(event.date, time.now(), zone), event.kind.severity, event.kind,
        )
    }
}
