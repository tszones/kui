package dev.kui.components.datatable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.boundsOnScreen
import dev.kui.components.button.KuiButton
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalTestApi::class)
class KuiDataTableTest {
    private val colors = KuiThemeDefaults.lightColors
    private lateinit var scope: CoroutineScope
    private val state = KuiDataTableState()

    /** Row 7 has "a7" in column a, "b7" in column b, and so on. */
    private fun columns(count: Int, width: Dp = 100.dp): List<KuiDataTableColumn<Int>> = List(count) { i ->
        val name = ('a' + i).toString()
        KuiDataTableColumn(name, name.uppercase(), width, sortable = i < 2, align = if (i == 1) Alignment.End else Alignment.Start) { "$name$it" }
    }

    private fun ComposeUiTest.show(direction: LayoutDirection = LayoutDirection.Ltr, content: @Composable () -> Unit) {
        setContent {
            scope = rememberCoroutineScope()
            CompositionLocalProvider(LocalDensity provides Density(2f), LocalLayoutDirection provides direction) {
                KuiTheme(appearance = KuiAppearance.Light, motion = KuiMotion(0, 0), content = content)
            }
        }
        waitForIdle()
    }

    /** 300dp wide, with room for the header and six rows of 40dp. */
    private val size = Modifier.testTag("table").size(300.dp, 280.dp)

    private fun ComposeUiTest.table() = onNodeWithTag("table")
    private fun ComposeUiTest.press(key: Key, times: Int = 1) {
        repeat(times) { table().performKeyInput { pressKey(key) } }
        waitForIdle()
    }

    private fun ComposeUiTest.active() = table().fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
    private fun ComposeUiTest.isShown(text: String) = onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

    private fun near(expected: Dp, actual: Dp, message: String = "") =
        assertTrue(abs((expected - actual).value) <= 1f, "$message expected $expected, was $actual")

    @Test
    fun onlyRowsAndColumnsOnTheScreenExist() = runComposeUiTest {
        val drawn = mutableSetOf<Pair<Int, Int>>()
        val columns = List(20) { i ->
            KuiDataTableColumn<Int>("$i", "Column $i", 100.dp, cell = { row -> SideEffect { drawn += row to i } }) { "$i/$it" }
        }
        show { KuiDataTable(List(10_000) { it }, columns, { it }, size, state) }
        assertTrue(drawn.maxOf { it.first } < 12, "row ${drawn.maxOf { it.first }}")
        assertTrue(drawn.maxOf { it.second } < 5, "column ${drawn.maxOf { it.second }}")
        runOnIdle { scope.launch { state.scrollToRow(9_000) } }
        waitForIdle()
        assertTrue(9_000 to 0 in drawn)
        assertTrue(drawn.size < 200, "${drawn.size} cells")
        assertEquals(9_000, runOnIdle { state.firstVisibleRow })
    }

    @Test
    fun headerStaysAndRowsLineUpWithIt() = runComposeUiTest {
        show { KuiDataTable(List(100) { it }, columns(3), { it }, size, state) }
        val header = onNodeWithText("B").boundsOnScreen()
        near(onNodeWithText("b0").boundsOnScreen().right, header.right)
        runOnIdle { scope.launch { state.scrollToRow(50) } }
        waitForIdle()
        assertEquals(header, onNodeWithText("B").boundsOnScreen())
        // Below the header, not under it.
        val below = onNodeWithText("a50").boundsOnScreen().top - (table().boundsOnScreen().top + 40.dp)
        assertTrue(below in 0.dp..4.dp, "$below below the header")
    }

