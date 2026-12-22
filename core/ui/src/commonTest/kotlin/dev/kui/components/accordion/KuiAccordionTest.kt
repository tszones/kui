package dev.kui.components.accordion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import dev.kui.TestWindow
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiAccordionTest {

    private val light = KuiThemeDefaults.lightColors
    private val names = listOf("One", "Two", "Three", "Four")

    private fun ComposeUiTest.setPage(
        width: Dp = 300.dp,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(fontScale, direction) {
            KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0)) {
                Box(Modifier.testTag("page").background(Color.White).padding(8.dp)) {
                    Column(Modifier.requiredWidth(width)) { content() }
                }
            }
        }
    }

    @Composable
    private fun Sections(open: Set<String>, onChange: (Set<String>) -> Unit = {}, single: Boolean = false, disabled: String? = null) =
        KuiAccordion {
            for (name in names) {
                KuiAccordionItem(
                    open = name in open,
                    onOpenChange = { onChange(if (!it) open - name else if (single) setOf(name) else open + name) },
                    title = name,
                    modifier = Modifier.testTag("$name-item"),
                    enabled = name != disabled,
                ) {
                    KuiButton({}, Modifier.testTag("$name-button")) { KuiButtonText("Inside $name") }
                }
            }
        }

    private fun ComposeUiTest.press(key: Key) = onNode(isFocused()).performKeyInput { pressKey(key) }

    @Test
    fun oneOrSeveralSectionsAreOpen() {
        for (single in listOf(true, false)) runComposeUiTest {
            var open by mutableStateOf(emptySet<String>())
            setPage { Sections(open, { open = it }, single) }
            onNodeWithText("One").performClick()
            onNodeWithText("Inside One").assertExists()
            onNodeWithText("Three").performClick()
            onNodeWithText("Inside Three").assertExists()
            assertEquals(if (single) setOf("Three") else setOf("One", "Three"), open)
            if (single) onNodeWithText("Inside One").assertDoesNotExist()
            onNodeWithText("Three").performClick()
            onNodeWithText("Inside Three").assertDoesNotExist()
        }
    }

    @Test
    fun aTitleIsReadAsAHeadingAndAButtonThatIsExpandedOrCollapsed() = runComposeUiTest {
        setPage { Sections(setOf("One"), disabled = "Four") }
        onNodeWithText("One")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse))
        onNodeWithText("Two")
            .assert(SemanticsMatcher.keyIsDefined(SemanticsActions.Expand))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Collapse))
        onNodeWithText("Four").assertIsNotEnabled().assert(SemanticsMatcher.keyNotDefined(SemanticsActions.Expand))
    }

    @Test
    fun arrowsMoveBetweenTitlesAndTabAlsoVisitsWhatIsOpen() = runComposeUiTest {
        var open by mutableStateOf(setOf("One"))
        setPage { Sections(open, { open = it }, disabled = "Three") }
        fun arrives(key: Key, at: String) {
            press(key)
            onNodeWithText(at).assertIsFocused()
        }
        onNodeWithText("One").focusFromKeyboard()
        arrives(Key.DirectionDown, "Two")
        arrives(Key.DirectionDown, "Four")
        arrives(Key.DirectionDown, "One")
        arrives(Key.DirectionUp, "Four")
        arrives(Key.MoveHome, "One")
        arrives(Key.MoveEnd, "Four")
        // Left and right have no meaning here.
        arrives(Key.DirectionLeft, "Four")
        arrives(Key.MoveHome, "One")
        arrives(Key.Tab, "Inside One")
        // An arrow key in the section stays in the section.
        arrives(Key.MoveEnd, "Inside One")
        arrives(Key.Tab, "Two")
        press(Key.Enter)
        assertEquals(setOf("One", "Two"), open)
        press(Key.Spacebar)
        assertEquals(setOf("One"), open)
        arrives(Key.Tab, "Four")
    }

    @Test
    fun aDisabledTitleIgnoresClicks() = runComposeUiTest {
        var changes = 0
        setPage { Sections(emptySet(), { changes++ }, disabled = "Two") }
        onNodeWithText("Two").performClick()
        assertEquals(0, changes)
    }

    @Test
    fun aLongTitleWrapsAndTheChevronStaysNextToIt() {
        val long = "How long does it take until my order arrives when I live on an island?"
        for (direction in LayoutDirection.entries) runComposeUiTest {
            setPage(width = 288.dp, fontScale = 2f, direction = direction) {
                KuiAccordion { KuiAccordionItem(false, {}, long, Modifier.testTag("item")) { BasicText("Two days") } }
            }
            val results = mutableListOf<TextLayoutResult>()
            onNodeWithText(long).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(results)
            assertFalse(results.single().hasVisualOverflow)
            assertTrue(results.single().lineCount > 1)
            val row = onNodeWithTag("item").drawnColors()
            val chevron = if (direction == LayoutDirection.Ltr) 288 - 16 until 288 else 0 until 16
            assertTrue(row.any { line -> chevron.any { !line[it].isCloseTo(Color.White) && !line[it].isCloseTo(light.border) } })
        }
    }

    @Test
    fun titlesAreTallEnoughForAFingerAndTheRingIsAroundThem() = runComposeUiTest {
        setPage { Sections(setOf("One")) }
        val title = onNodeWithText("One")
        assertTrue(title.getUnclippedBoundsInRoot().height >= 48.dp)
        // The ring is 4dp around the title, and must not touch the section.
        assertTrue(onNodeWithTag("One-button").getUnclippedBoundsInRoot().top >= title.getUnclippedBoundsInRoot().bottom + 4.dp)
        fun ring() = onNodeWithTag("page").drawnColors()[8 + 24][5]
        assertTrue(ring().isCloseTo(Color.White))
        title.focusFromKeyboard()
        waitForIdle()
        assertTrue(ring().isCloseTo(light.ring))
    }

    @Test
    fun noSectionsAtAllWork() = runComposeUiTest {
        setPage { KuiAccordion(Modifier.testTag("empty")) {} }
        onNodeWithTag("empty").assertHasNoClickAction()
        assertEquals(0.dp, onNodeWithTag("empty").getUnclippedBoundsInRoot().height)
    }
}
