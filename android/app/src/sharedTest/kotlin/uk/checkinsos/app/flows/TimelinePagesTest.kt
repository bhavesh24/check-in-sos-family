package uk.checkinsos.app.flows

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
