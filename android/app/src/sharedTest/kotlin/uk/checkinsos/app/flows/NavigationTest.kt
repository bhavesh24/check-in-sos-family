package uk.checkinsos.app.flows

import org.junit.Test
import uk.checkinsos.app.robots.LovedOnesRobot
import uk.checkinsos.app.robots.HomeRobot
import uk.checkinsos.app.robots.MyFamilyRobot

/** Back works from every screen (up button and system back), and the step indicator follows it. */
class NavigationTest : FlowTest() {
    @Test fun backFromCheckInScreens() {
        val robot = home.openCheckIn().answer("good", "happy").submit()
        robot.back(::HomeRobot).assertShown() // not to the answers
        home.openCheckIn().assertCheckInShown().back(::HomeRobot).assertShown()
    }

    @Test fun systemBackFromScoreGoesHome() {
        home.openCheckIn().answer("good", "happy").submit()
        systemBack()
        HomeRobot(rule).assertShown()
    }

    @Test fun backFromMyFamilyScreens() {
        val robot = home.openMyFamily().invite().assertCode("7KQ2M-X9D4R")
        robot.back(::MyFamilyRobot).assertPriyaShown()
        robot.back(::HomeRobot).assertShown()
    }

    @Test fun backFromLovedOnesScreens() {
        val robot = home.openLovedOnes().openStatus("p-1", "Margaret Wilson").openTimeline()
        robot.back(::LovedOnesRobot).assertTitle("Margaret Wilson")
        robot.back(::LovedOnesRobot).assertLovedOnesShown()
        robot.tap("lovedOnes.add")
        robot.assertTitle("Add a loved one")
        robot.back(::LovedOnesRobot).assertLovedOnesShown()
        robot.back(::HomeRobot).assertShown()
    }

    @Test fun systemBackPopsScreens() {
        val robot = home.openLovedOnes().openStatus("p-2", "Arthur Patel").openTimeline()
        systemBack()
        robot.assertTitle("Arthur Patel")
        systemBack()
        robot.assertLovedOnesShown()
        systemBack()
        HomeRobot(rule).assertShown()
    }
}
