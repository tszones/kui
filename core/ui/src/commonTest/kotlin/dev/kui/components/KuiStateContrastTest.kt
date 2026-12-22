package dev.kui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiBadge
import dev.kui.components.badge.KuiBadgeVariant
import dev.kui.components.badge.LocalKuiBadgeContentColor
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.button.LocalKuiButtonContentColor
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.iconbutton.LocalKuiIconButtonContentColor
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.item.KuiItem
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.sidebar.KuiSidebarItem
import dev.kui.components.switch.KuiSwitch
import dev.kui.components.tabbar.KuiTabBar
import dev.kui.components.tabbar.KuiTabBarItem
import dev.kui.components.tabs.KuiTab
import dev.kui.components.tabs.KuiTabs
import dev.kui.components.tabs.KuiTabsVariant
import dev.kui.components.textarea.KuiTextarea
import dev.kui.contrast
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.isFocused
import dev.kui.readUntil
import dev.kui.theme.KuiColors
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import dev.kui.toMeasure
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertTrue

/** WCAG AA in the drawn pixels: labels in every state, and the focus ring of every control. */
@OptIn(ExperimentalTestApi::class)
class KuiStateContrastTest {

    private val palettes = mapOf(
        "light" to KuiThemeDefaults.lightColors,
        "dark" to KuiThemeDefaults.darkColors,
        "high contrast light" to KuiThemeDefaults.highContrastLightColors,
        "high contrast dark" to KuiThemeDefaults.highContrastDarkColors,
    )

    /** The high contrast palettes promise more, in every state too. */
    private fun textMinimum(colors: KuiColors) =
        if (colors == KuiThemeDefaults.highContrastLightColors || colors == KuiThemeDefaults.highContrastDarkColors) 7f else 4.5f

    private class Case(val name: String, val colors: KuiColors, val surface: Color, val control: @Composable (Modifier) -> Unit)

    /** Every control on every surface of every palette. On a device, every control on one surface. */
    private fun cases(controls: Map<String, @Composable (Modifier) -> Unit>): List<Case> =
        palettes.entries.toMeasure().flatMap { (palette, colors) ->
            val surfaces = mapOf("background" to colors.background, "card" to colors.card, "muted" to colors.muted)
            surfaces.entries.toMeasure().flatMap { (surface, color) ->
                controls.map { (control, content) -> Case("$control on $palette/$surface", colors, color, content) }
            }
        }

    private fun check(name: String, minimum: Float, a: Color, b: Color) {
        val ratio = contrast(a, b)
        println("contrast $name = ${(ratio * 100).roundToInt() / 100f}:1")
        assertTrue(ratio >= minimum, "$name has contrast $ratio, needs $minimum")
    }

    /** Shows one case after the other in one window for each palette. A window for each case would take minutes on a device. */
    private fun forEachCase(cases: List<Case>, check: ComposeUiTest.(Case) -> Unit) =
        cases.groupBy { it.colors }.values.forEach { inOneWindow(it, check) }

    private fun inOneWindow(cases: List<Case>, check: ComposeUiTest.(Case) -> Unit) = runComposeUiTest {
        var case by mutableStateOf(cases.first())
        setContent {
            // When the focused control goes away, Android moves the focus here instead of to the next control.
            Box(Modifier.size(4.dp).focusable())
            key(case) {
                KuiTheme(colors = case.colors, motion = KuiMotion(fastMillis = 0, baseMillis = 0)) {
                    Box(Modifier.testTag("surface").background(case.surface).padding(8.dp)) {
                        case.control(Modifier.testTag("control"))
                    }
                }
            }
        }
        cases.forEach {
            case = it
            waitForIdle()
            check(it)
        }
    }

    /** The colors from left to right through the middle of the control, which starts at 8dp. */
    private fun ComposeUiTest.middleLine(): List<Color> =
        onNodeWithTag("surface").drawnColors().let { it[it.size / 2] }

