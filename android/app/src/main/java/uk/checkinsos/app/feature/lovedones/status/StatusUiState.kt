package uk.checkinsos.app.feature.lovedones.status

import uk.checkinsos.app.feature.shared.ScoreBand
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.ScoreRecord

/** Current status of one loved one: latest score, last check-in and recent scores. */
data class StatusUiState(
    val status: LovedOneStatus? = null,
    /** "Last check-in Today, 08:00" / "No check-in yet", worked out against the clock at load. */
    val lastCheckInText: String = "",
    /** True while there is nothing to show yet, and after "Try again". Other reloads are quiet. */
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    /** "Try again" reloads, so it isn't offered when saving or stopping failed. */
    val canRetry: Boolean = false,
    /** True while the hours are being saved or following is being stopped. */
    val isBusy: Boolean = false,
    /** Shows the "Stop following …?" question. */
    val isConfirmingStop: Boolean = false,
    /** Goes up with every failure, so the same message twice still scrolls into view. */
    val errorCount: Int = 0,
) {
    val title: String get() = status?.lovedOne?.name.orEmpty()
    val scoreCaption: String get() = "Latest score"
    val missedAfterTitle: String get() = "Tell me if they don't check in for"
    val missedAfterHours: Int? get() = status?.lovedOne?.missedAfterHours
    val missedAfterText: String get() = missedAfterHours?.let(::hoursText).orEmpty()
    val stopTitle: String get() = "Stop following $title?"
    val stopMessage: String get() = "You won't see their scores or be told if they need help."
    val trendTitle: String get() = "Recent check-ins"
    val score: Int? get() = status?.lovedOne?.lastCheckIn?.score
    val band: ScoreBand? get() = score?.let(ScoreBand::of)
    val history: List<ScoreRecord> get() = status?.recentScores.orEmpty()

    /** The chart needs at least two points to show a trend. */
    val showsTrend: Boolean get() = history.size >= 2
    val trendAccessibilityText: String get() = "$trendTitle: " + history.joinToString(", ") { it.score.toString() }

    companion object {
        val MISSED_AFTER_CHOICES = listOf(6, 12, 18, 24, 36, 48, 72)
        fun hoursText(hours: Int): String = "$hours hours"
    }
}
