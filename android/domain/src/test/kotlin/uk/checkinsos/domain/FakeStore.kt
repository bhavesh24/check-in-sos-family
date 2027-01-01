package uk.checkinsos.domain

import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.OlderAdult
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.repository.OlderAdultRepository
import uk.checkinsos.domain.repository.TimelineRepository
import java.time.Instant

val T0: Instant = Instant.parse("2026-01-15T09:00:00Z")

fun adult(id: String, name: String, score: Int?) = OlderAdult(id, name, score)

/** One in-memory fake that implements every repository interface (test-only). */
class FakeStore(adults: List<OlderAdult> = emptyList()) : OlderAdultRepository, TimelineRepository {
    val adults = adults.toMutableList()
    val events = mutableListOf<TimelineEvent>()
    val history = mutableListOf<ScoreRecord>()
    val kinds get() = events.map { it.kind }

    override suspend fun lovedOnes() = adults.toList()
    override suspend fun olderAdult(id: String) = adults.firstOrNull { it.id == id } ?: throw DomainException.NotFound(id)
    override suspend fun recordScore(olderAdultId: String, score: Int, date: Instant) {
        val i = indexOf(olderAdultId)
        adults[i] = adults[i].copy(latestScore = score, lastCheckIn = date)
        history.add(ScoreRecord(score, date))
    }
    override suspend fun scoreHistory(olderAdultId: String) = history.toList()
    override suspend fun events(olderAdultId: String) = events.filter { it.olderAdultId == olderAdultId }
    override suspend fun append(olderAdultId: String, kind: TimelineEventKind, date: Instant) =
        TimelineEvent("e${events.size}", olderAdultId, date, kind).also { events.add(it) }

    private fun indexOf(id: String) = adults.indexOfFirst { it.id == id }.also { if (it < 0) throw DomainException.NotFound(id) }
}
