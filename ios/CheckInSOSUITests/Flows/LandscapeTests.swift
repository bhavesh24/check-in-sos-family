import XCTest

/// Landscape support (docs/screens.md, Global rules → Orientation): each role's flow still works at the
/// short landscape height, including the pinned action bar screens, and passes the accessibility audit.
final class LandscapeTests: UITestCase {
    override func setUpWithError() throws {
        try super.setUpWithError()
        rotate(to: .landscapeLeft)
    }

    override func tearDownWithError() throws {
        XCUIDevice.shared.orientation = .portrait
        try super.tearDownWithError()
    }

    func testCheckInInLandscape() {
        home.audit()
        let robot = home.openCheckIn().assertCheckInShown().answer(physical: "ill", mood: "anxious")
        robot.audit(ignoringCutByBar: true)
        robot.submit().assertScore(38, familyNotified: true).audit(ignoringCutByBar: true)
    }

    func testMyFamilyInLandscape() {
        let robot = home.openMyFamily().assertPriyaShown()
        robot.audit(ignoringCutByBar: true)
        robot.invite().assertCode("7KQ2M-X9D4R").audit(ignoringCutByBar: true)
    }

    func testLovedOnesInLandscape() {
        let robot = home.openLovedOnes().assertLovedOnesShown()
        robot.auditTopAndEnd()
        robot.openStatus("p-2", name: "Arthur Patel").audit(ignoringCutByBar: true)
        robot.openTimeline()
        robot.assertOnScreen("timeline.event.11") // opens at the newest
        robot.assertOnScreen("timeline.event.0", false)
        robot.audit()
    }

    func testACodeErrorScrollsIntoView() {
        let robot = home.openLovedOnes()
        robot.add(code: "WRONG") // the keyboard would leave almost no room, so Add closes it
        robot.assertScrolledIntoView("redeem.error")
    }

    func testRotatingKeepsState() {
        let robot = home.openCheckIn().answer(physical: "ill", mood: "anxious")
        rotate(to: .portrait)
        XCTAssertTrue(robot.element("checkIn.physical.ill").isSelected)
        XCTAssertTrue(robot.element("checkIn.mood.anxious").isSelected)
        robot.submit().assertScore(38, familyNotified: true)
    }

    /// Rotates and waits until the window has re-laid out in the new orientation.
    private func rotate(to orientation: UIDeviceOrientation) {
        XCUIDevice.shared.orientation = orientation
        let window = app.windows.firstMatch
        let laidOut = expectation(for: NSPredicate { _, _ in
            let size = window.frame.size
            return orientation.isLandscape ? size.width > size.height : size.height > size.width
        }, evaluatedWith: nil)
        wait(for: [laidOut], timeout: 5)
    }
}
