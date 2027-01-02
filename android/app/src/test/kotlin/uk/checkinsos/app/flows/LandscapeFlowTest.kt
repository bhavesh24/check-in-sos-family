package uk.checkinsos.app.flows

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import uk.checkinsos.app.AppContainer
import uk.checkinsos.app.navigation.CheckInSosRoot
import uk.checkinsos.app.robots.CheckInRobot
import uk.checkinsos.app.robots.HomeRobot
import uk.checkinsos.app.robots.LovedOnesRobot
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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
        robot.node("timeline.earlier").performScrollTo()
        fun top(tag: String) = robot.node(tag).fetchSemanticsNode().positionInRoot.y
        val oldest = top("timeline.event.0")
        robot.node("timeline.earlier").performClick()
        robot.waitFor("timeline.event.9")
        assertEquals(oldest, top("timeline.event.5"), absoluteTolerance = 1f) // the oldest one before
        robot.node("timeline.event.0").assertIsNotDisplayed()
    }
}

/** As short as landscape with the keyboard open. */
@Config(qualifiers = "w874dp-h260dp-land")
class ShortScreenTest : FlowTest() {
    @Test fun aCodeErrorScrollsIntoView() {
        val robot = home.openLovedOnes()
        robot.add("WRONG")
        robot.waitFor("redeem.error").assertIsDisplayed()
    }
}

/** The largest text size: everything in a Timeline row stays readable. Mirrors iOS `LargestTextTests`. */
@GraphicsMode(GraphicsMode.Mode.NATIVE) // real letter widths
@Config(fontScale = 2f)
class LargestTextTest : FlowTest() {
    @Test fun timelineRowsFitTheScreen() {
        home.openLovedOnes().openStatus("p-1", "Margaret Wilson").openTimeline()
        val screen = rule.onRoot().fetchSemanticsNode().boundsInRoot
        for (text in listOf("Score 78", "Yesterday, 08:00")) {
            val node = rule.onNode(hasText(text) and hasAnyAncestor(hasTestTag("timeline.event.6")), useUnmergedTree = true)
            val layout = mutableListOf<TextLayoutResult>()
            node.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(layout)
            assertEquals(1, layout.single().lineCount, "\"$text\" is broken over several lines")
            val bounds = node.fetchSemanticsNode().boundsInRoot
            assertTrue(bounds.left >= screen.left && bounds.right <= screen.right)
        }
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

    /** Says it is being recreated to rotate, as the real activity does while its state is saved. */
    private class RotatingActivity : Activity() {
        var isRotating = false
        override fun isChangingConfigurations() = isRotating
    }

    private lateinit var activity: RotatingActivity
    private val restoration by lazy { StateRestorationTester(rule) }

    private fun launch(container: AppContainer) {
        rule.runOnUiThread { activity = RotatingActivity() }
        restoration.setContent {
            CompositionLocalProvider(LocalActivity provides activity) { CheckInSosRoot(container) }
        }
    }

    private fun rotate() {
        activity.isRotating = true
        restoration.emulateSavedInstanceStateRestore()
        activity.isRotating = false
    }

    @Test fun rotatingKeepsAFailedSaveUntilTheScreenIsOpenedAgain() {
        launch(AppContainer.forTesting(offlineFirstTry = true))
        val robot = HomeRobot(rule).assertShown().openLovedOnes()
        robot.retryAfterOffline()
        robot.tap("lovedOnes.row.p-1")
        robot.retryAfterOffline()
        robot.chooseMissedAfter(6)
        rotate()
        robot.assertText("error.message", "Can't connect. Check your internet and try again.")

        robot.openTimeline().back(::LovedOnesRobot)
        robot.assertTitle("Margaret Wilson")
        robot.assertMissing("error.message") // coming back reloads
    }

    @Test fun rotatingKeepsEarlierEvents() {
        launch(AppContainer.forTesting(smallPages = true))
        val robot = HomeRobot(rule).assertShown().openLovedOnes().openStatus("p-2", "Arthur Patel").openTimeline()
        robot.tap("timeline.earlier")
        robot.waitFor("timeline.event.9")
        rotate()
        robot.assertText("timeline.event.0", "Score 66", "11 Jan, 06:00")
        robot.waitFor("timeline.event.9")
    }

    @Test fun rotatingKeepsState() {
        launch(AppContainer.forTesting())
        HomeRobot(rule).assertShown().openCheckIn().answer("ill", "anxious")

        rotate()

        CheckInRobot(rule).assertCheckInShown()
        rule.onNodeWithTag("checkIn.physical.ill").assertIsSelected()
        rule.onNodeWithTag("checkIn.mood.anxious").assertIsSelected()
    }
}
