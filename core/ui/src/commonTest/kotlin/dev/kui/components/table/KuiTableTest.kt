package dev.kui.components.table

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.boundsOnScreen
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

@OptIn(ExperimentalTestApi::class)
class KuiTableTest {
    private val colors = KuiThemeDefaults.lightColors
    private lateinit var scope: CoroutineScope

    private fun ComposeUiTest.show(width: Dp, direction: LayoutDirection = LayoutDirection.Ltr, fontScale: Float = 1f, content: @Composable () -> Unit) {
        setContent {
            scope = rememberCoroutineScope()
            CompositionLocalProvider(LocalDensity provides Density(2f, fontScale), LocalLayoutDirection provides direction) {
                KuiTheme(appearance = KuiAppearance.Light, motion = KuiMotion(0, 0)) {
                    Box(Modifier.testTag("around").width(width)) { content() }
                }
            }
        }
    }

    /** A cell that is all of its column, except for the padding of 12dp. */
    private fun KuiTableRowScope.block(tag: String, width: Dp, height: Dp = 10.dp, span: Int = 1) =
        cell(span) { Box(Modifier.testTag(tag).size(width, height)) }

    private fun ComposeUiTest.bounds(tag: String): DpRect = onNodeWithTag(tag, useUnmergedTree = true).boundsOnScreen()

    private fun near(expected: Dp, actual: Dp, tolerance: Dp = 0.6.dp, message: String = "") =
        assertTrue(abs((expected - actual).value) <= tolerance.value, "$message expected $expected, was $actual")

    private fun ComposeUiTest.scroll(state: ScrollState, by: Float) {
        runOnIdle { scope.launch(start = CoroutineStart.UNDISPATCHED) { state.scrollBy(by) } }
        waitForIdle()
    }

    @Test
    fun widthsOfColumns() = with(Density(1f)) {
        fun widths(vararg widths: KuiTableWidth, natural: List<Int> = listOf(50, 100, 30), available: Int) =
            kuiTableWidths(widths.toList(), natural.toIntArray(), available)

        val content = KuiTableWidth.Content()
        // Too narrow, or without a limit: what they need.
        assertContentEquals(intArrayOf(50, 100, 30), widths(content, content, content, available = 0))
        assertContentEquals(intArrayOf(50, 100, 30), widths(content, content, content, available = 100))
        // They grow in proportion, and no pixel is lost.
        assertContentEquals(intArrayOf(100, 200, 60), widths(content, content, content, available = 360))
        assertEquals(1001, widths(content, content, content, available = 1001).sum())
        assertContentEquals(intArrayOf(50, 80, 30), widths(content, KuiTableWidth.Content(80.dp), content, available = 0))
        // Fixed columns never grow, a share takes the rest.
        assertContentEquals(intArrayOf(40, 300, 30), widths(KuiTableWidth.Fixed(40.dp), KuiTableWidth.Share(), content, available = 370))
        assertContentEquals(intArrayOf(40, 60), widths(KuiTableWidth.Fixed(40.dp), KuiTableWidth.Fixed(60.dp), available = 500))
        assertContentEquals(
            intArrayOf(100, 200, 200),
            widths(KuiTableWidth.Share(1f, 10.dp), KuiTableWidth.Share(2f, 10.dp), KuiTableWidth.Fixed(200.dp), available = 500),
        )
        // One is at its minimum, so the others get less.
        assertContentEquals(
            intArrayOf(150, 100, 50),
            widths(KuiTableWidth.Share(1f, 150.dp), KuiTableWidth.Share(2f, 10.dp), KuiTableWidth.Share(1f, 10.dp), available = 300),
        )
        assertContentEquals(intArrayOf(128, 128), widths(KuiTableWidth.Share(), KuiTableWidth.Share(), available = 100))
    }

    @Test
    fun cellsLineUpWithTheWidestOfTheirColumn() = runComposeUiTest {
        show(400.dp) {
            KuiTable(listOf(KuiTableColumn("A"), KuiTableColumn("B", KuiTableWidth.Share()), KuiTableColumn("C", align = Alignment.End))) {
                row { block("a1", 40.dp); block("b1", 10.dp); block("c1", 20.dp) }
                row { block("a2", 90.dp); block("b2", 10.dp); block("c2", 70.dp) }
            }
        }
        val left = bounds("around").left
        near(left + 12.dp, bounds("a1").left)
        near(left + 12.dp, bounds("a2").left)
        near(left + 114.dp + 12.dp, bounds("b1").left)
        near(bounds("b1").left, bounds("b2").left)
        // At the end of the column, which is the end of the table.
        near(left + 388.dp, bounds("c1").right)
        near(left + 388.dp, bounds("c2").right)
    }

