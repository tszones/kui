package dev.kui.components.buttongroup

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.TestWindow
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiButtonGroupTest {
    @Test
    fun independentButtonsSkipDisabledActionsAndKeepFocusInsideTheOutline() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        setContent {
            TestWindow {
                KuiTheme(KuiAppearance.Light) {
                    KuiButtonGroup(Modifier.testTag("group")) {
                        KuiButtonGroupItem("Save", { clicks += "save" })
                        KuiButtonGroupItem("Delete", { clicks += "delete" }, enabled = false)
                        KuiButtonGroupItem("More", { clicks += "more" }, showLabel = false) { Box(Modifier.size(16.dp)) }
                    }
                }
            }
        }
        val save = onNodeWithText("Save")
        val more = onNodeWithContentDescription("More")
        save.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ToggleableState))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
        save.focusFromKeyboard()
        save.assertIsFocused()
        val row = onNodeWithTag("group").drawnColors().let { it[it.size / 2] }
        val colors = KuiThemeDefaults.lightColors
        assertTrue(row[0].isCloseTo(colors.border))
        assertTrue(row[2].isCloseTo(colors.ring))
        save.performKeyInput { pressKey(Key.Tab) }
        more.assertIsFocused().performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("Delete").assertIsNotEnabled().performTouchInput { click() }
        save.performTouchInput { click() }
        assertEquals(listOf("more", "save"), clicks)
    }

    @Test
    fun horizontalOrderMirrorsAndTheDividerIsOnePixel() = runComposeUiTest {
        setContent {
            TestWindow(direction = LayoutDirection.Rtl) {
                KuiTheme(KuiAppearance.Light) {
                    KuiButtonGroup(Modifier.testTag("group").width(201.dp)) {
                        KuiButtonGroupItem("One", {})
                        KuiButtonGroupItem("Two", {})
                    }
                }
            }
        }
        val first = onNodeWithText("One").getUnclippedBoundsInRoot()
        val second = onNodeWithText("Two").getUnclippedBoundsInRoot()
        assertEquals(second.right + 1.dp, first.left)
        val pixels = onNodeWithTag("group").drawnColors()
        val x = (second.right - second.left).value.toInt()
        assertTrue(pixels[6][x].isCloseTo(KuiThemeDefaults.lightColors.border))
    }

    @Test
    fun verticalAndNarrowGroupsStackWithoutOverlapping() {
        for (orientation in Orientation.entries) runComposeUiTest {
            val label = if (orientation == Orientation.Horizontal) "Download all selected documents" else "Save"
            setContent {
                TestWindow(fontScale = 2f) {
                    KuiTheme {
                        KuiButtonGroup(Modifier.width(320.dp), orientation) {
                            KuiButtonGroupItem(label, {})
                            KuiButtonGroupItem("Cancel", {})
                        }
                    }
                }
            }
            val first = onNodeWithText(label).getUnclippedBoundsInRoot()
            val second = onNodeWithText("Cancel").getUnclippedBoundsInRoot()
            assertEquals(first.bottom + 1.dp, second.top)
            assertEquals(first.right, second.right)
        }
    }
}
