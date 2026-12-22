package dev.kui.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonSize
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.textarea.KuiTextarea
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KuiControlSizesTest {

    private fun ComposeUiTest.controls(
        sizes: KuiControlSizes = KuiControlSizes.Default,
        typography: KuiTypography = KuiTypography.Default,
    ) = setContent {
        KuiTheme(KuiAppearance.Light, controlSizes = sizes, typography = typography) {
            Column {
                KuiButtonSize.entries.forEach {
                    KuiButton({}, Modifier.testTag("button-$it"), size = it) { KuiButtonText("A") }
                    KuiButton({}, Modifier.testTag("link-$it"), KuiButtonVariant.Link, it) { KuiButtonText("A") }
                }
                KuiIconButtonSize.entries.forEach {
                    KuiIconButton("Add", {}, Modifier.testTag("icon-button-$it"), size = it) {}
                }
                KuiInput("Text", {}, Modifier.testTag("input"))
                KuiPasswordInput("Text", {}, Modifier.testTag("password"))
                KuiTextarea("Text", {}, Modifier.testTag("textarea"))
            }
        }
    }

    private fun ComposeUiTest.assertHeights(small: Dp, medium: Dp, large: Dp) {
        val expected = mapOf("Small" to small, "Medium" to medium, "Large" to large)
        expected.forEach { (size, height) ->
            onNodeWithTag("button-$size").assertHeightIsEqualTo(height)
            onNodeWithTag("link-$size").assertHeightIsEqualTo(height)
            onNodeWithTag("icon-button-$size").assertHeightIsEqualTo(height).assertWidthIsEqualTo(height)
        }
        onNodeWithTag("button-Icon").assertHeightIsEqualTo(medium).assertWidthIsEqualTo(medium)
        onNodeWithTag("link-Icon").assertHeightIsEqualTo(medium).assertWidthIsEqualTo(medium)
        onNodeWithTag("input").assertHeightIsEqualTo(medium)
        onNodeWithTag("password").assertHeightIsEqualTo(medium)
    }

    private fun ComposeUiTest.fieldStyle(tag: String): TextStyle {
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithTag(tag).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single().layoutInput.style
    }

    @Test
    fun defaultSizes() = runComposeUiTest {
        controls()
        assertHeights(32.dp, 36.dp, 40.dp)
        listOf("input", "textarea").forEach { assertEquals(14.sp, fieldStyle(it).fontSize, it) }
    }

    @Test
    fun touchSizes() = runComposeUiTest {
        controls(KuiControlSizes.Touch)
        assertHeights(36.dp, 40.dp, 44.dp)
        listOf("input", "textarea").forEach {
            assertEquals(16.sp, fieldStyle(it).fontSize, it)
            assertEquals(24.sp, fieldStyle(it).lineHeight, it)
        }
    }

    @Test
    fun fieldsFollowTheBodyTokenUnlessTheSizesSetTheText() = runComposeUiTest {
        controls(typography = KuiTypography(body = TextStyle(fontSize = 18.sp, lineHeight = 26.sp)))
        listOf("input", "textarea").forEach {
            assertEquals(18.sp, fieldStyle(it).fontSize, it)
            assertEquals(26.sp, fieldStyle(it).lineHeight, it)
        }
    }
}
