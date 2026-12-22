package dev.kui.components.toggle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.TestWindow
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.focusRingPixel
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import dev.kui.theme.LocalKuiContentColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiToggleTest {

    private val light = KuiThemeDefaults.lightColors

    private fun ComposeUiTest.setToggle(content: @Composable () -> Unit) = setContent {
        TestWindow {
            KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0)) {
                Box(Modifier.testTag("page").background(Color.White).padding(8.dp)) { content() }
            }
        }
    }

    @Test
    fun clickEnterAndSpaceTurnItOnAndOff() = runComposeUiTest {
        var on by mutableStateOf(false)
        setToggle { KuiToggle(on, { on = it }, "Bold", Modifier.testTag("toggle")) }
        val toggle = onNodeWithTag("toggle")
        toggle.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertTextEquals("Bold")
            .assertIsOff()
            .performClick()
        toggle.assertIsOn()
        toggle.focusFromKeyboard()
        toggle.performKeyInput { pressKey(Key.Enter) }
        toggle.assertIsOff()
        toggle.performKeyInput { pressKey(Key.Spacebar) }
        toggle.assertIsOn()
    }

    @Test
    fun aHiddenLabelIsStillTheNameAndTheToggleIsSquare() = runComposeUiTest {
        setToggle {
            KuiToggle(false, {}, "Bold", Modifier.testTag("toggle"), showLabel = false) { Box(Modifier.size(16.dp)) }
        }
        onNodeWithTag("toggle").assertContentDescriptionEquals("Bold")
        onNodeWithText("Bold").assertDoesNotExist()
        val bounds = onNodeWithTag("toggle").getUnclippedBoundsInRoot()
        assertEquals(36.dp, bounds.width)
        assertEquals(36.dp, bounds.height)
    }

    @Test
    fun aDisabledToggleIgnoresInput() = runComposeUiTest {
        var changes = 0
        setToggle { KuiToggle(true, { changes++ }, "Bold", Modifier.testTag("toggle"), enabled = false) }
        onNodeWithTag("toggle").assertIsNotEnabled().assertIsOn().performClick()
        assertEquals(0, changes)
    }

    @Test
    fun theStateIsVisibleInTheFillAndTheContent() = runComposeUiTest {
        var on by mutableStateOf(false)
        var content = Color.Unspecified
        setToggle {
            KuiToggle(on, {}, "Bold", Modifier.testTag("toggle"), showLabel = false) {
                content = LocalKuiContentColor.current
                Box(Modifier.size(16.dp))
            }
        }
        waitForIdle()
        fun fill() = onNodeWithTag("page").drawnColors()[8 + 18][8 + 4]
        assertTrue(fill().isCloseTo(Color.White))
        assertTrue(content.isCloseTo(light.mutedForeground))
        on = true
        waitForIdle()
        assertTrue(fill().isCloseTo(light.accent))
        assertTrue(content.isCloseTo(light.accentForeground))
    }

    @Test
    fun theFocusRingIsAroundIt() = runComposeUiTest {
        setToggle { KuiToggle(false, {}, "Bold", Modifier.testTag("toggle")) }
        assertTrue(onNodeWithTag("page").focusRingPixel().isCloseTo(Color.White))
        onNodeWithTag("toggle").focusFromKeyboard()
        waitForIdle()
        assertTrue(onNodeWithTag("page").focusRingPixel().isCloseTo(light.ring))
    }
}
