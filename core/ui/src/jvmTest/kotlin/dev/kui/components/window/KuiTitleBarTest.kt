package dev.kui.components.window

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import dev.kui.TestWindow
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.input.KuiInput
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What does not need a window. `WindowLab.kt` uses a real one. */
@OptIn(ExperimentalTestApi::class)
class KuiTitleBarTest {

    private val button = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    private fun ComposeUiTest.setControls(
        restores: Boolean = false,
        resizable: Boolean = true,
        labels: KuiWindowControlLabels = KuiWindowControlLabels(),
        onAction: (String) -> Unit = {},
    ) = setContent {
        KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0)) {
            Row(Modifier.height(40.dp)) {
                KuiButton(onClick = {}) { KuiButtonText("Before") }
                WindowControls(
                    restores = restores,
                    color = Color.Black,
                    labels = labels,
                    onMinimize = { onAction("minimize") },
                    onMaximize = { onAction("maximize") }.takeIf { resizable },
                    onClose = { onAction("close") },
                )
                KuiButton(onClick = {}) { KuiButtonText("After") }
            }
        }
    }

    @Test
    fun buttonsHaveNamesAndActions() = runComposeUiTest {
        val actions = mutableListOf<String>()
        setControls { actions += it }
        for (name in listOf("Minimize", "Maximize", "Close")) {
            onNodeWithContentDescription(name).assert(button).performClick()
        }
        assertEquals(listOf("minimize", "maximize", "close"), actions)
    }

    @Test
    fun aMaximizedWindowHasAButtonToRestoreIt() = runComposeUiTest {
        setControls(restores = true, labels = KuiWindowControlLabels(restore = "Verkleinern"))
        onNodeWithContentDescription("Verkleinern").assert(button)
        onNodeWithContentDescription("Maximize").assertDoesNotExist()
    }

    @Test
    fun aWindowOfFixedSizeHasNoButtonToMaximizeIt() = runComposeUiTest {
        setControls(resizable = false)
        onNodeWithContentDescription("Minimize").assertExists()
        onNodeWithContentDescription("Maximize").assertDoesNotExist()
    }

    @Test
    fun tabSkipsTheButtonsLikeThoseOfTheSystem() = runComposeUiTest {
        setControls()
        onRoot().performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("Before").assertIsFocused()
        onRoot().performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("After").assertIsFocused()
    }

    @Test
    fun inAnotherWindowItIsABarWithoutButtons() = runComposeUiTest {
        var clicks = 0
        setContent {
            KuiTheme(KuiAppearance.Light) {
                Box(Modifier.width(400.dp)) {
                    KuiTitleBar(
                        modifier = Modifier.testTag("bar"),
                        leading = { KuiButton(onClick = { clicks++ }) { KuiButtonText("File") } },
                    ) { KuiTitleBarText("Mail") }
                }
            }
        }
        onNodeWithContentDescription("Close").assertDoesNotExist()
        onNodeWithText("File").performClick()
        assertEquals(1, clicks)
        assertEquals(40.dp, onNodeWithTag("bar").getUnclippedBoundsInRoot().height)
    }

    @Test
    fun controlsLeaveRoomAboveAndBelow() = runComposeUiTest {
        setContent {
            KuiTheme(KuiAppearance.Light) {
                Column(Modifier.width(400.dp)) {
                    for (height in listOf(40, 48)) {
                        KuiTitleBar(height = height.dp, leading = { KuiButton({}, Modifier.testTag("button $height")) { KuiButtonText("File") } }) {
                            KuiInput("", {}, Modifier.testTag("field $height"))
                        }
                    }
                }
            }
        }
        for ((tag, height) in listOf("button 40" to 28, "field 40" to 28, "button 48" to 36, "field 48" to 36)) {
            assertEquals(height.dp, onNodeWithTag(tag).getUnclippedBoundsInRoot().height, tag)
        }
    }

    @Test
    fun rightToLeftMirrorsTheContent() = runComposeUiTest {
        setContent {
            TestWindow(direction = LayoutDirection.Rtl) {
                KuiTheme(KuiAppearance.Light) {
                    Box(Modifier.width(400.dp)) {
                        KuiTitleBar(
                            leading = { Box(Modifier.size(20.dp).testTag("leading")) },
                            trailing = { Box(Modifier.size(20.dp).testTag("trailing")) },
                        )
                    }
                }
            }
        }
        assertTrue(onNodeWithTag("leading").getUnclippedBoundsInRoot().left > onNodeWithTag("trailing").getUnclippedBoundsInRoot().left)
    }

    @Test
    fun nativeCallsAreThereFromJava21() {
        assertEquals(Runtime.version().feature() >= 21, KuiNativeCalls.isAvailable)
    }
}
