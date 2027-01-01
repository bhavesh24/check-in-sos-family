package uk.checkinsos.app.flows

import androidx.compose.ui.test.assertIsSelected
import org.junit.Test
import uk.checkinsos.app.AppContainer

/** Every request fails the first time, then works. */
class OfflineFlowTest : FlowTest() {
    override val container = AppContainer.forTesting(offlineFirstTry = true)

    @Test fun tryAgainOnEveryLovedOneScreen() {
        val robot = home.chooseFamily()
        robot.retryAfterOffline()
        robot.assertLovedOnesShown()

        robot.tap("lovedOnes.row.p-3")
        robot.retryAfterOffline()
        robot.assertTitle("Edith Clarke")

        robot.openTimeline()
        robot.assertMissing("timeline.empty")
        robot.retryAfterOffline()
        robot.assertTimeline(listOf("You were alerted: missed check-in" to "Today, 03:00"))
    }

    @Test fun checkInKeepsTheAnswersAndCanBeSentAgain() {
        val robot = home.chooseOlderAdult().answer("ill", "anxious")
        robot.tap("assessment.submit")
        robot.assertText("error.message", "Can't connect. Check your internet and try again.")
        robot.assertMissing("error.retry")
        robot.node("assessment.physical.ill").assertIsSelected()
        robot.node("assessment.mood.anxious").assertIsSelected()
        robot.submit().assertScore(38, familyNotified = true)
    }
}