    @Test
    fun columnsFillTheTableUntilSomeoneDragsOne() = runComposeUiTest {
        show { KuiDataTable(List(3) { it }, columns(2), { it }, size, state) }
        val left = table().boundsOnScreen().left
        near(left + 150.dp, onNodeWithText("A").boundsOnScreen().right)
        table().performMouseInput {
            moveTo(Offset(298f, 40f))
            press()
            moveBy(Offset(-80f, 0f))
        }
        waitForIdle()
        near(left + 110.dp, onNodeWithText("A").boundsOnScreen().right)
        // Not further than its minimum, and back under the pointer.
        table().performMouseInput { moveBy(Offset(-200f, 0f)) }
        waitForIdle()
        near(left + 56.dp, onNodeWithText("A").boundsOnScreen().right)
        table().performMouseInput { moveBy(Offset(280f, 0f)); release() }
        waitForIdle()
        near(left + 150.dp, onNodeWithText("A").boundsOnScreen().right)
        assertEquals(mapOf("a" to 150.dp, "b" to 150.dp), runOnIdle { state.widths.toMap() })
        // Twice on the end brings back the width it had at first.
        table().performMouseInput { press(); release(); press(); release() }
        waitForIdle()
        assertEquals(100.dp, runOnIdle { state.widths["a"] })
    }

    @Test
    fun draggingAnEndDoesNotSort() = runComposeUiTest {
        var asked = 0
        show { KuiDataTable(List(3) { it }, columns(2), { it }, size, state, onSortChange = { asked++ }) }
        table().performMouseInput { moveTo(Offset(298f, 40f)); press(); moveBy(Offset(40f, 0f)); release() }
        waitForIdle()
        assertEquals(0, asked)
    }

    @Test
    fun aClickOnTheHeaderAsksForTheNextOrder() = runComposeUiTest {
        var sort by mutableStateOf<KuiDataTableSort?>(null)
        show { KuiDataTable(List(3) { it }, columns(3), { it }, size, state, sort = sort, onSortChange = { sort = it }) }
        fun click(x: Float) {
            table().performMouseInput { moveTo(Offset(x, 40f)); press(); release() }
            waitForIdle()
        }
        click(50f)
        assertEquals(KuiDataTableSort("a"), sort)
        assertState("A", "Sorted ascending")
        click(50f)
        assertEquals(KuiDataTableSort("a", descending = true), sort)
        assertState("A", "Sorted descending")
        click(250f)
        assertEquals(KuiDataTableSort("b"), sort)
        assertState("A", null)
        click(250f)
        click(250f)
        assertNull(sort)
        // Not sortable.
        click(450f)
        assertNull(sort)
    }

