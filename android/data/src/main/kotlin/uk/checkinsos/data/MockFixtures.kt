package uk.checkinsos.data

import uk.checkinsos.domain.model.OlderAdult
import uk.checkinsos.domain.model.TimelineEventKind
import java.time.Instant

/** Seed values shared with iOS and docs/screens.md ("Mock data" + "Fixed values for tests"). */
object MockFixtures {
    /** Fixed clock for tests and the test AppContainer: 2026-01-15T09:00:00Z. */
    val FIXED_NOW: Instant = Instant.parse("2026-01-15T09:00:00Z")

    /** The older adult who uses the older-adult role. */
    const val CURRENT_OLDER_ADULT_ID = "oa-1"

    internal fun olderAdults(): List<OlderAdult> = listOf(
        OlderAdult("oa-1", "Margaret Wilson", 76),
        OlderAdult("oa-2", "Arthur Patel", 38),
        OlderAdult("oa-3", "Edith Clarke", null),
    )

    internal data class SeedScore(val olderAdultId: String, val minutesBefore: Long, val score: Int)

    /**
     * Daily check-ins for the trend chart, oldest first. Each list's last score is the adult's latest score,
     * taken at the same time as their "Score N" timeline event; earlier ones are one day apart.
     */
    internal fun scoreHistory(): List<SeedScore> {
        val day = 24L * 60
        fun seeds(id: String, latestMinutesBefore: Long, scores: List<Int>) =
            scores.mapIndexed { i, score -> SeedScore(id, latestMinutesBefore + (scores.size - 1 - i) * day, score) }
        return seeds("oa-1", 60, listOf(72, 70, 74, 68, 73, 78, 76)) +
            seeds("oa-2", 180, listOf(74, 71, 66, 60, 52, 45, 38))
    }

    internal data class SeedEvent(val olderAdultId: String, val minutesBefore: Long, val kind: TimelineEventKind)

    internal fun timeline(): List<SeedEvent> = listOf(
        SeedEvent("oa-1", 60, TimelineEventKind.Score(76)),
        SeedEvent("oa-2", 180, TimelineEventKind.Score(38)),
        SeedEvent("oa-2", 180, TimelineEventKind.LowScoreAlert),
    )
}
