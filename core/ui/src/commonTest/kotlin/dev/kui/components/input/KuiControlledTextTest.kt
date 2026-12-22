package dev.kui.components.input

import androidx.compose.foundation.text.input.KeyboardActionHandler
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Orderings between typing, reporting, and recomposition that UI tests cannot force. */
class KuiControlledTextTest {

    private fun KuiControlledText.type(text: String) = state.edit { append(text) }

    @Test
    fun staleValueDoesNotEraseTextTypedSinceTheLastReport() {
        val controlled = KuiControlledText("")
        val reported = mutableListOf<String>()
        controlled.onValueChange = { reported += it }

        controlled.type("a")
        controlled.report()
        controlled.type("b")
        // The caller answers the first report after the second key press.
        controlled.accept("A")
        assertEquals("ab", controlled.state.text.toString())

        controlled.report()
        controlled.accept("AB")
        assertEquals("AB", controlled.state.text.toString())
        assertEquals(listOf("a", "ab"), reported)
    }

    @Test
    fun keyboardActionRunsAfterPendingTextIsReported() {
        val controlled = KuiControlledText("")
        val events = mutableListOf<String>()
        controlled.onValueChange = { events += "value $it" }
        val handler = controlled.reportingBefore(
            KeyboardActionHandler { performDefaultAction ->
                events += "action"
                performDefaultAction()
            },
        )

        controlled.type("kui")
        handler?.onKeyboardAction { events += "default" }
        controlled.report()
        assertEquals(listOf("value kui", "action", "default"), events)
        assertNull(controlled.reportingBefore(null))
    }
}
