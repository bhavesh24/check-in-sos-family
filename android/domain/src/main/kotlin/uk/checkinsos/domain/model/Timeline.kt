package uk.checkinsos.domain.model

import uk.checkinsos.domain.service.ScoreCalculator
import java.time.Instant

enum class TimelineSeverity { CRITICAL, OK }

sealed interface TimelineEventKind {
    data class Score(val value: Int) : TimelineEventKind
    data object LowScoreAlert : TimelineEventKind
    data object MissedCheckInAlert : TimelineEventKind

    /** Copy shown on the Timeline screen (see docs/screens.md). */
    val title: String
        get() = when (this) {
            is Score -> "Score $value"
            LowScoreAlert -> "You were alerted: low score"
            MissedCheckInAlert -> "You were alerted: missed check-in"
        }

    val severity: TimelineSeverity
        get() = when (this) {
            is Score -> if (ScoreCalculator.isGood(value)) TimelineSeverity.OK else TimelineSeverity.CRITICAL
            LowScoreAlert, MissedCheckInAlert -> TimelineSeverity.CRITICAL
        }
}

data class TimelineEvent(
    val id: String,
    val olderAdultId: String,
    val date: Instant,
    val kind: TimelineEventKind,
)
