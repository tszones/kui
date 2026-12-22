package dev.kui.components.checkbox

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.components.label.KuiLabel
import dev.kui.drawnColors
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
class KuiCheckboxTest {

    @Test
    fun clickAndSpaceToggle() = runComposeUiTest {
        var checked by mutableStateOf(false)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiCheckbox(checked, { checked = it }, Modifier.testTag("control"))
            }
        }
        onNodeWithTag("control")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assertIsOff()
            .performClick()
        onNodeWithTag("control").assertIsOn()
        onNodeWithTag("control").focusFromKeyboard()
        onNodeWithTag("control").performKeyInput { pressKey(Key.Spacebar) }
        onNodeWithTag("control").assertIsOff()
        assertFalse(checked)
    }

    @Test
    fun callerOwnsTheState() = runComposeUiTest {
        val requested = mutableListOf<Boolean>()
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiCheckbox(false, { requested += it }, Modifier.testTag("control"))
            }
        }
        onNodeWithTag("control").performClick()
        onNodeWithTag("control").performClick()
        onNodeWithTag("control").assertIsOff()
        assertEquals(listOf(true, true), requested)
    }

    @Test
    fun disabledIgnoresInputAndIsSkippedByTab() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                Column {
                    KuiCheckbox(false, {}, Modifier.testTag("first"))
                    KuiCheckbox(
                        checked = true,
                        onCheckedChange = { error("must not be called") },
                        modifier = Modifier.testTag("disabled"),
                        enabled = false,
                    )
                    KuiCheckbox(false, {}, Modifier.testTag("last"))
                }
            }
        }
        onNodeWithTag("disabled").assertIsNotEnabled().assertIsOn().performClick()
        onNodeWithTag("first").focusFromKeyboard()
        onNodeWithTag("first").performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("last").assertIsFocused()
    }

    @Test
    fun nullCallbackLeavesNoSemanticsOfItsOwn() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiCheckbox(true, null, Modifier.testTag("control"))
            }
        }
        onNodeWithTag("control")
            .assertHasNoClickAction()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ToggleableState))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))
    }

    @Test
    fun rowOwnsToggleNameAndFocusRing() = runComposeUiTest {
        var checked by mutableStateOf(false)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                val source = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier
                        .testTag("row")
                        .toggleable(
                            value = checked,
                            interactionSource = source,
                            indication = null,
                            role = Role.Checkbox,
                            onValueChange = { checked = it },
                        )
                        .padding(8.dp),
                ) {
                    KuiCheckbox(checked, onCheckedChange = null, interactionSource = source)
                    KuiLabel("Remember me")
                }
            }
        }
        val ring = KuiThemeDefaults.lightColors.ring
        assertFalse(onNodeWithTag("row").focusRingPixel().isCloseTo(ring))

        // The label text, role, and state are all on one node.
        onNodeWithText("Remember me")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assertIsOff()

        onNodeWithTag("row").focusFromKeyboard()
        waitForIdle()
        assertTrue(onNodeWithTag("row").focusRingPixel().isCloseTo(ring))
        onNodeWithTag("row").performKeyInput { pressKey(Key.Spacebar) }
        waitForIdle()
        onNodeWithText("Remember me").assertIsOn().performClick()
        onNodeWithText("Remember me").assertIsOff()
    }

    @Test
    fun someOfThemIsAThirdState() = runComposeUiTest {
        var state by mutableStateOf(ToggleableState.Indeterminate)
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                KuiCheckbox(state, { state = ToggleableState.On }, Modifier.testTag("control"))
            }
        }
        fun looks() = onNodeWithTag("control").drawnColors()
        val primary = KuiThemeDefaults.lightColors.primary
        fun light() = looks().sumOf { row -> row.count { !it.isCloseTo(primary) } }
        fun assertState(expected: ToggleableState) = onNodeWithTag("control")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, expected))

        // A line through the middle, and nothing above or below it.
        assertState(ToggleableState.Indeterminate)
        waitForIdle()
        assertTrue(looks()[4].subList(2, 14).all { it.isCloseTo(primary) })
        assertFalse(looks()[8][8].isCloseTo(primary))
        assertTrue(looks()[12].subList(2, 14).all { it.isCloseTo(primary) })

        onNodeWithTag("control").performClick()
        assertState(ToggleableState.On)
        onNodeWithTag("control").focusFromKeyboard()
        state = ToggleableState.Off
        waitForIdle()
        assertState(ToggleableState.Off)
        assertTrue(light() > 150)
        onNodeWithTag("control").performKeyInput { pressKey(Key.Spacebar) }
        assertState(ToggleableState.On)
    }

    @Test
    fun thirdStateWithoutAClickOrDisabled() = runComposeUiTest {
        setContent {
            KuiTheme(appearance = KuiAppearance.Light) {
                Column {
                    KuiCheckbox(ToggleableState.Indeterminate, null, Modifier.testTag("drawn"))
                    KuiCheckbox(ToggleableState.Indeterminate, { error("must not be called") }, Modifier.testTag("disabled"), enabled = false)
                }
            }
        }
        onNodeWithTag("drawn")
            .assertHasNoClickAction()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ToggleableState))
        onNodeWithTag("disabled")
            .assertIsNotEnabled()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Indeterminate))
            .performClick()
    }
}
