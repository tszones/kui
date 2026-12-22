package dev.kui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.sidebar.KuiSidebarItem
import dev.kui.components.tabbar.KuiTabBar
import dev.kui.components.tabbar.KuiTabBarItem
import dev.kui.drawnColors
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiHoverTest {

    /** The background must not become darker than where it ends, which would look like a flash. */
    private fun fadesInDirectly(name: String, content: @Composable (Modifier) -> Unit) = runComposeUiTest {
        val colors = KuiThemeDefaults.lightColors
        setContent {
            KuiTheme(KuiAppearance.Light) {
                Box(Modifier.background(colors.background).width(160.dp)) { content(Modifier.testTag("control")) }
            }
        }
        val control = onNodeWithTag("control")
        // Away from the corners, the content, and lines at the edge.
        fun background() = control.drawnColors().let { it[3][it[3].size / 2].red }

        mainClock.autoAdvance = false
        val frames = mutableListOf(background())
        control.performMouseInput { moveTo(center) }
        repeat(20) {
            mainClock.advanceTimeByFrame()
            frames += background()
        }
        assertTrue(frames.last() < frames.first() - 0.01f, "$name does not react: $frames")
        assertTrue(frames.zipWithNext().all { (before, after) -> after <= before + 0.004f }, "$name flashes: $frames")
    }

    @Test
    fun backgroundsFadeInWithoutAFlash() {
        fadesInDirectly("Button") { KuiButton({}, it, variant = KuiButtonVariant.Ghost) { } }
        fadesInDirectly("IconButton") { KuiIconButton("Add", {}, it, variant = KuiIconButtonVariant.Ghost) { } }
        fadesInDirectly("TabBarItem") { KuiTabBar { KuiTabBarItem(false, {}, "", it) { } } }
        fadesInDirectly("SidebarItem") { Row { KuiSidebarItem(selected = false, onClick = {}, label = "", modifier = it) { } } }
    }
}
