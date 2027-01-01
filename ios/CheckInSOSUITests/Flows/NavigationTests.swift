import XCTest

/// Back works from every screen, and the step indicator follows it.
final class NavigationTests: UITestCase {
    func testBackFromCheckInScreens() {
        let robot = home.openCheckIn()
            .answer(physical: "good", mood: "happy")
            .submit()
        robot.back(to: HomeRobot.self).assertShown() // not to the answers
        home.openCheckIn().assertCheckInShown().back(to: HomeRobot.self).assertShown()
    }

    func testBackFromMyFamilyScreens() {
        let robot = home.openMyFamily().invite().assertCode("7KQ2M-X9D4R")
        robot.back(to: MyFamilyRobot.self).assertPriyaShown()
        robot.back(to: HomeRobot.self).assertShown()
    }

    func testBackFromLovedOnesScreens() {
        let robot = home.openLovedOnes().openStatus("p-1", name: "Margaret Wilson").openTimeline()
        robot.back(to: LovedOnesRobot.self).assertTitle("Margaret Wilson")
        robot.back(to: LovedOnesRobot.self).assertLovedOnesShown()
        robot.tap("lovedOnes.add")
        robot.assertTitle("Add a loved one")
        robot.back(to: LovedOnesRobot.self).assertLovedOnesShown()
        robot.back(to: HomeRobot.self).assertShown()
    }
}
