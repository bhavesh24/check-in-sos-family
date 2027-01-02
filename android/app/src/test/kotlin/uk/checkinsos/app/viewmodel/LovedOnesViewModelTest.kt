package uk.checkinsos.app.viewmodel

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import uk.checkinsos.app.fakes.FakeStore
import uk.checkinsos.app.fakes.MainDispatcherRule
import uk.checkinsos.app.fakes.T0
import uk.checkinsos.app.fakes.TestFailure
import uk.checkinsos.app.fakes.collect
import uk.checkinsos.app.fakes.person
import uk.checkinsos.app.fakes.whileWaiting
import uk.checkinsos.app.feature.lovedones.list.LovedOnesViewModel
import uk.checkinsos.app.feature.lovedones.status.StatusUiState
import uk.checkinsos.app.feature.lovedones.status.StatusViewModel
import uk.checkinsos.app.feature.lovedones.timeline.TimelineViewModel
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.ScoreBand
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.LovedOne
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.model.TimelineSeverity
import uk.checkinsos.domain.service.FixedTimeProvider
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import uk.checkinsos.domain.usecase.GetLovedOnes
import uk.checkinsos.domain.usecase.GetTimeline
import uk.checkinsos.domain.usecase.SetMissedAfter
import uk.checkinsos.domain.usecase.StopFollowing
import java.time.Duration
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val TOKYO = ZoneId.of("Asia/Tokyo")

class LovedOnesViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val store = FakeStore(
        listOf(
            person("p-1", "Margaret Wilson", 76 to 1),
            person("p-2", "Arthur Patel", 38 to 24),
            person("p-4", "Ada Lane", 50 to 48),
            person("p-3", "Edith Clarke"),
        ),
    )

    private fun makeVM(zone: ZoneId = ZoneOffset.UTC) =
        LovedOnesViewModel(GetLovedOnes(store), FixedTimeProvider(T0), zone)

    @Test fun loadsAndSelects() = runTest {
        val vm = makeVM()
        val events = collect(vm.events)
        assertEquals("No check-in yet", vm.state.value.subtitle(LovedOne("x", "X", null, missedAfterHours = 24)))
        vm.load()
        val state = vm.state.value
        assertEquals(listOf("p-1", "p-2", "p-4", "p-3"), state.lovedOnes.map { it.id })
        assertEquals(
            listOf("Last check-in Today, 08:00", "Last check-in Yesterday, 09:00", "Last check-in 13 Jan, 09:00", "No check-in yet"),
            state.lovedOnes.map(state::subtitle),
        )
        vm.select("p-3")
        assertEquals(listOf<LovedOnesViewModel.Event>(LovedOnesViewModel.Event.OpenStatus("p-3")), events)
    }

    @Test fun failureShowsError() = runTest {
        store.failure = TestFailure()
        val vm = makeVM()
        vm.load()
        assertEquals(DisplayText.GENERIC_ERROR, vm.state.value.errorMessage)
    }

    @Test fun failedReloadKeepsTheListUntilOneSucceeds() = runTest {
        val vm = makeVM()
        vm.load()
        store.failure = TestFailure()
        vm.load()
        assertEquals(DisplayText.GENERIC_ERROR, vm.state.value.errorMessage)
        assertEquals(4, vm.state.value.lovedOnes.size)

        store.failure = null
        vm.load()
        assertNull(vm.state.value.errorMessage)
    }

    @Test fun emptyOnlyAfterASuccessfulLoadAndAddingIsAlwaysOffered() = runTest {
        val store = FakeStore()
        val vm = LovedOnesViewModel(GetLovedOnes(store), FixedTimeProvider(T0), ZoneOffset.UTC)
        val events = collect(vm.events)
        store.failure = TestFailure()
        vm.load()
        assertFalse(vm.state.value.isEmpty)
        store.failure = null
        vm.load()
        assertTrue(vm.state.value.isEmpty)
        assertEquals("You aren't following anyone yet. Ask your loved one for a code.", vm.state.value.emptyText)
        store.whileWaiting(vm::load) { assertFalse(vm.state.value.isLoading) } // an empty list is something to show
        vm.add()
        assertEquals(listOf<LovedOnesViewModel.Event>(LovedOnesViewModel.Event.Add), events)
    }

    @Test fun timesUseThePhonesTimeZone() = runTest {
        val vm = makeVM(TOKYO)
        vm.load()
        val state = vm.state.value
        assertEquals("Last check-in Today, 17:00", state.subtitle(state.lovedOnes[0]))
    }

    @Test fun loadingShowsUntilThereIsSomethingToShowAndOnRetry() = runTest {
        val vm = makeVM()
        store.failure = DomainException.Offline()
        store.whileWaiting(vm::load) { assertTrue(vm.state.value.isLoading) }
        assertFalse(vm.state.value.isLoading)
        assertEquals(DisplayText.OFFLINE_ERROR, vm.state.value.errorMessage)

        store.failure = null
        store.whileWaiting(vm::load) {
            assertTrue(vm.state.value.isLoading)
            assertNull(vm.state.value.errorMessage)
        }
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.errorMessage)

        store.whileWaiting(vm::load) { assertFalse(vm.state.value.isLoading) } // coming back reloads quietly
    }
}

class StatusViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val store = FakeStore(
        listOf(
            person("p-1", "Margaret Wilson", 72 to 24, 64 to 1),
            person("p-2", "Arthur Patel", 38 to 1),
            person("p-3", "Edith Clarke"),
        ),
    )

    private fun makeVM(id: String = "p-1", zone: ZoneId = ZoneOffset.UTC) =
        StatusViewModel(id, GetLovedOneStatus(store), SetMissedAfter(store), StopFollowing(store), FixedTimeProvider(T0), zone)

    @Test fun loadsStatusAndTrend() = runTest {
        val vm = makeVM()
        assertEquals("", vm.state.value.title)
        vm.load()
        val state = vm.state.value
        assertEquals("Margaret Wilson", state.title)
        assertEquals("Latest score", state.scoreCaption)
        assertEquals(64, state.score)
        assertEquals(ScoreBand.MILD, state.band)
        assertEquals("Last check-in Today, 08:00", state.lastCheckInText)
        assertTrue(state.showsTrend)
        assertEquals(listOf(72, 64), state.history.map { it.score })
        assertEquals("Recent check-ins: 72, 64", state.trendAccessibilityText)
    }

    @Test fun someoneWhoNeverCheckedIn() = runTest {
        val vm = makeVM("p-3")
        vm.load()
        val state = vm.state.value
        assertEquals("Edith Clarke", state.title)
        assertNull(state.score)
        assertNull(state.band)
        assertFalse(state.showsTrend)
        assertEquals("No check-in yet", state.lastCheckInText)
    }

    @Test fun oneScoreShowsItsTimeButNoTrend() = runTest {
        val vm = makeVM("p-2", TOKYO)
        vm.load()
        assertEquals(1, vm.state.value.history.size)
        assertFalse(vm.state.value.showsTrend)
        assertEquals("Last check-in Today, 17:00", vm.state.value.lastCheckInText)
    }

    @Test fun failedReloadKeepsTheStatusUntilOneSucceeds() = runTest {
        val vm = makeVM()
        vm.load()
        store.failure = TestFailure()
        vm.load()
        assertEquals(DisplayText.GENERIC_ERROR, vm.state.value.errorMessage)
        assertEquals("Margaret Wilson", vm.state.value.title)
        assertEquals(2, vm.state.value.history.size)

        store.failure = null
        vm.load()
        assertNull(vm.state.value.errorMessage)
    }

    @Test fun missedCheckInHoursCanBeChanged() = runTest {
        val vm = makeVM()
        vm.load()
        assertEquals("Tell me if they don't check in for", vm.state.value.missedAfterTitle)
        assertEquals("24 hours", vm.state.value.missedAfterText)
        assertEquals(listOf(6, 12, 18, 24, 36, 48, 72), StatusUiState.MISSED_AFTER_CHOICES)
        store.whileWaiting({ vm.setMissedAfter(36) }) {
            assertTrue(vm.state.value.isBusy)
            assertEquals("24 hours", vm.state.value.missedAfterText)
        }
        assertFalse(vm.state.value.isBusy)
        assertEquals("36 hours", vm.state.value.missedAfterText)
        assertEquals(2, vm.state.value.history.size)
        vm.load()
        assertEquals("36 hours", vm.state.value.missedAfterText)
    }

    @Test fun aLateReloadKeepsHoursSavedInTheMeantime() = runTest {
        val vm = makeVM()
        vm.load()
        val answer = CompletableDeferred<Unit>().also { store.gate = it }
        vm.load()
        store.gate = null
        vm.setMissedAfter(6)
        assertEquals("6 hours", vm.state.value.missedAfterText)
        answer.complete(Unit) // still says 24
        assertEquals("6 hours", vm.state.value.missedAfterText)
    }

    @Test fun everyFailureIsCounted() = runTest {
        val vm = makeVM()
        vm.load()
        assertEquals(0, vm.state.value.errorCount)
        store.failure = DomainException.Offline()
        vm.setMissedAfter(36)
        assertEquals(1, vm.state.value.errorCount)
        vm.confirmStop() // the same message again
        assertEquals(2, vm.state.value.errorCount)
        assertEquals(DisplayText.OFFLINE_ERROR, vm.state.value.errorMessage)
        vm.load()
        assertEquals(3, vm.state.value.errorCount)
    }

    @Test fun failingToSaveTheHoursKeepsTheOldOnes() = runTest {
        val vm = makeVM()
        vm.load()
        store.failure = DomainException.Offline()
        vm.setMissedAfter(36)
        assertEquals(DisplayText.OFFLINE_ERROR, vm.state.value.errorMessage)
        assertFalse(vm.state.value.canRetry)
        assertFalse(vm.state.value.isBusy)
        assertEquals("24 hours", vm.state.value.missedAfterText)
        store.failure = null
        vm.setMissedAfter(36)
        assertNull(vm.state.value.errorMessage)
        assertEquals("36 hours", vm.state.value.missedAfterText)
    }

    @Test fun changingTheHoursOfSomeoneNoLongerLinkedGoesBackToTheList() = runTest {
        val vm = makeVM()
        val events = collect(vm.events)
        vm.load()
        store.failure = DomainException.NotFound("p-1")
        vm.setMissedAfter(6)
        assertEquals(listOf<StatusViewModel.Event>(StatusViewModel.Event.Unlinked), events)
        assertNull(vm.state.value.errorMessage)
    }

    @Test fun stoppingAsksFirstThenGoesBackToTheList() = runTest {
        val vm = makeVM()
        val events = collect(vm.events)
        vm.load()
        vm.askToStop()
        assertTrue(vm.state.value.isConfirmingStop)
        assertEquals("Stop following Margaret Wilson?", vm.state.value.stopTitle)
        assertEquals("You won't see their scores or be told if they need help.", vm.state.value.stopMessage)
        vm.cancelStop()
        assertFalse(vm.state.value.isConfirmingStop)
        assertEquals(3, store.lovedOnes().size)

        vm.askToStop()
        store.whileWaiting(vm::confirmStop) {
            assertTrue(vm.state.value.isBusy)
            vm.askToStop()
            assertFalse(vm.state.value.isConfirmingStop) // ignored
        }
        assertEquals(listOf<StatusViewModel.Event>(StatusViewModel.Event.Unlinked), events)
        assertEquals(listOf("p-2", "p-3"), store.lovedOnes().map { it.id })
    }

    @Test fun failingToStopStaysHere() = runTest {
        val vm = makeVM()
        val events = collect(vm.events)
        vm.load()
        store.failure = DomainException.Offline()
        vm.askToStop()
        vm.confirmStop()
        assertEquals(DisplayText.OFFLINE_ERROR, vm.state.value.errorMessage)
        assertFalse(vm.state.value.canRetry)
        assertFalse(vm.state.value.isBusy)
        assertTrue(events.isEmpty())
        assertEquals("Margaret Wilson", vm.state.value.title)
    }

    @Test fun timelineOpensForThisPerson() = runTest {
        val vm = makeVM("p-2")
        val events = collect(vm.events)
        vm.openTimeline()
        assertEquals(listOf(StatusViewModel.Event.OpenTimeline("p-2")), events)
    }

    @Test fun someoneNoLongerLinkedGoesBackToTheList() = runTest {
        val vm = makeVM("nope")
        val events = collect(vm.events)
        vm.load()
        assertEquals(listOf(StatusViewModel.Event.Unlinked), events)
        assertNull(vm.state.value.errorMessage)
        assertFalse(vm.state.value.isLoading)
    }

    @Test fun loadingShowsUntilThereIsSomethingToShowAndOnRetry() = runTest {
        val vm = makeVM()
        store.failure = DomainException.Offline()
        store.whileWaiting(vm::load) { assertTrue(vm.state.value.isLoading) }
        assertFalse(vm.state.value.isLoading)
        assertEquals(DisplayText.OFFLINE_ERROR, vm.state.value.errorMessage)

        store.failure = null
        store.whileWaiting(vm::load) {
            assertTrue(vm.state.value.isLoading)
            assertNull(vm.state.value.errorMessage)
        }
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.errorMessage)

        store.whileWaiting(vm::load) { assertFalse(vm.state.value.isLoading) } // coming back reloads quietly
    }
}

class TimelineViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val store = FakeStore(
        events = mapOf(
            "p-2" to listOf(
                TimelineEvent("a", T0.minus(Duration.ofHours(3)), TimelineEventKind.Score(38)),
                TimelineEvent("b", T0, TimelineEventKind.Score(76)),
            ),
        ),
    )

    private fun makeVM(id: String = "p-2", zone: ZoneId = ZoneOffset.UTC) =
        TimelineViewModel(id, GetTimeline(store), FixedTimeProvider(T0), zone)

    @Test fun rowsOldestFirstWithTimesAndColours() = runTest {
        val vm = makeVM()
        vm.load()
        val rows = vm.state.value.rows
        assertEquals(listOf("Score 38", "Score 76"), rows.map { it.title })
        assertEquals(listOf("Today, 06:00", "Today, 09:00"), rows.map { it.time })
        assertEquals(listOf(TimelineSeverity.CRITICAL, TimelineSeverity.OK), rows.map { it.severity })
        assertEquals(listOf(TimelineEventKind.Score(38), TimelineEventKind.Score(76)), rows.map { it.kind })
        assertEquals(listOf("timeline.event.0", "timeline.event.1"), rows.map { it.testTag })
        assertFalse(vm.state.value.isEmpty)
    }

    @Test fun emptyAndFailure() = runTest {
        val vm = makeVM("p-3")
        assertFalse(vm.state.value.isEmpty)
        vm.load()
        assertTrue(vm.state.value.isEmpty)
        assertEquals("No events yet", vm.state.value.emptyText)

        store.failure = TestFailure()
        val failing = makeVM("p-3")
        failing.load()
        assertEquals(DisplayText.GENERIC_ERROR, failing.state.value.errorMessage)
        assertFalse(failing.state.value.isEmpty) // an error is not "No events yet"
    }

    @Test fun showEarlierAddsTheEventsBefore() = runTest {
        val events = (0L..4L).map { TimelineEvent("e$it", T0.plusSeconds(it * 60), TimelineEventKind.Score(70 + it.toInt())) }
        val store = FakeStore(events = mapOf("p-2" to events), pageSize = 2)
        val vm = TimelineViewModel("p-2", GetTimeline(store), FixedTimeProvider(T0), ZoneOffset.UTC)
        fun ids() = vm.state.value.rows.map { it.id }
        assertFalse(vm.state.value.canShowEarlier)
        vm.load()
        assertEquals(listOf("Score 73", "Score 74"), vm.state.value.rows.map { it.title })
        assertTrue(vm.state.value.canShowEarlier)

        store.failure = DomainException.Offline()
        vm.showEarlier()
        assertEquals(DisplayText.OFFLINE_ERROR, vm.state.value.errorMessage)
        assertFalse(vm.state.value.canRetry)
        assertEquals(2, vm.state.value.rows.size)
        assertTrue(vm.state.value.canShowEarlier) // the button is the way to try again

        store.failure = null
        store.whileWaiting(vm::showEarlier) {
            assertTrue(vm.state.value.isLoadingEarlier)
            assertFalse(vm.state.value.isLoading)
            assertNull(vm.state.value.errorMessage)
        }
        assertEquals(listOf("e1", "e2", "e3", "e4"), ids())
        assertFalse(vm.state.value.isLoadingEarlier)
        assertEquals("timeline.event.0", vm.state.value.rows.first().testTag) // counted from the oldest shown
        assertEquals(listOf(0, 1, 2, 3), vm.state.value.rows.map { it.index })
        vm.showEarlier()
        assertEquals(listOf("e0", "e1", "e2", "e3", "e4"), ids())
        assertFalse(vm.state.value.canShowEarlier)
        vm.load() // brings the latest events again
        assertEquals(listOf("e0", "e1", "e2", "e3", "e4"), ids())
        assertFalse(vm.state.value.canShowEarlier)
    }

    @Test fun newEventsJoinTheEarlierOnesUntilTooManyAreNew() = runTest {
        fun events(count: Int) =
            mapOf("p-2" to (0 until count).map { TimelineEvent("e$it", T0.plusSeconds(it * 60L), TimelineEventKind.Score(70)) })
        val store = FakeStore(events = events(5), pageSize = 2)
        val vm = TimelineViewModel("p-2", GetTimeline(store), FixedTimeProvider(T0), ZoneOffset.UTC)
        fun ids() = vm.state.value.rows.map { it.id }
        vm.load()
        vm.showEarlier()
        store.events = events(6)
        vm.load()
        assertEquals(listOf("e1", "e2", "e3", "e4", "e5"), ids())
        assertTrue(vm.state.value.canShowEarlier)

        store.events = events(9) // e6 would be missing between e5 and the latest page
        vm.load()
        assertEquals(listOf("e7", "e8"), ids())
        assertTrue(vm.state.value.canShowEarlier)
        vm.showEarlier()
        assertEquals(listOf("e5", "e6", "e7", "e8"), ids())
    }

    @Test fun showingEarlierForSomeoneNoLongerLinkedGoesBackToTheList() = runTest {
        val list = (0..2).map { TimelineEvent("e$it", T0, TimelineEventKind.Score(70 + it)) }
        val store = FakeStore(events = mapOf("p-2" to list), pageSize = 2)
        val vm = TimelineViewModel("p-2", GetTimeline(store), FixedTimeProvider(T0), ZoneOffset.UTC)
        val events = collect(vm.events)
        vm.load()
        store.failure = DomainException.NotFound("p-2")
        vm.showEarlier()
        assertEquals(listOf<TimelineViewModel.Event>(TimelineViewModel.Event.Unlinked), events)
        assertNull(vm.state.value.errorMessage)
    }

    @Test fun failedReloadKeepsTheEventsUntilOneSucceeds() = runTest {
        val vm = makeVM(zone = TOKYO)
        vm.load()
        store.failure = TestFailure()
        vm.load()
        assertEquals(DisplayText.GENERIC_ERROR, vm.state.value.errorMessage)
        // The phone's time zone, on a 24-hour clock.
        assertEquals(listOf("Today, 15:00", "Today, 18:00"), vm.state.value.rows.map { it.time })

        store.failure = null
        vm.load()
        assertNull(vm.state.value.errorMessage)
    }

    @Test fun someoneNoLongerLinkedGoesBackToTheList() = runTest {
        val vm = makeVM()
        val events = collect(vm.events)
        store.failure = DomainException.NotFound("p-2")
        vm.load()
        assertEquals(listOf(TimelineViewModel.Event.Unlinked), events)
        assertNull(vm.state.value.errorMessage)
        assertFalse(vm.state.value.isLoading)
    }

    @Test fun loadingShowsUntilThereIsSomethingToShowAndOnRetry() = runTest {
        val vm = makeVM()
        store.failure = DomainException.Offline()
        store.whileWaiting(vm::load) { assertTrue(vm.state.value.isLoading) }
        assertFalse(vm.state.value.isLoading)
        assertEquals(DisplayText.OFFLINE_ERROR, vm.state.value.errorMessage)

        store.failure = null
        store.whileWaiting(vm::load) {
            assertTrue(vm.state.value.isLoading)
            assertNull(vm.state.value.errorMessage)
        }
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.errorMessage)

        store.whileWaiting(vm::load) { assertFalse(vm.state.value.isLoading) } // coming back reloads quietly
    }
}
