package uk.checkinsos.app.flows

import androidx.compose.ui.test.assertIsSelected
import org.junit.Test
import uk.checkinsos.app.AppContainer

/** Every request fails the first time, then works. */
class OfflineFlowTest : FlowTest() {
    override val container = AppContainer.forTesting(offlineFirstTry = true)

    @Test fun tryAgainOnEveryLovedOneScreen() {
        val robot = home.openLovedOnes()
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

    @Test fun tryAgainInMyFamily() {
        val robot = home.openMyFamily()
        robot.assertMissing("family.empty")
        robot.retryAfterOffline()
        robot.assertPriyaShown()

        robot.removePriya()
        robot.assertText("error.message", "Can't connect. Check your internet and try again.")
        robot.assertMissing("error.retry") // Remove is the way to try again
        robot.assertPriyaShown()

        val invite = robot.invite()
        invite.assertEnabled("invite.share", false)
        invite.retryAfterOffline()
        invite.assertCode("7KQ2M-X9D4R")
    }

    @Test fun checkInKeepsTheAnswersAndCanBeSentAgain() {
        val robot = home.openCheckIn().answer("ill", "anxious")
        robot.tap("checkIn.submit")
        robot.assertText("error.message", "Can't connect. Check your internet and try again.")
        robot.assertMissing("error.retry")
        robot.node("checkIn.physical.ill").assertIsSelected()
        robot.node("checkIn.mood.anxious").assertIsSelected()
        robot.submit().assertScore(38, familyNotified = true)
    }
}
