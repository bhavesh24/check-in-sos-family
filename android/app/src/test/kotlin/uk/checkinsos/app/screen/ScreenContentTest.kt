package uk.checkinsos.app.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import uk.checkinsos.app.designsystem.CheckInTheme
import uk.checkinsos.app.fakes.FakeStore
import uk.checkinsos.app.fakes.T0
import uk.checkinsos.app.fakes.person
import uk.checkinsos.app.feature.family.lovedones.LovedOnesContent
import uk.checkinsos.app.feature.family.lovedones.LovedOnesUiState
import uk.checkinsos.app.feature.family.status.StatusContent
import uk.checkinsos.app.feature.family.status.StatusScreen
import uk.checkinsos.app.feature.family.status.StatusUiState
import uk.checkinsos.app.feature.family.status.StatusViewModel
import uk.checkinsos.app.feature.family.timeline.TimelineContent
import uk.checkinsos.app.feature.family.timeline.TimelineScreen
import uk.checkinsos.app.feature.family.timeline.TimelineUiState
import uk.checkinsos.app.feature.family.timeline.TimelineViewModel
import uk.checkinsos.app.feature.olderadult.assessment.AssessmentContent
import uk.checkinsos.app.feature.olderadult.assessment.AssessmentUiState
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.PhysicalWellbeing
import uk.checkinsos.domain.service.FixedTimeProvider
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import uk.checkinsos.domain.usecase.GetTimeline
import java.time.ZoneOffset
import kotlin.test.assertEquals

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

    @Test fun assessmentShowsErrorAndDisablesSubmitWhileSubmitting() {
        show(dark = true) {
            AssessmentContent(
                AssessmentUiState(PhysicalWellbeing.GOOD, null, isSubmitting = true, errorMessage = error),
                {}, {}, {}, {},
            )
        }
        assertError()
        rule.onNodeWithTag("assessment.submit").assertIsNotEnabled()
        rule.onNodeWithTag("error.retry").assertDoesNotExist() // Submit is the way to try again
    }

    @Test fun familyScreensShowErrors() {
        var selected = ""
        show { LovedOnesContent(LovedOnesUiState(listOf(person("p-9", "Test Person").lovedOne), errorMessage = error), {}, { selected = it }, {}) }
        assertError()
        rule.onNodeWithTag("lovedOnes.row.p-9").performClick()
        assertEquals("p-9", selected)
    }

    @Test fun statusWithoutDataShowsOnlyError() {
        show { StatusContent(StatusUiState(status = null, errorMessage = error), {}, {}, {}) }
        assertError()
        rule.onNodeWithTag("status.score").assertDoesNotExist()
    }

    @Test fun timelineWithoutEvents() {
        show { TimelineContent(TimelineUiState(isLoaded = true), {}, {}) }
        rule.onNodeWithTag("timeline.empty").assertTextContains("No events yet")
    }

    @Test fun timelineError() {
        show { TimelineContent(TimelineUiState(errorMessage = error), {}, {}) }
        assertError()
        rule.onNodeWithTag("timeline.empty").assertDoesNotExist()
    }

    @Test fun lovedOnesLoadingAndRetry() = assertLoadingAndRetry { loading, message, retry ->
        LovedOnesContent(LovedOnesUiState(isLoading = loading, errorMessage = message), {}, {}, retry)
    }

    @Test fun statusLoadingAndRetry() = assertLoadingAndRetry { loading, message, retry ->
        StatusContent(StatusUiState(isLoading = loading, errorMessage = message), {}, {}, retry)
    }

    @Test fun timelineLoadingAndRetry() = assertLoadingAndRetry { loading, message, retry ->
        TimelineContent(TimelineUiState(isLoading = loading, errorMessage = message), {}, retry)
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
            StatusScreen(remember { StatusViewModel("p-9", GetLovedOneStatus(store), clock, ZoneOffset.UTC) }, {}, {}, { left += "status" })
            TimelineScreen(remember { TimelineViewModel("p-9", GetTimeline(store), clock, ZoneOffset.UTC) }, {}, { left += "timeline" })
        }
        rule.waitForIdle()
        assertEquals(setOf("status", "timeline"), left.toSet())
    }
}
