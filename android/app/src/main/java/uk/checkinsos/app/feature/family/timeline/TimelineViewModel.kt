package uk.checkinsos.app.feature.family.timeline

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.service.TimeProvider
import uk.checkinsos.domain.usecase.GetTimeline
import java.time.ZoneId

class TimelineViewModel(
    private val personId: String,
    private val getTimeline: GetTimeline,
    private val time: TimeProvider,
    private val zone: ZoneId,
) : FlowViewModel<TimelineUiState, Nothing>(TimelineUiState()) {

    fun load() {
        viewModelScope.launch {
            try {
                val rows = getTimeline(personId).mapIndexed { index, event ->
                    TimelineRowState(
                        event.id, index, event.kind.title, DisplayText.checkIn(event.date, time.now(), zone),
                        event.kind.severity, event.kind,
                    )
                }
                setState { it.copy(rows = rows, isLoaded = true, errorMessage = null) }
            } catch (e: Exception) {
                setState { it.copy(errorMessage = DisplayText.GENERIC_ERROR) }
            }
        }
    }
}