    @Test
    fun columnsFollowTheirContentInTheSameFrame() = runComposeUiTest {
        var wide by mutableStateOf(false)
        show(400.dp) {
            KuiTable(listOf(KuiTableColumn("A"), KuiTableColumn("B", KuiTableWidth.Share()))) {
                row { block("a1", if (wide) 200.dp else 40.dp); block("b1", 10.dp) }
                row { block("a2", 40.dp); block("b2", 10.dp) }
            }
        }
        val before = bounds("b2").left
        mainClock.autoAdvance = false
        wide = true
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        // The width of the table is the same as before. The second row did not change itself.
        near(before + 160.dp, bounds("b2").left)
        near(before + 160.dp, bounds("b1").left)
    }

    @Test
    fun rowsAreAsHighAsTheirHighestCellAndCentered() = runComposeUiTest {
        show(300.dp) {
            KuiTable(listOf(KuiTableColumn("A"), KuiTableColumn("B"))) {
                row(modifier = Modifier.testTag("row")) { block("low", 40.dp, 10.dp); block("high", 40.dp, 84.dp) }
                row(modifier = Modifier.testTag("next")) { block("a", 40.dp); block("b", 40.dp) }
            }
        }
        near(100.dp, bounds("row").height)
        near(40.dp, bounds("next").height)
        near(bounds("row").top + 50.dp, (bounds("low").top + bounds("low").bottom) / 2)
    }

    @Test
    fun footerSpansColumns() = runComposeUiTest {
        show(300.dp) {
            KuiTable(listOf(KuiTableColumn("A"), KuiTableColumn("B"), KuiTableColumn("C", align = Alignment.End))) {
                row { block("a", 40.dp); block("b", 40.dp); block("c", 40.dp) }
                footer { cell("A total that needs the room of two columns", span = 2); block("sum", 30.dp) }
            }
        }
        near(bounds("c").right, bounds("sum").right)
        // It did not make the first column wider.
        assertTrue(bounds("b").left - bounds("a").left < 110.dp)
        onNodeWithText("A total that needs the room of two columns")
            .assert(SemanticsMatcher("spans two columns") { it.config[SemanticsProperties.CollectionItemInfo].columnSpan == 2 })
    }

    @Test
    fun narrowWindowScrollsSidewaysAndKeepsTheFirstColumn() = runComposeUiTest {
        val state = ScrollState(0)
        var pin by mutableStateOf(true)
        show(320.dp) {
            KuiTable(
                columns = listOf(KuiTableColumn("A"), KuiTableColumn("B"), KuiTableColumn("C")),
                pinFirstColumn = pin,
                horizontalState = state,
            ) {
                row(modifier = Modifier.testTag("row")) { block("a", 76.dp); block("b", 176.dp); block("c", 176.dp) }
                footer { block("total", 40.dp, span = 2); block("sum", 176.dp) }
            }
        }
        val left = bounds("around").left
        assertEquals(400, runOnIdle { state.maxValue } + 640 - 600)
        scroll(state, 1000f)
        near(left + 12.dp, bounds("a").left)
        near(left + 308.dp, bounds("c").right)
        // The label of the total stays in view as long as its columns do.
        near(left + 12.dp, bounds("total").left)
        // What is below the first column does not show through it.
        val line = onNodeWithTag("around").drawnColors()[60]
        assertTrue(line.subList(1, 98).all { it.isCloseTo(colors.background) })
        assertTrue(line[99].isCloseTo(colors.border), "${line[99]}")

        pin = false
        waitForIdle()
        near(left + 12.dp - 180.dp, bounds("a").left)
    }

    @Test
    fun firstColumnScrollsWhenItWouldFillTheWindow() = runComposeUiTest {
        val state = ScrollState(0)
        show(320.dp) {
            KuiTable(listOf(KuiTableColumn("A"), KuiTableColumn("B")), pinFirstColumn = true, horizontalState = state) {
                row { block("a", 240.dp); block("b", 240.dp) }
            }
        }
        scroll(state, 1000f)
        assertTrue(bounds("a").left < bounds("around").left)
    }

