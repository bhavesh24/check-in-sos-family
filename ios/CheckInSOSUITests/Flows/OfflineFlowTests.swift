import XCTest

/// Every request fails the first time (`-offline-first-try`), then works.
final class OfflineFlowTests: UITestCase {
    override var extraArguments: [String] { ["-offline-first-try"] }

    func testTryAgainOnEveryLovedOneScreen() {
        let robot = home.openLovedOnes()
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

    func testTryAgainInMyFamily() {
        let robot = home.openMyFamily()
        robot.assertMissing("family.empty")
        robot.retryAfterOffline()
        robot.assertPriyaShown()

        robot.removePriya()
        robot.assertLabel("error.message", "Can't connect. Check your internet and try again.")
        robot.assertMissing("error.retry") // Remove is the way to try again
        robot.assertPriyaShown()

        let invite = robot.invite()
        invite.assertEnabled("invite.share", false)
        invite.retryAfterOffline()
        invite.assertCode("7KQ2M-X9D4R")
    }

    func testCheckInKeepsTheAnswersAndCanBeSentAgain() {
        let robot = home.openCheckIn().answer(physical: "ill", mood: "anxious")
        robot.tap("checkIn.submit")
        robot.assertLabel("error.message", "Can't connect. Check your internet and try again.")
        robot.assertMissing("error.retry")
        XCTAssertTrue(robot.element("checkIn.physical.ill").isSelected)
        XCTAssertTrue(robot.element("checkIn.mood.anxious").isSelected)
        robot.submit().assertScore(38, familyNotified: true)
    }
}
