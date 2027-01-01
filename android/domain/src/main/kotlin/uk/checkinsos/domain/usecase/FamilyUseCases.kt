package uk.checkinsos.domain.usecase

import uk.checkinsos.domain.model.OlderAdult
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.repository.OlderAdultRepository
import uk.checkinsos.domain.repository.TimelineRepository

class GetLovedOnes(private val olderAdults: OlderAdultRepository) {
    suspend operator fun invoke(): List<OlderAdult> = olderAdults.lovedOnes()
}

/** Current status = latest score + last check-in. */
class GetLovedOneStatus(private val olderAdults: OlderAdultRepository) {
    suspend operator fun invoke(olderAdultId: String): OlderAdult = olderAdults.olderAdult(olderAdultId)
}

/** The most recent check-in scores (at most [LIMIT]), oldest first, for the trend chart. */
class GetScoreHistory(private val olderAdults: OlderAdultRepository) {
    suspend operator fun invoke(olderAdultId: String): List<ScoreRecord> =
        olderAdults.scoreHistory(olderAdultId).sortedBy { it.date }.takeLast(LIMIT)

    companion object {
        const val LIMIT = 7
    }
}

/** Timeline events, oldest first. */
class GetTimeline(private val timeline: TimelineRepository) {
    suspend operator fun invoke(olderAdultId: String): List<TimelineEvent> =
        timeline.events(olderAdultId).sortedBy { it.date }
}
