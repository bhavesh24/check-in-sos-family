package uk.checkinsos.app.flows

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import uk.checkinsos.app.AppContainer
import uk.checkinsos.app.navigation.CheckInSosRoot
import uk.checkinsos.app.robots.CheckInRobot
import uk.checkinsos.app.robots.HomeRobot

/**
 * Landscape support (docs/screens.md, Global rules → Orientation), JVM only: Robolectric renders at a
 * landscape phone size. Mirrors iOS `LandscapeTests`.
 */
@Config(qualifiers = "w874dp-h402dp-land")
class LandscapeFlowTest : FlowTest() {
    @Test fun checkInInLandscape() {
        home.openCheckIn().assertCheckInShown().answer("ill", "anxious").submit()
            .assertScore(38, familyNotified = true)
    }

    @Test fun myFamilyInLandscape() {
        home.openMyFamily().assertPriyaShown().invite().assertCode("7KQ2M-X9D4R")
    }

    @Test fun lovedOnesInLandscape() {
        home.openLovedOnes().assertLovedOnesShown().openStatus("p-2", "Arthur Patel").openTimeline()
        rule.onNodeWithTag("timeline.event.11").assertIsDisplayed() // opens at the newest
        rule.onNodeWithTag("timeline.event.0").assertIsNotDisplayed()
    }
}

/** Landscape is too short to show ten events at once. Mirrors iOS `TimelinePagesTests`. */
@Config(qualifiers = "w874dp-h402dp-land")
class LandscapeTimelineTest : FlowTest() {
    override val container = AppContainer.forTesting(smallPages = true)

    @Test fun earlierEventsLeaveTheScreenInPlace() {
        val robot = home.openLovedOnes().openStatus("p-2", "Arthur Patel").openTimeline()
        robot.waitFor("timeline.event.4").assertIsDisplayed()
        robot.tap("timeline.earlier")
        robot.waitFor("timeline.event.5").assertIsDisplayed() // the oldest one before
        robot.node("timeline.event.0").assertIsNotDisplayed()
    }
}

/**
 * Rotating recreates the activity: composition state is saved and restored while ViewModels survive.
 * `StateRestorationTester` emulates that with the test `AppContainer` (fixed clock, fresh mock data).
 * Robolectric's `setQualifiers` would recreate the activity for real, but drops content set by the rule.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w874dp-h402dp-land")
class RotationTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun rotatingKeepsState() {
        val container = AppContainer.forTesting()
        val restoration = StateRestorationTester(rule)
        restoration.setContent { CheckInSosRoot(container) }
        HomeRobot(rule).assertShown().openCheckIn().answer("ill", "anxious")

        restoration.emulateSavedInstanceStateRestore()

        CheckInRobot(rule).assertCheckInShown()
        rule.onNodeWithTag("checkIn.physical.ill").assertIsSelected()
        rule.onNodeWithTag("checkIn.mood.anxious").assertIsSelected()
    }
}
