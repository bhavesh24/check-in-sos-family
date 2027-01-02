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
import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.FamilyMember
import uk.checkinsos.domain.model.Invite
import uk.checkinsos.domain.model.LovedOne
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.model.TimelinePage
import uk.checkinsos.domain.repository.CheckInRepository
import uk.checkinsos.domain.repository.FamilyRepository
import uk.checkinsos.domain.repository.LovedOneRepository
import java.time.Duration
import java.time.Instant
import java.util.UUID

val T0: Instant = Instant.parse("2026-01-15T09:00:00Z")

class TestFailure : Exception("test failure")

/** Someone with these check-ins, given oldest first as score to hours before [T0]. */
fun person(id: String, name: String, vararg checkIns: Pair<Int, Long>): LovedOneStatus {
    val scores = checkIns.map { (score, hoursAgo) -> ScoreRecord(score, T0.minus(Duration.ofHours(hoursAgo))) }
    return LovedOneStatus(LovedOne(id, name, scores.lastOrNull(), missedAfterHours = 24), scores)
}

/** In-memory fake for every repository (test-only). Set [failure] to make every call throw it. */
class FakeStore(
    private var statuses: List<LovedOneStatus> = emptyList(),
    var events: Map<String, List<TimelineEvent>> = emptyMap(),
    private val result: CheckInResult = CheckInResult(76, familyNotified = false),
    private var members: List<FamilyMember> = emptyList(),
    private val pageSize: Int = 50,
) : LovedOneRepository, CheckInRepository, FamilyRepository {
    val codes = mutableListOf<String>()
    val submitted = mutableListOf<CheckInAnswers>()

    /** The id of every check-in sent, including those that failed. */
    val attemptedIds = mutableListOf<UUID>()
    var invitesMade = 0
        private set
    var failure: Exception? = null

    /** When set, every call waits for it, to test a screen while it is loading or sending. */
    var gate: CompletableDeferred<Unit>? = null

    private suspend fun check() {
        gate?.await()
        failure?.let { throw it }
    }

    override suspend fun lovedOnes(): List<LovedOne> = statuses.map { it.lovedOne }.also { check() }
    override suspend fun status(personId: String): LovedOneStatus {
        val status = statuses.firstOrNull { it.lovedOne.id == personId } // the answer is fixed when asked, however late it arrives
        check()
        return status ?: throw DomainException.NotFound(personId)
    }
    override suspend fun timeline(personId: String, before: String?): TimelinePage {
        check()
        val all = events[personId].orEmpty()
        val end = all.indexOfFirst { it.id == before }.takeIf { it >= 0 } ?: all.size
        val start = maxOf(0, end - pageSize)
        return TimelinePage(all.subList(start, end), before = if (start > 0) all[start].id else null)
    }
    override suspend fun follow(code: String): String {
        check()
        codes += code
        return "p-4"
    }
    override suspend fun setMissedAfter(personId: String, hours: Int) {
        check()
        statuses = statuses.map {
            if (it.lovedOne.id == personId) it.copy(lovedOne = it.lovedOne.copy(missedAfterHours = hours)) else it
        }
    }
    override suspend fun stopFollowing(personId: String) {
        check()
        statuses = statuses.filterNot { it.lovedOne.id == personId }
    }
    override suspend fun family(): List<FamilyMember> = members.also { check() }
    override suspend fun remove(linkId: String) {
        check()
        members = members.filterNot { it.id == linkId }
    }

    /** "CODE-1", "CODE-2"…, each lasting a week. */
    override suspend fun createInvite(): Invite {
        check()
        return Invite("CODE-${++invitesMade}", T0.plus(Duration.ofDays(7)))
    }
    override suspend fun submit(id: UUID, answers: CheckInAnswers): CheckInResult {
        attemptedIds += id
        check()
        submitted += answers
        return result
    }
}

/** Runs [load] and looks at the screen while the answer is still on its way. */
fun FakeStore.whileWaiting(load: () -> Unit, look: () -> Unit) {
    val answer = CompletableDeferred<Unit>().also { gate = it }
    load()
    look()
    answer.complete(Unit)
    gate = null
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


