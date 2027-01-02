import XCTest

final class LovedOnesFlowTests: UITestCase {
    func testStatusShowsScoreAndCheckIns() {
        home.openLovedOnes()
            .assertLovedOnesShown()
            .openStatus("p-1", name: "Margaret Wilson")
            .assertStatus(scoreLabel: "Score 76 out of 100")
            .assertCheckIns(lastCheckIn: "Last check-in Today, 08:00",
                            trend: "Recent check-ins: 72, 70, 74, 68, 73, 78, 76")
    }

    func testTimelineShowsEventsInOrder() {
        home.openLovedOnes()
            .openStatus("p-2", name: "Arthur Patel")
            .assertStatus(scoreLabel: "Score 38 out of 100")
            .openTimeline()
            .assertTimeline([
                "Score 74, 9 Jan, 06:00",
                "Score 71, 10 Jan, 06:00",
                "Score 66, 11 Jan, 06:00",
                "You were alerted: low score, 11 Jan, 06:00",
                "Score 60, 12 Jan, 06:00",
                "You were alerted: low score, 12 Jan, 06:00",
                "Score 52, 13 Jan, 06:00",
                "You were alerted: low score, 13 Jan, 06:00",
                "Score 45, Yesterday, 06:00",
                "You were alerted: low score, Yesterday, 06:00",
                "Score 38, Today, 06:00",
                "You were alerted: low score, Today, 06:00",
            ])
    }

    func testPersonWhoNeverCheckedInHasAMissedCheckIn() {
        home.openLovedOnes()
            .openStatus("p-3", name: "Edith Clarke")
            .assertStatus(scoreLabel: "No score yet")
            .assertCheckIns(lastCheckIn: "No check-in yet", trend: nil)
            .openTimeline()
            .assertTimeline(["You were alerted: missed check-in, Today, 03:00"])
    }

    func testAddingALovedOneWithACode() {
        let robot = home.openLovedOnes().assertLovedOnesShown()
        robot.add(code: "7KQ2M-X9D4R")
        robot.assertLabel("redeem.error", "That's your own code. Give it to a family member.")
        robot.enterCode("WRONG")
        XCTAssertTrue(robot.element("redeem.error").wait(for: \.label, toEqual: "That code doesn't work. Ask for a new one.", timeout: 5))
        robot.enterCode("ABCDE-12345")
        robot.assertTitle("Joan Price")
        robot.assertStatus(scoreLabel: "No score yet").assertMissedAfter(24)
            .openTimeline()
        robot.assertLabel("timeline.empty", "No events yet")
        robot.back(to: LovedOnesRobot.self).back(to: LovedOnesRobot.self).assertLovedOnesShown() // not to the code
        XCTAssertTrue(robot.waitFor("lovedOnes.row.p-4").label.contains("Joan Price"))
    }

    func testChangingMissedCheckInHours() {
        let robot = home.openLovedOnes().openStatus("p-1", name: "Margaret Wilson").assertMissedAfter(24)
        robot.chooseMissedAfter(36)
        robot.assertMissedAfter(36)
        robot.back(to: LovedOnesRobot.self).openStatus("p-1", name: "Margaret Wilson").assertMissedAfter(36)
        robot.back(to: LovedOnesRobot.self).openStatus("p-2", name: "Arthur Patel").assertMissedAfter(24)
    }

    func testStoppingFollowingEveryone() {
        let robot = home.openLovedOnes().openStatus("p-1", name: "Margaret Wilson")
        robot.stopFollowing("Margaret Wilson", confirm: false)
        robot.assertTitle("Margaret Wilson")
        robot.stopFollowing("Margaret Wilson")
        robot.assertTitle("Loved ones")
        XCTAssertTrue(robot.element("lovedOnes.row.p-1").waitForNonExistence(timeout: 5))
        for (id, name) in [("p-2", "Arthur Patel"), ("p-3", "Edith Clarke")] {
            robot.openStatus(id, name: name).stopFollowing(name)
        }
        robot.assertLabel("lovedOnes.empty", "You aren't following anyone yet. Ask your loved one for a code.")
    }
}
