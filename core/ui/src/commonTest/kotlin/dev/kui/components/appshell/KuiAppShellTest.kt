package dev.kui.components.appshell

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.TestWindow
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.scaffold.KuiScaffoldLayout
import dev.kui.components.scaffold.LocalKuiScaffoldLayout
import dev.kui.components.text.KuiText
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiAppShellTest {

    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun items(
        onClick: (String) -> Unit = {},
    ) = listOf(
        KuiAppShellItem("home", "Home", onClick = { onClick("home") }) { Box(Modifier.size(20.dp)) },
        KuiAppShellItem("inbox", "Inbox", count = "3", onClick = { onClick("inbox") }) { Box(Modifier.size(20.dp)) },
        KuiAppShellItem("settings", "Settings", onClick = { onClick("settings") }) { Box(Modifier.size(20.dp)) },
    )

    private fun ComposeUiTest.setWindow(
        width: () -> Dp,
        height: Dp = 700.dp,
        direction: LayoutDirection = LayoutDirection.Ltr,
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(direction = direction) {
            KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0)) {
                Box(Modifier.fillMaxSize(), Alignment.TopStart) {
                    Box(Modifier.testTag("window").requiredSize(width(), height)) { content() }
                }
            }
        }
    }

    /** Bounds inside the window, whose own position depends on its size. */
    private fun ComposeUiTest.bounds(tag: String): DpRect {
        val window = onNodeWithTag("window").getUnclippedBoundsInRoot()
        val node = onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()
        return DpRect(node.left - window.left, node.top - window.top, node.right - window.left, node.bottom - window.top)
    }

    @Test
    fun aSidebarFrom720dpAndATabBarBelow() = runComposeUiTest {
        var width by mutableStateOf(360.dp)
        var selected by mutableStateOf("home")
        var layout: KuiScaffoldLayout? = null
        setWindow({ width }) {
            KuiAppShell(
                items = items { selected = it },
                selectedKey = selected,
                title = "Workspace",
            ) {
                val current = LocalKuiScaffoldLayout.current
                SideEffect { layout = current }
                Box(Modifier.testTag("page").fillMaxSize())
            }
        }
        for ((value, expected) in listOf(
            360.dp to KuiScaffoldLayout.Narrow,
            719.dp to KuiScaffoldLayout.Narrow,
            720.dp to KuiScaffoldLayout.Wide,
            1400.dp to KuiScaffoldLayout.Wide,
        )) {
            width = value
            waitForIdle()
            assertEquals(expected, layout, "at $value")
            val page = bounds("page")
            assertEquals(value, page.right, "at $value")
            assertEquals(56.dp, page.top, "at $value")
            if (expected == KuiScaffoldLayout.Narrow) {
                assertEquals(0.dp, page.left, "at $value")
                assertTrue(page.bottom < 700.dp, "the tab bar is at the bottom at $value")
            } else {
                assertEquals(256.dp, page.left, "at $value")
                assertEquals(700.dp, page.bottom, "no tab bar at $value")
            }
        }
    }

    @Test
    fun pagesSwitchAndShowAsSelectedInBothLayouts() = runComposeUiTest {
        var width by mutableStateOf(360.dp)
        var selected by mutableStateOf("home")
        var clicks = 0
        setWindow({ width }) {
            KuiAppShell(
                items = items {
                    selected = it
                    clicks++
                },
                selectedKey = selected,
                title = "Workspace",
            ) { padding ->
                KuiText(selected, Modifier.padding(padding))
            }
        }
        for (value in listOf(360.dp, 800.dp)) {
            width = value
            waitForIdle()
            onNode(isTab and hasText("Inbox")).performClick()
            waitForIdle()
            assertEquals("inbox", selected, "at $value")
            onNode(isTab and hasText("Inbox")).assertIsSelected()
            onNodeWithText("inbox").assertExists()

            onNode(isTab and hasText("Home")).performClick()
            waitForIdle()
            assertEquals("home", selected, "at $value")
            onNodeWithText("home").assertExists()
        }
        assertEquals(4, clicks)
    }

    @Test
    fun titleActionsAndCountsAreShown() = runComposeUiTest {
        var width by mutableStateOf(360.dp)
        var clicks = 0
        setWindow({ width }) {
            KuiAppShell(
                items = items(),
                selectedKey = "home",
                title = "Workspace",
                actions = {
                    KuiButton(onClick = { clicks++ }) { KuiButtonText("New") }
                },
            ) { padding ->
                Box(Modifier.testTag("page").fillMaxSize().padding(padding))
            }
        }
        for (value in listOf(360.dp, 800.dp)) {
            width = value
            waitForIdle()
            onNodeWithText("Workspace").assertExists()
            onNodeWithText("New").performClick()
            assertEquals(if (value == 360.dp) 1 else 2, clicks)
            assertEquals(1, onAllNodes(hasContentDescription("3"), useUnmergedTree = true).fetchSemanticsNodes().size)
        }
    }

    @Test
    fun theBreakpointCanBeChanged() = runComposeUiTest {
        var width by mutableStateOf(599.dp)
        var layout: KuiScaffoldLayout? = null
        setWindow({ width }) {
            KuiAppShell(
                items = items(),
                selectedKey = "home",
                breakpoint = 600.dp,
            ) {
                val current = LocalKuiScaffoldLayout.current
                SideEffect { layout = current }
                Box(Modifier.testTag("page").fillMaxSize())
            }
        }
        assertEquals(KuiScaffoldLayout.Narrow, layout)
        assertEquals(0.dp, bounds("page").left)
        width = 600.dp
        waitForIdle()
        assertEquals(KuiScaffoldLayout.Wide, layout)
        assertEquals(256.dp, bounds("page").left)
    }

    @Test
    fun thePageKeepsItsStateAcrossTheBreakpoint() = runComposeUiTest {
        var width by mutableStateOf(360.dp)
        setWindow({ width }) {
            KuiAppShell(items = items(), selectedKey = "home") {
                var clicks by remember { mutableIntStateOf(0) }
                Box(Modifier.testTag("add").size(24.dp).clickable { clicks++ })
                KuiText("$clicks clicks")
            }
        }
        onNodeWithTag("add").performClick()
        width = 800.dp
        waitForIdle()
        onNodeWithText("1 clicks").assertExists()
    }
}
