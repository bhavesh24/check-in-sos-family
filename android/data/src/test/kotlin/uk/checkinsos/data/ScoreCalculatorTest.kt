package uk.checkinsos.data

import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ScoreCalculatorTest {
    @Test fun reproducesPrototypeExamples() {
        assertEquals(76, ScoreCalculator.score(CheckInAnswers(PhysicalWellbeing.GOOD, Mood.PLEASANT)))
        assertEquals(38, ScoreCalculator.score(CheckInAnswers(PhysicalWellbeing.ILL, Mood.ANXIOUS)))
    }

    @Test fun scoresStayWithinZeroToHundred() {
        for (p in PhysicalWellbeing.entries) for (m in Mood.entries) {
            assertTrue(ScoreCalculator.score(CheckInAnswers(p, m)) in 0..100)
        }
        assertEquals(100, ScoreCalculator.score(CheckInAnswers(PhysicalWellbeing.FINE, Mood.HAPPY)))
        assertEquals(10, ScoreCalculator.score(CheckInAnswers(PhysicalWellbeing.VERY_SICK, Mood.DEPRESSED)))
    }
}
