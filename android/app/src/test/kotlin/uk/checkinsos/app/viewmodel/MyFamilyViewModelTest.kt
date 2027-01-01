package uk.checkinsos.app.viewmodel

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import uk.checkinsos.app.fakes.FakeStore
import uk.checkinsos.app.fakes.MainDispatcherRule
import uk.checkinsos.app.fakes.T0
import uk.checkinsos.app.fakes.TestFailure
import uk.checkinsos.app.fakes.collect
import uk.checkinsos.app.fakes.whileWaiting
import uk.checkinsos.app.feature.aboutme.invite.InviteViewModel
import uk.checkinsos.app.feature.aboutme.myfamily.MyFamilyViewModel
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.FamilyMember
import uk.checkinsos.domain.service.FixedTimeProvider
import uk.checkinsos.domain.usecase.CreateInvite
import uk.checkinsos.domain.usecase.GetFamily
import uk.checkinsos.domain.usecase.RemoveFamilyMember
import java.time.Duration
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val TOKYO = ZoneId.of("Asia/Tokyo")

class MyFamilyViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val store = FakeStore(
        members = listOf(
            FamilyMember("l-1", "Priya Shah", T0.minus(Duration.ofDays(14))),
            FamilyMember("l-2", "Leo Taylor", T0.plus(Duration.ofHours(16))),
        ),
    )

    private fun makeVM(store: FakeStore = this.store, zone: ZoneId = ZoneOffset.UTC) =
        MyFamilyViewModel(GetFamily(store), RemoveFamilyMember(store), zone)

    private val MyFamilyViewModel.ids get() = state.value.family.map { it.id }

    @Test fun showsWhoIsToldAndSinceWhen() = runTest {
        val vm = makeVM(zone = TOKYO)
        val events = collect(vm.events)
        vm.load()
        val state = vm.state.value
        assertEquals(listOf("Priya Shah", "Leo Taylor"), state.family.map { it.name })
        assertEquals(listOf("Since 1 Jan 2026", "Since 16 Jan 2026"), state.family.map { it.since }) // the phone's time zone
        assertFalse(state.isEmpty)
        vm.invite()
        assertEquals(listOf(MyFamilyViewModel.Event), events)
    }

    @Test fun emptyOnlyAfterASuccessfulLoad() = runTest {
        val store = FakeStore()
        val vm = makeVM(store)
        assertFalse(vm.state.value.isEmpty)
        store.failure = TestFailure()
        vm.load()
        assertFalse(vm.state.value.isEmpty)
        assertEquals(DisplayText.GENERIC_ERROR, vm.state.value.errorMessage)
        assertTrue(vm.state.value.canRetry)
        store.failure = null
        vm.load()
        assertTrue(vm.state.value.isEmpty)
        assertNull(vm.state.value.errorMessage)
        assertFalse(vm.state.value.canRetry)
        assertEquals("You haven't added any family yet.", vm.state.value.emptyText)
    }

    @Test fun removingAsksFirst() = runTest {
        val vm = makeVM()
        vm.load()
        vm.askToRemove("l-1")
        assertEquals("Priya Shah", vm.state.value.memberToRemove?.name)
        assertEquals("Remove Priya Shah?", vm.state.value.removeTitle)
        assertEquals("They won't see your scores or be told if you need help.", vm.state.value.removeMessage)
        vm.cancelRemove()
        assertNull(vm.state.value.memberToRemove)
        vm.confirmRemove() // nobody to remove
        assertEquals(listOf("l-1", "l-2"), vm.ids)

        vm.askToRemove("l-1")
        vm.confirmRemove()
        assertNull(vm.state.value.memberToRemove)
        assertEquals(listOf("l-2"), vm.ids)
        assertNull(vm.state.value.errorMessage)
        vm.load()
        assertEquals(listOf("l-2"), vm.ids)
    }

    @Test fun failedRemoveKeepsThePersonAndCanBeRepeated() = runTest {
        val vm = makeVM()
        vm.load()
        store.failure = DomainException.Offline()
        vm.askToRemove("l-2")
        vm.confirmRemove()
        assertEquals(DisplayText.OFFLINE_ERROR, vm.state.value.errorMessage)
        assertFalse(vm.state.value.canRetry) // "Try again" is only for a list that failed to load
        assertFalse(vm.state.value.isRemoving)
        assertEquals(2, vm.ids.size)

        store.failure = null
        vm.askToRemove("l-2")
        vm.confirmRemove()
        assertNull(vm.state.value.errorMessage)
        assertEquals(listOf("l-1"), vm.ids)
    }

    @Test fun nothingElseCanBePressedWhileRemoving() = runTest {
        val vm = makeVM()
        val events = collect(vm.events)
        vm.load()
        vm.askToRemove("l-1")
        store.whileWaiting(vm::confirmRemove) {
            assertTrue(vm.state.value.isRemoving)
            assertNull(vm.state.value.errorMessage)
            vm.askToRemove("l-2")
            assertNull(vm.state.value.memberToRemove)
            vm.invite()
        }
        assertFalse(vm.state.value.isRemoving)
        assertEquals(listOf("l-2"), vm.ids)
        assertTrue(events.isEmpty())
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

        store.whileWaiting(vm::load) { assertFalse(vm.state.value.isLoading) } // coming back reloads quietly
    }
}

class InviteViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val store = FakeStore()

    private fun makeVM(zone: ZoneId = ZoneOffset.UTC) = InviteViewModel(CreateInvite(store), FixedTimeProvider(T0), zone)

    @Test fun showsACodeToShare() = runTest {
        val vm = makeVM(TOKYO)
        assertNull(vm.state.value.code)
        assertFalse(vm.state.value.canUseButtons)
        vm.load()
        val state = vm.state.value
        assertEquals("CODE-1", state.code)
        assertEquals("Works once, until 22 Jan, 18:00", state.expiresText) // the phone's time zone
        assertEquals("Follow me on Check-in Family with this code: CODE-1", state.shareText)
        assertTrue(state.canUseButtons)
    }

    @Test fun comingBackKeepsTheSameCode() = runTest {
        val vm = makeVM()
        vm.load()
        vm.load()
        assertEquals("CODE-1", vm.state.value.code)
        assertEquals(1, store.invitesMade)
    }

    @Test fun anotherCodeReplacesTheFirst() = runTest {
        val vm = makeVM()
        vm.load()
        store.whileWaiting(vm::makeAnother) {
            assertEquals("CODE-1", vm.state.value.code)
            assertFalse(vm.state.value.canUseButtons)
            assertFalse(vm.state.value.isLoading)
        }
        assertEquals("CODE-2", vm.state.value.code)
        assertTrue(vm.state.value.canUseButtons)
        assertTrue(vm.state.value.shareText.endsWith("CODE-2"))
    }

    @Test fun aSecondTapWhileMakingACodeIsIgnored() = runTest {
        val vm = makeVM()
        vm.load()
        store.whileWaiting(vm::makeAnother) { vm.makeAnother() }
        assertEquals(2, store.invitesMade)
    }

    @Test fun failingToMakeAnotherKeepsTheCode() = runTest {
        val vm = makeVM()
        vm.load()
        store.failure = DomainException.Offline()
        vm.makeAnother()
        assertEquals(DisplayText.OFFLINE_ERROR, vm.state.value.errorMessage)
        assertEquals("CODE-1", vm.state.value.code)
        assertTrue(vm.state.value.canUseButtons)
        assertFalse(vm.state.value.canRetry) // the button itself is the way to try again
        store.failure = null
        vm.makeAnother()
        assertNull(vm.state.value.errorMessage)
        assertEquals("CODE-2", vm.state.value.code)
    }

    @Test fun theFirstCodeCanBeTriedAgain() = runTest {
        val vm = makeVM()
        store.failure = DomainException.Offline()
        store.whileWaiting(vm::load) { assertTrue(vm.state.value.isLoading) }
        assertEquals(DisplayText.OFFLINE_ERROR, vm.state.value.errorMessage)
        assertTrue(vm.state.value.canRetry)
        assertFalse(vm.state.value.isLoading || vm.state.value.canUseButtons)
        store.failure = null
        store.whileWaiting(vm::load) {
            assertTrue(vm.state.value.isLoading)
            assertNull(vm.state.value.errorMessage)
        }
        assertEquals("CODE-1", vm.state.value.code)
        assertFalse(vm.state.value.canRetry)
    }
}
