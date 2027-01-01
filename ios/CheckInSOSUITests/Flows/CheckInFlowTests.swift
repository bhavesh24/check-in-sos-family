import XCTest

final class CheckInFlowTests: UITestCase {
    func testHealthyAnswersScoreAboveThresholdWithoutNotification() {
        let robot = home.openCheckIn().assertCheckInShown()
        robot.assertEnabled("checkIn.submit", false)
        robot.answer(physical: "good", mood: "pleasant")
            .submit()
            .assertScore(76, familyNotified: false)
            .done()
            .assertShown()
    }

    func testUnwellAnswersNotifyFamily() {
        home.openCheckIn()
            .answer(physical: "ill", mood: "anxious")
            .submit()
            .assertScore(38, familyNotified: true)
    }

    func testChangingAnswersBeforeSubmitting() {
        home.openCheckIn()
            .answer(physical: "verySick", mood: "depressed")
            .answer(physical: "fine", mood: "happy")
            .submit()
            .assertScore(100, familyNotified: false)
    }
}
