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
import uk.checkinsos.app.feature.home.HomeCard
import uk.checkinsos.app.feature.home.HomeViewModel
import uk.checkinsos.app.feature.aboutme.checkin.CheckInViewModel
import uk.checkinsos.app.feature.aboutme.checkin.testTag
import uk.checkinsos.app.feature.aboutme.checkin.title
import uk.checkinsos.app.feature.aboutme.score.ScoreUiState
import uk.checkinsos.app.feature.aboutme.score.ScoreViewModel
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
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun optionsMatchSpecOrderAndTags() = runTest {
        val vm = HomeViewModel()
        val events = collect(vm.events)
        assertEquals(listOf("Check in", "My family", "Loved ones"), vm.state.value.options.map { it.title })
        assertEquals(listOf("home.checkIn", "home.family", "home.lovedOnes"), vm.state.value.options.map { it.testTag })
        assertEquals(
            listOf("Do your daily check-in", "Choose who is told if you need help", "See how your loved ones are doing"),
            vm.state.value.options.map { it.description },
        )
        assertEquals(listOf(AppFlow.ABOUT_ME, AppFlow.ABOUT_ME, AppFlow.LOVED_ONES), vm.state.value.options.map { it.card.flow })
        vm.select(HomeCard.LOVED_ONES)
        assertEquals(listOf(HomeViewModel.Event(HomeCard.LOVED_ONES)), events)
    }

    @Test fun cardsMapToFirstScreens() {
        assertEquals(Routes.CheckIn, Routes.forCard(HomeCard.CHECK_IN))
        assertEquals(Routes.Family, Routes.forCard(HomeCard.FAMILY))
        assertEquals(Routes.LovedOnes, Routes.forCard(HomeCard.LOVED_ONES))
    }
}

class CheckInViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private fun makeVM(store: FakeStore = FakeStore(), physical: PhysicalWellbeing? = null, mood: Mood? = null) =
        CheckInViewModel(SubmitCheckIn(store)).also { vm ->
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
        assertEquals(listOf(CheckInViewModel.Event(result)), events)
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

    @Test fun sendingAgainUsesTheSameIdAndANewCheckInADifferentOne() = runTest {
        val store = FakeStore().apply { failure = DomainException.Offline() }
        val vm = makeVM(store, PhysicalWellbeing.GOOD, Mood.PLEASANT)
        vm.submit()
        store.failure = null
        vm.submit()
        makeVM(store, PhysicalWellbeing.GOOD, Mood.PLEASANT).submit()
        val ids = store.attemptedIds
        assertEquals(3, ids.size)
        assertEquals(ids[0], ids[1])
        assertNotEquals(ids[1], ids[2])
    }

    @Test fun answerCopyAndTags() {
        assertEquals(listOf("Fine", "Good", "Ill", "Very sick"), PhysicalWellbeing.entries.map { it.title })
        assertEquals("checkIn.physical.verySick", PhysicalWellbeing.VERY_SICK.testTag)
        assertEquals(listOf("Happy", "Pleasant", "Anxious", "Depressed"), Mood.entries.map { it.title })
        assertEquals("checkIn.mood.depressed", Mood.DEPRESSED.testTag)
    }
}

class ScoreAndSharedTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun scoreDone() = runTest {
        val vm = ScoreViewModel(38, familyNotified = true, region = "GB")
        val events = collect(vm.events)
        assertEquals("We're letting your family know you may need them.", vm.state.value.notificationText)
        assertEquals("You're doing well today.", vm.state.value.reassuranceText)
        assertEquals(2, vm.state.value.step)
        assertEquals(ScoreBand.MODERATE, vm.state.value.band)
        assertFalse(vm.state.value.showsReassurance)
        val ring = { score: Int -> ScoreUiState(score, familyNotified = false, region = "GB") }
        assertEquals(
            listOf(ScoreBand.GOOD, ScoreBand.GOOD, ScoreBand.MILD, ScoreBand.MILD, ScoreBand.MODERATE, ScoreBand.MODERATE, ScoreBand.SEVERE, ScoreBand.SEVERE),
            listOf(100, 70, 69, 50, 49, 30, 29, 0).map { ring(it).band },
        )
        assertTrue(ring(70).showsReassurance && !ring(69).showsReassurance)
        vm.done()
        vm.addFamily()
        assertEquals(listOf(ScoreViewModel.Event.Done, ScoreViewModel.Event.AddFamily), events)
    }

    @Test fun aLowScoreSaysWhoWasTold() {
        val told = ScoreUiState(69, familyNotified = true, region = "GB")
        assertTrue(told.showsFamilyNotified && !told.showsNoFamily && !told.showsReassurance)
        val nobody = ScoreUiState(69, familyNotified = false, region = "GB")
        assertTrue(nobody.showsNoFamily && !nobody.showsFamilyNotified && !nobody.showsReassurance)
        assertEquals("Nobody was told, because you haven't added any family yet.", nobody.noFamilyText)
        val good = ScoreUiState(70, familyNotified = false, region = "GB")
        assertTrue(good.showsReassurance && !good.showsFamilyNotified && !good.showsNoFamily)
    }

    @Test fun urgentHelpFollowsThePhonesRegion() {
        fun text(score: Int, region: String = "GB") = ScoreUiState(score, familyNotified = score < 70, region).urgentHelpText
        val uk = "If you need urgent help, call 999. For medical advice, call 111."
        val elsewhere = "If you need urgent help, call your local emergency number."
        assertEquals(uk, text(69))
        assertEquals(uk, text(0))
        assertEquals(elsewhere, text(38, region = "IE"))
        assertEquals(elsewhere, text(38, region = ""))
        assertNull(text(70))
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
        assertEquals("15 Jan 2026", DisplayText.day(T0, ZoneOffset.UTC))
        assertEquals("16 Jan 2026", DisplayText.day(T0.plus(Duration.ofHours(16)), ZoneId.of("Asia/Tokyo")))
        assertEquals("Step 2 of 4", uk.checkinsos.app.designsystem.stepText(2, 4))
        assertEquals("Score 38 out of 100", uk.checkinsos.app.designsystem.scoreAccessibilityLabel(38))
        assertEquals("No score yet", uk.checkinsos.app.designsystem.scoreAccessibilityLabel(null))
        assertNull(null)
    }
}
