package uk.checkinsos.app.robots

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.ComposeTestRule

class OlderAdultRobot(rule: ComposeTestRule) : Robot(rule) {
    fun assertAssessmentShown() = apply {
        assertTitle("Assessment")
        assertStep(1, of = 2)
    }

    fun answer(physical: String, mood: String) = apply {
        tap("assessment.physical.$physical")
        tap("assessment.mood.$mood")
        node("assessment.physical.$physical").assertIsSelected()
        node("assessment.mood.$mood").assertIsSelected()
    }

    fun submit() = apply {
        tap("assessment.submit")
        assertTitle("Score")
        assertStep(2, of = 2)
    }

    fun assertScore(score: Int, familyNotified: Boolean) = apply {
        assertLabel("score.value", "Score $score out of 100")
        if (familyNotified) {
            assertText("score.familyNotified", "We're letting your family know you may need them.")
        } else {
            assertMissing("score.familyNotified")
        }
        if (score >= 70) {
            assertText("score.reassurance", "You're doing well today.")
        } else {
            assertMissing("score.reassurance")
        }
    }

    fun done() = HomeRobot(rule).also { tap("score.done") }
}
