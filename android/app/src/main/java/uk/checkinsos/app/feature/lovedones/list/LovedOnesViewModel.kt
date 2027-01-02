package uk.checkinsos.app.feature.lovedones.list

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.service.TimeProvider
import uk.checkinsos.domain.usecase.GetLovedOnes
import java.time.ZoneId

class LovedOnesViewModel(
    private val getLovedOnes: GetLovedOnes,
    private val time: TimeProvider,
    private val zone: ZoneId,
) :
    FlowViewModel<LovedOnesUiState, LovedOnesViewModel.Event>(LovedOnesUiState()) {

    sealed interface Event {
        data class OpenStatus(val personId: String) : Event

        /** Opens "Add a loved one". */
        data object Add : Event
    }

    fun load() {
        setState { it.copy(isLoading = !it.isLoaded || it.errorMessage != null, errorMessage = null) }
        viewModelScope.launch {
            try {
                val list = getLovedOnes()
                val now = time.now()
                val texts = list.associate { it.id to DisplayText.lastCheckIn(it.lastCheckIn?.date, now, zone) }
                setState { it.copy(lovedOnes = list, checkInTexts = texts, isLoaded = true, isLoading = false) }
            } catch (e: Exception) {
                setState { it.copy(isLoading = false, errorMessage = DisplayText.error(e), errorCount = it.errorCount + 1) }
            }
        }
    }

    fun select(personId: String) = send(Event.OpenStatus(personId))

    fun add() = send(Event.Add)
}
