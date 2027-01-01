package uk.checkinsos.app.flows

import org.junit.Test

class OlderAdultFlowTest : FlowTest() {
    @Test fun healthyAnswersScoreAboveThresholdWithoutNotification() {
        val robot = home.chooseOlderAdult().assertAssessmentShown()
        robot.assertEnabled("assessment.submit", false)
        robot.answer("good", "pleasant").submit().assertScore(76, familyNotified = false).done().assertShown()
    }

    @Test fun unwellAnswersNotifyFamily() {
        home.chooseOlderAdult().answer("ill", "anxious").submit().assertScore(38, familyNotified = true)
    }

    @Test fun changingAnswersBeforeSubmitting() {
        home.chooseOlderAdult()
            .answer("verySick", "depressed")
            .answer("fine", "happy")
            .submit()
            .assertScore(100, familyNotified = false)
    }
}
