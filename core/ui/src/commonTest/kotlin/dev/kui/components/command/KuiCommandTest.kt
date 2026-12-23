package dev.kui.components.command

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.TestBack
import dev.kui.TestWindow
import dev.kui.boundsOnScreen
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.focusFromKeyboard
import dev.kui.waitForSoftKeyboard
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiCommandTest {

    private val chosen = mutableListOf<String>()
    private val state = KuiCommandState()
    private var open by mutableStateOf(false)
    private val back = TestBack()

    private val commands: KuiCommandScope.() -> Unit = {
        fun add(text: String, keywords: String = "", enabled: Boolean = true, shortcut: String? = null) =
            item(text, { chosen += text }, keywords, enabled, shortcut = shortcut)
        label("Files")
        add("New file", shortcut = "Ctrl+N")
        add("Open file", keywords = "load document")
        separator()
        label("View")
        add("Zoom in")
        add("Zoom out", enabled = false)
        add("Settings", keywords = "preferences")
    }

    private fun ComposeUiTest.setPage(content: KuiCommandScope.() -> Unit = commands) = setContent {
        KuiTheme(colors = KuiThemeDefaults.lightColors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
            KuiCommand(
                modifier = Modifier.width(400.dp).testTag("command"),
                searchPlaceholder = "Type a command",
                emptyText = "No command",
                state = state,
                content = content,
            )
        }
    }

    private fun ComposeUiTest.setDialog() = setContent {
        back.Provide {
            TestWindow {
                KuiTheme(colors = KuiThemeDefaults.lightColors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
                    Column {
                        KuiButton(onClick = { open = true }, modifier = Modifier.testTag("open")) { KuiButtonText("Open") }
                        KuiCommandDialog(open, { open = false }, Modifier.testTag("dialog"), title = "All commands") {
                            KuiCommand(Modifier.testTag("command")) {
                                item("Close", onSelect = { open = false })
                                item("Stay", onSelect = { chosen += "Stay" })
                            }
                        }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.search() = onNode(hasSetTextAction())

    private fun ComposeUiTest.press(key: Key) {
        search().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun ComposeUiTest.type(text: String) {
        search().performTextInput(text)
        waitForIdle()
    }

    private val isRow = SemanticsMatcher.keyIsDefined(SemanticsProperties.CollectionItemInfo)

    private fun ComposeUiTest.command(text: String) = onNode(hasText(text) and isRow)

    @Test
    fun typingFiltersByEveryWordAndKeywords() {
        val found = listOf(
            "file" to listOf("New file", "Open file"), "FILE new" to listOf("New file"), "prefer" to listOf("Settings"),
            "zoom" to listOf("Zoom in", "Zoom out"), "  " to listOf("New file", "Open file", "Zoom in", "Zoom out", "Settings"),
        )
        for ((query, expected) in found) runComposeUiTest {
            setPage()
            runOnIdle { state.query = query }
            waitForIdle()
            val texts = onAllNodes(isRow).fetchSemanticsNodes().map { it.config[SemanticsProperties.Text].first().text }
            assertEquals(expected, texts, "for \"$query\"")
        }
    }

    @Test
    fun enterRunsTheFirstMatchAndKeepsTheSearch() = runComposeUiTest {
        setPage()
        search().requestFocus()
        type("zoom")
        press(Key.Enter)
        assertEquals(listOf("Zoom in"), chosen)
        assertEquals("zoom", state.query)
        search().performImeAction()
        waitForIdle()
        assertEquals(2, chosen.size)
    }

    @Test
    fun theArrowsMoveWhileTheFocusStaysInTheSearchField() = runComposeUiTest {
        setPage()
        search().requestFocus()
        repeat(3) { press(Key.DirectionDown) }
        search().assertIsFocused()
        press(Key.Enter)
        assertEquals(listOf("Settings"), chosen, "skips a disabled command")
        press(Key.PageUp)
        press(Key.Enter)
        assertEquals("New file", chosen.last())
    }

    @Test
    fun aClickAndATapRunACommand() = runComposeUiTest {
        setPage()
        command("Open file").performMouseInput { click() }
        waitForIdle()
        command("Zoom in").performTouchInput { click() }
        waitForIdle()
        command("Zoom out").performTouchInput { click() }
        waitForIdle()
        assertEquals(listOf("Open file", "Zoom in"), chosen)
    }

    @Test
    fun theMouseMarksWhatEnterThenRuns() = runComposeUiTest {
        setPage()
        search().requestFocus()
        command("Settings").performMouseInput { moveTo(center) }
        waitForIdle()
        press(Key.Enter)
        assertEquals(listOf("Settings"), chosen)
    }

    @Test
    fun emptyGroupsDisappearAndNothingFoundIsSaid() = runComposeUiTest {
        setPage()
        runOnIdle { state.query = "zoom" }
        waitForIdle()
        onNodeWithText("Files").assertDoesNotExist()
        onNodeWithText("View").assertExists()
        runOnIdle { state.query = "xyz" }
        waitForIdle()
        onNodeWithText("No command").assertIsDisplayed()
        search().requestFocus()
        press(Key.Enter)
        assertTrue(chosen.isEmpty())
    }

    @Test
    fun doesNotTakeTheFocusOnAPage() = runComposeUiTest {
        setPage()
        waitForIdle()
        search().assertIsNotFocused()
        assertNotNull(state.listState)
    }

    @Test
    fun screenReadersReadCommandsAsButtonsWithTheirShortcut() = runComposeUiTest {
        setPage()
        command("New file")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(hasText("Ctrl+N"))
        search().assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Type a command")))
    }

    @Test
    fun thousandsOfCommandsStayReachable() = runComposeUiTest {
        setPage { repeat(3000) { item("Command $it", { chosen += "$it" }) } }
        search().requestFocus()
        press(Key.PageDown)
        command("Command 2999").assertIsDisplayed()
        press(Key.Enter)
        type("1234")
        press(Key.Enter)
        assertEquals(listOf("2999", "1234"), chosen)
    }

    // In a dialog

    @Test
    fun inADialogItHasTheFocusAndGoesFromEdgeToEdge() = runComposeUiTest {
        setDialog()
        onNodeWithTag("open").focusFromKeyboard()
        runOnIdle { open = true }
        waitForIdle()
        search().assertIsFocused()
        onNodeWithTag("dialog").assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "All commands"))
        val dialog = onNodeWithTag("dialog").boundsOnScreen()
        val command = onNodeWithTag("command").boundsOnScreen()
        for ((outer, inner) in listOf(dialog.left to command.left, dialog.top to command.top, dialog.right to command.right, dialog.bottom to command.bottom)) {
            assertTrue(abs((outer - inner).value) <= 2f, "$dialog around $command")
        }
        type("stay")
        press(Key.Enter)
        assertEquals(listOf("Stay"), chosen)
        assertTrue(open)
    }

    @Test
    fun closingADialogReturnsTheFocusAndForgetsTheSearch() = runComposeUiTest {
        setDialog()
        onNodeWithTag("open").focusFromKeyboard()
        runOnIdle { open = true }
        waitForIdle()
        type("clo")
        press(Key.Enter)
        assertFalse(open)
        onNode(isPopup()).assertDoesNotExist()
        onNodeWithTag("open").assertIsFocused()
        runOnIdle { open = true }
        waitForIdle()
        command("Stay").assertIsDisplayed()
        // On a phone, back first closes the keyboard.
        search().waitForSoftKeyboard(true)
        repeat(2) {
            if (open) {
                back.press(this)
                if (open) search().waitForSoftKeyboard(false)
            }
        }
        assertFalse(open)
    }
}
