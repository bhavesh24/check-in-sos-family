package uk.checkinsos.app.fakes

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.OlderAdult
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.repository.OlderAdultRepository
import uk.checkinsos.domain.repository.TimelineRepository
import java.time.Instant

val T0: Instant = Instant.parse("2026-01-15T09:00:00Z")

class TestFailure : Exception("test failure")

fun adult(id: String, name: String, score: Int?) = OlderAdult(id, name, score)

/** In-memory fake for every repository (test-only). Set [failing] to make every call throw. */
class FakeStore(
    adults: List<OlderAdult> = listOf(adult("oa-1", "Margaret Wilson", 76), adult("oa-2", "Arthur Patel", 38)),
) : OlderAdultRepository, TimelineRepository {
    val adults = adults.toMutableList()
    val events = mutableListOf<TimelineEvent>()
    val history = mutableListOf<ScoreRecord>()
    var failing = false

    /** When set, every save waits for it, to test a screen while it is sending. */
    var saveGate: CompletableDeferred<Unit>? = null

    val kinds: List<TimelineEventKind> get() = events.map { it.kind }

    private fun check() {
        if (failing) throw TestFailure()
    }

    override suspend fun lovedOnes(): List<OlderAdult> = adults.toList().also { check() }
    override suspend fun olderAdult(id: String): OlderAdult {
        check()
        return adults.firstOrNull { it.id == id } ?: throw DomainException.NotFound(id)
    }
    override suspend fun recordScore(olderAdultId: String, score: Int, date: Instant) {
        saveGate?.await()
        val updated = olderAdult(olderAdultId).copy(latestScore = score, lastCheckIn = date)
        adults[adults.indexOfFirst { it.id == olderAdultId }] = updated
        history.add(ScoreRecord(score, date))
    }
    override suspend fun scoreHistory(olderAdultId: String): List<ScoreRecord> = history.toList().also { check() }
    override suspend fun events(olderAdultId: String): List<TimelineEvent> {
        check()
        return events.filter { it.olderAdultId == olderAdultId }
    }
    override suspend fun append(olderAdultId: String, kind: TimelineEventKind, date: Instant): TimelineEvent {
        check()
        return TimelineEvent("e${events.size}", olderAdultId, date, kind).also { events += it }
    }
}

/** Runs `viewModelScope` work eagerly on an unconfined test dispatcher. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(UnconfinedTestDispatcher())
    override fun finished(description: Description) = Dispatchers.resetMain()
}

/** Collects every event a ViewModel sends during the test. */
@OptIn(ExperimentalCoroutinesApi::class)
fun <E> TestScope.collect(events: Flow<E>): List<E> {
    val received = mutableListOf<E>()
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { events.collect { received += it } }
    return received
}