    private fun ComposeUiTest.assertState(title: String, expected: String?) =
        assertEquals(expected, onNodeWithText(title).fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))

    @Test
    fun arrowKeysMoveFromCellToCell() = runComposeUiTest {
        show { KuiDataTable(List(100) { it }, columns(5), { it }, size, state) }
        table().focusFromKeyboard()
        waitForIdle()
        assertEquals("A: a0", active())
        press(Key.DirectionDown)
        press(Key.DirectionRight, 2)
        assertEquals("C: c1", active())
        press(Key.MoveEnd)
        assertEquals("E: e1", active())
        near(table().boundsOnScreen().right, onNodeWithText("e1").boundsOnScreen().right)
        press(Key.DirectionRight)
        assertEquals("E: e1", active())
        press(Key.MoveHome)
        assertEquals("A: a1", active())
        assertEquals(0, runOnIdle { state.horizontal.value })
        press(Key.DirectionUp, 2)
        assertEquals("A", active())
        press(Key.DirectionUp)
        assertEquals("A", active())
        table().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.MoveEnd) } }
        waitForIdle()
        assertEquals("E: e99", active())
        table().performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.MoveHome) } }
        waitForIdle()
        assertEquals("A: a0", active())
    }

    @Test
    fun theActiveCellIsNeverCovered() = runComposeUiTest {
        show { KuiDataTable(List(100) { it }, columns(8), { it }, size, state, pinFirstColumn = true) }
        table().focusFromKeyboard()
        val area = table().boundsOnScreen()
        fun check(step: String) {
            val text = active()!!.substringAfter(": ")
            val cell = onNodeWithText(text).boundsOnScreen()
            assertTrue(cell.top >= area.top + 39.dp && cell.bottom <= area.bottom - 11.dp, "$step: $text at $cell in $area")
            val start = if (text.startsWith("a")) area.left else area.left + 100.dp
            assertTrue(cell.left >= start - 1.dp && cell.right <= area.right + 1.dp, "$step: $text at $cell in $area")
        }
        repeat(12) { press(Key.DirectionDown); check("down $it") }
        repeat(9) { press(Key.DirectionUp); check("up $it") }
        repeat(7) { press(Key.DirectionRight); check("right $it") }
        repeat(6) { press(Key.DirectionLeft); check("left $it") }
        press(Key.PageDown)
        check("page down")
        press(Key.PageDown)
        check("second page down")
        press(Key.PageUp)
        check("page up")
    }

    @Test
    fun aKeyThatRepeatsQuicklyLosesNothing() = runComposeUiTest {
        show { KuiDataTable(List(1000) { it }, columns(3), { it }, size, state) }
        table().focusFromKeyboard()
        waitForIdle()
        table().performKeyInput { repeat(200) { keyDown(Key.DirectionDown); keyUp(Key.DirectionDown) } }
        waitForIdle()
        assertEquals("A: a200", active())
        assertTrue(isShown("a200"))
    }

    @Test
    fun enterAndClickOpenARow() = runComposeUiTest {
        val opened = mutableListOf<Int>()
        show { KuiDataTable(List(100) { it }, columns(3), { it }, size, state, onOpen = { opened += it }) }
        table().focusFromKeyboard()
        press(Key.DirectionDown, 3)
        press(Key.Enter)
        assertEquals(listOf(3), opened)
        table().performMouseInput { moveTo(Offset(250f, 40f + 80f + 80f)); press(); release() }
        waitForIdle()
        assertEquals(listOf(3, 1), opened)
        // The arrow keys go on from there.
        press(Key.DirectionDown)
        assertEquals("B: b2", active())
    }

    @Test
    fun theHeaderWorksWithKeysToo() = runComposeUiTest {
        var sort by mutableStateOf<KuiDataTableSort?>(null)
        show { KuiDataTable(List(3) { it }, columns(3), { it }, size, state, sort = sort, onSortChange = { sort = it }) }
        table().focusFromKeyboard()
        press(Key.DirectionUp)
        press(Key.Enter)
        assertEquals(KuiDataTableSort("a"), sort)
        press(Key.Spacebar)
        assertEquals(KuiDataTableSort("a", descending = true), sort)
        table().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.DirectionRight) } }
        waitForIdle()
        assertEquals(116.dp, runOnIdle { state.widths["a"] })
        assertEquals("A", active())
    }

    @Test
    fun theWholeTableIsOneTabStop() = runComposeUiTest {
        show {
            Column {
                KuiButton({}, Modifier.testTag("before")) {}
                KuiDataTable(List(100) { it }, columns(3), { it }, size, state, onSortChange = {}, onOpen = {})
                KuiButton({}, Modifier.testTag("after")) {}
            }
        }
        onNodeWithTag("before").focusFromKeyboard()
        onNodeWithTag("before").performKeyInput { pressKey(Key.Tab) }
        table().assertIsFocused()
        assertEquals("A: a0", active())
        table().performKeyInput { pressKey(Key.Tab) }
        onNodeWithTag("after").assertIsFocused()
        assertNull(active())
    }

    @Test
    fun theRingShowsForKeysAndNotAfterAClick() = runComposeUiTest {
        show { KuiDataTable(List(10) { it }, columns(3), { it }, size, state) }
        // The middle of the first row, at the left edge of the first cell.
        fun ring() = table().drawnColors()[60][2].isCloseTo(colors.ring)
        assertFalse(ring())
        table().focusFromKeyboard()
        waitForIdle()
        assertTrue(ring())
        table().performMouseInput { moveTo(Offset(20f, 120f)); press(); release() }
        waitForIdle()
        assertFalse(ring())
        press(Key.DirectionRight)
        press(Key.DirectionLeft)
        assertTrue(ring())
    }

    @Test
    fun fewerRowsKeepTheActiveCellInside() = runComposeUiTest {
        var rows by mutableStateOf(List(50) { it })
        show { KuiDataTable(rows, columns(3), { it }, size, state) }
        table().focusFromKeyboard()
        press(Key.DirectionDown, 30)
        rows = listOf(4, 5)
        waitForIdle()
        assertEquals("A: a5", active())
        rows = emptyList()
        waitForIdle()
        assertEquals("A", active())
        press(Key.DirectionDown)
        assertEquals("A", active())
        press(Key.Enter)
    }

    @Test
    fun screenReadersGetRowsAndColumns() = runComposeUiTest {
        var opened = -1
        show { KuiDataTable(List(100) { it }, columns(3), { it }, size, state, onSortChange = {}, onOpen = { opened = it }) }
        val list = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.CollectionInfo)).fetchSemanticsNode()
        assertEquals(101 to 3, list.config[SemanticsProperties.CollectionInfo].run { rowCount to columnCount })
        fun place(row: Int, column: Int) = SemanticsMatcher("row $row, column $column") {
            it.config[SemanticsProperties.CollectionItemInfo].run { rowIndex == row && columnIndex == column }
        }
        onNodeWithText("B").assert(place(0, 1)).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithText("c2").assert(place(3, 2))
        onNodeWithText("c2").fetchSemanticsNode().config[SemanticsActions.OnClick].action!!.invoke()
        assertEquals(2, opened)
    }

    @Test
    fun rightToLeft() = runComposeUiTest {
        show(LayoutDirection.Rtl) { KuiDataTable(List(50) { it }, columns(5), { it }, size, state, pinFirstColumn = true) }
        val area = table().boundsOnScreen()
        near(area.right, onNodeWithText("a0").boundsOnScreen().right)
        table().focusFromKeyboard()
        press(Key.DirectionLeft)
        assertEquals("B: b0", active())
        press(Key.MoveEnd)
        near(area.left, onNodeWithText("e0").boundsOnScreen().left)
        near(area.right, onNodeWithText("a0").boundsOnScreen().right)
        press(Key.MoveHome)
        // The end of the first column is on its left.
        table().performMouseInput { moveTo(Offset(402f, 40f)); press(); moveBy(Offset(-40f, 0f)); release() }
        waitForIdle()
        assertEquals(120.dp, runOnIdle { state.widths["a"] })
    }

    @Test
    fun sortingShowsWhatIsHereNow() = runComposeUiTest {
        var sort by mutableStateOf<KuiDataTableSort?>(null)
        val rows = List(100) { it }
        show { KuiDataTable(if (sort == null) rows else rows.reversed(), columns(3), { it }, size, state, sort = sort) }
        runOnIdle { scope.launch { state.scrollToRow(20) } }
        waitForIdle()
        sort = KuiDataTableSort("a", descending = true)
        waitForIdle()
        // The list would otherwise follow row 20 to its new place.
        assertEquals(20, runOnIdle { state.firstVisibleRow })
        assertTrue(isShown("a79"))
    }

    @Test
    fun checkboxesSelectRows() = runComposeUiTest {
        var selected by mutableStateOf(emptySet<Int>())
        val opened = mutableListOf<Int>()
        show { KuiDataTable(List(100) { it }, columns(3), { it }, size, state, onOpen = { opened += it }, selected = selected, onSelectedChange = { selected = it }) }
        fun click(y: Float, shift: Boolean = false) {
            if (shift) table().performKeyInput { keyDown(Key.ShiftLeft) }
            table().performMouseInput { moveTo(Offset(40f, y)); press(); release() }
            if (shift) table().performKeyInput { keyUp(Key.ShiftLeft) }
            waitForIdle()
        }
        val all = onNodeWithContentDescription("Select all rows")
        all.assertIsOff()
        click(120f)
        assertEquals(setOf(0), selected)
        onNodeWithContentDescription("Select row: a0").assertIsOn()
        assertEquals(ToggleableState.Indeterminate, all.fetchSemanticsNode().config[SemanticsProperties.ToggleableState])
        // All rows in between.
        click(120f + 3 * 80f, shift = true)
        assertEquals(setOf(0, 1, 2, 3), selected)
        click(200f)
        assertEquals(setOf(0, 2, 3), selected)
        assertEquals(emptyList(), opened)
        // In the header: first all, then none.
        click(40f)
        assertEquals(100, selected.size)
        all.assertIsOn()
        click(40f)
        assertEquals(emptySet(), selected)
        // The way that accessibility services take.
        onNodeWithContentDescription("Select row: a1").performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertEquals(setOf(1), selected)
    }

    @Test
    fun rowsThatAreFilteredOutStaySelected() = runComposeUiTest {
        var selected by mutableStateOf(setOf(1, 50))
        show { KuiDataTable(List(3) { it }, columns(3), { it }, size, state, selected = selected, onSelectedChange = { selected = it }) }
        val all = onNodeWithContentDescription("Select all rows")
        all.performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertEquals(setOf(0, 1, 2, 50), selected)
        all.assertIsOn()
        all.performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertEquals(setOf(50), selected)
        all.assertIsOff()
    }

    @Test
    @Suppress("DEPRECATION")
    fun keysSelectAndCopy() = runComposeUiTest {
        var selected by mutableStateOf(emptySet<Int>())
        // Not the one of the system: a machine without a screen has none, and on others it belongs to someone.
        val clipboard = object : ClipboardManager {
            var copied: AnnotatedString? = null
            override fun getText() = copied
            override fun setText(annotatedString: AnnotatedString) {
                copied = annotatedString
            }
        }
        show {
            CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                KuiDataTable(List(10) { it }, columns(3), { it }, size, state, selected = selected, onSelectedChange = { selected = it })
            }
        }
        table().focusFromKeyboard()
        waitForIdle()
        fun withKey(modifier: Key, key: Key) {
            table().performKeyInput { withKeyDown(modifier) { pressKey(key) } }
            waitForIdle()
        }
        assertEquals("Select row: a0", active())
        press(Key.DirectionRight)
        press(Key.Spacebar)
        assertEquals("A: a0, Selected", active())
        press(Key.DirectionDown, 2)
        withKey(Key.ShiftLeft, Key.Spacebar)
        assertEquals(setOf(0, 1, 2), selected)
        withKey(Key.CtrlLeft, Key.C)
        assertEquals("a0\tb0\tc0\na1\tb1\tc1\na2\tb2\tc2", clipboard.copied?.text)
        withKey(Key.CtrlLeft, Key.A)
        assertEquals(10, selected.size)
        selected = emptySet()
        waitForIdle()
        // Without a selection, the row of the arrow keys.
        withKey(Key.CtrlLeft, Key.C)
        assertEquals("a2\tb2\tc2", clipboard.copied?.text)
    }

    @Test
    fun copiedTextSurvivesTabsAndLineBreaks() {
        val columns = listOf(KuiDataTableColumn<String>("a", "A") { it }, KuiDataTableColumn<String>("b", "B") { "end" })
        assertEquals(
            "\"two\nlines\"\tend\n\"a\ttab\"\tend\n\"5\"\" screen\"\tend\nplain, with a comma\tend",
            kuiDataTableText(listOf("two\nlines", "a\ttab", "5\" screen", "plain, with a comma"), columns),
        )
    }

    @Test
    fun checkboxesStayBesideThePinnedColumn() = runComposeUiTest {
        show {
            KuiDataTable(List(10) { it }, columns(8), { it }, size, state, selected = emptySet(), onSelectedChange = {}, pinFirstColumn = true)
        }
        runOnIdle { scope.launch { state.horizontal.scrollTo(400) } }
        waitForIdle()
        val left = table().boundsOnScreen().left
        near(left, onNodeWithContentDescription("Select row: a0").boundsOnScreen().left)
        near(left + 40.dp, onNodeWithText("a0").boundsOnScreen().left)
    }

    @Test
    fun checkboxesDoNotGrowWithTheTable() = runComposeUiTest {
        show { KuiDataTable(List(3) { it }, columns(2), { it }, size, state, selected = emptySet(), onSelectedChange = {}) }
        val left = table().boundsOnScreen().left
        near(left + 40.dp, onNodeWithText("A").boundsOnScreen().left)
        near(left + 170.dp, onNodeWithText("A").boundsOnScreen().right)
        table().performMouseInput { moveTo(Offset(338f, 40f)); press(); moveBy(Offset(20f, 0f)); release() }
        waitForIdle()
        // Only the columns of the caller are in there.
        assertEquals(mapOf("a" to 140.dp, "b" to 130.dp), runOnIdle { state.widths.toMap() })
    }

    @Test
    fun saysWhatItWaitsFor() = runComposeUiTest {
        var rows by mutableStateOf(emptyList<Int>())
        var loading by mutableStateOf(true)
        var failed by mutableStateOf(false)
        show {
            KuiDataTable(
                rows, columns(3), { it }, size, state,
                loading = loading,
                empty = { BasicText("Nothing here") },
                error = if (failed) ({ BasicText("No connection") }) else null,
            )
        }
        onNodeWithContentDescription("Loading rows").assertExists()
        assertFalse(isShown("Nothing here"))
        loading = false
        waitForIdle()
        onNodeWithContentDescription("Loading rows").assertDoesNotExist()
        assertTrue(isShown("Nothing here"))
        // In the middle of the space below the header.
        val message = onNodeWithText("Nothing here").boundsOnScreen()
        near(table().boundsOnScreen().left + 150.dp, (message.left + message.right) / 2)
        near(table().boundsOnScreen().top + 160.dp, (message.top + message.bottom) / 2)
        rows = List(5) { it }
        loading = true
        waitForIdle()
        // Older rows stay while new ones are on their way.
        assertTrue(isShown("a0"))
        assertFalse(isShown("Nothing here"))
        onNodeWithContentDescription("Loading rows").assertExists()
        loading = false
        failed = true
        waitForIdle()
        assertTrue(isShown("No connection"))
        assertFalse(isShown("a0"))
    }

    @Test
    fun pagesHaveAFirstAndALastOne() = runComposeUiTest {
        var page by mutableStateOf(0)
        show { KuiDataTablePagination(page, 3, { page = it }) }
        fun go(name: String) {
            onNodeWithContentDescription(name).performClick()
            waitForIdle()
        }
        onNodeWithContentDescription("Previous page").assertIsNotEnabled()
        onNodeWithContentDescription("First page").assertIsNotEnabled()
        go("Next page")
        onNodeWithText("Page 2 of 3").assertExists()
        go("Last page")
        assertEquals(2, page)
        onNodeWithContentDescription("Next page").assertIsNotEnabled()
        go("Previous page")
        assertEquals(1, page)
        go("First page")
        assertEquals(0, page)
        page = 0
    }

    @Test
    fun narrowAndLargeText() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(2f, fontScale = 2f)) {
                KuiTheme(motion = KuiMotion(0, 0)) {
                    Box(Modifier.width(320.dp).height(300.dp)) {
                        KuiDataTable(
                            rows = List(20) { it },
                            columns = listOf(KuiDataTableColumn("name", "A long title for a narrow column", sortable = true) { "A value that is too long $it" }),
                            rowKey = { it },
                            modifier = Modifier.testTag("table"),
                            onSortChange = {},
                        )
                    }
                }
            }
        }
        val text = onNodeWithText("A value that is too long 0").boundsOnScreen()
        near(320.dp, text.width)
        assertTrue(text.height >= 40.dp)
        near(onNodeWithText("A value that is too long 1").boundsOnScreen().top, text.bottom + 0.dp)
    }
}
