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
        let button = robot.scrollDownTo("timeline.earlier") // opening at the newest leaves it under the navigation bar
        // Not the oldest: the first row draws no line above its badge, so its frame is smaller.
        let second = robot.settledFrame("timeline.event.1").minY
        button.tap()
        robot.waitFor("timeline.event.9")
        XCTAssertEqual(robot.settledFrame("timeline.event.6").minY, second, accuracy: 1) // the same event
        robot.assertOnScreen("timeline.event.0", false)
    }
}

/// As above, with each kind of request failing once.
final class TimelinePagesOfflineTests: UITestCase {
    override var extraArguments: [String] { ["-small-pages", "-offline-first-try"] }

    func testAnEarlierErrorShowsUnderItsButton() {
        let robot = home.openLovedOnes()
        robot.retryAfterOffline()
        robot.tap("lovedOnes.row.p-2")
        robot.retryAfterOffline()
        robot.openTimeline().retryAfterOffline()

        robot.tap("timeline.earlier")
        robot.assertLabel("error.message", "Can't connect. Check your internet and try again.")
        robot.assertMissing("error.retry") // "Show earlier" is the way to try again
        let message = robot.element("error.message").frame
        XCTAssertGreaterThanOrEqual(message.minY, robot.element("timeline.earlier").frame.maxY)
        XCTAssertLessThanOrEqual(message.maxY, robot.element("timeline.event.0").frame.minY)

        robot.tap("timeline.earlier")
        robot.waitFor("timeline.event.9")
        robot.assertMissing("error.message")
    }
}
