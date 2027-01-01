package uk.checkinsos.app.feature.family.lovedones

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

    data class Event(val personId: String)

    fun load() {
        setState { it.copy(isLoading = it.lovedOnes.isEmpty() || it.errorMessage != null, errorMessage = null) }
        viewModelScope.launch {
            try {
                val list = getLovedOnes()
                val now = time.now()
                val texts = list.associate { it.id to DisplayText.lastCheckIn(it.lastCheckIn?.date, now, zone) }
                setState { it.copy(lovedOnes = list, checkInTexts = texts, isLoading = false) }
            } catch (e: Exception) {
                setState { it.copy(isLoading = false, errorMessage = DisplayText.error(e)) }
            }
        }
    }

    fun select(personId: String) = send(Event(personId))
}
