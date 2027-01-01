package uk.checkinsos.app.viewmodel

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import uk.checkinsos.app.designsystem.AppFlow
import uk.checkinsos.app.fakes.FakeStore
import uk.checkinsos.app.fakes.MainDispatcherRule
import uk.checkinsos.app.fakes.T0
import uk.checkinsos.app.fakes.TestFailure
import uk.checkinsos.app.fakes.collect
import uk.checkinsos.app.feature.home.HomeViewModel
import uk.checkinsos.app.feature.olderadult.assessment.AssessmentViewModel
import uk.checkinsos.app.feature.olderadult.assessment.testTag
import uk.checkinsos.app.feature.olderadult.assessment.title
import uk.checkinsos.app.feature.olderadult.score.ScoreUiState
import uk.checkinsos.app.feature.olderadult.score.ScoreViewModel
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.ScoreBand
import uk.checkinsos.app.navigation.Routes
import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing
import uk.checkinsos.domain.usecase.SubmitCheckIn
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
        vm.select(AppFlow.LOVED_ONES)
        assertEquals(listOf(HomeViewModel.Event(AppFlow.LOVED_ONES)), events)
    }

    @Test fun flowsMapToFirstScreens() {
        assertEquals(Routes.Assessment, Routes.forFlow(AppFlow.ABOUT_ME))
        assertEquals(Routes.LovedOnes, Routes.forFlow(AppFlow.LOVED_ONES))
    }
}

class AssessmentViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private fun makeVM(store: FakeStore = FakeStore(), physical: PhysicalWellbeing? = null, mood: Mood? = null) =
        AssessmentViewModel(SubmitCheckIn(store)).also { vm ->
            physical?.let(vm::select)
            mood?.let(vm::select)
        }

    @Test fun submitDisabledUntilBothAnswered() = runTest {
        val store = FakeStore()
        val vm = makeVM(store)
        assertFalse(vm.state.value.canSubmit)
        vm.select(PhysicalWellbeing.GOOD)
        assertFalse(vm.state.value.canSubmit)
        vm.submit()
        assertTrue(store.submitted.isEmpty())
        vm.select(Mood.PLEASANT)
        assertTrue(vm.state.value.canSubmit)
        assertEquals(1, vm.state.value.step)
        assertEquals(2, vm.state.value.totalSteps)
    }

    @Test fun submitDisabledWithOnlyAMood() {
        assertFalse(makeVM(mood = Mood.PLEASANT).state.value.canSubmit)
    }

    @Test fun sendsTheLatestAnswersAndReportsTheResult() = runTest {
        val result = CheckInResult(38, familyNotified = true)
        val store = FakeStore(result = result)
        val vm = makeVM(store, PhysicalWellbeing.FINE, Mood.HAPPY)
        val events = collect(vm.events)
        vm.select(PhysicalWellbeing.ILL)
        vm.select(Mood.ANXIOUS)
        vm.submit()
        assertEquals(listOf(CheckInAnswers(PhysicalWellbeing.ILL, Mood.ANXIOUS)), store.submitted)
        assertEquals(listOf(AssessmentViewModel.Event(result)), events)
        assertFalse(vm.state.value.isSubmitting)
    }

    @Test fun secondTapWhileSendingIsIgnored() = runTest {
        val store = FakeStore()
        val gate = CompletableDeferred<Unit>().also { store.gate = it }
        val vm = makeVM(store, PhysicalWellbeing.GOOD, Mood.PLEASANT)
        val events = collect(vm.events)
        vm.submit()
        assertTrue(vm.state.value.isSubmitting && !vm.state.value.canSubmit)

        vm.submit()
        gate.complete(Unit)
        assertEquals(1, events.size)
        assertEquals(1, store.submitted.size)
        assertTrue(!vm.state.value.isSubmitting && vm.state.value.canSubmit)
    }

    @Test fun retryAfterFailureClearsTheError() = runTest {
        val store = FakeStore().apply { failure = TestFailure() }
        val vm = makeVM(store, PhysicalWellbeing.GOOD, Mood.PLEASANT)
        val events = collect(vm.events)
        vm.submit()
        assertTrue(events.isEmpty())
        assertEquals(DisplayText.GENERIC_ERROR, vm.state.value.errorMessage)
        assertTrue(vm.state.value.canSubmit)

        store.failure = null
        vm.submit()
        assertNull(vm.state.value.errorMessage)
        assertEquals(1, events.size)
    }

    @Test fun offlineKeepsTheAnswers() = runTest {
        val store = FakeStore().apply { failure = DomainException.Offline() }
        val vm = makeVM(store, PhysicalWellbeing.GOOD, Mood.PLEASANT)
        vm.submit()
        assertEquals(DisplayText.OFFLINE_ERROR, vm.state.value.errorMessage)
        assertEquals(PhysicalWellbeing.GOOD, vm.state.value.physical)
        assertEquals(Mood.PLEASANT, vm.state.value.mood)
        assertTrue(vm.state.value.canSubmit)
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
        assertEquals("Can't connect. Check your internet and try again.", DisplayText.error(DomainException.Offline()))
        assertEquals("Something went wrong. Please try again.", DisplayText.error(TestFailure()))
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
