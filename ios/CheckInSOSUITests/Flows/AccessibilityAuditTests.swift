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

    func testFamilyScreens() {
        let robot = home.openLovedOnes().assertLovedOnesShown()
        robot.audit()
        robot.openStatus("p-2", name: "Arthur Patel").audit()
        robot.openTimeline().audit()
    }
}
