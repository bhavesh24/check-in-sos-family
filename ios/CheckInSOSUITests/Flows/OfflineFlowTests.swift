import XCTest

/// Every request fails the first time (`-offline-first-try`), then works.
final class OfflineFlowTests: UITestCase {
    override var extraArguments: [String] { ["-offline-first-try"] }

    func testTryAgainOnEveryLovedOneScreen() {
        let robot = home.chooseFamily()
        robot.retryAfterOffline(auditing: true)
        robot.assertLovedOnesShown()

        robot.tap("lovedOnes.row.p-3")
        robot.retryAfterOffline()
        robot.assertTitle("Edith Clarke")

        robot.openTimeline()
        robot.assertMissing("timeline.empty")
        robot.retryAfterOffline()
        robot.assertTimeline(["You were alerted: missed check-in, Today, 03:00"])
    }

    func testCheckInKeepsTheAnswersAndCanBeSentAgain() {
        let robot = home.chooseOlderAdult().answer(physical: "ill", mood: "anxious")
        robot.tap("assessment.submit")
        robot.assertLabel("error.message", "Can't connect. Check your internet and try again.")
        robot.assertMissing("error.retry")
        XCTAssertTrue(robot.element("assessment.physical.ill").isSelected)
        XCTAssertTrue(robot.element("assessment.mood.anxious").isSelected)
        robot.submit().assertScore(38, familyNotified: true)
    }
}
