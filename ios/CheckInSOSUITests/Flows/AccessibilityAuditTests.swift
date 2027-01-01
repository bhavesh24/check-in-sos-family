import XCTest

/// `performAccessibilityAudit()` on each role's main screens: contrast, hit-target size, Dynamic Type
/// clipping and missing labels. Any issue fails the build.
final class AccessibilityAuditTests: UITestCase {
    func testHomeAndCheckInScreens() {
        home.audit()
        let robot = home.openCheckIn().answer(physical: "ill", mood: "anxious")
        robot.audit()
        robot.submit().audit()
    }

    func testMyFamilyScreens() {
        let robot = home.openMyFamily().assertPriyaShown()
        robot.audit()
        robot.invite().assertCode("7KQ2M-X9D4R").audit()
    }

    func testLovedOnesScreens() {
        let robot = home.openLovedOnes().assertLovedOnesShown()
        robot.audit()
        robot.openStatus("p-2", name: "Arthur Patel").audit(ignoringCutByBar: true) // "Stop following" is below the fold
        robot.openTimeline().audit()
        // Without the chart, everything on Current status fits above the bar.
        robot.back(to: LovedOnesRobot.self).back(to: LovedOnesRobot.self).openStatus("p-3", name: "Edith Clarke").audit()
    }

    func testAddALovedOneScreen() {
        let robot = home.openLovedOnes()
        robot.tap("lovedOnes.add")
        robot.waitFor("redeem.code").tap()
        robot.element("redeem.code").typeText("WRONG\n") // Return sends the code and closes the keyboard
        robot.assertLabel("redeem.error", "That code doesn't work. Ask for a new one.")
        robot.audit()
    }
}
