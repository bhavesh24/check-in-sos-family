package uk.checkinsos.app.feature.lovedones.timeline

import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.model.TimelineSeverity

data class TimelineRowState(
    val id: String,
    val index: Int,
    val title: String,
    val time: String,
    val severity: TimelineSeverity,
    val kind: TimelineEventKind,
) {
    val testTag: String get() = "timeline.event.$index"
}

data class TimelineUiState(
    val rows: List<TimelineRowState> = emptyList(),
    val isLoaded: Boolean = false,
    /** True while there is nothing to show yet, and after "Try again". Other reloads are quiet. */
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    /** "Try again" reloads, so it isn't offered when "Show earlier" failed. */
    val canRetry: Boolean = false,
    val canShowEarlier: Boolean = false,
    val isLoadingEarlier: Boolean = false,
    /** Goes up with every failure, so the same message twice still scrolls into view. */
    val errorCount: Int = 0,
) {
    val emptyText: String get() = "No events yet"
    val isEmpty: Boolean get() = isLoaded && rows.isEmpty()
}
