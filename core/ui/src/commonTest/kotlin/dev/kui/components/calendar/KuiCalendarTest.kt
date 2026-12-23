package dev.kui.components.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import dev.kui.TestWindow
import dev.kui.drawnColors
import dev.kui.focusFromKeyboard
import dev.kui.isCloseTo
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.KuiThemeDefaults
import dev.kui.theme.LocalKuiTypography
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class KuiCalendarTest {

    private val today = KuiDate(2026, 12, 23)
    private val locale = KuiDateLocale()

    private var picked: KuiDate? by mutableStateOf(null)
    private var days: Set<KuiDate> by mutableStateOf(emptySet())
    private var range: KuiDateRange? by mutableStateOf(null)

    private fun ComposeUiTest.set(
        width: Dp = 600.dp,
        fontScale: Float = 1f,
        direction: LayoutDirection = LayoutDirection.Ltr,
        sizes: KuiControlSizes = KuiControlSizes.Default,
        content: @Composable () -> Unit,
    ) = setContent {
        TestWindow(fontScale, direction) {
            KuiTheme(KuiAppearance.Light, motion = KuiMotion(0, 0), controlSizes = sizes) {
                Column(Modifier.requiredWidth(width).background(KuiThemeDefaults.lightColors.background).padding(8.dp)) { content() }
            }
        }
    }

    @Composable
    private fun Single(
        modifier: Modifier = Modifier,
        min: KuiDate = KuiDate.Min,
        max: KuiDate = KuiDate.Max,
        isDateEnabled: (KuiDate) -> Boolean = { true },
        months: Int = 1,
        enabled: Boolean = true,
        locale: KuiDateLocale = this.locale,
        today: KuiDate = this.today,
    ) = KuiCalendar(picked, { picked = it }, today, modifier.testTag("calendar"), min = min, max = max, isDateEnabled = isDateEnabled, months = months, enabled = enabled, locale = locale)

    private fun ComposeUiTest.day(date: KuiDate) = onNodeWithContentDescription(locale.format(date))

    private fun ComposeUiTest.day(day: Int, month: Int = 12, year: Int = 2026) = day(KuiDate(year, month, day))

    private fun ComposeUiTest.grid(title: String = "December 2026") = onNodeWithContentDescription(title)

    private fun ComposeUiTest.press(a: Key, b: Key? = null, c: Key? = null, d: Key? = null, e: Key? = null, f: Key? = null, g: Key? = null, shift: Boolean = false) {
        for (key in listOfNotNull(a, b, c, d, e, f, g)) {
            onNode(isFocused()).performKeyInput { if (shift) withKeyDown(Key.ShiftLeft) { pressKey(key) } else pressKey(key) }
            waitForIdle()
        }
    }

    private fun SemanticsNodeInteraction.says(): String? = fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)

    /** Where the arrow keys are. */
    private fun ComposeUiTest.reached(): String? = onNode(isFocused()).says()

    @Test
    fun picksADay() = runComposeUiTest {
        set { Single() }
        onNodeWithText("December 2026").assertExists()
        day(5).assertIsNotSelected().performClick()
        assertEquals(KuiDate(2026, 12, 5), picked)
        day(5).assertIsSelected()
        day(6).performClick()
        day(5).assertIsNotSelected()
        assertEquals("Today", day(23).says())
        assertNull(day(22).says())
    }

    @Test
    fun arrowKeys() = runComposeUiTest {
        set { Single() }
        grid().focusFromKeyboard()
        fun expect(date: KuiDate) = assertEquals(locale.format(date) + if (date == today) ", Today" else "", reached())
        expect(today)
        press(Key.DirectionRight); expect(KuiDate(2026, 12, 24))
        press(Key.DirectionLeft, Key.DirectionLeft); expect(KuiDate(2026, 12, 22))
        press(Key.DirectionUp); expect(KuiDate(2026, 12, 15))
        press(Key.DirectionDown); expect(KuiDate(2026, 12, 22))
        press(Key.MoveHome); expect(KuiDate(2026, 12, 20))
        press(Key.MoveEnd); expect(KuiDate(2026, 12, 26))
        press(Key.DirectionDown); expect(KuiDate(2027, 1, 2))
        onNodeWithText("January 2027").assertExists()
        press(Key.PageUp); expect(KuiDate(2026, 12, 2))
        press(Key.PageDown, Key.PageDown); expect(KuiDate(2027, 2, 2))
        press(Key.PageUp, shift = true); expect(KuiDate(2026, 2, 2))
        press(Key.PageDown, shift = true); expect(KuiDate(2027, 2, 2))
        assertNull(picked)
        press(Key.Enter)
        assertEquals(KuiDate(2027, 2, 2), picked)
        press(Key.DirectionRight, Key.Spacebar)
        assertEquals(KuiDate(2027, 2, 3), picked)
    }

    /** All of them before the next frame, as on a slow computer. */
    private fun ComposeUiTest.pressAtOnce(keys: List<Key>) {
        onNode(isFocused()).performKeyInput {
            for (key in keys) {
                keyDown(key)
                keyUp(key)
            }
        }
        waitForIdle()
    }

    @Test
    fun keysCanBeFasterThanFrames() = runComposeUiTest {
        set { Single() }
        grid().focusFromKeyboard()
        pressAtOnce(listOf(Key.DirectionRight, Key.DirectionDown, Key.Enter))
        assertEquals(KuiDate(2026, 12, 31), picked)
        pressAtOnce(listOf(Key.PageDown, Key.PageDown, Key.PageUp, Key.DirectionLeft, Key.Enter))
        assertEquals(KuiDate(2027, 1, 27), picked)
        onNodeWithText("January 2027").performClick()
        pressAtOnce(listOf(Key.PageDown, Key.DirectionDown, Key.Enter))
        waitForIdle()
        onNodeWithText("April 2028").performClick()
        onNodeWithText("2028").performClick()
        pressAtOnce(listOf(Key.PageUp, Key.DirectionRight, Key.Enter))
        waitForIdle()
        onNodeWithText("2017").assertExists()
    }

    @Test
    fun clicksCanBeFasterThanFrames() = runComposeUiTest {
        val ranges = mutableListOf<KuiDateRange>()
        set { KuiRangeCalendar(range, { range = it; ranges += it }, today) }
        grid().focusFromKeyboard()
        pressAtOnce(listOf(Key.Enter, Key.DirectionRight, Key.Enter))
        assertEquals(KuiDateRange(today, today.plusDays(1)), range)
        pressAtOnce(listOf(Key.Enter, Key.Enter, Key.Enter, Key.Enter))
        assertEquals(KuiDateRange(today.plusDays(1), today.plusDays(1)), range)
        assertEquals(3, ranges.size)
    }

    @Test
    fun arrowKeysInRightToLeft() = runComposeUiTest {
        set(direction = LayoutDirection.Rtl) { Single() }
        val first = day(20).getUnclippedBoundsInRoot()
        val second = day(21).getUnclippedBoundsInRoot()
        assertTrue(second.left < first.left, "the week does not run to the left")
        grid().focusFromKeyboard()
        press(Key.DirectionLeft)
        assertEquals(locale.format(KuiDate(2026, 12, 24)), reached())
        press(Key.MoveHome)
        assertEquals(locale.format(KuiDate(2026, 12, 20)), reached())
        // The arrow that goes back is on the right.
        val previous = onNodeWithContentDescription("Previous month").getUnclippedBoundsInRoot()
        assertTrue(previous.left > onNodeWithContentDescription("Next month").getUnclippedBoundsInRoot().left)
    }

    @Test
    fun everyFirstDayOfTheWeek() = runComposeUiTest {
        var first by mutableStateOf(KuiWeekday.Monday)
        set { Single(locale = locale.copy(firstDayOfWeek = first)) }
        for (weekday in KuiWeekday.entries) {
            first = weekday
            waitForIdle()
            val left = grid().getUnclippedBoundsInRoot().left
            // 1 December 2026 is a Tuesday.
            val column = (KuiWeekday.Tuesday.ordinal - weekday.ordinal).mod(7)
            assertNear(left + 36.dp * column, day(1).getUnclippedBoundsInRoot().left, "$weekday")
            val title = locale.weekdayTitles[weekday.ordinal]
            assertTrue(onNodeWithTag("calendar").getUnclippedBoundsInRoot().left <= left, title)
        }
    }

    @Test
    fun everyMonthIsEquallyHigh() = runComposeUiTest {
        val state = KuiCalendarState(KuiMonth(2026, 2))
        set {
            KuiCalendar(null, {}, today, Modifier.testTag("calendar"), state)
        }
        // February 2026 has four weeks, August 2026 six.
        val height = onNodeWithTag("calendar").getUnclippedBoundsInRoot().height
        for (month in 1..12) {
            state.month = KuiMonth(2026, month)
            waitForIdle()
            assertEquals(height, onNodeWithTag("calendar").getUnclippedBoundsInRoot().height, "month $month")
        }
        onNodeWithText("December 2026").performClick()
        assertNear(height, onNodeWithTag("calendar").getUnclippedBoundsInRoot().height, "months")
        onNodeWithText("2026").performClick()
        assertNear(height, onNodeWithTag("calendar").getUnclippedBoundsInRoot().height, "years")
    }

    @Test
    fun daysThatCannotBePicked() = runComposeUiTest {
        set {
            Single(
                min = KuiDate(2026, 12, 10),
                max = KuiDate(2027, 1, 10),
                isDateEnabled = { it.weekday != KuiWeekday.Saturday && it.weekday != KuiWeekday.Sunday },
            )
        }
        for (day in listOf(9, 12, 13)) day(day).assertIsNotEnabled()
        day(10).assertIsEnabled()
        onNodeWithContentDescription("Previous month").assertIsNotEnabled()
        onNodeWithContentDescription("Next month").assertIsEnabled().performClick()
        onNodeWithContentDescription("Next month").assertIsNotEnabled()
        day(11, 1, 2027).assertIsNotEnabled()

        // The keys reach a weekend, so that a screen reader says that it is off, but do not pick it.
        onNodeWithContentDescription("Previous month").performClick()
        grid().focusFromKeyboard()
        press(Key.MoveHome, Key.Enter)
        assertNull(picked)
        // And they stop at the first day.
        press(Key.PageUp)
        assertEquals(locale.format(KuiDate(2026, 12, 10)), reached())
        press(Key.DirectionLeft, Key.Enter)
        assertEquals(KuiDate(2026, 12, 10), picked)
        press(Key.PageDown, Key.PageDown)
        assertEquals(locale.format(KuiDate(2027, 1, 10)), reached())
    }

    @Test
    fun aCalendarThatIsOff() = runComposeUiTest {
        set { Single(enabled = false) }
        day(5).assertIsNotEnabled()
        onNodeWithContentDescription("Next month").assertIsNotEnabled()
    }

    @Test
    fun theFirstAndTheLastMonth() = runComposeUiTest {
        var date by mutableStateOf(KuiDate(1, 1, 5))
        val state = KuiCalendarState(date.yearMonth)
        set { KuiCalendar(date, { date = it }, today, state = state) }
        onNodeWithText("January 0001").assertExists()
        onNodeWithContentDescription("Previous month").assertIsNotEnabled()
        onNodeWithContentDescription("January 0001").focusFromKeyboard()
        press(Key.PageUp, Key.DirectionUp, Key.Enter)
        assertEquals(KuiDate.Min, date)
        state.month = KuiMonth.Max
        waitForIdle()
        onNodeWithContentDescription("Next month").assertIsNotEnabled()
        press(Key.PageDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.DirectionDown, Key.Enter)
        assertEquals(KuiDate.Max, date)
    }

    @Test
    fun aDayOfTheNextMonth() = runComposeUiTest {
        set { Single() }
        // 2 January is in the last week of December, 4 columns after 29 December.
        val box = onNodeWithTag("calendar").getUnclippedBoundsInRoot()
        val target = day(30).getUnclippedBoundsInRoot()
        onNodeWithTag("calendar").performMouseInput {
            val x = (target.left - box.left + 36.dp * 3 + 18.dp).toPx()
            click(Offset(x, (target.top - box.top + 18.dp).toPx()))
        }
        assertEquals(KuiDate(2027, 1, 2), picked)
        onNodeWithText("January 2027").assertExists()
    }

    @Test
    fun choosingAYearAndAMonth() = runComposeUiTest {
        set { Single(min = KuiDate(2020, 3, 1)) }
        onNodeWithText("December 2026").performClick()
        onNodeWithContentDescription("December 2026").assertIsSelected()
        onNodeWithContentDescription("Previous year").performClick()
        onNodeWithText("2025").performClick()
        onNodeWithText("2017 – 2028").assertExists()
        onNodeWithContentDescription("Previous years").assertIsNotEnabled()
        onNodeWithContentDescription("2019").assertIsNotEnabled()
        onNodeWithContentDescription("2020").performClick()
        onNodeWithContentDescription("February 2020").assertIsNotEnabled()
        onNodeWithContentDescription("March 2020").performClick()
        onNodeWithText("March 2020").assertExists()
        day(1, 3, 2020).performClick()
        assertEquals(KuiDate(2020, 3, 1), picked)
    }

    @Test
    fun choosingAMonthWithTheKeyboard() = runComposeUiTest {
        set { Single() }
        onNodeWithText("December 2026").focusFromKeyboard()
        press(Key.Enter)
        // The focus goes to the months, and then to the days.
        assertEquals("December 2026", reached())
        press(Key.DirectionUp, Key.DirectionLeft)
        assertEquals("August 2026", reached())
        press(Key.PageUp)
        assertEquals("August 2025", reached())
        press(Key.MoveHome, Key.DirectionLeft)
        assertEquals("June 2025", reached())
        press(Key.Enter)
        onNodeWithText("June 2025").assertExists()
        assertEquals(locale.format(KuiDate(2025, 6, 1)), reached())
    }

    @Test
    fun severalDays() = runComposeUiTest {
        set { KuiMultiCalendar(days, { days = it }, today, isDateEnabled = { it in days || days.size < 2 }) }
        day(5).performClick()
        day(9).performClick()
        assertEquals(setOf(KuiDate(2026, 12, 5), KuiDate(2026, 12, 9)), days)
        day(10).assertIsNotEnabled()
        day(5).performClick()
        assertEquals(setOf(KuiDate(2026, 12, 9)), days)
        day(10).assertIsEnabled()
    }

    @Test
    fun aRangeInAnyOrder() = runComposeUiTest {
        set { KuiRangeCalendar(range, { range = it }, today) }
        day(10).performClick()
        assertNull(range)
        assertEquals("Start", day(10).says())
        day(4).performClick()
        assertEquals(KuiDateRange(KuiDate(2026, 12, 4), KuiDate(2026, 12, 10)), range)
        assertEquals("Start", day(4).says())
        assertEquals("End", day(10).says())
        day(7).assertIsSelected()
        day(11).assertIsNotSelected()
        // The next click starts a new one.
        day(20).performClick()
        day(7).assertIsNotSelected()
        day(20).performClick()
        assertEquals(KuiDateRange(KuiDate(2026, 12, 20), KuiDate(2026, 12, 20)), range)
    }

    @Test
    fun aRangeWithTheKeyboard() = runComposeUiTest {
        set { KuiRangeCalendar(range, { range = it }, today) }
        grid().focusFromKeyboard()
        press(Key.Enter, Key.DirectionRight, Key.DirectionRight)
        day(24).assertIsSelected()
        press(Key.Escape)
        day(24).assertIsNotSelected()
        assertNull(range)
        press(Key.Enter, Key.PageDown, Key.Enter)
        assertEquals(KuiDateRange(KuiDate(2026, 12, 25), KuiDate(2027, 1, 25)), range)
    }

    @Test
    fun rangesThatAreNotAllowed() = runComposeUiTest {
        val booked = KuiDate(2026, 12, 15)
        set { KuiRangeCalendar(range, { range = it }, today, isRangeEnabled = { it.length in 2..5 && booked !in it }) }
        day(12).performClick()
        day(8).assertIsEnabled()
        day(7).assertIsNotEnabled()
        day(14).assertIsEnabled()
        day(16).assertIsNotEnabled()
        // One day is too short, but a click on it takes the first click back.
        day(12).assertIsEnabled().performClick()
        assertNull(range)
        day(7).assertIsEnabled()
        day(12).performClick()
        day(14).performClick()
        assertEquals(3, range?.length)
    }

    @Test
    fun theDaysUpToTheMouse() = runComposeUiTest {
        set { KuiRangeCalendar(range, { range = it }, today) }
        day(8).performClick()
        day(11).performMouseInput { moveTo(center) }
        waitForIdle()
        day(10).assertIsSelected()
        day(12).assertIsNotSelected()
        assertEquals("End", day(11).says())
    }

    @Test
    fun twoMonths() = runComposeUiTest {
        var width by mutableStateOf(600.dp)
        setContent {
            TestWindow {
                KuiTheme(KuiAppearance.Light) {
                    Column(Modifier.requiredWidth(width)) { Single(months = 2) }
                }
            }
        }
        onNodeWithText("December 2026").assertExists()
        val next = onNodeWithText("January 2027").getUnclippedBoundsInRoot()
        assertTrue(next.left > onNodeWithText("December 2026").getUnclippedBoundsInRoot().right)
        // The arrow keys go on from one to the other, and the months follow after the second one.
        onNodeWithContentDescription("December 2026, January 2027").focusFromKeyboard()
        press(Key.PageDown)
        onNodeWithText("December 2026").assertExists()
        press(Key.PageDown)
        onNodeWithText("December 2026").assertDoesNotExist()
        onNodeWithText("February 2027").assertExists()
        // On a phone there is room for one.
        width = 320.dp
        waitForIdle()
        onNodeWithText("January 2027").assertExists()
        onNodeWithText("February 2027").assertDoesNotExist()
    }

    @Test
    fun oneStopForTab() = runComposeUiTest {
        set { Single() }
        onNodeWithContentDescription("Next month").focusFromKeyboard()
        press(Key.Tab)
        assertEquals(locale.format(today) + ", Today", reached())
        val info = grid().fetchSemanticsNode().config[SemanticsProperties.CollectionInfo]
        assertEquals(6 to 7, info.rowCount to info.columnCount)
        val item = day(23).fetchSemanticsNode().config[SemanticsProperties.CollectionItemInfo]
        assertEquals(3 to 3, item.rowIndex to item.columnIndex)
    }

    @Test
    fun theRingIsForKeysOnly() = runComposeUiTest {
        set { Single() }
        val ring = KuiThemeDefaults.lightColors.ring
        // 3dp out of the day at the middle of its height.
        fun drawn(day: Int): Boolean {
            val box = onNodeWithTag("calendar").getUnclippedBoundsInRoot()
            val at = day(day).getUnclippedBoundsInRoot()
            return onNodeWithTag("calendar").drawnColors()[(at.top - box.top).value.toInt() + 18][(at.left - box.left).value.toInt() - 3].isCloseTo(ring)
        }
        day(9).performMouseInput { click() }
        waitForIdle()
        assertTrue(!drawn(9), "a click draws a ring")
        press(Key.DirectionRight)
        assertTrue(drawn(10), "a key draws no ring")
        day(16).performMouseInput { click() }
        waitForIdle()
        assertTrue(!drawn(16) && !drawn(10), "the ring stays after a click")
    }

    @Test
    fun largeEnoughForAFinger() = runComposeUiTest {
        set(width = 320.dp, sizes = KuiControlSizes.Touch) { Single() }
        for (day in listOf(1, 23, 31)) {
            val size = day(day).getUnclippedBoundsInRoot()
            assertTrue(size.width >= 40.dp && size.height >= 40.dp, "$day is ${size.width} by ${size.height}")
        }
        val next = onNodeWithContentDescription("Next month").getUnclippedBoundsInRoot()
        assertTrue(next.width >= 40.dp && next.height >= 40.dp)
    }

    @Test
    fun growsWithTheText() = runComposeUiTest {
        // Twice the size is 40dp on a desktop. Android scales large text less.
        var line = 0.dp
        set(fontScale = 2f) {
            line = with(LocalDensity.current) { LocalKuiTypography.current.body.lineHeight.toDp() }
            Single()
        }
        val size = day(23).getUnclippedBoundsInRoot()
        assertTrue(line > 30.dp && size.height > line && size.width > line, "a day is ${size.width} by ${size.height}, a line $line")
        assertTrue(size.height > KuiControlSizes.Default.medium, "a day does not grow: ${size.height}")
    }

    @Test
    fun titlesOfTwoLinesDoNotMoveTheDays() = runComposeUiTest {
        // "May" fits on one line, and "September" does not.
        set(width = 320.dp, fontScale = 2f) { Single(today = KuiDate(2026, 5, 10)) }
        val heights = List(6) {
            if (it > 0) onNodeWithContentDescription("Next month").performClick()
            onNodeWithTag("calendar").getUnclippedBoundsInRoot().height
        }
        assertEquals(1, heights.distinct().size, "$heights")
        onNodeWithText("October 2026").performClick()
        assertNear(heights[0], onNodeWithTag("calendar").getUnclippedBoundsInRoot().height, "months")
        onNodeWithText("2026").performClick()
        assertNear(heights[0], onNodeWithTag("calendar").getUnclippedBoundsInRoot().height, "years")
        onNodeWithText("2017 – 2028").performClick()
        onNodeWithText("October 2026").assertExists()
    }

    @Test
    fun aLanguageWithOtherDigits() = runComposeUiTest {
        val arabic = KuiDateLocale(firstDayOfWeek = KuiWeekday.Saturday, digits = "٠١٢٣٤٥٦٧٨٩")
        set { Single(locale = arabic) }
        onNodeWithContentDescription("Wednesday, December ٢٣, ٢٠٢٦").performClick()
        assertEquals(today, picked)
    }

    @Test
    fun mistakes() = runComposeUiTest {
        assertFailsWith<IllegalArgumentException> { set { Single(min = KuiDate(2027, 1, 1), max = KuiDate(2026, 1, 1)) } }
    }

    private fun assertNear(expected: Dp, actual: Dp, message: String) = assertTrue(abs((expected - actual).value) < 1f, "$message: $actual instead of $expected")
}
