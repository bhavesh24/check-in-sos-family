package uk.checkinsos.app.feature.lovedones.status

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.service.TimeProvider
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import uk.checkinsos.domain.usecase.SetMissedAfter
import uk.checkinsos.domain.usecase.StopFollowing
import java.time.ZoneId

/** Reloads on every appearance. */
class StatusViewModel(
    private val personId: String,
    private val getStatus: GetLovedOneStatus,
    private val saveMissedAfter: SetMissedAfter,
    private val stopFollowing: StopFollowing,
    private val time: TimeProvider,
    private val zone: ZoneId,
) : FlowViewModel<StatusUiState, StatusViewModel.Event>(StatusUiState()) {

    sealed interface Event {
        data class OpenTimeline(val personId: String) : Event

        /** The user no longer follows this person. */
        data object Unlinked : Event
    }

    /** How often the hours were saved, so a reload asked for before a save can't bring the old ones back. */
    private var hoursSaved = 0

    fun load() {
        setState { it.copy(isLoading = it.status == null || it.canRetry, errorMessage = null, canRetry = false) }
        viewModelScope.launch {
            try {
                val savedBefore = hoursSaved
                val status = getStatus(personId)
                val lastCheckIn = DisplayText.lastCheckIn(status.lovedOne.lastCheckIn?.date, time.now(), zone)
                setState {
                    val hours = it.missedAfterHours.takeIf { hoursSaved != savedBefore } ?: status.lovedOne.missedAfterHours
                    val latest = status.copy(lovedOne = status.lovedOne.copy(missedAfterHours = hours))
                    it.copy(status = latest, lastCheckInText = lastCheckIn, isLoading = false)
                }
            } catch (e: DomainException.NotFound) {
                setState { it.copy(isLoading = false) }
                send(Event.Unlinked)
            } catch (e: Exception) {
                setState { it.copy(isLoading = false, errorMessage = DisplayText.error(e), errorCount = it.errorCount + 1, canRetry = true) }
            }
        }
    }

    /** Saves when this user is alerted. The old hours stay until it has worked. */
    fun setMissedAfter(hours: Int) {
        if (hours == currentState.missedAfterHours) return
        change {
            saveMissedAfter(personId, hours)
            hoursSaved++
            setState { state ->
                state.copy(status = state.status?.let { it.copy(lovedOne = it.lovedOne.copy(missedAfterHours = hours)) })
            }
        }
    }

    fun askToStop() {
        if (!currentState.isBusy) setState { it.copy(isConfirmingStop = true) }
    }

    fun cancelStop() = setState { it.copy(isConfirmingStop = false) }

    fun confirmStop() {
        cancelStop()
        change {
            stopFollowing(personId)
            send(Event.Unlinked)
        }
    }

    private fun change(action: suspend () -> Unit) {
        if (currentState.isBusy) return
        setState { it.copy(isBusy = true, errorMessage = null, canRetry = false) }
        viewModelScope.launch {
            try {
                action()
            } catch (e: DomainException.NotFound) {
                send(Event.Unlinked)
            } catch (e: Exception) {
                setState { it.copy(errorMessage = DisplayText.error(e), errorCount = it.errorCount + 1) }
            }
            setState { it.copy(isBusy = false) }
        }
    }

    fun openTimeline() = send(Event.OpenTimeline(personId))
}
