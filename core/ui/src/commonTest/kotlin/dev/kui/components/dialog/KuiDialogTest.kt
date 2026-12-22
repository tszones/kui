package dev.kui.components.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.input.KuiInput
import dev.kui.components.textarea.KuiTextarea
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.popupsAreInTheSameWindow
import dev.kui.pressBackKey
import dev.kui.theme.KuiColors
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.neutralDarkColors
import dev.kui.theme.neutralLightColors
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiDialogTest {

    private val still = KuiMotion(fastMillis = 0, baseMillis = 0)
    private var open by mutableStateOf(false)
    private var requests by mutableStateOf(0)

    private val back = DirectNavigationEventInput()
    private val backOwner = object : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher = NavigationEventDispatcher().apply { addInput(back) }
    }

    /** A page with a button that opens a dialog with "First" and "Last" in its footer. */
    private fun ComposeUiTest.setPage(
        motion: KuiMotion = still,
        colors: KuiColors = neutralLightColors(),
        modifier: Modifier = Modifier,
        dismissOnBackPress: Boolean = true,
        dismissOnClickOutside: Boolean = true,
        closes: Boolean = true,
        content: @Composable () -> Unit = {},
    ) = setContent {
        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides backOwner) {
            Page(motion, colors, modifier, dismissOnBackPress, dismissOnClickOutside, closes, content)
        }
    }

    @Composable
    private fun Page(
        motion: KuiMotion,
        colors: KuiColors,
        modifier: Modifier,
        dismissOnBackPress: Boolean,
        dismissOnClickOutside: Boolean,
        closes: Boolean,
        content: @Composable () -> Unit,
    ) {
        KuiTheme(colors = colors, motion = motion) {
            Box(Modifier.size(800.dp, 600.dp).background(colors.background).testTag("page")) {
                KuiButton(onClick = { open = true }, Modifier.testTag("trigger")) { KuiButtonText("Open") }
                KuiDialog(
                    open = open,
                    onDismissRequest = {
                        requests += 1
                        if (closes) open = false
                    },
                    modifier = modifier.testTag("dialog"),
                    dismissOnBackPress = dismissOnBackPress,
                    dismissOnClickOutside = dismissOnClickOutside,
                ) {
                    KuiDialogHeader(Modifier.testTag("header")) {
                        KuiDialogTitle("Delete project")
                        KuiDialogDescription("This cannot be undone.")
                    }
                    content()
                    KuiDialogFooter(Modifier.testTag("footer")) {
                        KuiButton(onClick = {}, Modifier.testTag("first")) { KuiButtonText("First") }
                        KuiButton(onClick = { open = false }, Modifier.testTag("last")) { KuiButtonText("Last") }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.press(key: Key, shift: Boolean = false) {
        onNode(isPopup()).performKeyInput {
            if (shift) withKeyDown(Key.ShiftLeft) { pressKey(key) } else pressKey(key)
        }
        waitForIdle()
    }

    /**
     * What a desktop window does with an Escape that nobody consumed. The test window has no such
     * input, so the tests send it themselves. On Android this presses the back key.
     */
    private fun ComposeUiTest.pressEscape() {
        waitForIdle()
        sendBack()
        waitForIdle()
    }

    private fun ComposeUiTest.sendBack() {
        val pressBackKey = pressBackKey
        if (pressBackKey != null) pressBackKey() else runOnUiThread { back.backCompleted() }
    }

    private fun ComposeUiTest.show() {
        runOnIdle { open = true }
        waitForIdle()
    }

    // Closing

    @Test
    fun escapeCloses() = runComposeUiTest {
        setPage()
        onNodeWithTag("dialog").assertDoesNotExist()
        show()
        onNodeWithTag("dialog").assertIsDisplayed()
        pressEscape()
        onNodeWithTag("dialog").assertDoesNotExist()
        assertEquals(1, requests)
    }

    @Test
    fun escapeFromATextFieldCloses() = runComposeUiTest {
        setPage { KuiInput("", {}, Modifier.testTag("input")) }
        show()
        onNodeWithTag("input").focusFromKeyboard()
        pressEscape()
        // On Android the first back only closes the software keyboard, if one is open.
        if (pressBackKey != null && open) pressEscape()
        onNodeWithTag("dialog").assertDoesNotExist()
    }

    @Test
    fun escapeCanBeTurnedOffAlone() = runComposeUiTest {
        setPage(dismissOnBackPress = false)
        show()
        pressEscape()
        onNodeWithTag("dialog").assertIsDisplayed()
        assertEquals(0, requests)
        onNode(isPopup()).performMouseInput { click(Offset(4f, 4f)) }
        onNodeWithTag("dialog").assertDoesNotExist()
    }

    @Test
    fun clickOnTheScrimCloses() = runComposeUiTest {
        setPage()
        show()
        onNode(isPopup()).performMouseInput { click(Offset(4f, 4f)) }
        onNodeWithTag("dialog").assertDoesNotExist()
        assertEquals(1, requests)
    }

    @Test
    fun clickOutsideCanBeTurnedOffAlone() = runComposeUiTest {
        setPage(dismissOnClickOutside = false)
        show()
        onNode(isPopup()).performMouseInput { click(Offset(4f, 4f)) }
        onNodeWithTag("dialog").assertIsDisplayed()
        assertEquals(0, requests)
        pressEscape()
        onNodeWithTag("dialog").assertDoesNotExist()
    }

    @Test
    fun clickOrDragThatStartsInsideDoesNotClose() = runComposeUiTest {
        setPage()
        show()
        onNodeWithTag("dialog").performMouseInput {
            click(Offset(6f, 6f))
            moveTo(Offset(6f, 6f))
            press()
            moveTo(Offset(-60f, -60f))
            release()
        }
        onNodeWithTag("dialog").assertIsDisplayed()
        assertEquals(0, requests)
    }

    @Test
    fun dragAcrossTheScrimDoesNotClose() = runComposeUiTest {
        setPage()
        show()
        onNode(isPopup()).performMouseInput {
            moveTo(Offset(4f, 4f))
            press()
            moveTo(Offset(4f, 300f))
            release()
        }
        onNodeWithTag("dialog").assertIsDisplayed()
        assertEquals(0, requests)
    }

    @Test
    fun codeCloses() = runComposeUiTest {
        setPage()
        show()
        onNodeWithTag("last").performClick()
        onNodeWithTag("dialog").assertDoesNotExist()
        assertEquals(0, requests)
    }

    @Test
    fun staysOpenWhileTheCallerKeepsItOpen() = runComposeUiTest {
        setPage(closes = false)
        show()
        pressEscape()
        pressEscape()
        onNodeWithTag("dialog").assertIsDisplayed()
        assertEquals(2, requests)
    }

    // Focus

    @Test
    fun focusEntersAndTabStaysInside() = runComposeUiTest {
        setPage()
        onNodeWithTag("trigger").focusFromKeyboard()
        show()
        onNodeWithTag("dialog").assertIsFocused()
        press(Key.Tab)
        onNodeWithTag("first").assertIsFocused()
        press(Key.Tab)
        onNodeWithTag("last").assertIsFocused()
        press(Key.Tab)
        onNodeWithTag("first").assertIsFocused()
        press(Key.Tab, shift = true)
        onNodeWithTag("last").assertIsFocused()
        press(Key.Tab, shift = true)
        onNodeWithTag("first").assertIsFocused()
    }

    @Test
    fun shiftTabStartsAtTheEnd() = runComposeUiTest {
        setPage()
        onNodeWithTag("trigger").focusFromKeyboard()
        show()
        press(Key.Tab, shift = true)
        onNodeWithTag("last").assertIsFocused()
    }

    @Test
    fun focusReturnsToTheTrigger() = runComposeUiTest {
        setPage(motion = KuiMotion.Default)
        onNodeWithTag("trigger").focusFromKeyboard()
        onNodeWithTag("trigger").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithTag("dialog").assertIsFocused()
        press(Key.Tab)
        pressEscape()
        onNodeWithTag("dialog").assertDoesNotExist()
        onNodeWithTag("trigger").assertIsFocused()
        // It is real keyboard focus: Enter opens the dialog again.
        onNodeWithTag("trigger").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        onNodeWithTag("dialog").assertIsFocused()
    }

    @Test
    fun callerCanStartInAField() = runComposeUiTest {
        setPage {
            val focus = remember { FocusRequester() }
            LaunchedEffect(Unit) { focus.requestFocus() }
            KuiInput("", {}, Modifier.testTag("input").focusRequester(focus))
        }
        show()
        onNodeWithTag("input").assertIsFocused()
    }

    @Test
    fun formControlsWorkFromTheKeyboard() = runComposeUiTest {
        var name by mutableStateOf("")
        var notes by mutableStateOf("")
        var checked by mutableStateOf(false)
        setPage {
            KuiDialogContent {
                KuiInput(name, { name = it }, Modifier.testTag("name"))
                KuiTextarea(notes, { notes = it }, Modifier.testTag("notes"))
                KuiCheckbox(checked, { checked = it }, Modifier.testTag("check"))
            }
        }
        onNodeWithTag("trigger").focusFromKeyboard()
        show()
        press(Key.Tab)
        onNodeWithTag("name").assertIsFocused().performTextInput("Kui")
        press(Key.Tab)
        onNodeWithTag("notes").assertIsFocused().performTextInput("Line")
        press(Key.Tab)
        onNodeWithTag("check").assertIsFocused().assertIsOff()
        press(Key.Spacebar)
        onNodeWithTag("check").assertIsOn()
        press(Key.Tab)
        onNodeWithTag("first").assertIsFocused()
        press(Key.Tab, shift = true)
        press(Key.Tab, shift = true)
        onNodeWithTag("notes").assertIsFocused().assertTextContains("Line")
        assertEquals("Kui", name)
        assertEquals("Line", notes)
    }

    // Accessibility

    @Test
    fun isADialogNamedByItsTitleAndDescription() = runComposeUiTest {
        setPage()
        show()
        onNodeWithTag("dialog")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.IsDialog))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "Delete project"))
            .assertContentDescriptionEquals("Delete project\nThis cannot be undone.")
        onNodeWithText("Delete project").assertIsDisplayed()
    }

    // Layout

    @Test
    fun hasAMaximumWidthAndSitsInTheMiddle() = runComposeUiTest {
        setPage()
        show()
        val window = onNode(isPopup()).getUnclippedBoundsInRoot()
        val dialog = onNodeWithTag("dialog").getUnclippedBoundsInRoot()
        // A phone is narrower than the maximum, and leaves the margin instead.
        val expected = minOf(512.dp, window.right - window.left - 32.dp)
        assertEquals(expected.value, (dialog.right - dialog.left).value, 0.5f)
        assertTrue(abs((dialog.left - (window.right - dialog.right)).value) <= 1f)
        // On Android it is in the middle between the system bars, which differ in height.
        if (popupsAreInTheSameWindow) assertTrue(abs((dialog.top - (window.bottom - dialog.bottom)).value) <= 1f)
    }

    @Test
    fun callerCanReplaceTheWidth() = runComposeUiTest {
        setPage(modifier = Modifier.width(300.dp))
        show()
        val dialog = onNodeWithTag("dialog").getUnclippedBoundsInRoot()
        assertEquals(300f, (dialog.right - dialog.left).value, 0.5f)
    }

    @Test
    fun keepsAMarginAndScrollsOnlyTheContent() = runComposeUiTest {
        setPage {
            KuiDialogContent {
                repeat(40) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("row$it")) }
            }
        }
        show()
        val window = onNode(isPopup()).getUnclippedBoundsInRoot()
        val dialog = onNodeWithTag("dialog").getUnclippedBoundsInRoot()
        // The system bars of a phone add to the margin.
        assertTrue(dialog.top.value >= 15.5f && (window.bottom - dialog.bottom).value >= 15.5f)
        if (popupsAreInTheSameWindow) {
            assertEquals(16.dp, dialog.top)
            assertEquals(16.dp, window.bottom - dialog.bottom)
        }
        val header = onNodeWithTag("header").getUnclippedBoundsInRoot()
        val footer = onNodeWithTag("footer").getUnclippedBoundsInRoot()
        assertEquals(24f, (header.top - dialog.top).value, 0.5f)
        assertEquals(24f, (dialog.bottom - footer.bottom).value, 0.5f)
        onNodeWithTag("row39").performScrollTo().assertIsDisplayed()
        assertEquals(header, onNodeWithTag("header").getUnclippedBoundsInRoot())
        assertEquals(footer, onNodeWithTag("footer").getUnclippedBoundsInRoot())
    }

    @Test
    fun scrollsAsAWholeWhenTheContentWouldVanish() = runComposeUiTest {
        // As short as a phone on its side with the keyboard open.
        setPage(modifier = Modifier.height(170.dp)) {
            KuiDialogContent {
                repeat(10) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("row$it")) }
            }
        }
        show()
        onNodeWithTag("row9").performScrollTo().assertIsDisplayed()
        onNodeWithTag("last").performScrollTo().assertIsDisplayed()
        onNodeWithTag("header").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun partsMayBeWrappedInAnotherLayout() = runComposeUiTest {
        setPage {
            Column { KuiDialogContent { repeat(40) { Box(Modifier.size(40.dp).testTag("row$it")) } } }
        }
        show()
        onNodeWithTag("row0").assertIsDisplayed()
        onNodeWithTag("last").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun openingDoesNotMoveThePage() = runComposeUiTest {
        setContent {
            KuiTheme(motion = still) {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    KuiDialog(open = open, onDismissRequest = {}) { KuiDialogTitle("Title") }
                    Box(Modifier.size(20.dp).testTag("below"))
                }
            }
        }
        val before = onNodeWithTag("below").getUnclippedBoundsInRoot()
        show()
        assertEquals(before, onNodeWithTag("below").getUnclippedBoundsInRoot())
    }

    @Test
    fun followsTheDirectionAndTextSizeOfThePage() = runComposeUiTest {
        // An app may set these itself. On Android a popup takes them from the system.
        var direction: LayoutDirection? = null
        var fontScale = 0f
        setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.7f),
            ) {
                KuiTheme(motion = still) {
                    KuiDialog(open = open, onDismissRequest = {}) {
                        direction = LocalLayoutDirection.current
                        fontScale = LocalDensity.current.fontScale
                        KuiDialogFooter {
                            Box(Modifier.size(20.dp).testTag("start"))
                            Box(Modifier.size(20.dp).testTag("end"))
                        }
                    }
                }
            }
        }
        show()
        assertEquals(LayoutDirection.Rtl, direction)
        assertEquals(1.7f, fontScale)
        val start = onNodeWithTag("start").getUnclippedBoundsInRoot()
        assertTrue(start.left >= onNodeWithTag("end").getUnclippedBoundsInRoot().right)
    }

    // Look

    @Test
    fun drawsScrimSurfaceAndBorderFromTheTheme() {
        for (colors in listOf(neutralLightColors(), neutralDarkColors())) runComposeUiTest {
            open = false
            setPage(colors = colors)
            show()
            val rows = onNodeWithTag("dialog").drawnColors()
            val middle = rows[rows.size / 2]
            assertTrue(middle[0].isCloseTo(colors.border), "border is ${middle[0]}")
            assertTrue(middle[8].isCloseTo(colors.card), "surface is ${middle[8]}")
            if (!popupsAreInTheSameWindow) return@runComposeUiTest
            val page = Color.Black.copy(alpha = 0.5f).compositeOver(colors.background)
            assertTrue(rows[0][0].isCloseTo(page), "outside the round corner is ${rows[0][0]}, not $page")
        }
    }

    // Motion

    @Test
    fun fadesInAndOutWithoutAFlash() = runComposeUiTest {
        // The scrim is read from a picture of the page.
        if (!popupsAreInTheSameWindow) return@runComposeUiTest
        mainClock.autoAdvance = false
        setPage(motion = KuiMotion(fastMillis = 200, baseMillis = 200))
        mainClock.advanceTimeByFrame()
        // The page is white, so the corner of the scrim shows the progress: 1 is no scrim, 0.5 is all of it.
        fun corner() = onNodeWithTag("page").drawnColors().last().last().red
        fun frames(count: Int) = List(count) { mainClock.advanceTimeByFrame(); corner() }

        open = true
        val opening = frames(20)
        assertTrue(opening.first() > 0.95f, "first frame: $opening")
        assertTrue(opening.zipWithNext().all { (a, b) -> b <= a + 0.01f }, "not steady: $opening")
        assertTrue(opening.any { it in 0.6f..0.9f } && opening.last().let { abs(it - 0.5f) < 0.02f }, "$opening")

        open = false
        val closing = frames(20)
        assertTrue(closing.zipWithNext().all { (a, b) -> b >= a - 0.01f }, "not steady: $closing")
        assertTrue(closing.any { it in 0.6f..0.9f } && closing.last() > 0.98f, "$closing")
        onNodeWithTag("dialog").assertDoesNotExist()
    }

    @Test
    fun aClosingDialogTakesNoInput() = runComposeUiTest {
        var clicks = 0
        setPage(motion = KuiMotion(fastMillis = 1000, baseMillis = 0)) {
            KuiButton(onClick = { clicks += 1 }, Modifier.testTag("submit")) { KuiButtonText("Submit") }
        }
        show()
        onNodeWithTag("submit").focusFromKeyboard()
        mainClock.autoAdvance = false
        open = false
        mainClock.advanceTimeBy(300)
        onNodeWithTag("submit").performMouseInput { click() }
        onNode(isPopup()).performKeyInput { pressKey(Key.Enter) }
        sendBack()
        onNode(isPopup()).performMouseInput { click(Offset(4f, 4f)) }
        mainClock.advanceTimeByFrame()
        assertEquals(0, clicks)
        assertEquals(0, requests)
        mainClock.autoAdvance = true
        onNodeWithTag("dialog").assertDoesNotExist()
    }

    @Test
    fun zeroMotionOpensAndClosesAtOnce() = runComposeUiTest {
        setPage()
        mainClock.autoAdvance = false
        open = true
        repeat(3) { mainClock.advanceTimeByFrame() }
        onNodeWithTag("dialog").assertIsDisplayed()
        if (popupsAreInTheSameWindow) {
            val corner = onNodeWithTag("page").drawnColors().last().last().red
            assertTrue(abs(corner - 0.5f) < 0.02f, "scrim is at $corner")
        }
        open = false
        repeat(3) { mainClock.advanceTimeByFrame() }
        onNodeWithTag("dialog").assertDoesNotExist()
    }

    @Test
    fun keepsItsTypedTextWhenTheCallerRecomposes() = runComposeUiTest {
        var name by mutableStateOf("")
        setPage { KuiInput(name, { name = it }, Modifier.testTag("name")) }
        show()
        onNodeWithTag("name").performTextInput("Kui")
        runOnIdle { requests += 1 }
        onNodeWithTag("name").assertIsFocused().assertTextContains("Kui")
    }
}
