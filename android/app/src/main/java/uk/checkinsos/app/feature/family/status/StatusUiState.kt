package uk.checkinsos.app.feature.family.status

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
) {
    val title: String get() = status?.lovedOne?.name.orEmpty()
    val scoreCaption: String get() = "Current score"
    val trendTitle: String get() = "Recent check-ins"
    val score: Int? get() = status?.lovedOne?.lastCheckIn?.score
    val band: ScoreBand? get() = score?.let(ScoreBand::of)
    val history: List<ScoreRecord> get() = status?.recentScores.orEmpty()

    /** The chart needs at least two points to show a trend. */
    val showsTrend: Boolean get() = history.size >= 2
    val trendAccessibilityText: String get() = "$trendTitle: " + history.joinToString(", ") { it.score.toString() }
}