    @Test
    fun headerStaysOnTopWhileRowsScroll() = runComposeUiTest {
        val state = ScrollState(0)
        show(300.dp) {
            KuiTable(listOf(KuiTableColumn("Name")), Modifier.height(200.dp), verticalState = state) {
                for (i in 0 until 20) row { cell("Row $i") }
            }
        }
        val before = onNodeWithText("Name").boundsOnScreen()
        scroll(state, 10_000f)
        assertEquals(before, onNodeWithText("Name").boundsOnScreen())
        near(bounds("around").bottom, onNodeWithText("Row 19").boundsOnScreen().bottom, 12.dp)
        // Nothing of the rows below it can be seen.
        assertTrue(onNodeWithTag("around").drawnColors().subList(1, 38).all { row -> row.subList(100, 280).all { it.isCloseTo(colors.background) } })
    }

    @Test
    fun focusIsNotHiddenBelowHeaderOrFirstColumn() = runComposeUiTest {
        val vertical = ScrollState(0)
        val horizontal = ScrollState(0)
        show(320.dp) {
            KuiTable(
                columns = listOf(KuiTableColumn("A"), KuiTableColumn("B"), KuiTableColumn("C")),
                modifier = Modifier.height(160.dp),
                pinFirstColumn = true,
                verticalState = vertical,
                horizontalState = horizontal,
            ) {
                for (i in 0 until 10) {
                    row(onClick = {}, modifier = Modifier.testTag("row $i")) { block("a$i", 76.dp); block("b$i", 200.dp); block("c$i", 200.dp) }
                }
            }
        }
        scroll(vertical, 10_000f)
        scroll(horizontal, 10_000f)
        onNodeWithTag("row 9").focusFromKeyboard()
        waitForIdle()
        for (i in 8 downTo 3) {
            onNodeWithTag("row ${i + 1}").performKeyInput { pressKey(Key.DirectionUp) }
            onNodeWithTag("row $i").focusFromKeyboard()
            waitForIdle()
            val row = bounds("row $i")
            assertTrue(row.top >= bounds("around").top + 39.dp, "row $i at ${row.top} is below the header")
        }
        // It went up and down only.
        assertEquals(horizontal.maxValue, runOnIdle { horizontal.value })
    }

    @Test
    fun rowsCanBeClickedAndSelected() = runComposeUiTest {
        var selected by mutableStateOf<Int?>(null)
        show(300.dp) {
            KuiTable(listOf(KuiTableColumn("Name"), KuiTableColumn("Size"))) {
                for (i in 0..2) {
                    row(selected = selected == i, onClick = { selected = i }, enabled = i != 2, modifier = Modifier.testTag("$i")) {
                        cell("File $i")
                        cell("$i MB")
                    }
                }
            }
        }
        onNodeWithTag("1").assertTextEquals("File 1", "1 MB").performClick()
        onNodeWithTag("1").assertIsSelected()
        assertTrue(onNodeWithTag("1").drawnColors()[20][2].isCloseTo(colors.accent))
        onNodeWithTag("2").assertIsNotEnabled().performClick()
        assertEquals(1, selected)
        onNodeWithTag("0").focusFromKeyboard()
        waitForIdle()
        assertTrue(onNodeWithTag("0").drawnColors()[20][2].isCloseTo(colors.ring))
        onNodeWithTag("0").performKeyInput { pressKey(Key.Enter) }
        onNodeWithTag("0").assertIsSelected()
        onNodeWithTag("0").performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("1").assertIsFocused()
    }

