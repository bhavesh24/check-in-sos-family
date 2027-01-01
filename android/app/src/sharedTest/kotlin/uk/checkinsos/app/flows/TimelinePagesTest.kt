package uk.checkinsos.app.flows

import org.junit.Assert.assertTrue
import org.junit.Test
import uk.checkinsos.app.AppContainer

/** Timelines come 5 events at a time instead of 50. */
class TimelinePagesTest : FlowTest() {
    override val container = AppContainer.forTesting(smallPages = true)

    @Test fun showEarlierUntilTheFirstEvent() {
        val robot = home.openLovedOnes().openStatus("p-2", "Arthur Patel").openTimeline()
        robot.assertText("timeline.event.0", "You were alerted: low score", "13 Jan, 06:00")
        robot.assertText("timeline.event.4", "You were alerted: low score", "Today, 06:00")
        robot.assertMissing("timeline.event.5")

        robot.tap("timeline.earlier")
        robot.waitFor("timeline.event.9")
        robot.assertText("timeline.event.0", "Score 66", "11 Jan, 06:00")
        robot.tap("timeline.earlier")
        robot.waitFor("timeline.event.11")
        robot.assertText("timeline.event.0", "Score 74", "9 Jan, 06:00")
        robot.assertMissing("timeline.earlier")
    }
}

/** As above, with each kind of request failing once. */
class TimelinePagesOfflineTest : FlowTest() {
    override val container = AppContainer.forTesting(offlineFirstTry = true, smallPages = true)

    @Test fun anEarlierErrorShowsUnderItsButton() {
        val robot = home.openLovedOnes()
        robot.retryAfterOffline()
        robot.tap("lovedOnes.row.p-2")
        robot.retryAfterOffline()
        robot.openTimeline().retryAfterOffline()

        robot.tap("timeline.earlier")
        robot.assertText("error.message", "Can't connect. Check your internet and try again.")
        robot.assertMissing("error.retry") // "Show earlier" is the way to try again
        fun top(tag: String) = robot.node(tag).fetchSemanticsNode().positionInRoot.y
        assertTrue(top("timeline.earlier") < top("error.message") && top("error.message") < top("timeline.event.0"))

        robot.tap("timeline.earlier")
        robot.waitFor("timeline.event.9")
        robot.assertMissing("error.message")
    }
}
