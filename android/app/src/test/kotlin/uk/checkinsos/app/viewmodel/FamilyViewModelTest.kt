package uk.checkinsos.app.viewmodel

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
import uk.checkinsos.app.feature.family.lovedones.LovedOnesViewModel
import uk.checkinsos.app.feature.family.status.StatusViewModel
import uk.checkinsos.app.feature.family.timeline.TimelineViewModel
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
        assertEquals("No check-in yet", vm.state.value.subtitle(LovedOne("x", "X", null)))
        vm.load()
        val state = vm.state.value
        assertEquals(listOf("p-1", "p-2", "p-4", "p-3"), state.lovedOnes.map { it.id })
        assertEquals(
            listOf("Last check-in Today, 08:00", "Last check-in Yesterday, 09:00", "Last check-in 13 Jan, 09:00", "No check-in yet"),
            state.lovedOnes.map(state::subtitle),
        )
        vm.select("p-3")
        assertEquals(listOf(LovedOnesViewModel.Event("p-3")), events)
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
        StatusViewModel(id, GetLovedOneStatus(store), FixedTimeProvider(T0), zone)

    @Test fun loadsStatusAndTrend() = runTest {
        val vm = makeVM()
        assertEquals("", vm.state.value.title)
        vm.load()
        val state = vm.state.value
        assertEquals("Margaret Wilson", state.title)
        assertEquals("Current score", state.scoreCaption)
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
