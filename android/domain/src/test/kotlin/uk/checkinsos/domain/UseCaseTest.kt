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
import uk.checkinsos.domain.usecase.GetFamily
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import uk.checkinsos.domain.usecase.GetLovedOnes
import uk.checkinsos.domain.usecase.GetTimeline
import uk.checkinsos.domain.usecase.RemoveFamilyMember
import uk.checkinsos.domain.usecase.SubmitCheckIn
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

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
        LovedOneStatus(LovedOne("p-1", "Margaret", ScoreRecord(76, T0)), listOf(ScoreRecord(76, T0)))
    private val arthur = LovedOneStatus(LovedOne("p-2", "Arthur", null), emptyList())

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
        assertEquals(listOf("a", "b", "c"), GetTimeline(store)("p-1").map { it.id })
    }
}
