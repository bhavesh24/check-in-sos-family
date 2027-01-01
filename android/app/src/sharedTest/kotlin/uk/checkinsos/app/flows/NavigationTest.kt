package uk.checkinsos.app.flows

import org.junit.Test
import uk.checkinsos.app.robots.FamilyRobot
import uk.checkinsos.app.robots.HomeRobot
import uk.checkinsos.app.robots.OlderAdultRobot

/** Back works from every screen (up button and system back), and the step indicator follows it. */
class NavigationTest : FlowTest() {
    @Test fun backFromOlderAdultScreens() {
        val robot = home.chooseOlderAdult().answer("good", "happy").submit()
        robot.back(::OlderAdultRobot).assertAssessmentShown()
        robot.back(::HomeRobot).assertShown()
    }

    @Test fun backFromFamilyScreens() {
        val robot = home.chooseFamily().openStatus("oa-1", "Margaret Wilson").openTimeline()
        robot.back(::FamilyRobot).assertTitle("Margaret Wilson")
        robot.back(::FamilyRobot).assertLovedOnesShown()
        robot.back(::HomeRobot).assertShown()
    }

    @Test fun systemBackPopsScreens() {
        val robot = home.chooseFamily().openStatus("oa-2", "Arthur Patel").openTimeline()
        systemBack()
        robot.assertTitle("Arthur Patel")
        systemBack()
        robot.assertLovedOnesShown()
        systemBack()
        HomeRobot(rule).assertShown()
    }
}
