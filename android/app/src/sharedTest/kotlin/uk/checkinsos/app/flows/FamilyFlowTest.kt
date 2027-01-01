package uk.checkinsos.app.flows

import org.junit.Test

class FamilyFlowTest : FlowTest() {
    @Test fun statusShowsScoreAndCheckIns() {
        home.openLovedOnes()
            .assertLovedOnesShown()
            .openStatus("p-1", "Margaret Wilson")
            .assertStatus("Score 76 out of 100")
            .assertCheckIns("Last check-in Today, 08:00", "Recent check-ins: 72, 70, 74, 68, 73, 78, 76")
    }

    @Test fun timelineShowsEventsInOrder() {
        home.openLovedOnes()
            .openStatus("p-2", "Arthur Patel")
            .assertStatus("Score 38 out of 100")
            .openTimeline()
            .assertTimeline(
                listOf(
                    "Score 74" to "9 Jan, 06:00",
                    "Score 71" to "10 Jan, 06:00",
                    "Score 66" to "11 Jan, 06:00",
                    "You were alerted: low score" to "11 Jan, 06:00",
                    "Score 60" to "12 Jan, 06:00",
                    "You were alerted: low score" to "12 Jan, 06:00",
                    "Score 52" to "13 Jan, 06:00",
                    "You were alerted: low score" to "13 Jan, 06:00",
                    "Score 45" to "Yesterday, 06:00",
                    "You were alerted: low score" to "Yesterday, 06:00",
                    "Score 38" to "Today, 06:00",
                    "You were alerted: low score" to "Today, 06:00",
                ),
            )
    }

    @Test fun personWhoNeverCheckedInHasAMissedCheckIn() {
        home.openLovedOnes()
            .openStatus("p-3", "Edith Clarke")
            .assertStatus("No score yet")
            .assertCheckIns("No check-in yet", null)
            .openTimeline()
            .assertTimeline(listOf("You were alerted: missed check-in" to "Today, 03:00"))
    }
}
