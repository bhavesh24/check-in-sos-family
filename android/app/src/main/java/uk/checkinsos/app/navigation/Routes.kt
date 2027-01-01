package uk.checkinsos.app.navigation

import kotlinx.serialization.Serializable
import uk.checkinsos.app.feature.home.HomeCard

/** Type-safe navigation routes. */
object Routes {
    @Serializable data object Home
    @Serializable data object CheckIn
    @Serializable data class Score(val score: Int, val familyNotified: Boolean)
    @Serializable data object Family
    @Serializable data object Invite

    @Serializable data object LovedOnes
    @Serializable data object AddLovedOne
    @Serializable data class Status(val personId: String)
    @Serializable data class Timeline(val personId: String)

    fun forCard(card: HomeCard): Any = when (card) {
        HomeCard.CHECK_IN -> CheckIn
        HomeCard.FAMILY -> Family
        HomeCard.LOVED_ONES -> LovedOnes
    }
}
