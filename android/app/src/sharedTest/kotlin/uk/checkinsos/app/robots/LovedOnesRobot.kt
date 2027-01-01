package uk.checkinsos.app.robots

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextReplacement

class LovedOnesRobot(rule: ComposeTestRule) : Robot(rule) {
    fun assertLovedOnesShown() = apply {
        assertTitle("Loved ones")
        waitFor("lovedOnes.row.p-1").assertTextContains("Margaret Wilson").assertTextContains("Score 76")
            .assertTextContains("Last check-in Today, 08:00")
        waitFor("lovedOnes.row.p-2").assertTextContains("Score 38")
        waitFor("lovedOnes.row.p-3").assertTextContains("No score yet")
    }

    fun openStatus(id: String, name: String) = apply {
        tap("lovedOnes.row.$id")
        assertTitle(name)
    }

    fun assertStatus(scoreLabel: String) = apply {
        assertLabel("status.score", scoreLabel)
    }

    /** "Last check-in …" line, and the trend chart's label (null when it is hidden). */
    fun assertCheckIns(lastCheckIn: String, trend: String?) = apply {
        assertText("status.lastCheckIn", lastCheckIn)
        if (trend != null) assertLabel("status.trend", trend) else assertMissing("status.trend")
    }

    /** Opens "Add a loved one", types the code and taps Add. */
    fun add(code: String) = apply {
        tap("lovedOnes.add")
        assertTitle("Add a loved one")
        assertEnabled("redeem.submit", false)
        enterCode(code)
    }

    /** Replaces what is in the code field and taps Add. */
    fun enterCode(code: String) = apply {
        waitFor("redeem.code").performTextReplacement(code)
        tap("redeem.submit")
    }

    fun assertMissedAfter(hours: Int) = apply {
        assertText("status.missedAfter", "Tell me if they don't check in for", "$hours hours")
    }

    fun chooseMissedAfter(hours: Int) = apply {
        tap("status.missedAfter")
        tap("status.missedAfter.$hours")
    }

    /** Opens "Stop following …?" and answers it. */
    fun stopFollowing(name: String, confirm: Boolean = true) = apply {
        tap("status.stopFollowing")
        rule.onNodeWithText("Stop following $name?").assertIsDisplayed()
        rule.onNodeWithText("You won't see their scores or be told if they need help.").assertIsDisplayed()
        tap(if (confirm) "status.confirmStop" else "status.cancelStop")
        assertMissing("status.confirmStop")
    }

    fun openTimeline() = apply {
        tap("status.timeline")
        assertTitle("Timeline")
    }

    /** Each event as (copy, when), oldest first. */
    fun assertTimeline(events: List<Pair<String, String>>) = apply {
        events.forEachIndexed { index, (title, time) -> assertText("timeline.event.$index", title, time) }
        assertMissing("timeline.event.${events.size}")
    }
}
