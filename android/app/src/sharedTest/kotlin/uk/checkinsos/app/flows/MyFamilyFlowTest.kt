package uk.checkinsos.app.flows

import org.junit.Test
import uk.checkinsos.app.robots.HomeRobot

class MyFamilyFlowTest : FlowTest() {
    @Test fun removingSomeoneAsksFirst() {
        val robot = home.openMyFamily().assertPriyaShown()
        robot.removePriya(confirm = false).assertPriyaShown()
        robot.removePriya().assertEmpty()
        robot.back(::HomeRobot).assertShown().openMyFamily().assertEmpty()
    }

    @Test fun invitingFamily() {
        home.openMyFamily().invite().assertCode("7KQ2M-X9D4R").makeAnother().assertCode("3FHT8-W6PZN")
    }

    @Test fun aLowScoreWithNoFamilyLeadsToMyFamily() {
        home.openMyFamily().removePriya().assertEmpty().back(::HomeRobot)
            .openCheckIn()
            .answer("ill", "anxious")
            .submit()
            .assertScore(38, familyNotified = false)
            .addFamily()
            .assertEmpty()
    }
}
