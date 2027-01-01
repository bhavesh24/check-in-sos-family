package uk.checkinsos.app.feature.olderadult.assessment

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing
import uk.checkinsos.domain.usecase.SubmitCheckIn

/** Daily check-in: one physical answer + one mood answer, then [SubmitCheckIn]. */
class AssessmentViewModel(
    private val submitCheckIn: SubmitCheckIn,
) : FlowViewModel<AssessmentUiState, AssessmentViewModel.Event>(AssessmentUiState()) {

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
                val result = submitCheckIn(CheckInAnswers(physical, mood))
                setState { it.copy(isSubmitting = false) }
                send(Event(result))
            } catch (e: Exception) {
                setState { it.copy(isSubmitting = false, errorMessage = DisplayText.GENERIC_ERROR) }
            }
        }
    }
}
