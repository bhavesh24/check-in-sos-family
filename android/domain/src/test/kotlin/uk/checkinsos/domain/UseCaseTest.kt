package uk.checkinsos.domain

import uk.checkinsos.domain.model.Assessment
import uk.checkinsos.domain.model.AssessmentResult
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.service.FixedTimeProvider
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import uk.checkinsos.domain.usecase.GetLovedOnes
import uk.checkinsos.domain.usecase.GetScoreHistory
import uk.checkinsos.domain.usecase.GetTimeline
import uk.checkinsos.domain.usecase.SubmitAssessment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

private val time = FixedTimeProvider(T0)

class SubmitAssessmentTest {
    private val store = FakeStore(listOf(adult("oa-1", "Margaret", null)))
    private val submit = SubmitAssessment(store, store, time)

    @Test fun goodScoreDoesNotNotify() = runTest {
        val result = submit("oa-1", Assessment(PhysicalWellbeing.GOOD, Mood.PLEASANT))
        assertEquals(AssessmentResult(76, familyNotified = false), result)
        assertEquals(76, store.olderAdult("oa-1").latestScore)
        assertEquals(T0, store.olderAdult("oa-1").lastCheckIn)
        assertEquals(listOf(ScoreRecord(76, T0)), store.history)
        assertEquals(listOf<TimelineEventKind>(TimelineEventKind.Score(76)), store.kinds)
    }

    @Test fun lowScoreAlertsFamily() = runTest {
        val result = submit("oa-1", Assessment(PhysicalWellbeing.ILL, Mood.ANXIOUS))
        assertEquals(AssessmentResult(38, familyNotified = true), result)
        assertEquals(listOf(TimelineEventKind.Score(38), TimelineEventKind.LowScoreAlert), store.kinds)
        assertEquals(listOf(T0, T0), store.events.map { it.date })
    }

    @Test fun unknownOlderAdultThrows() = runTest {
        val error = assertFailsWith<DomainException.NotFound> { submit("nope", Assessment(PhysicalWellbeing.FINE, Mood.HAPPY)) }
        assertEquals("nope", error.id)
        assertEquals(emptyList(), store.events)
    }
}

class FamilyUseCaseTest {
    private val store = FakeStore(listOf(adult("oa-1", "Margaret", 76), adult("oa-2", "Arthur", 38)))

    @Test fun lovedOnesAndStatus() = runTest {
        assertEquals(listOf("oa-1", "oa-2"), GetLovedOnes(store)().map { it.id })
        assertEquals(38, GetLovedOneStatus(store)("oa-2").latestScore)
    }

    @Test fun scoreHistoryIsTheLatestSevenOldestFirst() = runTest {
        // Stored newest first, so the use case has to sort.
        for (day in 0..8) store.recordScore("oa-1", 60 + day, T0.minusSeconds(day * 86_400L))
        val history = GetScoreHistory(store)("oa-1")
        assertEquals(listOf(66, 65, 64, 63, 62, 61, 60), history.map { it.score })
        assertEquals(T0, history.last().date)
    }

    @Test fun timelineIsSortedOldestFirst() = runTest {
        store.append("oa-1", TimelineEventKind.LowScoreAlert, T0)
        store.append("oa-1", TimelineEventKind.Score(30), T0.minusSeconds(60))
        store.append("oa-2", TimelineEventKind.MissedCheckInAlert, T0)
        assertEquals(
            listOf(TimelineEventKind.Score(30), TimelineEventKind.LowScoreAlert),
            GetTimeline(store)("oa-1").map { it.kind },
        )
    }
}
