import XCTest

/// Timelines come 5 events at a time (`-small-pages`) instead of 50.
final class TimelinePagesTests: UITestCase {
    override var extraArguments: [String] { ["-small-pages"] }

    override func tearDownWithError() throws {
        XCUIDevice.shared.orientation = .portrait
        try super.tearDownWithError()
    }

    func testShowEarlierUntilTheFirstEvent() {
        let robot = home.openLovedOnes().openStatus("p-2", name: "Arthur Patel").openTimeline()
        robot.assertLabel("timeline.event.0", "You were alerted: low score, 13 Jan, 06:00")
        robot.assertLabel("timeline.event.4", "You were alerted: low score, Today, 06:00")
        robot.assertMissing("timeline.event.5")

        robot.tap("timeline.earlier")
        robot.waitFor("timeline.event.9")
        robot.assertLabel("timeline.event.0", "Score 66, 11 Jan, 06:00")
        robot.tap("timeline.earlier")
        robot.waitFor("timeline.event.11")
        robot.assertLabel("timeline.event.0", "Score 74, 9 Jan, 06:00")
        robot.assertMissing("timeline.earlier")
    }

    /// Landscape is too short to show ten events at once.
    func testEarlierEventsLeaveTheScreenInPlace() {
        XCUIDevice.shared.orientation = .landscapeLeft
        let robot = home.openLovedOnes().openStatus("p-2", name: "Arthur Patel").openTimeline()
        robot.assertOnScreen("timeline.event.4")
        robot.scrollDownTo("timeline.earlier").tap() // opening at the newest leaves it under the navigation bar
        robot.waitFor("timeline.event.9")
        robot.assertOnScreen("timeline.event.5") // the oldest one before
        robot.assertOnScreen("timeline.event.0", false)
    }
}
