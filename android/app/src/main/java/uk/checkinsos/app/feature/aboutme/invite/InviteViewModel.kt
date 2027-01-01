package uk.checkinsos.app.feature.aboutme.invite

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.app.feature.shared.FlowViewModel
import uk.checkinsos.domain.service.TimeProvider
import uk.checkinsos.domain.usecase.CreateInvite
import java.time.ZoneId

/** The first code is made when the screen opens. Coming back, or rotating the phone, keeps it. */
class InviteViewModel(
    private val createInvite: CreateInvite,
    private val time: TimeProvider,
    private val zone: ZoneId,
) : FlowViewModel<InviteUiState, Nothing>(InviteUiState()) {

    fun load() {
        if (currentState.code == null) makeAnother()
    }

    fun makeAnother() {
        if (currentState.isMaking) return
        setState { it.copy(isMaking = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val invite = createInvite()
                val expires = "Works once, until ${DisplayText.checkIn(invite.expiresAt, time.now(), zone)}"
                setState { it.copy(code = invite.code, expiresText = expires, isMaking = false) }
            } catch (e: Exception) {
                setState { it.copy(isMaking = false, errorMessage = DisplayText.error(e), errorCount = it.errorCount + 1) }
            }
        }
    }
}
