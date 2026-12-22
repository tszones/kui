package dev.kui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.alert.KuiAlert
import dev.kui.components.alert.KuiAlertDescription
import dev.kui.components.alert.KuiAlertTitle
import dev.kui.components.badge.KuiBadge
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.card.KuiCard
import dev.kui.components.card.KuiCardFooter
import dev.kui.components.dialog.KuiDialogFooter
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.label.KuiLabel
import dev.kui.components.text.KuiText
import dev.kui.components.textarea.KuiTextarea
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A 320dp wide screen with the system font at 200%, in both layout directions. */
@OptIn(ExperimentalTestApi::class)
class KuiLargeTextTest {

    private val long = "Remind me about this again tomorrow"

    private fun onSmallScreen(
        direction: LayoutDirection,
        content: @Composable () -> Unit,
        check: ComposeUiTest.() -> Unit,
    ) = runComposeUiTest {
        setContent {
            CompositionLocalProvider(
                LocalDensity provides Density(1f, fontScale = 2f),
                LocalLayoutDirection provides direction,
            ) {
                KuiTheme(motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
                    Column(Modifier.width(288.dp)) { content() }
                }
            }
        }
        check()
    }

    private fun ComposeUiTest.layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!(results)
        return results.single()
    }

    private fun ComposeUiTest.bounds(tag: String): Rect = onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    @Test
    fun longTextWrapsInsteadOfBeingCutOff() {
        val containers = mapOf<String, @Composable () -> Unit>(
            "Button" to { KuiButton({}, Modifier.testTag("box")) { KuiButtonText(long) } },
            "loading Button" to { KuiButton({}, Modifier.testTag("box"), loading = true) { KuiButtonText(long) } },
            "Badge" to { KuiBadge(Modifier.testTag("box")) { KuiText(long) } },
            "Label" to { KuiLabel(long, Modifier.testTag("box")) },
            "Alert title" to { KuiAlert(Modifier.testTag("box")) { KuiAlertTitle(long) } },
            "Alert description" to { KuiAlert(Modifier.testTag("box")) { KuiAlertDescription(long) } },
            "Textarea" to { KuiTextarea("", {}, Modifier.testTag("box"), placeholder = long) },
        )
        for (direction in LayoutDirection.entries) containers.forEach { (name, content) ->
            onSmallScreen(direction, content) {
                val text = layoutOf(long)
                assertFalse(text.hasVisualOverflow, "$name $direction")
                assertTrue(text.lineCount > 1, "$name $direction")
                val box = bounds("box")
                val label = onNodeWithText(long, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                assertTrue(label.top >= box.top && label.bottom <= box.bottom, "$name $direction: $label is outside $box")
                assertTrue(label.left >= box.left && label.right <= box.right, "$name $direction: $label is outside $box")
            }
        }
    }

    @Test
    fun textFieldsGrowWithTheFontAndKeepSpaceAroundTheText() {
        val fields = mapOf<String, @Composable () -> Unit>(
            "Input" to { KuiInput("", {}, Modifier.testTag("box"), placeholder = long) },
            "PasswordInput" to { KuiPasswordInput("", {}, Modifier.testTag("box"), placeholder = long) },
        )
        for (direction in LayoutDirection.entries) fields.forEach { (name, content) ->
            onSmallScreen(direction, content) {
                // One line: what does not fit ends in an ellipsis, not in half a letter.
                assertTrue(layoutOf(long).isLineEllipsized(0), "$name $direction")
                val box = bounds("box")
                val text = onNodeWithText(long, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                assertTrue(text.top - box.top >= 4f && box.bottom - text.bottom >= 4f, "$name $direction: $text in $box")
            }
        }
    }

    @Test
    fun actionsContinueOnTheNextLine() {
        val actions: @Composable () -> Unit = {
            KuiButton({}, Modifier.testTag("cancel")) { KuiButtonText("Cancel") }
            KuiButton({}, Modifier.testTag("save")) { KuiButtonText("Save all changes") }
        }
        val footers = mapOf<String, @Composable () -> Unit>(
            "Card" to { KuiCard { KuiCardFooter(Modifier.testTag("footer"), actions) } },
            "Dialog" to { KuiDialogFooter(Modifier.testTag("footer"), actions) },
        )
        for (direction in LayoutDirection.entries) footers.forEach { (name, content) ->
            onSmallScreen(direction, content) {
                val footer = bounds("footer")
                val cancel = bounds("cancel")
                val save = bounds("save")
                assertEquals(1, layoutOf("Cancel").lineCount)
                assertTrue(save.top >= cancel.bottom + 8f, "$name $direction: $cancel, $save")
                val atEnd = if (direction == LayoutDirection.Ltr) footer.right - save.right else save.left - footer.left
                assertTrue(abs(atEnd) < 1f, "$name $direction: $save in $footer")
            }
        }
    }
}
