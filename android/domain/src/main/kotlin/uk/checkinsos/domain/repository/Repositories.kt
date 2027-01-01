package uk.checkinsos.domain.repository

import uk.checkinsos.domain.model.OlderAdult
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.model.TimelineEventKind
import java.time.Instant

/** The current user and the loved ones they follow. */
interface OlderAdultRepository {
    suspend fun lovedOnes(): List<OlderAdult>
    suspend fun olderAdult(id: String): OlderAdult
    /** Stores a check-in: updates the latest score and last check-in, and appends to the score history. */
    suspend fun recordScore(olderAdultId: String, score: Int, date: Instant)

    /** Past check-ins, in any order. */
    suspend fun scoreHistory(olderAdultId: String): List<ScoreRecord>
}

interface TimelineRepository {
    suspend fun events(olderAdultId: String): List<TimelineEvent>
    suspend fun append(olderAdultId: String, kind: TimelineEventKind, date: Instant): TimelineEvent
}
