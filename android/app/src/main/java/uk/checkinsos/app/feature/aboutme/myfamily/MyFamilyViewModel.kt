package uk.checkinsos.app.feature.aboutme.myfamily

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.usecase.GetFamily
import uk.checkinsos.domain.usecase.RemoveFamilyMember
import java.time.ZoneId

/** Reloads on every appearance. */
class MyFamilyViewModel(
    private val getFamily: GetFamily,
    private val removeFamilyMember: RemoveFamilyMember,
    private val zone: ZoneId,
) : FlowViewModel<MyFamilyUiState, MyFamilyViewModel.Event>(MyFamilyUiState()) {

    /** Opens Invite. */
    data object Event

    fun load() {
        setState { it.copy(isLoading = !it.isLoaded || it.canRetry, errorMessage = null, canRetry = false) }
        viewModelScope.launch {
            try {
                val rows = getFamily().map { FamilyMemberRow(it.id, it.name, "Since ${DisplayText.day(it.since, zone)}") }
                setState { it.copy(family = rows, isLoaded = true, isLoading = false) }
            } catch (e: Exception) {
                setState { it.copy(isLoading = false, errorMessage = DisplayText.error(e), errorCount = it.errorCount + 1, canRetry = true) }
            }
        }
    }

    fun askToRemove(id: String) {
        if (currentState.isRemoving) return
        setState { state -> state.copy(memberToRemove = state.family.firstOrNull { it.id == id }) }
    }

    fun cancelRemove() = setState { it.copy(memberToRemove = null) }

    fun confirmRemove() {
        val id = currentState.memberToRemove?.id ?: return
        setState { it.copy(memberToRemove = null, isRemoving = true, errorMessage = null, canRetry = false) }
        viewModelScope.launch {
            try {
                removeFamilyMember(id)
                setState { state -> state.copy(family = state.family.filterNot { it.id == id }, isRemoving = false) }
            } catch (e: Exception) {
                setState { it.copy(isRemoving = false, errorMessage = DisplayText.error(e), errorCount = it.errorCount + 1) }
            }
        }
    }

    fun invite() {
        if (!currentState.isRemoving) send(Event)
    }
}
