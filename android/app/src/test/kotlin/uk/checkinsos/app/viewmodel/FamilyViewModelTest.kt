package uk.checkinsos.app.viewmodel

import kotlinx.coroutines.test.runTest
import uk.checkinsos.app.fakes.FakeStore
import uk.checkinsos.app.fakes.MainDispatcherRule
import uk.checkinsos.app.fakes.T0
import uk.checkinsos.app.fakes.adult
import uk.checkinsos.app.fakes.collect
import uk.checkinsos.app.feature.family.lovedones.LovedOnesViewModel
import uk.checkinsos.app.feature.family.status.StatusViewModel
import uk.checkinsos.app.feature.family.timeline.TimelineViewModel
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.ScoreBand
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.model.TimelineSeverity
import uk.checkinsos.domain.service.FixedTimeProvider
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import uk.checkinsos.domain.usecase.GetLovedOnes
import uk.checkinsos.domain.usecase.GetScoreHistory
import uk.checkinsos.domain.usecase.GetTimeline
import java.time.Duration
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test

private val TOKYO = ZoneId.of("Asia/Tokyo")

class LovedOnesViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val store = FakeStore(
        listOf(
            adult("oa-1", "Margaret Wilson", 76).copy(lastCheckIn = T0.minusSeconds(3600)),
            adult("oa-2", "Arthur Patel", 38).copy(lastCheckIn = T0.minusSeconds(86_400)),
            adult("oa-4", "Ada Lane", 50).copy(lastCheckIn = T0.minusSeconds(2 * 86_400L)),
            adult("oa-3", "Edith Clarke", null),
        ),
    )

    private fun makeVM(zone: ZoneId = ZoneOffset.UTC) =
        LovedOnesViewModel(GetLovedOnes(store), FixedTimeProvider(T0), zone)

    @Test fun loadsAndSelects() = runTest {
        val vm = makeVM()
        val events = collect(vm.events)
        assertEquals("No check-in yet", vm.state.value.subtitle(adult("x", "X", null)))
        vm.load()
        val state = vm.state.value
        assertEquals(listOf("oa-1", "oa-2", "oa-4", "oa-3"), state.lovedOnes.map { it.id })
        assertEquals(
            listOf("Last check-in Today, 08:00", "Last check-in Yesterday, 09:00", "Last check-in 13 Jan, 09:00", "No check-in yet"),
            state.lovedOnes.map(state::subtitle),
        )
        vm.select("oa-3")
        assertEquals(listOf(LovedOnesViewModel.Event("oa-3")), events)
    }

    @Test fun failureShowsError() = runTest {
        store.failing = true
        val vm = makeVM()
        vm.load()
        assertEquals(DisplayText.GENERIC_ERROR, vm.state.value.errorMessage)
    }

    @Test fun failedReloadKeepsTheListUntilOneSucceeds() = runTest {
        val vm = makeVM()
        vm.load()
        store.failing = true
        vm.load()
        assertEquals(DisplayText.GENERIC_ERROR, vm.state.value.errorMessage)
        assertEquals(4, vm.state.value.lovedOnes.size)

        store.failing = false
        vm.load()
        assertNull(vm.state.value.errorMessage)
    }

    @Test fun timesUseThePhonesTimeZone() = runTest {
        val vm = makeVM(TOKYO)
        vm.load()
        val state = vm.state.value
        assertEquals("Last check-in Today, 17:00", state.subtitle(state.lovedOnes[0]))
    }
}

class StatusViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val store = FakeStore()

    private fun makeVM(id: String = "oa-1", zone: ZoneId = ZoneOffset.UTC) =
        StatusViewModel(id, GetLovedOneStatus(store), GetScoreHistory(store), FixedTimeProvider(T0), zone)

    @Test fun loadsStatusAndNavigates() = runTest {
        val vm = makeVM()
        val events = collect(vm.events)
        assertEquals("", vm.state.value.title)
        vm.load()
        assertEquals("Margaret Wilson", vm.state.value.title)
        assertEquals("Current score", vm.state.value.scoreCaption)
        assertEquals(ScoreBand.GOOD, vm.state.value.band)
        assertEquals("No check-in yet", vm.state.value.lastCheckInText)
        assertFalse(vm.state.value.showsTrend)
        vm.openTimeline()
        assertEquals(listOf(StatusViewModel.Event("oa-1")), events)
    }

    @Test fun loadsLastCheckInAndTrend() = runTest {
        store.recordScore("oa-1", 72, T0.minusSeconds(86_400))
        store.recordScore("oa-1", 64, T0.minusSeconds(3600))
        val vm = makeVM()
        vm.load()
        val state = vm.state.value
        assertEquals("Last check-in Today, 08:00", state.lastCheckInText)
        assertEquals(ScoreBand.MILD, state.band)
        assertTrue(state.showsTrend)
        assertEquals(listOf(72, 64), state.history.map { it.score })
        assertEquals("Recent check-ins: 72, 64", state.trendAccessibilityText)
    }

    @Test fun oneScoreShowsItsTimeButNoTrend() = runTest {
        store.recordScore("oa-1", 72, T0.minusSeconds(3600))
        val vm = makeVM(zone = TOKYO)
        vm.load()
        assertEquals(1, vm.state.value.history.size)
        assertFalse(vm.state.value.showsTrend)
        assertEquals("Last check-in Today, 17:00", vm.state.value.lastCheckInText)
    }

    @Test fun failedReloadKeepsTheStatusUntilOneSucceeds() = runTest {
        store.recordScore("oa-1", 72, T0)
        val vm = makeVM()
        vm.load()
        store.failing = true
        vm.load()
        assertEquals(DisplayText.GENERIC_ERROR, vm.state.value.errorMessage)
        assertEquals("Margaret Wilson", vm.state.value.title)
        assertEquals(1, vm.state.value.history.size)

        store.failing = false
        vm.load()
        assertNull(vm.state.value.errorMessage)
    }

    @Test fun missingPersonShowsError() = runTest {
        val vm = makeVM("nope")
        vm.load()
        assertEquals(DisplayText.GENERIC_ERROR, vm.state.value.errorMessage)
    }
}

class TimelineViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun rowsOldestFirstWithTimesAndColours() = runTest {
        val store = FakeStore()
        store.append("oa-2", TimelineEventKind.Score(76), T0)
        store.append("oa-2", TimelineEventKind.Score(38), T0.minus(Duration.ofHours(3)))
        val vm = TimelineViewModel("oa-2", GetTimeline(store), ZoneOffset.UTC)
        assertFalse(vm.state.value.isEmpty)
        vm.load()
        val rows = vm.state.value.rows
        assertEquals(listOf("Score 38", "Score 76"), rows.map { it.title })
        assertEquals(listOf("06:00", "09:00"), rows.map { it.time })
        assertEquals(listOf(TimelineSeverity.CRITICAL, TimelineSeverity.OK), rows.map { it.severity })
        assertEquals(listOf(TimelineEventKind.Score(38), TimelineEventKind.Score(76)), rows.map { it.kind })
        assertEquals(listOf("timeline.event.0", "timeline.event.1"), rows.map { it.testTag })
        assertFalse(vm.state.value.isEmpty)
    }

    @Test fun emptyAndFailure() = runTest {
        val store = FakeStore()
        val vm = TimelineViewModel("oa-3", GetTimeline(store), ZoneOffset.UTC)
        vm.load()
        assertTrue(vm.state.value.isEmpty)
        assertEquals("No events yet", vm.state.value.emptyText)
        store.failing = true
        val failing = TimelineViewModel("oa-3", GetTimeline(store), ZoneOffset.UTC)
        failing.load()
        assertEquals(DisplayText.GENERIC_ERROR, failing.state.value.errorMessage)
        assertFalse(failing.state.value.isEmpty) // an error is not "No events yet"
    }

    @Test fun failedReloadKeepsTheEventsUntilOneSucceeds() = runTest {
        val store = FakeStore()
        store.append("oa-2", TimelineEventKind.Score(38), T0)
        val vm = TimelineViewModel("oa-2", GetTimeline(store), TOKYO)
        vm.load()
        store.failing = true
        vm.load()
        assertEquals(DisplayText.GENERIC_ERROR, vm.state.value.errorMessage)
        assertEquals(listOf("18:00"), vm.state.value.rows.map { it.time }) // the phone's time zone, on a 24-hour clock

        store.failing = false
        vm.load()
        assertNull(vm.state.value.errorMessage)
    }
}
