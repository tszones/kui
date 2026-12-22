package dev.kui.components.item

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import dev.kui.TestWindow
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.switch.KuiSwitch
import dev.kui.contrast
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.neutralDarkColors
import dev.kui.theme.neutralHighContrastDarkColors
import dev.kui.theme.neutralHighContrastLightColors
import dev.kui.theme.neutralLightColors
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiItemTest {

    private val light = neutralLightColors()

    private fun ComposeUiTest.setItems(
        width: Dp = 360.dp,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        controlSizes: KuiControlSizes = KuiControlSizes.Default,
        motion: KuiMotion = KuiMotion(0, 0),
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(fontScale, direction) {
            KuiTheme(KuiAppearance.Light, controlSizes = controlSizes, motion = motion) {
                Column(Modifier.requiredWidth(width).background(LocalKuiColors.current.background)) { content() }
            }
        }
    }

    private fun ComposeUiTest.bounds(tag: String) = onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun isRole(role: Role) = SemanticsMatcher.expectValue(SemanticsProperties.Role, role)

    @Test
    fun plainRowIsReadOnceAndHasNoAction() = runComposeUiTest {
        setItems {
            KuiItem(Modifier.testTag("item"), trailing = { KuiItemValue("2.4.1") }) {
                KuiItemTitle("Version")
                KuiItemDescription("Up to date")
            }
        }
        onNodeWithTag("item")
            .assertTextEquals("Version", "Up to date", "2.4.1")
            .assertHasNoClickAction()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Focused))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Role))
    }

    @Test
    fun clickableRowTakesMouseAndKeyboardAndSkipsDisabledRows() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        setItems {
            for (name in listOf("A", "B", "C")) {
                KuiItem(
                    onClick = { clicks += name },
                    modifier = Modifier.testTag(name),
                    enabled = name != "B",
                    trailing = { KuiItemChevron() },
                ) { KuiItemTitle(name) }
            }
        }
        onNodeWithTag("A").assert(isRole(Role.Button)).assertTextEquals("A").performClick()
        onNodeWithTag("B").assertIsNotEnabled().performClick()
        onNodeWithTag("A").focusFromKeyboard()
        onNodeWithTag("A").performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("C").assertIsFocused().performKeyInput {
            pressKey(Key.Enter)
            pressKey(Key.Spacebar)
        }
        assertEquals(listOf("A", "C", "C"), clicks)
    }

    @Test
    fun buttonInsideKeepsItsOwnClick() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        setItems {
            KuiItem(
                onClick = { clicks += "row" },
                modifier = Modifier.testTag("item"),
                trailing = { KuiButton(onClick = { clicks += "button" }) { KuiButtonText("Invite") } },
            ) { KuiItemTitle("Maya Chen") }
        }
        onNodeWithTag("item").assertTextEquals("Maya Chen")
        onNodeWithText("Invite").performClick()
        onNodeWithText("Maya Chen").performClick()
        assertEquals(listOf("button", "row"), clicks)
    }

    /** TalkBack does not say the new state of a switch by itself, so apps add it to the row. */
    @Test
    fun switchRowTakesAStateDescription() = runComposeUiTest {
        setItems {
            KuiItem(checked = true, onCheckedChange = {}, modifier = Modifier.semantics { stateDescription = "An" }, trailing = { KuiSwitch(true, null) }) {
                KuiItemTitle("WLAN")
            }
        }
        onNodeWithText("WLAN").assertIsOn().assert(isRole(Role.Switch))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "An"))
    }

    @Test
    fun switchRowIsReadOnceAndTogglesAsAWhole() = runComposeUiTest {
        var wifi by mutableStateOf(false)
        var terms by mutableStateOf(false)
        setItems {
            KuiItem(
                checked = wifi,
                onCheckedChange = { wifi = it },
                modifier = Modifier.testTag("wifi"),
                trailing = { KuiSwitch(checked = wifi, onCheckedChange = null) },
            ) { KuiItemTitle("Wi-Fi") }
            KuiItem(
                checked = terms,
                onCheckedChange = { terms = it },
                modifier = Modifier.testTag("terms"),
                role = Role.Checkbox,
                leading = { KuiCheckbox(checked = terms, onCheckedChange = null) },
            ) { KuiItemTitle("Accept terms") }
        }
        onAllNodes(isToggleable(), useUnmergedTree = true).assertCountEquals(2)
        onNodeWithTag("wifi").assert(isRole(Role.Switch)).assertTextEquals("Wi-Fi").assertIsOff().performClick()
        onNodeWithTag("wifi").assertIsOn()
        onNodeWithTag("terms").assert(isRole(Role.Checkbox)).focusFromKeyboard()
        onNodeWithTag("terms").performKeyInput { pressKey(Key.Spacebar) }
        onNodeWithTag("terms").assertIsOn().performKeyInput { pressKey(Key.Enter) }
        onNodeWithTag("terms").assertIsOff()
    }

    @Test
    fun selectedRowHasTheAccentBackgroundAndReadableText() {
        for (colors in listOf(light, neutralDarkColors(), neutralHighContrastLightColors(), neutralHighContrastDarkColors())) runComposeUiTest {
            var selected by mutableStateOf("A")
            setContent {
                KuiTheme(colors = colors, motion = KuiMotion(0, 0)) {
                    Column(Modifier.requiredWidth(320.dp).background(colors.background)) {
                        for (name in listOf("A", "B")) {
                            KuiItem(selected == name, onClick = { selected = name }, Modifier.testTag(name)) {
                                KuiItemTitle(name)
                                KuiItemDescription("Description")
                            }
                        }
                    }
                }
            }
            onNodeWithTag("A").assertIsSelected()
            onNodeWithTag("B").assertIsNotSelected().performClick()
            onNodeWithTag("B").assertIsSelected()
            val a = onNodeWithTag("A").drawnColors()
            val b = onNodeWithTag("B").drawnColors()
            assertTrue(a[4][100].isCloseTo(colors.background))
            assertTrue(b[4][100].isCloseTo(colors.accent))
            // The strongest pixel of the description is its real text color.
            val description = onAllNodesWithText("Description", useUnmergedTree = true)[1].drawnColors().flatten()
            val best = description.maxOf { contrast(it, colors.accent) }
            assertTrue(best >= 4.5f, "description on the accent background is $best:1")
        }
    }

    @Test
    fun choiceIsShownByItsControl() = runComposeUiTest {
        var plan by mutableStateOf("Free")
        setItems {
            KuiItemGroup(Modifier.testTag("group").selectableGroup()) {
                for (name in listOf("Free", "Pro")) {
                    KuiItem(
                        selected = plan == name,
                        onClick = { plan = name },
                        modifier = Modifier.testTag(name),
                        role = Role.RadioButton,
                        trailing = { KuiRadioButton(selected = plan == name, onClick = null) },
                    ) { KuiItemTitle(name) }
                }
            }
        }
        onNodeWithTag("Pro").assert(isRole(Role.RadioButton)).assertTextEquals("Pro").performClick()
        onNodeWithTag("Pro").assertIsSelected()
        onNodeWithTag("Free").assertIsNotSelected()
        onNodeWithTag("Pro").performMouseInput { moveTo(Offset(-20f, -20f)) }
        waitForIdle()
        assertTrue(onNodeWithTag("Pro").drawnColors()[8][100].isCloseTo(light.card))
    }

    @Test
    fun hoverAndPressAreVisible() = runComposeUiTest {
        setItems { KuiItem(onClick = {}, Modifier.testTag("item")) { KuiItemTitle("Item") } }
        fun background() = onNodeWithTag("item").drawnColors()[6][100]
        assertTrue(background().isCloseTo(light.background))

        onNodeWithTag("item").performMouseInput { moveTo(center) }
        waitForIdle()
        val hovered = background()
        assertTrue(hovered.red < light.background.red && hovered.red > light.accent.red, "hovered is $hovered")
        onNodeWithTag("item").performMouseInput { moveTo(Offset(-20f, -20f)) }

        onNodeWithTag("item").performTouchInput { down(center) }
        mainClock.advanceTimeBy(500)
        assertTrue(background().isCloseTo(light.accent))
        onNodeWithTag("item").performTouchInput { up() }
    }

    @Test
    fun focusFromTheKeyboardIsVisible() = runComposeUiTest {
        setItems { KuiItem(onClick = {}, Modifier.testTag("item")) { KuiItemTitle("Item") } }
        fun edge() = onNodeWithTag("item").drawnColors()[20][1]
        assertTrue(edge().isCloseTo(light.background))
        onNodeWithTag("item").focusFromKeyboard()
        waitForIdle()
        assertTrue(edge().isCloseTo(light.ring), "ring is ${edge()}")
    }

    @Test
    fun aMouseClickShowsNoFocusRing() = runComposeUiTest {
        var clicks = 0
        setItems { KuiItem(onClick = { clicks++ }, Modifier.testTag("item")) { KuiItemTitle("Item") } }
        onNodeWithTag("item").performMouseInput { click() }
        waitForIdle()
        assertEquals(1, clicks)
        assertFalse(onNodeWithTag("item").drawnColors()[20][1].isCloseTo(light.ring))
    }

    @Test
    fun backgroundNeverGetsDarkerThanTheAccentWhileItFadesIn() = runComposeUiTest {
        mainClock.autoAdvance = false
        setItems(motion = KuiMotion(fastMillis = 160)) {
            KuiItem(onClick = {}, Modifier.testTag("item")) { KuiItemTitle("Item") }
        }
        onNodeWithTag("item").performTouchInput { down(center) }
        repeat(20) {
            mainClock.advanceTimeByFrame()
            val pixel = onNodeWithTag("item").drawnColors()[6][100]
            assertTrue(pixel.red >= light.accent.red - 0.01f, "frame $it is $pixel")
        }
    }

    @Test
    fun iconsFollowTheContentColor() = runComposeUiTest {
        setItems {
            KuiItem(leading = { Box(Modifier.testTag("icon").size(16.dp).background(LocalKuiContentColor.current)) }) {
                KuiItemTitle("Item")
            }
        }
        assertTrue(onNodeWithTag("icon", useUnmergedTree = true).drawnColors()[8][8].isCloseTo(light.foreground))
    }

    @Test
    fun rowIsTallEnoughForAFinger() {
        for ((sizes, height) in listOf(KuiControlSizes.Default to 44.dp, KuiControlSizes.Touch to 48.dp)) runComposeUiTest {
            setItems(controlSizes = sizes) { KuiItem(onClick = {}, Modifier.testTag("item")) { KuiItemTitle("Item") } }
            onNodeWithTag("item").assertHeightIsEqualTo(height)
        }
    }

    @Test
    fun slotsAreCenteredNextToShortTextAndTheIconStaysAtTheTopOfLongText() = runComposeUiTest {
        setItems {
            for ((name, text) in listOf("short" to "Short", "long" to "Long text ".repeat(20))) {
                KuiItem(
                    modifier = Modifier.testTag(name),
                    leading = { Box(Modifier.testTag("$name-icon").size(16.dp)) },
                    trailing = { Box(Modifier.testTag("$name-end").size(36.dp, 20.dp)) },
                ) {
                    KuiItemTitle("Title", Modifier.testTag("$name-title"))
                    KuiItemDescription(text)
                }
            }
        }
        fun center(tag: String) = bounds(tag).let { (it.top + it.bottom).value / 2 }
        assertTrue(abs(center("short") - center("short-icon")) <= 1f)
        assertTrue(abs(center("short") - center("short-end")) <= 1f)
        assertTrue(abs(center("long-title") - center("long-icon")) <= 1f)
        assertTrue(abs(center("long") - center("long-end")) <= 1f)
        assertEquals(16.dp, bounds("short-icon").left)
        assertEquals(12.dp, bounds("short-title").left - bounds("short-icon").right)
        assertEquals(344.dp, bounds("short-end").right)
    }

    @Test
    fun longTextWrapsNextToTheControl() = runComposeUiTest {
        setItems(width = 320.dp) {
            KuiItem(
                modifier = Modifier.testTag("item"),
                trailing = { KuiSwitch(checked = true, onCheckedChange = null, Modifier.testTag("switch")) },
            ) {
                KuiItemTitle("Title ".repeat(30), Modifier.testTag("title"))
                KuiItemDescription("Description ".repeat(30))
            }
        }
        assertEquals(36.dp, bounds("switch").width)
        assertTrue(bounds("title").right <= bounds("switch").left - 12.dp)
        assertTrue(bounds("item").bottom >= bounds("title").bottom)
        onNodeWithTag("item").assertHeightIsAtLeast(200.dp)
    }

    @Test
    fun maxLinesKeepsRowsAtOneHeight() = runComposeUiTest {
        setItems {
            KuiItem(Modifier.testTag("item")) {
                KuiItemTitle("Title ".repeat(30), maxLines = 1)
                KuiItemDescription("Description ".repeat(30), maxLines = 1)
            }
        }
        // 12dp padding, two lines, and 2dp between them.
        assertTrue(bounds("item").run { bottom - top } <= 66.dp)
    }

    @Test
    fun aValueThatDoesNotFitGoesBelowTheTitle() = runComposeUiTest {
        var value by mutableStateOf("maya@example.com")
        setItems(width = 320.dp) {
            KuiItem(
                onClick = {},
                modifier = Modifier.testTag("item"),
                trailing = {
                    KuiItemValue(value, Modifier.testTag("value"))
                    KuiItemChevron(Modifier.testTag("chevron"))
                },
            ) { KuiItemTitle("Email", Modifier.testTag("title")) }
        }
        assertTrue(bounds("value").top < bounds("title").bottom)

        value = "maya.chen-lindqvist@accounts.example.com, and one more address after it"
        waitForIdle()
        assertTrue(bounds("value").top >= bounds("title").bottom)
        assertTrue(bounds("value").left >= 16.dp)
        assertEquals(16.dp, bounds("chevron").width)
        assertEquals(304.dp, bounds("chevron").right)
        assertTrue(bounds("item").bottom >= bounds("value").bottom + 12.dp)
    }

    @Test
    fun largeTextIsNotClippedAndDoesNotOverlap() = runComposeUiTest {
        setItems(width = 320.dp, fontScale = 2f, controlSizes = KuiControlSizes.Touch) {
            KuiItem(
                onClick = {},
                modifier = Modifier.testTag("value-row"),
                leading = { Box(Modifier.size(20.dp)) },
                trailing = {
                    KuiItemValue("System", Modifier.testTag("value"))
                    KuiItemChevron()
                },
            ) { KuiItemTitle("Appearance", Modifier.testTag("title")) }
            KuiItem(
                checked = true,
                onCheckedChange = {},
                modifier = Modifier.testTag("switch-row"),
                trailing = { KuiSwitch(checked = true, onCheckedChange = null, Modifier.testTag("switch")) },
            ) { KuiItemTitle("Notifications", Modifier.testTag("switch-title")) }
        }
        // Two lines are 78dp or more.
        assertTrue(bounds("title").run { bottom - top } <= 40.dp, "the word is broken")
        assertTrue(bounds("value").run { bottom - top } <= 40.dp)
        assertTrue(bounds("value").top >= bounds("title").bottom)
        assertTrue(bounds("value-row").bottom >= bounds("value").bottom + 12.dp)
        assertTrue(bounds("switch").left >= bounds("switch-title").right)
        assertTrue(bounds("switch").top < bounds("switch-title").bottom)
    }

    @Test
    fun rightToLeftMirrorsTheRowAndTheChevron() {
        val chevrons = mutableListOf<List<List<Color>>>()
        for (direction in LayoutDirection.entries) runComposeUiTest {
            setItems(direction = direction) {
                KuiItem(
                    onClick = {},
                    leading = { Box(Modifier.testTag("icon").size(16.dp)) },
                    trailing = { KuiItemChevron(Modifier.testTag("chevron")) },
                ) { KuiItemTitle("Item") }
            }
            val icon = bounds("icon")
            val chevron = bounds("chevron")
            if (direction == LayoutDirection.Ltr) {
                assertEquals(16.dp to 344.dp, icon.left to chevron.right)
            } else {
                assertEquals(344.dp to 16.dp, icon.right to chevron.left)
            }
            chevrons += onNodeWithTag("chevron", useUnmergedTree = true).drawnColors()
        }
        val (ltr, rtl) = chevrons
        assertTrue(ltr[8][9].red < 0.7f && rtl[8][6].red < 0.7f, "the tips point outward")
        assertTrue(ltr[8][5].isCloseTo(light.background) && rtl[8][10].isCloseTo(light.background))
    }

    @Test
    fun lazyContentWorksInTheRow() = runComposeUiTest {
        setItems {
            KuiItem {
                KuiItemTitle("Tags")
                LazyRow { items(3) { KuiItemDescription("Tag $it") } }
            }
        }
        onNodeWithText("Tag 0").assertExists()
    }

    @Test
    fun rowsFitTheirTextInAScrollingRow() = runComposeUiTest {
        setContent {
            KuiTheme {
                LazyRow {
                    item { KuiItem(Modifier.testTag("item"), trailing = { KuiItemValue("Value") }) { KuiItemTitle("Item") } }
                }
            }
        }
        val width = onNodeWithTag("item").getUnclippedBoundsInRoot().width
        assertTrue(width > 60.dp && width < 200.dp, "width is $width")
    }

    @Test
    fun groupDrawsLinesBetweenVisibleRowsOnly() = runComposeUiTest {
        var shown by mutableStateOf(setOf("A", "B", "C"))
        setItems {
            KuiItemGroup(Modifier.testTag("group")) {
                for (name in listOf("A", "B", "C")) {
                    if (name in shown) {
                        KuiItem(onClick = {}, Modifier.testTag(name)) { KuiItemTitle(name) }
                    } else {
                        Row(Modifier.height(0.dp)) { }
                    }
                }
            }
        }
        // A column of pixels without text, inside the frame.
        fun lines() = onNodeWithTag("group").drawnColors().map { it[8] }.let { column ->
            column.indices.filter { it in 1 until column.lastIndex && column[it].isCloseTo(light.border) }
        }
        onNodeWithTag("group").assertHeightIsEqualTo((44 * 3 + 2).dp)
        assertEquals(listOf(44, 89), lines())

        shown = setOf("B", "C")
        waitForIdle()
        assertEquals(listOf(44), lines())

        shown = setOf("B")
        waitForIdle()
        assertEquals(emptyList(), lines())
        onNodeWithTag("group").assertHeightIsEqualTo(44.dp)
    }

    @Test
    fun groupHoldsManyRows() = runComposeUiTest {
        setItems {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                KuiItemGroup(Modifier.testTag("group")) {
                    repeat(100) { KuiItem(Modifier.testTag("$it")) { KuiItemTitle("Item $it") } }
                }
            }
        }
        onNodeWithTag("99").assertExists()
        assertEquals((44 * 100 + 99).dp, bounds("group").run { bottom - top })
    }

    @Test
    fun variantIsIgnoredInsideAGroup() = runComposeUiTest {
        setItems {
            KuiItem(Modifier.testTag("alone"), variant = KuiItemVariant.Outline) { KuiItemTitle("Item") }
            KuiItemGroup { KuiItem(Modifier.testTag("row"), variant = KuiItemVariant.Outline) { KuiItemTitle("Item") } }
            KuiItem(Modifier.testTag("muted"), variant = KuiItemVariant.Muted) { KuiItemTitle("Item") }
        }
        assertTrue(onNodeWithTag("alone").drawnColors()[0][100].isCloseTo(light.border))
        assertTrue(onNodeWithTag("muted").drawnColors()[4][100].red < 1f)
        // Row 1 of the group: row 0 is under the frame.
        assertTrue(onNodeWithTag("row").drawnColors()[1][100].isCloseTo(light.card))
    }
}
