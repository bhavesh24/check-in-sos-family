package uk.checkinsos.app.flows

import android.content.Intent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.text.VerbatimTtsAnnotation
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** What leaves the app from Invite. JVM only: on a device the share sheet would cover the app. */
class ShareInviteTest : FlowTest() {
    @Test fun shareCodeOpensTheShareSheetWithTheCode() {
        home.openMyFamily().invite().assertCode("7KQ2M-X9D4R").tap("invite.share")
        val chooser = shadowOf(rule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION") val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        assertEquals("Follow me on Check-in Family with this code: 7KQ2M-X9D4R", send.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test fun theCodeIsReadOneCharacterAtATime() {
        val robot = home.openMyFamily().invite().assertCode("7KQ2M-X9D4R")
        val text = robot.node("invite.code").fetchSemanticsNode().config[SemanticsProperties.Text].single()
        assertEquals("7KQ2M-X9D4R", assertIs<VerbatimTtsAnnotation>(text.getTtsAnnotations(0, text.length).single().item).verbatim)
    }
}
