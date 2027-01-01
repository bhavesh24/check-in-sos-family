package uk.checkinsos.app.flows

import org.junit.Test

class CheckInFlowTest : FlowTest() {
    @Test fun healthyAnswersScoreAboveThresholdWithoutNotification() {
        val robot = home.openCheckIn().assertCheckInShown()
        robot.assertEnabled("checkIn.submit", false)
        robot.answer("good", "pleasant").submit().assertScore(76, familyNotified = false).done().assertShown()
    }

    @Test fun unwellAnswersNotifyFamily() {
        home.openCheckIn().answer("ill", "anxious").submit().assertScore(38, familyNotified = true)
    }

    @Test fun changingAnswersBeforeSubmitting() {
        home.openCheckIn()
            .answer("verySick", "depressed")
            .answer("fine", "happy")
            .submit()
            .assertScore(100, familyNotified = false)
    }
}
