package uk.checkinsos.app.feature.aboutme.checkin

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing
import uk.checkinsos.domain.usecase.SubmitCheckIn
import java.util.UUID

/** Daily check-in: one physical answer + one mood answer, then [SubmitCheckIn]. */
class CheckInViewModel(
    private val submitCheckIn: SubmitCheckIn,
) : FlowViewModel<CheckInUiState, CheckInViewModel.Event>(CheckInUiState()) {

    /** Made once for this screen, so trying again can't check in or alert family twice. */
    private val checkInId = UUID.randomUUID()

    data class Event(val result: CheckInResult)

    fun select(physical: PhysicalWellbeing) = setState { it.copy(physical = physical) }
    fun select(mood: Mood) = setState { it.copy(mood = mood) }

    fun submit() {
        val state = currentState
        val physical = state.physical ?: return
        val mood = state.mood ?: return
        if (state.isSubmitting) return
        setState { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val result = submitCheckIn(checkInId, CheckInAnswers(physical, mood))
                setState { it.copy(isSubmitting = false) }
                send(Event(result))
            } catch (e: Exception) {
                setState { it.copy(isSubmitting = false, errorMessage = DisplayText.error(e), errorCount = it.errorCount + 1) }
            }
        }
    }
}
