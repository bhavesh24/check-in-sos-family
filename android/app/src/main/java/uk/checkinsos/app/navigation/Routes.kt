package uk.checkinsos.app.navigation

import kotlinx.serialization.Serializable
import uk.checkinsos.domain.model.Role

/** Type-safe navigation routes. */
object Routes {
    @Serializable data object Home
    @Serializable data object Assessment
    @Serializable data class Score(val score: Int, val familyNotified: Boolean)

    @Serializable data object LovedOnes
    @Serializable data class Status(val olderAdultId: String)
    @Serializable data class Timeline(val olderAdultId: String)

    fun forRole(role: Role): Any = when (role) {
        Role.OLDER_ADULT -> Assessment
        Role.FAMILY -> LovedOnes
    }
}
