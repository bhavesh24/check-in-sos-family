package uk.checkinsos.data

import uk.checkinsos.domain.model.OlderAdult
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.repository.OlderAdultRepository
import uk.checkinsos.domain.repository.TimelineRepository
import java.time.Instant

class OlderAdultRepositoryImpl(private val source: MockDataSource) : OlderAdultRepository {
    override suspend fun lovedOnes(): List<OlderAdult> = source.allOlderAdults()
    override suspend fun olderAdult(id: String): OlderAdult = source.olderAdult(id)

    override suspend fun recordScore(olderAdultId: String, score: Int, date: Instant) {
        source.recordScore(olderAdultId, score, date)
    }

    override suspend fun scoreHistory(olderAdultId: String): List<ScoreRecord> = source.scoreHistory(olderAdultId)
}

class TimelineRepositoryImpl(private val source: MockDataSource) : TimelineRepository {
    override suspend fun events(olderAdultId: String): List<TimelineEvent> = source.events(olderAdultId)

    override suspend fun append(olderAdultId: String, kind: TimelineEventKind, date: Instant): TimelineEvent =
        source.appendEvent(olderAdultId, kind, date)
}