    @Test
    fun screenReadersGetRowsAndColumns() = runComposeUiTest {
        show(300.dp) {
            KuiTable(
                columns = listOf(KuiTableColumn("Name"), KuiTableColumn("Actions", header = {})),
                modifier = Modifier.testTag("table").semantics { contentDescription = "Files" },
            ) {
                row { cell("Notes"); cell("None") }
                row(onClick = {}, modifier = Modifier.testTag("button")) { cell("Photo"); cell("Open") }
                footer { cell("2 files", span = 2) }
            }
        }
        val table = onNodeWithTag("table").fetchSemanticsNode().config
        assertEquals(4 to 2, table[SemanticsProperties.CollectionInfo].run { rowCount to columnCount })
        assertEquals(listOf("Files"), table[SemanticsProperties.ContentDescription])
        fun place(row: Int, column: Int, span: Int = 1) = SemanticsMatcher("is in row $row, column $column") {
            it.config[SemanticsProperties.CollectionItemInfo].run { rowIndex == row && columnIndex == column && columnSpan == span }
        }
        val heading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        fun cell(text: String) = onNode(SemanticsMatcher("cell with $text") { node ->
            SemanticsProperties.CollectionItemInfo in node.config && (
                node.children.any { child -> child.config.getOrElse(SemanticsProperties.Text) { emptyList() }.any { it.text == text } } ||
                    node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() } == listOf(text)
                )
        }, useUnmergedTree = true)
        cell("Name").assert(place(0, 0)).assert(heading)
        cell("Actions").assert(place(0, 1)).assert(heading)
        cell("Notes").assert(place(1, 0)).assertHasNoClickAction()
        cell("None").assert(place(1, 1))
        cell("2 files").assert(place(3, 0, 2))
        onNodeWithTag("button")
            .assert(place(2, 0, 2))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertTextEquals("Photo", "Open")
    }

    @Test
    fun stripesLinesAndHover() = runComposeUiTest {
        show(200.dp) {
            KuiTable(listOf(KuiTableColumn("A")), striped = true) {
                row(modifier = Modifier.testTag("0")) { block("a", 20.dp) }
                row(modifier = Modifier.testTag("1")) { block("b", 20.dp) }
                row(onClick = {}, modifier = Modifier.testTag("2")) { block("c", 20.dp) }
            }
        }
        fun color(tag: String, y: Int = 5) = onNodeWithTag(tag).drawnColors()[y][3]
        assertTrue(color("0").isCloseTo(colors.background))
        assertFalse(color("1").isCloseTo(colors.background))
        assertTrue(color("0", 39).isCloseTo(colors.border))
        assertFalse(color("2", 39).isCloseTo(colors.border))
        onNodeWithTag("2").performMouseInput { moveTo(center) }
        waitForIdle()
        assertFalse(color("2").isCloseTo(colors.background))
    }

    @Test
    fun rightToLeft() = runComposeUiTest {
        val state = ScrollState(0)
        show(320.dp, LayoutDirection.Rtl) {
            KuiTable(listOf(KuiTableColumn("A"), KuiTableColumn("B"), KuiTableColumn("C", align = Alignment.End)), pinFirstColumn = true, horizontalState = state) {
                row { block("a", 76.dp); block("b", 176.dp); block("c", 100.dp) }
            }
        }
        val around = bounds("around")
        near(around.right - 12.dp, bounds("a").right)
        scroll(state, 1000f)
        near(around.right - 12.dp, bounds("a").right)
        near(around.left + 12.dp, bounds("c").left)
    }

    @Test
    fun largeTextWraps() = runComposeUiTest {
        show(320.dp, fontScale = 2f) {
            KuiTable(listOf(KuiTableColumn("Name", KuiTableWidth.Share()), KuiTableColumn("Size", KuiTableWidth.Fixed(80.dp)))) {
                row(modifier = Modifier.testTag("row")) { cell("A long name that needs several lines at this size"); cell("12 MB") }
            }
        }
        val text = onNodeWithText("A long name that needs several lines at this size", useUnmergedTree = true).boundsOnScreen()
        val row = bounds("row")
        assertTrue(text.top >= row.top + 7.dp && text.bottom <= row.bottom - 7.dp)
        assertTrue(text.height > 100.dp)
        assertTrue(text.right <= bounds("around").left + 240.dp)
    }

    @Test
    fun emptyAndSingleColumn() = runComposeUiTest {
        show(300.dp) {
            Column {
                KuiTable(listOf(KuiTableColumn("Name"), KuiTableColumn("Size"))) {
                    row { cell("Nothing here yet", span = 2) }
                }
                KuiTable(listOf(KuiTableColumn("Only")), Modifier.testTag("empty")) {}
            }
        }
        onNodeWithText("Nothing here yet").assertExists()
        near(40.dp, bounds("empty").height)
    }
}
