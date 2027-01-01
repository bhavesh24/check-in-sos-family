package uk.checkinsos.app.navigation

import kotlinx.serialization.Serializable
import uk.checkinsos.app.designsystem.AppFlow

/** Type-safe navigation routes. */
object Routes {
    @Serializable data object Home
    @Serializable data object Assessment
    @Serializable data class Score(val score: Int, val familyNotified: Boolean)

    @Serializable data object LovedOnes
    @Serializable data class Status(val personId: String)
    @Serializable data class Timeline(val personId: String)

    fun forFlow(flow: AppFlow): Any = when (flow) {
        AppFlow.ABOUT_ME -> Assessment
        AppFlow.LOVED_ONES -> LovedOnes
    }
}
