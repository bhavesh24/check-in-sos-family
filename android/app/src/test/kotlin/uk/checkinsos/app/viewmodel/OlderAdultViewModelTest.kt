package uk.checkinsos.app.viewmodel

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import uk.checkinsos.app.fakes.FakeStore
import uk.checkinsos.app.fakes.MainDispatcherRule
import uk.checkinsos.app.fakes.T0
import uk.checkinsos.app.fakes.collect
import uk.checkinsos.app.feature.home.HomeViewModel
import uk.checkinsos.app.feature.olderadult.assessment.AssessmentViewModel
import uk.checkinsos.app.feature.olderadult.assessment.testTag
import uk.checkinsos.app.feature.olderadult.assessment.title
import uk.checkinsos.app.feature.olderadult.score.ScoreUiState
import uk.checkinsos.app.feature.olderadult.score.ScoreViewModel
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.navigation.Routes
import uk.checkinsos.domain.model.AssessmentResult
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing
import uk.checkinsos.domain.model.Role
import uk.checkinsos.app.feature.shared.ScoreBand
import uk.checkinsos.domain.service.FixedTimeProvider
import uk.checkinsos.domain.usecase.SubmitAssessment
import java.time.Duration
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun optionsMatchSpecOrderAndTags() = runTest {
        val vm = HomeViewModel()
        val events = collect(vm.events)
        assertEquals(listOf("Old age adult", "Concerned family"), vm.state.value.options.map { it.title })
        assertEquals(listOf("home.role.olderAdult", "home.role.family"), vm.state.value.options.map { it.testTag })
        assertEquals(
            listOf("Do your daily check-in", "See how your loved ones are doing"),
            vm.state.value.options.map { it.description },
        )
        vm.select(Role.FAMILY)
        assertEquals(listOf(HomeViewModel.Event(Role.FAMILY)), events)
    }

    @Test fun rolesMapToFirstScreens() {
        assertEquals(Routes.Assessment, Routes.forRole(Role.OLDER_ADULT))
        assertEquals(Routes.LovedOnes, Routes.forRole(Role.FAMILY))
    }
}

class AssessmentViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val store = FakeStore()
    private fun vm() = AssessmentViewModel(SubmitAssessment(store, store, FixedTimeProvider(T0)), "oa-1")

    @Test fun submitDisabledUntilBothAnswered() = runTest {
        val vm = vm()
        val events = collect(vm.events)
        assertFalse(vm.state.value.canSubmit)
        vm.select(PhysicalWellbeing.GOOD)
        assertFalse(vm.state.value.canSubmit)
        vm.submit()
        assertTrue(events.isEmpty())
        vm.select(Mood.PLEASANT)
        assertTrue(vm.state.value.canSubmit)
        assertEquals(1, vm.state.value.step)
        assertEquals(2, vm.state.value.totalSteps)
    }

    @Test fun goodAnswersScore76WithoutNotification() = runTest {
        val vm = vm()
        val events = collect(vm.events)
        vm.select(PhysicalWellbeing.GOOD)
        vm.select(Mood.PLEASANT)
        vm.submit()
        assertEquals(listOf(AssessmentViewModel.Event(AssessmentResult(76, false))), events)
        assertFalse(vm.state.value.isSubmitting)
    }

    @Test fun unwellAnswersScore38AndNotify() = runTest {
        val vm = vm()
        val events = collect(vm.events)
        vm.select(PhysicalWellbeing.ILL)
        vm.select(Mood.ANXIOUS)
        vm.submit()
        assertEquals(listOf(AssessmentViewModel.Event(AssessmentResult(38, true))), events)
    }

    @Test fun failureShowsError() = runTest {
        store.failing = true
        val vm = vm()
        val events = collect(vm.events)
        vm.select(PhysicalWellbeing.FINE)
        vm.select(Mood.HAPPY)
        vm.submit()
        assertTrue(events.isEmpty())
        assertEquals(DisplayText.GENERIC_ERROR, vm.state.value.errorMessage)
    }

    @Test fun submitDisabledWithOnlyAMood() {
        val vm = vm()
        vm.select(Mood.PLEASANT)
        assertFalse(vm.state.value.canSubmit)
    }

    @Test fun savesForTheCurrentPersonOnly() = runTest {
        val vm = vm()
        vm.select(PhysicalWellbeing.FINE)
        vm.select(Mood.HAPPY)
        vm.submit()
        assertEquals(listOf<Int?>(100, 38), store.adults.map { it.latestScore })
        assertEquals(listOf("oa-1"), store.events.map { it.olderAdultId })
    }

    @Test fun secondTapWhileSendingIsIgnored() = runTest {
        val gate = CompletableDeferred<Unit>().also { store.saveGate = it }
        val vm = vm()
        val events = collect(vm.events)
        vm.select(PhysicalWellbeing.GOOD)
        vm.select(Mood.PLEASANT)
        vm.submit()
        assertTrue(vm.state.value.isSubmitting && !vm.state.value.canSubmit)

        vm.submit()
        gate.complete(Unit)
        assertEquals(1, events.size)
        assertEquals(1, store.history.size)
        assertTrue(!vm.state.value.isSubmitting && vm.state.value.canSubmit)
    }

    @Test fun retryAfterFailureClearsTheError() = runTest {
        store.failing = true
        val vm = vm()
        val events = collect(vm.events)
        vm.select(PhysicalWellbeing.GOOD)
        vm.select(Mood.PLEASANT)
        vm.submit()
        assertTrue(vm.state.value.canSubmit)

        store.failing = false
        vm.submit()
        assertNull(vm.state.value.errorMessage)
        assertEquals(1, events.size)
    }

    @Test fun answerCopyAndTags() {
        assertEquals(listOf("Fine", "Good", "Ill", "Very sick"), PhysicalWellbeing.entries.map { it.title })
        assertEquals("assessment.physical.verySick", PhysicalWellbeing.VERY_SICK.testTag)
        assertEquals(listOf("Happy", "Pleasant", "Anxious", "Depressed"), Mood.entries.map { it.title })
        assertEquals("assessment.mood.depressed", Mood.DEPRESSED.testTag)
    }
}

class ScoreAndSharedTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun scoreDone() = runTest {
        val vm = ScoreViewModel(38, familyNotified = true)
        val events = collect(vm.events)
        assertEquals("We're letting your family know you may need them.", vm.state.value.notificationText)
        assertEquals("You're doing well today.", vm.state.value.reassuranceText)
        assertEquals(2, vm.state.value.step)
        assertEquals(ScoreBand.MODERATE, vm.state.value.band)
        assertFalse(vm.state.value.showsReassurance)
        val ring = { score: Int -> ScoreUiState(score, familyNotified = false) }
        assertEquals(
            listOf(ScoreBand.GOOD, ScoreBand.GOOD, ScoreBand.MILD, ScoreBand.MILD, ScoreBand.MODERATE, ScoreBand.MODERATE, ScoreBand.SEVERE, ScoreBand.SEVERE),
            listOf(100, 70, 69, 50, 49, 30, 29, 0).map { ring(it).band },
        )
        assertTrue(ring(70).showsReassurance && !ring(69).showsReassurance)
        vm.done()
        assertEquals(1, events.size)
    }

    @Test fun checkInTimesUseLocalDaysAndThe24HourClock() {
        fun text(hoursBefore: Long, zone: ZoneId = ZoneOffset.UTC) =
            DisplayText.checkIn(T0.minus(Duration.ofHours(hoursBefore)), T0, zone)
        // Now is 15 Jan, 09:00 UTC (18:00 in Tokyo).
        assertEquals("Yesterday, 15:00", text(18)) // under 24 hours ago, but the day before
        assertEquals("13 Jan, 15:00", text(42))
        assertEquals("Today, 01:00", text(17, ZoneId.of("Asia/Tokyo"))) // still 14 Jan in UTC
    }

    @Test fun sharedCopy() {
        assertEquals("Something went wrong. Please try again.", DisplayText.GENERIC_ERROR)
        assertEquals("Score 76", DisplayText.score(76))
        assertEquals("No score yet", DisplayText.score(null))
        assertEquals("MW", DisplayText.initials("Margaret Wilson"))
        assertEquals("TH", DisplayText.initials("Tom J Hughes"))
        assertEquals("C", DisplayText.initials("cher"))
        assertEquals("Step 2 of 4", uk.checkinsos.app.designsystem.stepText(2, 4))
        assertEquals("Score 38 out of 100", uk.checkinsos.app.designsystem.scoreAccessibilityLabel(38))
        assertEquals("No score yet", uk.checkinsos.app.designsystem.scoreAccessibilityLabel(null))
        assertNull(null)
    }
}
