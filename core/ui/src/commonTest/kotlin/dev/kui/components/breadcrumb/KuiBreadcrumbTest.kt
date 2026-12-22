package dev.kui.components.breadcrumb

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithContentDescription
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
import androidx.compose.ui.unit.width
import dev.kui.TestWindow
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiBreadcrumbTest {

    private val names = listOf("Home", "Projects", "Website", "Content", "Settings")

    private fun ComposeUiTest.setPage(
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        sizes: KuiControlSizes = KuiControlSizes.Default,
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(fontScale, direction) {
            KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0), controlSizes = sizes) {
                Box(Modifier.background(Color.White).padding(8.dp)) { content() }
            }
        }
    }

    @Composable
    private fun Trail(names: List<String> = this.names, maxWidth: Dp = Dp.Unspecified, onOpen: (String) -> Unit = {}) =
        KuiBreadcrumb(Modifier.testTag("trail").widthIn(max = maxWidth)) {
            names.dropLast(1).forEach { page(it, onClick = { onOpen(it) }) }
            names.lastOrNull()?.let { page(it) }
        }

    private fun ComposeUiTest.isShown(name: String): Boolean =
        onNodeWithText(name).fetchSemanticsNode().layoutInfo.isPlaced

    private fun ComposeUiTest.press(key: Key) = onNode(isFocused()).performKeyInput { pressKey(key) }

    @Test
    fun pagesOpenAndTheLastOneIsWhereOneIs() = runComposeUiTest {
        var opened = ""
        setPage { Trail { opened = it } }
        assertTrue(names.all { isShown(it) })
        onNodeWithText("Projects").assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)).performClick()
        assertEquals("Projects", opened)
        onNodeWithText("Settings")
            .assertHasNoClickAction()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Current page"))
    }

    @Test
    fun pagesAreInOrderInBothDirections() {
        for (direction in LayoutDirection.entries) runComposeUiTest {
            setPage(direction = direction) { Trail() }
            val lefts = names.map { onNodeWithText(it).getUnclippedBoundsInRoot().left }
            assertEquals(if (direction == LayoutDirection.Ltr) lefts.sorted() else lefts.sortedDescending(), lefts)
        }
    }

    @Test
    fun whatDoesNotFitMovesIntoAMenuFromTheTopDown() = runComposeUiTest {
        var width by mutableStateOf(1000.dp)
        var opened = ""
        setPage { Trail(maxWidth = width) { opened = it } }
        val full = onNodeWithTag("trail").getUnclippedBoundsInRoot().width
        val hidden = mutableSetOf<List<String>>()
        while (width > 60.dp) {
            width = minOf(width, full) - 10.dp
            waitForIdle()
            hidden += names.filter { !isShown(it) }
            assertTrue(isShown("Settings"))
            assertTrue(onNodeWithTag("trail").getUnclippedBoundsInRoot().width <= width)
        }
        assertEquals(
            listOf(
                listOf("Projects"),
                listOf("Projects", "Website"),
                listOf("Projects", "Website", "Content"),
                listOf("Home", "Projects", "Website", "Content"),
            ),
            hidden.filter { it.isNotEmpty() },
        )

        width = 180.dp
        waitForIdle()
        val inMenu = names.filter { !isShown(it) }
        onNodeWithContentDescription("Hidden pages").performClick()
        waitForIdle()
        onNodeWithTag("trail").assertExists()
        // The page in the row is not placed, so this is the item of the menu.
        val item = onAllNodesPlaced("Website")
        assertEquals(1, item)
        for (key in listOf(Key.DirectionDown, Key.DirectionDown, Key.Enter)) {
            onNode(isPopup()).performKeyInput { pressKey(key) }
            waitForIdle()
        }
        assertEquals(inMenu[1], opened)
    }

    private fun ComposeUiTest.onAllNodesPlaced(text: String): Int {
        fun count(node: SemanticsNode): Int = node.children.sumOf(::count) +
            if (node.layoutInfo.isPlaced && node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == text } == true) 1 else 0
        return onAllNodes(isRoot()).fetchSemanticsNodes().sumOf(::count)
    }

    @Test
    fun aLongNameOfTheOpenPageEndsInAnEllipsis() = runComposeUiTest {
        val long = "Everything that has changed since the last release of the website"
        setPage(fontScale = 2f) { Trail(names.dropLast(1) + long, maxWidth = 304.dp) }
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(long).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!(results)
        assertTrue(results.single().isLineEllipsized(0))
        assertEquals(1, results.single().lineCount)
        assertTrue(onNodeWithTag("trail").getUnclippedBoundsInRoot().width <= 304.dp)
    }

    @Test
    fun tabGoesFromPageToPageAndSkipsWhatIsHidden() = runComposeUiTest {
        var width by mutableStateOf(1000.dp)
        setPage { Trail(maxWidth = width) }
        onNodeWithText("Home").focusFromKeyboard()
        press(Key.Tab)
        onNodeWithText("Projects").assertIsFocused()
        width = onNodeWithTag("trail").getUnclippedBoundsInRoot().width - 10.dp
        waitForIdle()
        onNodeWithText("Home").focusFromKeyboard()
        press(Key.Tab)
        // In the order of the pages, not of the screen: the ellipsis comes after the pages.
        val visited = List(3) {
            val text = onNode(isFocused()).fetchSemanticsNode().config.let { config ->
                config.getOrNull(SemanticsProperties.Text)?.first()?.text ?: config.getOrNull(SemanticsProperties.ContentDescription)?.first()
            }
            if (it < 2) press(Key.Tab)
            text
        }
        assertEquals(listOf<String?>("Hidden pages", "Website", "Content"), visited)
    }

    @Test
    fun onePageAndNoPagesWork() = runComposeUiTest {
        var shown by mutableStateOf(emptyList<String>())
        setPage { Trail(shown) }
        waitForIdle()
        shown = listOf("Home")
        assertTrue(isShown("Home"))
        onNodeWithContentDescription("Hidden pages").assertDoesNotExist()
    }

    @Test
    fun linksAreTallEnoughForAFinger() = runComposeUiTest {
        setPage(sizes = KuiControlSizes.Touch) { Trail() }
        assertTrue(onNodeWithText("Home").getUnclippedBoundsInRoot().height >= 40.dp)
    }
}
