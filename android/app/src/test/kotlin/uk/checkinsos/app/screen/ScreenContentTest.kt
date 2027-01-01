package uk.checkinsos.app.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import uk.checkinsos.app.designsystem.CheckInTheme
import uk.checkinsos.app.fakes.FakeStore
import uk.checkinsos.app.fakes.T0
import uk.checkinsos.app.fakes.person
import uk.checkinsos.app.feature.lovedones.add.AddLovedOneContent
import uk.checkinsos.app.feature.lovedones.add.AddLovedOneUiState
import uk.checkinsos.app.feature.lovedones.list.LovedOnesContent
import uk.checkinsos.app.feature.lovedones.list.LovedOnesUiState
import uk.checkinsos.app.feature.lovedones.status.StatusContent
import uk.checkinsos.app.feature.lovedones.status.StatusScreen
import uk.checkinsos.app.feature.lovedones.status.StatusUiState
import uk.checkinsos.app.feature.lovedones.status.StatusViewModel
import uk.checkinsos.app.feature.lovedones.timeline.TimelineContent
import uk.checkinsos.app.feature.lovedones.timeline.TimelineRowState
import uk.checkinsos.app.feature.lovedones.timeline.TimelineScreen
import uk.checkinsos.app.feature.lovedones.timeline.TimelineUiState
import uk.checkinsos.app.feature.lovedones.timeline.TimelineViewModel
import uk.checkinsos.app.feature.aboutme.checkin.CheckInContent
import uk.checkinsos.app.feature.aboutme.checkin.CheckInUiState
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.PhysicalWellbeing
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.model.TimelineSeverity
import uk.checkinsos.domain.service.FixedTimeProvider
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import uk.checkinsos.domain.usecase.GetTimeline
import uk.checkinsos.domain.usecase.SetMissedAfter
import uk.checkinsos.domain.usecase.StopFollowing
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Each screen rendered from a fixed UI state (Robolectric): error, busy and dark-theme states the flows don't reach. */
@RunWith(AndroidJUnit4::class)
class ScreenContentTest {
    @get:Rule val rule = createComposeRule()

    private val error = DisplayText.GENERIC_ERROR

    private fun show(dark: Boolean = false, content: @Composable () -> Unit) =
        rule.setContent { CheckInTheme(darkTheme = dark) { content() } }

    private fun assertError() {
        rule.onNodeWithTag("error.message").assertTextContains(error)
    }

    @Test fun checkInShowsErrorAndDisablesSubmitWhileSubmitting() {
        show(dark = true) {
            CheckInContent(
                CheckInUiState(PhysicalWellbeing.GOOD, null, isSubmitting = true, errorMessage = error),
                {}, {}, {}, {},
            )
        }
        assertError()
        rule.onNodeWithTag("checkIn.submit").assertIsNotEnabled()
        rule.onNodeWithTag("error.retry").assertDoesNotExist() // Submit is the way to try again
    }

    @Test fun lovedOnesShowErrors() {
        var selected = ""
        show { LovedOnesContent(LovedOnesUiState(listOf(person("p-9", "Test Person").lovedOne), errorMessage = error), {}, { selected = it }, {}, {}) }
        assertError()
        rule.onNodeWithTag("lovedOnes.row.p-9").performClick()
        assertEquals("p-9", selected)
    }

    @Test fun statusWithoutDataShowsOnlyError() {
        show { Status(StatusUiState(status = null, errorMessage = error, canRetry = true)) }
        assertError()
        rule.onNodeWithTag("status.score").assertDoesNotExist()
    }

    @Test fun timelineWithoutEvents() {
        show { TimelineContent(TimelineUiState(isLoaded = true), {}, {}, {}) }
        rule.onNodeWithTag("timeline.empty").assertTextContains("No events yet")
    }

    @Test fun timelineError() {
        show { TimelineContent(TimelineUiState(errorMessage = error, canRetry = true), {}, {}, {}) }
        assertError()
        rule.onNodeWithTag("timeline.empty").assertDoesNotExist()
    }

    @Composable
    private fun Status(state: StatusUiState, onRetry: () -> Unit = {}) =
        StatusContent(state, {}, onTimeline = {}, onRetry = onRetry, onMissedAfter = {}, onStop = {}, onConfirmStop = {}, onCancelStop = {})

