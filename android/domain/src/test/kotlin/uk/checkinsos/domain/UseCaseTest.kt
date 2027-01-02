package uk.checkinsos.domain

import kotlinx.coroutines.test.runTest
import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.FamilyMember
import uk.checkinsos.domain.model.Invite
import uk.checkinsos.domain.model.LovedOne
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.usecase.CreateInvite
import uk.checkinsos.domain.usecase.FollowLovedOne
import uk.checkinsos.domain.usecase.GetFamily
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import uk.checkinsos.domain.usecase.GetLovedOnes
import uk.checkinsos.domain.usecase.GetTimeline
import uk.checkinsos.domain.usecase.RemoveFamilyMember
import uk.checkinsos.domain.usecase.SetMissedAfter
import uk.checkinsos.domain.usecase.StopFollowing
import uk.checkinsos.domain.usecase.SubmitCheckIn
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class SubmitCheckInTest {
    @Test fun sendsTheAnswersAndReturnsWhatTheServerDecided() = runTest {
        val store = FakeStore(result = CheckInResult(38, familyNotified = true))
        val answers = CheckInAnswers(PhysicalWellbeing.ILL, Mood.ANXIOUS)
        val id = UUID.randomUUID()
        assertEquals(CheckInResult(38, familyNotified = true), SubmitCheckIn(store)(id, answers))
        assertEquals(listOf(id to answers), store.submitted)
    }
}

class FamilyUseCaseTest {
    private val store = FakeStore(members = listOf(FamilyMember("l-1", "Priya Shah", T0), FamilyMember("l-2", "Leo Taylor", T0)))

    @Test fun removesOnlyThatPerson() = runTest {
        RemoveFamilyMember(store)("l-1")
        assertEquals(listOf("l-2"), GetFamily(store)().map { it.id })
    }

    @Test fun someoneAlreadyRemovedCountsAsRemoved() = runTest {
        RemoveFamilyMember(store)("gone")
        assertFailsWith<DomainException.Offline> { RemoveFamilyMember(store)("offline") }
        assertEquals(2, GetFamily(store)().size)
    }

    @Test fun createsAnInvite() = runTest {
        assertEquals(Invite("7KQ2M-X9D4R", T0), CreateInvite(store)())
    }
}

class LovedOneUseCaseTest {
    private val margaret =
        LovedOneStatus(LovedOne("p-1", "Margaret", ScoreRecord(76, T0), missedAfterHours = 24), listOf(ScoreRecord(76, T0)))
    private val arthur = LovedOneStatus(LovedOne("p-2", "Arthur", null, missedAfterHours = 24), emptyList())

    @Test fun lovedOnesAndStatus() = runTest {
        val store = FakeStore(statuses = listOf(margaret, arthur))
        assertEquals(listOf("p-1", "p-2"), GetLovedOnes(store)().map { it.id })
        assertEquals(arthur, GetLovedOneStatus(store)("p-2"))
        assertFailsWith<DomainException.NotFound> { GetLovedOneStatus(store)("x") }
    }

    @Test fun timelineIsOldestFirstWithACheckInBeforeItsAlert() = runTest {
        val store = FakeStore(
            events = mapOf(
                "p-1" to listOf(
                    TimelineEvent("c", T0, TimelineEventKind.MissedCheckInAlert),
                    TimelineEvent("a", T0.minusSeconds(60), TimelineEventKind.Score(30)),
                    TimelineEvent("b", T0.minusSeconds(60), TimelineEventKind.LowScoreAlert),
                ),
                "p-2" to listOf(TimelineEvent("d", T0, TimelineEventKind.Score(80))),
            ),
        )
        assertEquals(listOf("a", "b", "c"), GetTimeline(store)("p-1").events.map { it.id })
    }

    @Test fun timelineGoesBackAPageAtATime() = runTest {
        val events = (0L..4L).map { TimelineEvent("e$it", T0.plusSeconds(it), TimelineEventKind.Score(80)) }
        val getTimeline = GetTimeline(FakeStore(events = mapOf("p-1" to events), pageSize = 3))
        val latest = getTimeline("p-1")
        assertEquals(listOf("e2", "e3", "e4"), latest.events.map { it.id })
        val earlier = getTimeline("p-1", before = latest.before)
        assertEquals(listOf("e0", "e1"), earlier.events.map { it.id })
        assertNull(earlier.before)
    }

    @Test fun followingSendsTheCodeWithoutSpacesAroundIt() = runTest {
        val store = FakeStore()
        assertEquals("p-4", FollowLovedOne(store)(" ABCDE-12345\n"))
        assertEquals(listOf("ABCDE-12345"), store.followed)
    }

    @Test fun missedCheckInHoursAreForOnePerson() = runTest {
        val store = FakeStore()
        SetMissedAfter(store)("p-2", hours = 36)
        assertEquals(mapOf("p-2" to 36), store.missedAfter)
    }

    @Test fun stoppingLeavesTheOthersAndAlreadyStoppedCounts() = runTest {
        val store = FakeStore(statuses = listOf(margaret, arthur))
        val stop = StopFollowing(store)
        stop("p-1")
        stop("p-1")
        assertEquals(listOf("p-2"), GetLovedOnes(store)().map { it.id })
        assertFailsWith<DomainException.Offline> { stop("offline") }
    }
}
