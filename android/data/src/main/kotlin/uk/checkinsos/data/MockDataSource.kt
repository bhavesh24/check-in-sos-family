package uk.checkinsos.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.OlderAdult
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.model.TimelineEventKind
import java.time.Duration
import java.time.Instant

/**
 * In-memory store seeded with [MockFixtures]. Swap for an API/Firebase data source later
 * without touching Domain or Presentation. All access is serialised by a [Mutex].
 *
 * @param now reference time the seeded timeline is relative to.
 */
class MockDataSource(now: Instant = MockFixtures.FIXED_NOW) {
    private val mutex = Mutex()
    private val scores: MutableMap<String, MutableList<ScoreRecord>> = MockFixtures.scoreHistory()
        .groupByTo(mutableMapOf(), { it.olderAdultId }) {
            ScoreRecord(it.score, now.minus(Duration.ofMinutes(it.minutesBefore)))
        }
    private val olderAdults = MockFixtures.olderAdults()
        .map { it.copy(lastCheckIn = scores[it.id]?.lastOrNull()?.date) }
        .toMutableList()
    private val events: MutableList<TimelineEvent> = MockFixtures.timeline().mapIndexed { index, seed ->
        TimelineEvent("event-${index + 1}", seed.olderAdultId, now.minus(Duration.ofMinutes(seed.minutesBefore)), seed.kind)
    }.toMutableList()
    private var nextEventId = events.size + 1

    // Older adults

    suspend fun allOlderAdults(): List<OlderAdult> = mutex.withLock { olderAdults.toList() }

    suspend fun olderAdult(id: String): OlderAdult = mutex.withLock { findOlderAdult(id) }

    suspend fun recordScore(olderAdultId: String, score: Int, date: Instant) = mutex.withLock {
        val index = olderAdults.indexOfFirst { it.id == olderAdultId }
        if (index < 0) throw DomainException.NotFound(olderAdultId)
        olderAdults[index] = olderAdults[index].copy(latestScore = score, lastCheckIn = date)
        scores.getOrPut(olderAdultId) { mutableListOf() }.add(ScoreRecord(score, date))
    }

    suspend fun scoreHistory(olderAdultId: String): List<ScoreRecord> = mutex.withLock {
        findOlderAdult(olderAdultId)
        scores[olderAdultId].orEmpty().toList()
    }

    // Timeline

    suspend fun events(olderAdultId: String): List<TimelineEvent> =
        mutex.withLock { events.filter { it.olderAdultId == olderAdultId } }

    suspend fun appendEvent(olderAdultId: String, kind: TimelineEventKind, date: Instant): TimelineEvent =
        mutex.withLock {
            TimelineEvent("event-${nextEventId++}", olderAdultId, date, kind).also { events.add(it) }
        }

    private fun findOlderAdult(id: String): OlderAdult =
        olderAdults.firstOrNull { it.id == id } ?: throw DomainException.NotFound(id)
}