    @Test fun nothingCanBeChangedWhileStatusIsBusy() {
        show { Status(StatusUiState(person("p-9", "Test Person"), isBusy = true)) }
        for (tag in listOf("status.missedAfter", "status.stopFollowing", "status.timeline")) rule.onNodeWithTag(tag).assertIsNotEnabled()
    }

    @Test fun anEarlierErrorShowsUnderItsButton() {
        var asked = 0
        val rows = listOf(TimelineRowState("e1", 0, "Score 76", "Today, 08:00", TimelineSeverity.OK, TimelineEventKind.Score(76)))
        show { TimelineContent(TimelineUiState(rows, isLoaded = true, canShowEarlier = true, errorMessage = error), {}, { asked++ }, {}) }
        assertError()
        rule.onNodeWithTag("error.retry").assertDoesNotExist()
        val message = rule.onNodeWithTag("error.message").fetchSemanticsNode().boundsInRoot
        assertTrue(message.top >= rule.onNodeWithTag("timeline.earlier").fetchSemanticsNode().boundsInRoot.bottom)
        assertTrue(message.bottom <= rule.onNodeWithTag("timeline.event.0").fetchSemanticsNode().boundsInRoot.top)
        rule.onNodeWithTag("timeline.earlier").performClick()
        assertEquals(1, asked)
    }

    @Test fun doneAndAddCloseTheKeyboard() {
        var hides = 0
        var adds = 0
        val keyboard = object : SoftwareKeyboardController {
            override fun show() = Unit
            override fun hide() { hides++ }
        }
        show {
            CompositionLocalProvider(LocalSoftwareKeyboardController provides keyboard) {
                AddLovedOneContent(AddLovedOneUiState(code = "ABCDE-12345"), {}, {}, { adds++ })
            }
        }
        rule.onNodeWithTag("redeem.code").performClick()
        rule.onNodeWithTag("redeem.code").performImeAction()
        assertEquals(1, adds)
        assertEquals(1, hides)
        rule.onNodeWithTag("redeem.submit").performClick()
        assertEquals(2, adds)
        assertEquals(2, hides)
    }

    @Test fun lovedOnesLoadingAndRetry() = assertLoadingAndRetry { loading, message, retry ->
        LovedOnesContent(LovedOnesUiState(isLoading = loading, errorMessage = message), {}, {}, {}, retry)
    }

    @Test fun statusLoadingAndRetry() = assertLoadingAndRetry { loading, message, retry ->
        Status(StatusUiState(isLoading = loading, errorMessage = message, canRetry = message != null), onRetry = retry)
    }

    @Test fun timelineLoadingAndRetry() = assertLoadingAndRetry { loading, message, retry ->
        TimelineContent(TimelineUiState(isLoading = loading, errorMessage = message, canRetry = message != null), {}, {}, retry)
    }

    /** First the progress indicator, then an error whose "Try again" button calls `retry`. */
    private fun assertLoadingAndRetry(content: @Composable (Boolean, String?, () -> Unit) -> Unit) {
        var loading by mutableStateOf(true)
        var retries = 0
        rule.mainClock.autoAdvance = false // the indicator never stops moving
        show { content(loading, if (loading) null else error) { retries++ } }
        rule.onNodeWithTag("loading").assertContentDescriptionEquals("Loading")
        rule.onNodeWithTag("error.retry").assertDoesNotExist()

        loading = false
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.onNodeWithTag("loading").assertDoesNotExist()
        assertError()
        rule.onNodeWithTag("error.retry").assertTextEquals("Try again").performClick()
        assertEquals(1, retries)
    }

    @Test fun unlinkedPersonLeavesStatusAndTimeline() {
        val left = mutableListOf<String>()
        val store = FakeStore()
        store.failure = DomainException.NotFound("p-9")
        val clock = FixedTimeProvider(T0)
        show {
            StatusScreen(remember { StatusViewModel("p-9", GetLovedOneStatus(store), SetMissedAfter(store), StopFollowing(store), clock, ZoneOffset.UTC) }, {}, {}, { left += "status" })
            TimelineScreen(remember { TimelineViewModel("p-9", GetTimeline(store), clock, ZoneOffset.UTC) }, {}, { left += "timeline" })
        }
        rule.waitForIdle()
        assertEquals(setOf("status", "timeline"), left.toSet())
    }
}
