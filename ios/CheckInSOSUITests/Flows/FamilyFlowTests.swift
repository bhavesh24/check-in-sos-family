import XCTest

final class FamilyFlowTests: UITestCase {
    func testStatusShowsScoreAndCheckIns() {
        home.chooseFamily()
            .assertLovedOnesShown()
            .openStatus("oa-1", name: "Margaret Wilson")
            .assertStatus(scoreLabel: "Score 76 out of 100")
            .assertCheckIns(lastCheckIn: "Last check-in Today, 08:00",
                            trend: "Recent check-ins: 72, 70, 74, 68, 73, 78, 76")
    }

    func testTimelineShowsEventsInOrder() {
        home.chooseFamily()
            .openStatus("oa-2", name: "Arthur Patel")
            .assertStatus(scoreLabel: "Score 38 out of 100")
            .openTimeline()
            .assertTimeline([
                "Score 38, 06:00",
                "You were alerted: low score, 06:00",
            ])
    }

    func testPersonWithoutScoreHasEmptyTimeline() {
        let robot = home.chooseFamily()
            .openStatus("oa-3", name: "Edith Clarke")
            .assertStatus(scoreLabel: "No score yet")
            .assertCheckIns(lastCheckIn: "No check-in yet", trend: nil)
            .openTimeline()
        robot.assertLabel("timeline.empty", "No events yet")
        robot.assertMissing("timeline.event.0")
    }
}
