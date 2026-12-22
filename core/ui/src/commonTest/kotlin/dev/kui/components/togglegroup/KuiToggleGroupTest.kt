package dev.kui.components.togglegroup

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.requiredWidth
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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.TestWindow
import dev.kui.components.toggle.KuiToggle
import dev.kui.components.toggle.KuiToggleSize
import dev.kui.components.toggle.KuiToggleVariant
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiToggleGroupTest {

    private val light = KuiThemeDefaults.lightColors
    private val days = listOf("Day", "Week", "Month")

    private fun ComposeUiTest.setGroup(
        width: Dp = 360.dp,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        sizes: KuiControlSizes = KuiControlSizes.Default,
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(fontScale, direction) {
            KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0), controlSizes = sizes) {
                Column(Modifier.requiredWidth(width).background(Color.White)) { content() }
            }
        }
    }

    private fun ComposeUiTest.press(key: Key) = onNode(isFocused()).performKeyInput { pressKey(key) }

    private fun ComposeUiTest.bounds(tag: String) = onNodeWithTag(tag).getUnclippedBoundsInRoot()

    @Composable
    private fun Choice(
        selected: String?,
        onSelect: (String) -> Unit = {},
        names: List<String> = days,
        modifier: Modifier = Modifier,
        disabled: String? = null,
        size: KuiToggleSize = KuiToggleSize.Medium,
    ) = KuiToggleGroup(modifier.testTag("group"), KuiToggleVariant.Outline, size) {
        for (name in names) {
            KuiToggleGroupItem(name == selected, { onSelect(name) }, name, Modifier.testTag(name), enabled = name != disabled)
        }
    }

    @Test
    fun oneChoiceIsReadAsRadioButtonsInAGroup() = runComposeUiTest {
        var range by mutableStateOf<String?>("Day")
        setGroup { Choice(range, { range = if (range == it) null else it }) }
        onNodeWithTag("group").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.SelectableGroup))
        onNodeWithTag("Day")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assertIsSelected()
        onNodeWithTag("Week").performClick()
        onNodeWithTag("Week").assertIsSelected()
        onNodeWithTag("Day").assertIsNotSelected()
        // The caller can allow no choice at all.
        onNodeWithTag("Week").performClick()
        onNodeWithTag("Week").assertIsNotSelected()
    }

    @Test
    fun severalTogglesAreOnByThemselves() = runComposeUiTest {
        var on by mutableStateOf(setOf("Bold"))
        setGroup {
            KuiToggleGroup {
                for (name in listOf("Bold", "Italic", "Underline")) {
                    KuiToggle(name in on, { on = if (it) on + name else on - name }, name, Modifier.testTag(name))
                }
            }
        }
        onNodeWithTag("Bold").assertIsOn()
        onNodeWithTag("Italic").assertIsOff().performClick()
        assertEquals(setOf("Bold", "Italic"), on)
        onNodeWithTag("Bold").performClick()
        assertEquals(setOf("Italic"), on)
    }

    @Test
    fun theGroupIsOneStopForTabAndArrowsMoveWithoutChoosing() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            var range by mutableStateOf<String?>("Week")
            setGroup(direction = direction) {
                Box(Modifier.testTag("before").size(10.dp).focusable())
                Choice(range, { range = it }, days + "Year", disabled = "Month")
                Box(Modifier.testTag("after").size(10.dp).focusable())
            }
            val forward = if (direction == LayoutDirection.Ltr) Key.DirectionRight else Key.DirectionLeft
            val back = if (direction == LayoutDirection.Ltr) Key.DirectionLeft else Key.DirectionRight
            fun arrives(key: Key, at: String) {
                press(key)
                onNodeWithTag(at).assertIsFocused()
                assertEquals("Week", range)
            }
            onNodeWithTag("before").focusFromKeyboard()
            arrives(Key.Tab, "Week")
            arrives(forward, "Year")
            arrives(forward, "Day")
            arrives(back, "Year")
            arrives(Key.DirectionDown, "Day")
            arrives(Key.DirectionUp, "Year")
            arrives(Key.MoveHome, "Day")
            arrives(Key.MoveEnd, "Year")
            press(Key.Spacebar)
            assertEquals("Year", range)
            press(Key.MoveHome)
            press(Key.Enter)
            assertEquals("Day", range)
            press(Key.Tab)
            onNodeWithTag("after").assertIsFocused()
            onNode(isFocused()).performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }
            onNodeWithTag("Day").assertIsFocused()
        }
    }

    @Test
    fun joinedItemsTouchAndShareTheWidth() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            setGroup(width = 302.dp, direction = direction) { Choice("Day", modifier = Modifier.fillMaxWidth()) }
            val order = if (direction == LayoutDirection.Ltr) days else days.reversed()
            order.forEach { assertEquals(100.dp, bounds(it).width, it) }
            assertEquals(bounds(order[0]).right + 1.dp, bounds(order[1]).left)
            val row = onNodeWithTag("group").drawnColors().let { it[it.size / 2] }
            for (x in listOf(0, 100, 201, 301)) assertTrue(row[x].isCloseTo(light.border), "line at $x")
            val selected = if (direction == LayoutDirection.Ltr) row[5] else row[296]
            val other = if (direction == LayoutDirection.Ltr) row[296] else row[5]
            assertTrue(selected.isCloseTo(light.accent))
            assertTrue(other.isCloseTo(light.background))
        }
    }

    @Test
    fun labelsWrapInANarrowGroupInsteadOfBeingCutOff() = runComposeUiTest {
        val names = listOf("Me", "Everyone in the company", "My team")
        setGroup(width = 288.dp, fontScale = 2f) { Choice("Me", names = names) }
        assertEquals(288.dp, bounds("group").width)
        for (name in names) {
            val results = mutableListOf<TextLayoutResult>()
            onNodeWithText(name, useUnmergedTree = true).fetchSemanticsNode()
                .config[SemanticsActions.GetTextLayoutResult].action!!(results)
            assertFalse(results.single().hasVisualOverflow, name)
            assertEquals(bounds("Me").height, bounds(name).height)
        }
        assertTrue(bounds("Me").height > 60.dp)
    }

    @Test
    fun togglesWithSpaceBetweenThemContinueOnTheNextLine() = runComposeUiTest {
        setGroup(width = 160.dp) {
            KuiToggleGroup(Modifier.testTag("group")) {
                repeat(6) { KuiToggle(false, {}, "Tool $it", Modifier.testTag("$it"), showLabel = false) { Box(Modifier.size(16.dp)) } }
            }
        }
        assertEquals(bounds("0").top, bounds("3").top)
        assertEquals(bounds("0").bottom + 4.dp, bounds("4").top)
        onNodeWithTag("3").focusFromKeyboardInGroup(this)
        press(Key.DirectionRight)
        onNodeWithTag("4").assertIsFocused()
    }

    /** Only the stop of the group takes the focus, so this walks there. */
    private fun androidx.compose.ui.test.SemanticsNodeInteraction.focusFromKeyboardInGroup(test: ComposeUiTest) {
        test.onNodeWithTag("0").focusFromKeyboard()
        repeat(3) { test.press(Key.DirectionRight) }
        assertIsFocused()
    }

    @Test
    fun theFocusRingIsInsideAJoinedItem() = runComposeUiTest {
        setGroup { Choice("Day") }
        fun ring() = onNodeWithTag("Day").drawnColors().let { it[it.size / 2][2] }
        assertFalse(ring().isCloseTo(light.ring))
        onNodeWithTag("Day").focusFromKeyboard()
        waitForIdle()
        assertTrue(ring().isCloseTo(light.ring), "${ring()}")
    }

    @Test
    fun sizesFollowTheTheme() {
        for ((sizes, heights) in listOf(KuiControlSizes.Default to listOf(32, 36, 40), KuiControlSizes.Touch to listOf(36, 40, 44))) {
            KuiToggleSize.entries.forEachIndexed { index, size ->
                runComposeUiTest {
                    setGroup(sizes = sizes) { Choice("Day", size = size) }
                    assertEquals(heights[index].dp, bounds("Day").height)
                }
            }
        }
    }

    @Test
    fun anEmptyGroupAndASingleItemWork() = runComposeUiTest {
        var names by mutableStateOf(emptyList<String>())
        setGroup { Choice("Day", names = names) }
        waitForIdle()
        names = listOf("Day")
        onNodeWithTag("Day").focusFromKeyboard()
        press(Key.DirectionRight)
        onNodeWithTag("Day").assertIsFocused()
    }

    @Test
    fun widthIsSharedEquallyAndAddsUp() {
        val cases = listOf(
            300 to listOf(10, 10, 10),
            301 to listOf(10, 10, 10),
            300 to listOf(200, 10, 10),
            100 to listOf(200, 10, 10),
            100 to listOf(200, 90, 10),
            0 to listOf(20, 20),
        )
        for ((width, natural) in cases) {
            val shared = shareWidth(width, natural)
            assertEquals(width, shared.sum(), "$natural in $width: $shared")
            if (natural.sum() <= width) shared.zip(natural) { got, needs -> assertTrue(got >= needs, "$shared") }
        }
        assertEquals(listOf(200, 50, 50), shareWidth(300, listOf(200, 10, 10)))
        assertEquals(listOf(80, 10, 10), shareWidth(100, listOf(200, 10, 10)))
        assertTrue(shareWidth(301, listOf(10, 10, 10)).let { abs(it.max() - it.min()) <= 1 })
    }
}
