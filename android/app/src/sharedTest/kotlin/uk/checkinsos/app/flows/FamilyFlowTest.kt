package uk.checkinsos.app.flows

import org.junit.Test

class FamilyFlowTest : FlowTest() {
    @Test fun statusShowsScoreAndCheckIns() {
        home.chooseFamily()
            .assertLovedOnesShown()
            .openStatus("oa-1", "Margaret Wilson")
            .assertStatus("Score 76 out of 100")
            .assertCheckIns("Last check-in Today, 08:00", "Recent check-ins: 72, 70, 74, 68, 73, 78, 76")
    }

    @Test fun timelineShowsEventsInOrder() {
        home.chooseFamily()
            .openStatus("oa-2", "Arthur Patel")
            .assertStatus("Score 38 out of 100")
            .openTimeline()
            .assertTimeline(
                listOf(
                    "Score 38" to "06:00",
                    "You were alerted: low score" to "06:00",
                ),
            )
    }

    @Test fun personWithoutScoreHasEmptyTimeline() {
        val robot = home.chooseFamily()
            .openStatus("oa-3", "Edith Clarke")
            .assertStatus("No score yet")
            .assertCheckIns("No check-in yet", null)
            .openTimeline()
        robot.assertText("timeline.empty", "No events yet")
        robot.assertMissing("timeline.event.0")
    }
}
