package uk.checkinsos.app.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Flow themes (docs/screens.md, "Flow themes"): each screen takes its flow's colours. */
class FlowThemeTest {
    @Test
    fun eachFlowHasItsOwnColours() {
        assertSame(LightAppColors, LightAppColors.forFlow(AppFlow.ABOUT_ME))
        val family = LightAppColors.forFlow(AppFlow.LOVED_ONES)
        assertEquals(Color(0xFF6941C6), family.primary)
        assertEquals(Color(0xFFFFFFFF), family.onPrimary)
        assertEquals(Color(0xFFF4F3FF), family.surfaceTint)
        assertEquals(Color(0xFFB692F6), DarkAppColors.forFlow(AppFlow.LOVED_ONES).primary)
        assertEquals(Color(0xFF1C1830), DarkAppColors.forFlow(AppFlow.LOVED_ONES).surfaceTint)
    }

    @Test
    fun everyThemePassesAAContrast() {
        for (base in listOf(LightAppColors, DarkAppColors)) {
            for (flow in AppFlow.entries) {
                val c = base.forFlow(flow)
                assertTrue(contrast(c.primary, c.background) >= 4.5, "$flow primary on background")
                assertTrue(contrast(c.primary, c.surfaceTint) >= 4.5, "$flow primary on surfaceTint")
                assertTrue(contrast(c.onPrimary, c.primary) >= 4.5, "$flow onPrimary on primary")
            }
        }
    }

    /** WCAG 2.x contrast ratio. */
    private fun contrast(a: Color, b: Color): Double {
        val (l1, l2) = a.luminance().toDouble() to b.luminance().toDouble()
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }
}
