package uk.checkinsos.app.flows

import androidx.compose.ui.test.assertTextContains
import org.junit.Test
import uk.checkinsos.app.robots.LovedOnesRobot

class LovedOnesFlowTest : FlowTest() {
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

    @Test fun addingALovedOneWithACode() {
        val robot = home.openLovedOnes().assertLovedOnesShown()
        robot.add("7KQ2M-X9D4R")
        robot.assertText("redeem.error", "That's your own code. Give it to a family member.")
        robot.enterCode("WRONG")
        robot.assertText("redeem.error", "That code doesn't work. Ask for a new one.")
        robot.enterCode("ABCDE-12345")
        robot.assertTitle("Joan Price")
        robot.assertStatus("No score yet").assertMissedAfter(24).openTimeline()
        robot.assertText("timeline.empty", "No events yet")
        robot.back(::LovedOnesRobot).back(::LovedOnesRobot).assertLovedOnesShown() // not to the code
        robot.waitFor("lovedOnes.row.p-4").assertTextContains("Joan Price")
    }

    @Test fun changingMissedCheckInHours() {
        val robot = home.openLovedOnes().openStatus("p-1", "Margaret Wilson").assertMissedAfter(24)
        robot.chooseMissedAfter(36).assertMissedAfter(36)
        robot.back(::LovedOnesRobot).openStatus("p-1", "Margaret Wilson").assertMissedAfter(36)
        robot.back(::LovedOnesRobot).openStatus("p-2", "Arthur Patel").assertMissedAfter(24)
    }

    @Test fun stoppingFollowingEveryone() {
        val robot = home.openLovedOnes().openStatus("p-1", "Margaret Wilson")
        robot.stopFollowing("Margaret Wilson", confirm = false).assertTitle("Margaret Wilson")
        robot.stopFollowing("Margaret Wilson")
        robot.assertTitle("Loved ones")
        robot.assertMissing("lovedOnes.row.p-1")
        for ((id, name) in listOf("p-2" to "Arthur Patel", "p-3" to "Edith Clarke")) robot.openStatus(id, name).stopFollowing(name)
        robot.assertText("lovedOnes.empty", "You aren't following anyone yet. Ask your loved one for a code.")
    }
}
