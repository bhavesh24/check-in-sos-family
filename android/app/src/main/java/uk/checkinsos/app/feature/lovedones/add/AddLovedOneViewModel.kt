package uk.checkinsos.app.feature.lovedones.add

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.usecase.FollowLovedOne

/** Starts following whoever made the code. */
class AddLovedOneViewModel(private val follow: FollowLovedOne) :
    FlowViewModel<AddLovedOneUiState, AddLovedOneViewModel.Event>(AddLovedOneUiState()) {

    /** Opens the person who was added. */
    data class Event(val personId: String)

    fun setCode(code: String) = setState { it.copy(code = code) }

    fun submit() {
        if (!currentState.canSubmit) return
        setState { it.copy(isSending = true, codeError = null, errorMessage = null) }
        viewModelScope.launch {
            try {
                val personId = follow(currentState.code)
                setState { it.copy(isSending = false) }
                send(Event(personId))
            } catch (e: Exception) {
                val codeError = DisplayText.codeError(e)
                val other = if (codeError == null) DisplayText.error(e) else null
                setState { it.copy(isSending = false, codeError = codeError, errorMessage = other, errorCount = it.errorCount + 1) }
            }
        }
    }
}
