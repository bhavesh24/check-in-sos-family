import XCTest

final class FamilyFlowTests: UITestCase {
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
}
