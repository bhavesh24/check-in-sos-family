package uk.checkinsos.domain

import uk.checkinsos.domain.model.Assessment
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing
import uk.checkinsos.domain.model.Role
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.model.TimelineSeverity
import uk.checkinsos.domain.service.FixedTimeProvider
import uk.checkinsos.domain.service.ScoreCalculator
import uk.checkinsos.domain.service.SystemTimeProvider
import java.time.Duration
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScoreCalculatorTest {
    @Test fun reproducesPrototypeExamples() {
        assertEquals(76, ScoreCalculator.score(Assessment(PhysicalWellbeing.GOOD, Mood.PLEASANT)))
        assertEquals(38, ScoreCalculator.score(Assessment(PhysicalWellbeing.ILL, Mood.ANXIOUS)))
    }

    @Test fun scoresStayWithinZeroToHundred() {
        for (p in PhysicalWellbeing.entries) for (m in Mood.entries) {
            assertTrue(ScoreCalculator.score(Assessment(p, m)) in 0..100)
        }
        assertEquals(100, ScoreCalculator.score(Assessment(PhysicalWellbeing.FINE, Mood.HAPPY)))
        assertEquals(10, ScoreCalculator.score(Assessment(PhysicalWellbeing.VERY_SICK, Mood.DEPRESSED)))
    }

    @Test fun goodThreshold() {
        for ((score, good) in listOf(69 to false, 70 to true, 100 to true, 0 to false)) {
            assertEquals(good, ScoreCalculator.isGood(score), "score $score")
        }
    }
}

class EntityTest {
    @Test fun timelineCopyAndSeverity() {
        val cases = listOf(
            Triple(TimelineEventKind.Score(38), "Score 38", TimelineSeverity.CRITICAL),
            Triple(TimelineEventKind.Score(76), "Score 76", TimelineSeverity.OK),
            Triple(TimelineEventKind.LowScoreAlert, "You were alerted: low score", TimelineSeverity.CRITICAL),
            Triple(TimelineEventKind.MissedCheckInAlert, "You were alerted: missed check-in", TimelineSeverity.CRITICAL),
        )
        for ((kind, title, severity) in cases) {
            assertEquals(title, kind.title)
            assertEquals(severity, kind.severity, title)
        }
    }

    @Test fun oneRolePerHomeCard() {
        assertEquals(listOf(Role.OLDER_ADULT, Role.FAMILY), Role.entries.toList())
    }

    @Test fun timeProviders() {
        assertEquals(T0, FixedTimeProvider(T0).now())
        assertTrue(abs(Duration.between(SystemTimeProvider.now(), java.time.Instant.now()).seconds) < 5)
    }
}
