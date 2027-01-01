package uk.checkinsos.app.robots

import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithText

class MyFamilyRobot(rule: ComposeTestRule) : Robot(rule) {
    fun assertShown() = apply { assertTitle("My family") }

    fun assertPriyaShown() = apply {
        assertShown()
        assertText("family.row.l-1", "Priya Shah", "Since 1 Jan 2026")
        waitFor("family.remove.l-1").assertContentDescriptionEquals("Remove Priya Shah")
        assertMissing("family.empty")
    }

    fun assertEmpty() = apply {
        assertShown()
        assertText("family.empty", "You haven't added any family yet.")
        assertMissing("family.row.l-1")
    }

    /** Opens "Remove Priya Shah?" and answers it. */
    fun removePriya(confirm: Boolean = true) = apply {
        tap("family.remove.l-1")
        rule.onNodeWithText("Remove Priya Shah?").assertIsDisplayed()
        rule.onNodeWithText("They won't see your scores or be told if you need help.").assertIsDisplayed()
        tap(if (confirm) "family.confirmRemove" else "family.cancelRemove")
        assertMissing("family.confirmRemove")
    }

    fun invite() = InviteRobot(rule).also { tap("family.invite") }
}

class InviteRobot(rule: ComposeTestRule) : Robot(rule) {
    fun assertCode(code: String) = apply {
        assertTitle("Invite family")
        assertText("invite.code", code)
        assertText("invite.expires", "Works once, until 22 Jan, 09:00")
        assertEnabled("invite.share", true)
    }

    fun makeAnother() = apply { tap("invite.another") }
}
