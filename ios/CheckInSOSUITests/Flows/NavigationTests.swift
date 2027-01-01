import XCTest

/// Back works from every screen, and the step indicator follows it.
final class NavigationTests: UITestCase {
    func testBackFromOlderAdultScreens() {
        let robot = home.chooseOlderAdult()
            .answer(physical: "good", mood: "happy")
            .submit()
        robot.back(to: OlderAdultRobot.self).assertAssessmentShown()
        robot.back(to: HomeRobot.self).assertShown()
    }

    func testBackFromFamilyScreens() {
        let robot = home.chooseFamily().openStatus("oa-1", name: "Margaret Wilson").openTimeline()
        robot.back(to: FamilyRobot.self).assertTitle("Margaret Wilson")
        robot.back(to: FamilyRobot.self).assertLovedOnesShown()
        robot.back(to: HomeRobot.self).assertShown()
    }
}
