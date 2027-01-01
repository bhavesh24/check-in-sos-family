package uk.checkinsos.data

import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing

/**
 * Stands in for the server, which works out the real score: turns the answers into a 0–100 score.
 *
 * PLACEHOLDER FORMULA: none is specified. Weights were chosen so the prototype's examples reproduce
 * (Good + Pleasant = 76, Ill + Anxious = 38). Needs clinical input — see `docs/rules.md` in check-in-sos-backend.
 */
internal object ScoreCalculator {
    fun score(answers: CheckInAnswers): Int = points(answers.physical) + points(answers.mood)

    private fun points(physical: PhysicalWellbeing): Int = when (physical) {
        PhysicalWellbeing.FINE -> 50
        PhysicalWellbeing.GOOD -> 38
        PhysicalWellbeing.ILL -> 20
        PhysicalWellbeing.VERY_SICK -> 5
    }

    private fun points(mood: Mood): Int = when (mood) {
        Mood.HAPPY -> 50
        Mood.PLEASANT -> 38
        Mood.ANXIOUS -> 18
        Mood.DEPRESSED -> 5
    }
}
