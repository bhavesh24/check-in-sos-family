import XCTest

final class MyFamilyFlowTests: UITestCase {
    func testRemovingSomeoneAsksFirst() {
        let robot = home.openMyFamily().assertPriyaShown()
        robot.removePriya(confirm: false).assertPriyaShown()
        robot.removePriya().assertEmpty()
        robot.back(to: HomeRobot.self).assertShown().openMyFamily().assertEmpty()
    }

    func testInvitingFamily() {
        let robot = home.openMyFamily().invite().assertCode("7KQ2M-X9D4R")
        robot.makeAnother().assertCode("3FHT8-W6PZN")
        robot.tap("invite.share")
        XCTAssertTrue(robot.element("ActivityListView").waitForExistence(timeout: 10), "The share sheet should open")
    }

    func testALowScoreWithNoFamilyLeadsToMyFamily() {
        home.openMyFamily().removePriya().assertEmpty().back(to: HomeRobot.self)
            .openCheckIn()
            .answer(physical: "ill", mood: "anxious")
            .submit()
            .assertScore(38, familyNotified: false)
            .addFamily()
            .assertEmpty()
    }
}
