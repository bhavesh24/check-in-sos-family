package uk.checkinsos.app.robots

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.ComposeTestRule

class CheckInRobot(rule: ComposeTestRule) : Robot(rule) {
    fun assertCheckInShown() = apply {
        assertTitle("Check-in")
        assertStep(1, of = 2)
    }

    fun answer(physical: String, mood: String) = apply {
        tap("checkIn.physical.$physical")
        tap("checkIn.mood.$mood")
        node("checkIn.physical.$physical").assertIsSelected()
        node("checkIn.mood.$mood").assertIsSelected()
    }

    fun submit() = apply {
        tap("checkIn.submit")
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
        if (score < 70) {
            assertText("score.urgentHelp", "If you need urgent help, call 999. For medical advice, call 111.")
        } else {
            assertMissing("score.urgentHelp")
        }
        if (score < 70 && !familyNotified) {
            assertText("score.noFamily", "Nobody was told, because you haven't added any family yet.")
        } else {
            assertMissing("score.noFamily")
            assertMissing("score.addFamily")
        }
    }

    fun addFamily() = MyFamilyRobot(rule).also { tap("score.addFamily") }
    fun done() = HomeRobot(rule).also { tap("score.done") }
}
