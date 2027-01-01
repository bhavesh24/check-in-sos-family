package uk.checkinsos.app.feature.lovedones.list

import uk.checkinsos.app.feature.shared.DisplayText
import uk.checkinsos.domain.model.LovedOne
import java.time.Instant
import java.time.ZoneOffset

data class LovedOnesUiState(
    val lovedOnes: List<LovedOne> = emptyList(),
    val isLoaded: Boolean = false,
    /** True while there is nothing to show yet, and after "Try again". Other reloads are quiet. */
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    /** "Last check-in …" text by person id, worked out against the clock when the list loaded. */
    val checkInTexts: Map<String, String> = emptyMap(),
    /** Goes up with every failure, so the same message twice still scrolls into view. */
    val errorCount: Int = 0,
) {
    val isEmpty: Boolean get() = isLoaded && lovedOnes.isEmpty()
    val emptyText: String get() = "You aren't following anyone yet. Ask your loved one for a code."

    /** "Last check-in Today, 08:00" / "No check-in yet". */
    fun subtitle(person: LovedOne): String = checkInTexts[person.id] ?: NO_CHECK_IN

    private companion object {
        val NO_CHECK_IN = DisplayText.lastCheckIn(null, Instant.EPOCH, ZoneOffset.UTC)
    }
}
