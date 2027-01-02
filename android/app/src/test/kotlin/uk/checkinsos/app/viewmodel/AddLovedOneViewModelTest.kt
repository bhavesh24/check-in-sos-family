package uk.checkinsos.app.viewmodel

import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import uk.checkinsos.app.fakes.FakeStore
import uk.checkinsos.app.fakes.MainDispatcherRule
import uk.checkinsos.app.fakes.collect
import uk.checkinsos.app.fakes.whileWaiting
import uk.checkinsos.app.feature.lovedones.add.AddLovedOneViewModel
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.usecase.FollowLovedOne
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AddLovedOneViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val store = FakeStore()
    private val added = AddLovedOneViewModel.Event("p-4")

    private fun makeVM(code: String = "") = AddLovedOneViewModel(FollowLovedOne(store)).apply { setCode(code) }

    @Test fun addNeedsACode() = runTest {
        val vm = makeVM()
        assertFalse(vm.state.value.canSubmit)
        vm.setCode("  ")
        assertFalse(vm.state.value.canSubmit)
        vm.submit()
        assertTrue(store.codes.isEmpty())
        vm.setCode("ABCDE-12345")
        assertTrue(vm.state.value.canSubmit)
    }

    @Test fun opensThePersonOnceAdded() = runTest {
        val vm = makeVM("ABCDE-12345")
        val events = collect(vm.events)
        store.whileWaiting(vm::submit) {
            assertTrue(vm.state.value.isSending)
            assertFalse(vm.state.value.canSubmit)
        }
        assertEquals(listOf(added), events)
        assertEquals(listOf("ABCDE-12345"), store.codes)
        assertFalse(vm.state.value.isSending)
    }

    @Test fun aRefusedCodeSaysWhy() = runTest {
        val cases = listOf(
            DomainException.InviteNotFound() to "That code doesn't work. Ask for a new one.",
            DomainException.OwnInvite() to "That's your own code. Give it to a family member.",
            DomainException.TooManyTries() to "Too many tries. Please wait 15 minutes.",
        )
        for ((error, copy) in cases) {
            val vm = makeVM("ABCDE-12345")
            val events = collect(vm.events)
            store.failure = error
            vm.submit()
            assertEquals(copy, vm.state.value.codeError)
            assertNull(vm.state.value.errorMessage)
            assertEquals("ABCDE-12345", vm.state.value.code)
            assertTrue(vm.state.value.canSubmit)
            assertTrue(events.isEmpty())

            store.failure = DomainException.Offline()
            vm.submit()
            assertNull(vm.state.value.codeError)
            assertEquals(DisplayText.OFFLINE_ERROR, vm.state.value.errorMessage)

            store.failure = null
            vm.submit()
            assertNull(vm.state.value.errorMessage)
            assertEquals(listOf(added), events)
        }
    }
}
