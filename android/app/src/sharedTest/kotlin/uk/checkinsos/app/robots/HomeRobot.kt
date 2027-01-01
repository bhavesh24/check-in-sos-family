package uk.checkinsos.app.robots

import androidx.compose.ui.test.junit4.ComposeTestRule

class HomeRobot(rule: ComposeTestRule) : Robot(rule) {
    fun assertShown() = apply {
        assertTitle("Home")
        listOf("checkIn", "family", "lovedOnes").forEach { waitFor("home.$it") }
        assertMissing("nav.back")
    }

    fun openCheckIn() = CheckInRobot(rule).also { tap("home.checkIn") }
    fun openLovedOnes() = LovedOnesRobot(rule).also { tap("home.lovedOnes") }
    fun openMyFamily() = MyFamilyRobot(rule).also { tap("home.family") }
}
