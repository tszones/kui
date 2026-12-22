package dev.kui.components.radiogroup

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.components.label.KuiLabel
import dev.kui.focusFromKeyboard
import dev.kui.focusRingPixel
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiRadioGroupTest {

    @Test
    fun clickTabAndSpaceSelectAndDisabledIsSkipped() = runComposeUiTest {
        var selected by mutableStateOf("A")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiRadioGroup(Modifier.testTag("group")) {
                    listOf("A", "B", "C").forEach { option ->
                        KuiRadioButton(
                            selected = selected == option,
                            onClick = { selected = option },
                            modifier = Modifier.testTag(option),
                            enabled = option != "B",
                        )
                    }
                }
            }
        }
        onNodeWithTag("group")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup))
        onNodeWithTag("A")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsSelected()
        onNodeWithTag("B").assertIsNotEnabled().performClick()
        assertEquals("A", selected)

        onNodeWithTag("A").focusFromKeyboard()
        onNodeWithTag("A").performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("C").assertIsFocused()
        onNodeWithTag("C").performKeyInput { pressKey(Key.Spacebar) }
        onNodeWithTag("C").assertIsSelected()
        onNodeWithTag("A").assertIsNotSelected()
        onNodeWithTag("A").performClick()
        onNodeWithTag("A").assertIsSelected()
        onNodeWithTag("C").assertIsNotSelected()
    }

    @Test
    fun nullOnClickLeavesNoSemanticsOfItsOwn() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiRadioButton(true, null, Modifier.testTag("control"))
            }
        }
        onNodeWithTag("control")
            .assertHasNoClickAction()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))
    }

    @Test
    fun rowOwnsSelectionNameAndFocusRing() = runComposeUiTest {
        var selected by mutableStateOf("Free")
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiRadioGroup {
                    listOf("Free", "Pro").forEach { option ->
                        val source = remember { MutableInteractionSource() }
                        Row(
                            modifier = Modifier
                                .testTag(option)
                                .selectable(
                                    selected = selected == option,
                                    interactionSource = source,
                                    indication = null,
                                    role = Role.RadioButton,
                                    onClick = { selected = option },
                                )
                                .padding(8.dp),
                        ) {
                            KuiRadioButton(selected == option, onClick = null, interactionSource = source)
                            KuiLabel(option)
                        }
                    }
                }
            }
        }
        onNodeWithText("Pro")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsNotSelected()
            .performClick()
        onNodeWithText("Pro").assertIsSelected()
        onNodeWithText("Free").assertIsNotSelected()

        val ring = KuiThemeDefaults.lightColors.ring
        assertFalse(onNodeWithTag("Free").focusRingPixel().isCloseTo(ring))
        onNodeWithTag("Free").focusFromKeyboard()
        waitForIdle()
        assertTrue(onNodeWithTag("Free").focusRingPixel().isCloseTo(ring))
        onNodeWithTag("Free").performKeyInput { pressKey(Key.Spacebar) }
        onNodeWithText("Free").assertIsSelected()
    }
}
