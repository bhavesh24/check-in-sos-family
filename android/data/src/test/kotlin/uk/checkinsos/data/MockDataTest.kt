package uk.checkinsos.data

import kotlinx.coroutines.test.runTest
import uk.checkinsos.domain.model.Assessment
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.service.FixedTimeProvider
import uk.checkinsos.domain.usecase.SubmitAssessment
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MockDataTest {
    private val source = MockDataSource()
    private val adults = OlderAdultRepositoryImpl(source)
    private val timeline = TimelineRepositoryImpl(source)

    @Test fun seedMatchesSpec() = runTest {
        val lovedOnes = adults.lovedOnes()
        assertEquals(listOf("Margaret Wilson", "Arthur Patel", "Edith Clarke"), lovedOnes.map { it.name })
        assertEquals(listOf(76, 38, null), lovedOnes.map { it.latestScore })
        assertEquals("oa-1", MockFixtures.CURRENT_OLDER_ADULT_ID)
        assertEquals(Instant.parse("2026-01-15T09:00:00Z"), MockFixtures.FIXED_NOW)
    }

    @Test fun seededScoreHistoryEndsAtTheLatestScore() = runTest {
        val now = MockFixtures.FIXED_NOW
        val margaret = adults.scoreHistory("oa-1")
        assertEquals(listOf(72, 70, 74, 68, 73, 78, 76), margaret.map { it.score })
        assertEquals(now.minusSeconds(3600), margaret.last().date)
        assertEquals(now.minusSeconds(3600 + 6 * 86_400L), margaret.first().date)
        assertEquals(listOf(74, 71, 66, 60, 52, 45, 38), adults.scoreHistory("oa-2").map { it.score })
        assertTrue(adults.scoreHistory("oa-3").isEmpty())
        assertEquals(listOf(now.minusSeconds(3600), now.minusSeconds(3 * 3600), null), adults.lovedOnes().map { it.lastCheckIn })
    }

    @Test fun seededTimelineMatchesSpec() = runTest {
        val events = timeline.events("oa-2")
        assertEquals(
            listOf("Score 38", "You were alerted: low score"),
            events.map { it.kind.title },
        )
        assertEquals(MockFixtures.FIXED_NOW.minusSeconds(3 * 3600), events.first().date)
        assertTrue(timeline.events("oa-3").isEmpty())
        val added = timeline.append("oa-3", TimelineEventKind.MissedCheckInAlert, MockFixtures.FIXED_NOW)
        assertEquals("event-4", added.id)
        assertEquals(listOf(added), timeline.events("oa-3"))
    }

    @Test fun updatesScore() = runTest {
        adults.recordScore("oa-3", 55, MockFixtures.FIXED_NOW)
        assertEquals(listOf(ScoreRecord(55, MockFixtures.FIXED_NOW)), adults.scoreHistory("oa-3"))
        assertEquals(MockFixtures.FIXED_NOW, adults.olderAdult("oa-3").lastCheckIn)
        assertEquals(55, adults.olderAdult("oa-3").latestScore)
    }

    @Test fun missingIdsThrowNotFound() = runTest {
        assertFailsWith<DomainException.NotFound> { adults.olderAdult("x") }
        assertFailsWith<DomainException.NotFound> { adults.recordScore("x", 1, MockFixtures.FIXED_NOW) }
        assertFailsWith<DomainException.NotFound> { adults.scoreHistory("x") }
    }

    @Test fun endToEndWithRealRepositories() = runTest {
        val submit = SubmitAssessment(adults, timeline, FixedTimeProvider(MockFixtures.FIXED_NOW))
        val result = submit(MockFixtures.CURRENT_OLDER_ADULT_ID, Assessment(PhysicalWellbeing.ILL, Mood.ANXIOUS))
        assertTrue(result.familyNotified)
        assertEquals(
            listOf(TimelineEventKind.Score(38), TimelineEventKind.LowScoreAlert),
            timeline.events("oa-1").map { it.kind }.takeLast(2),
        )
    }
}
