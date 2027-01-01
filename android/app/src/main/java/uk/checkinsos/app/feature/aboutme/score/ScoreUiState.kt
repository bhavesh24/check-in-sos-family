package uk.checkinsos.app.feature.aboutme.score

import uk.checkinsos.app.feature.shared.FlowSteps
import uk.checkinsos.app.feature.shared.ScoreBand
import uk.checkinsos.domain.service.ScoreThreshold

/**
 * Result of a check-in. Below 70 it says who was told, and where to get urgent help.
 *
 * @param region the phone's region, such as "GB".
 */
data class ScoreUiState(val score: Int, val familyNotified: Boolean, val region: String) {
    val step: Int get() = 2
    val totalSteps: Int get() = FlowSteps.CHECK_IN
    val reassuranceText: String get() = "You're doing well today."
    val notificationText: String get() = "We're letting your family know you may need them."
    val noFamilyText: String get() = "Nobody was told, because you haven't added any family yet."

    /** Ring colour: green when good, then deepening reds for 50–69, 30–49 and 0–29. */
    val band: ScoreBand get() = ScoreBand.of(score)

    val showsReassurance: Boolean get() = ScoreThreshold.isGood(score)
    val showsFamilyNotified: Boolean get() = !showsReassurance && familyNotified
    val showsNoFamily: Boolean get() = !showsReassurance && !familyNotified

    /** For every low score: the UK's numbers, or none elsewhere. The app only mentions them, and never dials. */
    val urgentHelpText: String?
        get() = when {
            showsReassurance -> null
            region == "GB" -> "If you need urgent help, call 999. For medical advice, call 111."
            else -> "If you need urgent help, call your local emergency number."
        }
}
