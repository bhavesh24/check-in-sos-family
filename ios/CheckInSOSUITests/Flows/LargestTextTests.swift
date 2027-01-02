import XCTest

/// The largest accessibility text size: nothing may run off the sides of the screen.
final class LargestTextTests: UITestCase {
    override var extraArguments: [String] {
        ["-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXXXL"]
    }

    func testACodeErrorScrollsIntoView() {
        home.openLovedOnes().add(code: "WRONG")
        Robot(app).assertScrolledIntoView("redeem.error")
    }

    func testTimelineRowsFitTheScreen() {
        let robot = home.openLovedOnes().openStatus("p-1", name: "Margaret Wilson").openTimeline()
        let yesterday = robot.waitFor("timeline.event.6"), screen = app.windows.firstMatch.frame
        XCTAssertEqual(yesterday.label, "Score 78, Yesterday, 08:00")
        XCTAssertGreaterThanOrEqual(yesterday.frame.minX, screen.minX)
        XCTAssertLessThanOrEqual(yesterday.frame.maxX, screen.maxX)
    }
}
