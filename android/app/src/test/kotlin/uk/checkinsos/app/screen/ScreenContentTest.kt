package uk.checkinsos.app.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import uk.checkinsos.app.designsystem.CheckInTheme
import uk.checkinsos.app.fakes.person
import uk.checkinsos.app.feature.family.lovedones.LovedOnesContent
import uk.checkinsos.app.feature.family.lovedones.LovedOnesUiState
import uk.checkinsos.app.feature.family.status.StatusContent
import uk.checkinsos.app.feature.family.status.StatusUiState
import uk.checkinsos.app.feature.family.timeline.TimelineContent
import uk.checkinsos.app.feature.family.timeline.TimelineUiState
import uk.checkinsos.app.feature.olderadult.assessment.AssessmentContent
import uk.checkinsos.app.feature.olderadult.assessment.AssessmentUiState
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.domain.model.PhysicalWellbeing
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
    }

    @Test fun familyScreensShowErrors() {
        var selected = ""
        show { LovedOnesContent(LovedOnesUiState(listOf(person("p-9", "Test Person").lovedOne), error), {}) { selected = it } }
        assertError()
        rule.onNodeWithTag("lovedOnes.row.p-9").performClick()
        assertEquals("p-9", selected)
    }

    @Test fun statusWithoutDataShowsOnlyError() {
        show { StatusContent(StatusUiState(status = null, errorMessage = error), {}, {}) }
        assertError()
        rule.onNodeWithTag("status.score").assertDoesNotExist()
    }

    @Test fun timelineWithoutEvents() {
        show { TimelineContent(TimelineUiState(isLoaded = true), {}) }
        rule.onNodeWithTag("timeline.empty").assertTextContains("No events yet")
    }

    @Test fun timelineError() {
        show { TimelineContent(TimelineUiState(errorMessage = error), {}) }
        assertError()
        rule.onNodeWithTag("timeline.empty").assertDoesNotExist()
    }
}
