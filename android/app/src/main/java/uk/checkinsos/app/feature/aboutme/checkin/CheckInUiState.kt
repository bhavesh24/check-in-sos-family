package uk.checkinsos.app.feature.aboutme.checkin

import uk.checkinsos.app.feature.shared.FlowSteps
import uk.checkinsos.app.feature.shared.camelName
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing

data class CheckInUiState(
    val physical: PhysicalWellbeing? = null,
    val mood: Mood? = null,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    /** Goes up with every failure, so the same message twice still scrolls into view. */
    val errorCount: Int = 0,
) {
    val step: Int get() = 1
    val totalSteps: Int get() = FlowSteps.CHECK_IN
    val canSubmit: Boolean get() = physical != null && mood != null && !isSubmitting
}

val PhysicalWellbeing.title: String
    get() = when (this) {
        PhysicalWellbeing.FINE -> "Fine"
        PhysicalWellbeing.GOOD -> "Good"
        PhysicalWellbeing.ILL -> "Ill"
        PhysicalWellbeing.VERY_SICK -> "Very sick"
    }

val PhysicalWellbeing.testTag: String get() = "checkIn.physical.$camelName"

val Mood.title: String
    get() = when (this) {
        Mood.HAPPY -> "Happy"
        Mood.PLEASANT -> "Pleasant"
        Mood.ANXIOUS -> "Anxious"
        Mood.DEPRESSED -> "Depressed"
    }

val Mood.testTag: String get() = "checkIn.mood.$camelName"