    @Test
    fun labelsReadInEveryState() {
        var content = Color.Unspecified
        val controls = buildMap<String, @Composable (Modifier) -> Unit> {
            for (variant in KuiButtonVariant.entries) {
                put("Button $variant") {
                    KuiButton({}, it, variant = variant) {
                        content = LocalKuiButtonContentColor.current
                        Box(Modifier.size(20.dp))
                    }
                }
            }
            for (variant in KuiIconButtonVariant.entries) {
                put("IconButton $variant") {
                    KuiIconButton("Name", {}, it, variant = variant) { content = LocalKuiIconButtonContentColor.current }
                }
            }
            for (variant in KuiBadgeVariant.entries) {
                put("Badge $variant") {
                    KuiBadge(it, variant = variant) {
                        content = LocalKuiBadgeContentColor.current
                        Box(Modifier.size(20.dp))
                    }
                }
            }
        }
        forEachCase(cases(controls)) { case ->
            // 3dp into the control, left of its content.
            fun measure(state: String) = check("$state ${case.name}", textMinimum(case.colors), content, middleLine()[8 + 3])

            measure("default")
            if (!case.name.startsWith("Badge")) {
                val control = onNodeWithTag("control")
                control.performMouseInput { moveTo(center) }
                measure("hovered")
                control.performMouseInput { press() }
                measure("pressed")
                control.performMouseInput { release(); exit() }
            }
        }
    }

    @Test
    fun focusRingIsVisibleAroundEveryControl() {
        val controls = buildMap<String, @Composable (Modifier) -> Unit> {
            for (variant in KuiButtonVariant.entries) {
                put("Button $variant") { KuiButton({}, it, variant = variant) { Box(Modifier.size(20.dp)) } }
            }
            for (variant in KuiIconButtonVariant.entries) {
                put("IconButton $variant") { KuiIconButton("Name", {}, it, variant = variant) {} }
            }
            put("Checkbox off") { KuiCheckbox(false, {}, it) }
            put("Checkbox on") { KuiCheckbox(true, {}, it) }
            put("RadioButton off") { KuiRadioButton(false, {}, it) }
            put("RadioButton on") { KuiRadioButton(true, {}, it) }
            put("Switch off") { KuiSwitch(false, {}, it) }
            put("Switch on") { KuiSwitch(true, {}, it) }
            put("Input") { KuiInput("Text", {}, it.width(80.dp)) }
            put("Input error") { KuiInput("Text", {}, it.width(80.dp), isError = true) }
            put("PasswordInput") { KuiPasswordInput("Text", {}, it.width(80.dp)) }
            put("Textarea") { KuiTextarea("Text", {}, it.width(80.dp)) }
        }
        forEachCase(cases(controls)) { case ->
            // The ring covers 2dp to 4dp outside the control.
            val before = readUntil({ it[5].isCloseTo(case.surface) }) { middleLine() }
            assertTrue(before[5].isCloseTo(case.surface), "Ring without focus: ${case.name}")
            val control = onNodeWithTag("control")
            control.focusFromKeyboard()
            waitForIdle()
            val line = readUntil({ it[5].isCloseTo(case.colors.ring) }) { middleLine() }
            assertTrue(line[5].isCloseTo(case.colors.ring), "No ring: ${case.name}, focused: ${control.isFocused()}")
            assertTrue(line[7].isCloseTo(case.surface), "No gap inside the ring: ${case.name}")
            check("focus ring of ${case.name}", 3f, line[5], case.surface)
        }
    }

    /** Rows and tabs touch their neighbors, so they draw the ring at their own edge, on their own background. */
    @Test
    fun focusRingIsVisibleInsideControlsWithoutSpaceAround() {
        val controls = buildMap<String, @Composable (Modifier) -> Unit> {
            for (state in listOf("off", "selected")) {
                val selected = state == "selected"
                put("Item $state") { KuiItem(selected = selected, onClick = {}, modifier = it.width(160.dp)) {} }
                put("TabBarItem $state") { KuiTabBar(Modifier.width(160.dp)) { KuiTabBarItem(selected, {}, "Tab", it) {} } }
                put("Tab $state") { KuiTabs { KuiTab(selected, {}, "Tab", it) } }
                put("line Tab $state") { KuiTabs(variant = KuiTabsVariant.Line) { KuiTab(selected, {}, "Tab", it) } }
                put("SidebarItem $state") { KuiSidebarItem(selected, {}, "Page", it.width(160.dp)) {} }
            }
        }
        forEachCase(cases(controls)) { case ->
            fun line() = onNodeWithTag("control").drawnColors().let { it[it.size / 2] }
            assertTrue(!line()[1].isCloseTo(case.colors.ring), "Ring without focus: ${case.name}")
            onNodeWithTag("control").focusFromKeyboard()
            waitForIdle()
            assertTrue(line()[1].isCloseTo(case.colors.ring), "No ring: ${case.name}")
            check("focus ring inside ${case.name}", 3f, line()[1], line()[4])
        }
    }
}
