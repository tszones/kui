package dev.kui.components.toast

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.captureImage
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.dialog.KuiDialog
import dev.kui.components.dialog.KuiDialogTitle
import dev.kui.components.drawer.KuiDrawer
import dev.kui.components.sheet.KuiSheet
import dev.kui.components.sheet.KuiSheetSide
import dev.kui.focusFromKeyboard
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import dev.kui.theme.neutralDarkColors
import dev.kui.theme.neutralLightColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalTestApi::class)
class KuiToasterTest {

    private val toaster = KuiToasterState()
    private var dark by mutableStateOf(false)
    private var dialog by mutableStateOf(false)
    private lateinit var scope: CoroutineScope

    private fun ComposeUiTest.setPage(
        position: KuiToastPosition = KuiToastPosition.BottomEnd,
        motion: KuiMotion = KuiMotion(0, 0),
        direction: LayoutDirection = LayoutDirection.Ltr,
        fontScale: Float = 1f,
        content: @Composable () -> Unit = {},
    ) = setContent {
        val colors = if (dark) neutralDarkColors() else neutralLightColors()
        CompositionLocalProvider(
            LocalDensity provides Density(LocalDensity.current.density, fontScale),
            LocalLayoutDirection provides direction,
        ) {
            KuiTheme(colors = colors, motion = motion) {
                KuiToaster(Modifier.testTag("page"), state = toaster, position = position) {
                    scope = rememberCoroutineScope()
                    Box(Modifier.fillMaxSize().background(colors.background)) {
                        KuiButton({ toaster.show("From the button") }, Modifier.testTag("button")) { KuiButtonText("Show") }
                        content()
                        KuiDialog(open = dialog, onDismissRequest = { dialog = false }, Modifier.testTag("dialog")) {
                            KuiDialogTitle("Dialog")
                        }
                    }
                }
            }
        }
    }

    /** The clock of the toasts runs only when a test moves it. */
    private fun ComposeUiTest.pass(millis: Long) {
        mainClock.advanceTimeBy(millis)
        waitForIdle()
    }

    private fun ComposeUiTest.toast(title: String): SemanticsNodeInteraction =
        onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss) and hasAnyDescendant(hasText(title)))

    private fun ComposeUiTest.bounds(title: String): DpRect = toast(title).getUnclippedBoundsInRoot()

    // Time

    @Test
    fun oneLineShowsAToastThatGoesAwayByItself() = runComposeUiTest {
        setPage()
        onNodeWithTag("button").performClick()
        onNodeWithText("From the button").assertIsDisplayed()
        pass(3_000)
        onNodeWithText("From the button").assertIsDisplayed()
        pass(2_000)
        onNodeWithText("From the button").assertDoesNotExist()
        assertTrue(toaster.toasts.isEmpty())
    }

    @Test
    fun aToastWithAButtonStaysLonger() = runComposeUiTest {
        var undone = 0
        setPage()
        toaster.show("Deleted", action = KuiToastAction("Undo") { undone += 1 })
        waitForIdle()
        pass(8_000)
        onNodeWithText("Undo").performClick()
        waitForIdle()
        assertEquals(1, undone)
        onNodeWithText("Deleted").assertDoesNotExist()
        // The next toast would wait under a pointer that rests there.
        onNodeWithTag("page").performMouseInput { moveTo(Offset(2f, 2f)) }
        toaster.show("Deleted again", action = KuiToastAction("Undo") {})
        waitForIdle()
        pass(12_000)
        onNodeWithText("Deleted again").assertDoesNotExist()
    }

    @Test
    fun theTimeStandsStillUnderAPointer() = runComposeUiTest {
        setPage()
        toaster.show("Hovered")
        waitForIdle()
        toast("Hovered").performMouseInput { moveTo(center) }
        pass(20_000)
        onNodeWithText("Hovered").assertIsDisplayed()
        onNodeWithTag("page").performMouseInput { moveTo(Offset(2f, 2f)) }
        pass(5_000)
        onNodeWithText("Hovered").assertDoesNotExist()
    }

    @Test
    fun theTimeGoesOnAfterAMouseLetGoSomewhereElse() = runComposeUiTest {
        setPage()
        toaster.show("Stays")
        toaster.show("Swiped away")
        pass(1000)
        toast("Swiped away").performMouseInput {
            moveTo(center)
            press()
            repeat(10) { moveBy(Offset(width / 10f, 0f)) }
            release()
        }
        pass(500)
        toast("Swiped away").assertDoesNotExist()
        assertFalse(toaster.expanded)
        pass(4000)
        toast("Stays").assertDoesNotExist()
    }

    @Test
    fun theTimeStandsStillUnderAFinger() = runComposeUiTest {
        setPage()
        toaster.show("Touched")
        waitForIdle()
        toast("Touched").performTouchInput { down(center) }
        pass(20_000)
        onNodeWithText("Touched").assertIsDisplayed()
        toast("Touched").performTouchInput { up() }
        pass(9_000)
        onNodeWithText("Touched").assertDoesNotExist()
    }

    @Test
    fun loadingBecomesSuccessInTheSamePlace() = runComposeUiTest {
        setPage()
        val toast = toaster.loading("Uploading")
        waitForIdle()
        pass(60_000)
        onNodeWithText("Uploading").assertIsDisplayed()
        toaster.success("Uploaded", replace = toast)
        waitForIdle()
        assertEquals(1, toaster.toasts.size)
        onNodeWithText("Uploading").assertDoesNotExist()
        onNodeWithText("Uploaded").assertIsDisplayed()
        pass(5_000)
        onNodeWithText("Uploaded").assertDoesNotExist()
        // The first one is gone, so this is a new toast.
        toaster.error("Later", replace = toast)
        waitForIdle()
        onNodeWithText("Later").assertIsDisplayed()
    }

    @Test
    fun trackFollowsASuspendFunction() = runComposeUiTest {
        setPage()
        val upload = CompletableDeferred<String>()
        var result = ""
        runOnIdle {
            scope.launch {
                result = toaster.track("Uploading", { "Uploaded $it" }, { "Failed" }) { upload.await() }
            }
        }
        waitForIdle()
        onNodeWithText("Uploading").assertIsDisplayed()
        upload.complete("a.txt")
        waitForIdle()
        onNodeWithText("Uploaded a.txt").assertIsDisplayed()
        assertEquals("a.txt", result)

        var thrown = false
        runOnIdle {
            scope.launch {
                assertFailsWith<IllegalStateException> {
                    toaster.track<Unit>("Again", { "Done" }, { "Failed: ${it.message}" }) { error("no network") }
                }
                thrown = true
            }
        }
        waitForIdle()
        onNodeWithText("Failed: no network").assertIsDisplayed()
        assertTrue(thrown)
    }

    // The stack

    @Test
    fun severalToastsAreAPileThatOpensUnderAPointer() = runComposeUiTest {
        setPage()
        toaster.show("One")
        toaster.show("Two")
        toaster.show("Three")
        waitForIdle()
        val pile = listOf("Three", "Two", "One").map { bounds(it) }
        pile.zipWithNext { front, behind -> assertEquals(14f, (front.top - behind.top).value, 1f) }
        toast("Three").performMouseInput { moveTo(center) }
        waitForIdle()
        val list = listOf("Three", "Two", "One").map { bounds(it) }
        assertEquals(pile[0].bottom.value, list[0].bottom.value, 1f)
        list.zipWithNext { front, behind -> assertEquals(12f, (front.top - behind.bottom).value, 1f) }
        onNodeWithTag("page").performMouseInput { moveTo(Offset(2f, 2f)) }
        waitForIdle()
        assertEquals(pile, listOf("Three", "Two", "One").map { bounds(it) })
    }

    @Test
    fun anOlderToastComesBackWhenThereIsRoom() = runComposeUiTest {
        setPage()
        val all = List(5) { toaster.show("Toast $it", durationMillis = Int.MAX_VALUE) }
        waitForIdle()
        assertEquals(listOf("Toast 4", "Toast 3", "Toast 2"), seen(5))
        toaster.dismiss(all[4])
        toaster.dismiss(all[3])
        waitForIdle()
        assertTrue(bounds("Toast 0").top < bounds("Toast 2").top)
        toaster.dismissAll()
        waitForIdle()
        assertTrue(toaster.toasts.isEmpty())
    }

    /** Which of "Toast 0" and so on are on the screen, the newest first. */
    private fun ComposeUiTest.seen(count: Int): List<String> = List(count) { "Toast $it" }.reversed().filter { title ->
        onAllNodes(hasText(title)).fetchSemanticsNodes().any { it.layoutInfo.isPlaced }
    }

    @Test
    fun aHighToastDoesNotStickOutBehindALowOne() = runComposeUiTest {
        setPage()
        toaster.show("High", "A long description. ".repeat(10))
        toaster.show("Low")
        waitForIdle()
        assertEquals(14f, (bounds("Low").top - bounds("High").top).value, 1f)
    }

    @Test
    fun sitsAtItsCorner() {
        for (direction in LayoutDirection.entries) for (position in KuiToastPosition.entries - KuiToastPosition.Auto) {
            runComposeUiTest {
                toaster.toasts.clear()
                setPage(position, direction = direction)
                toaster.show("Corner")
                waitForIdle()
                val page = onNodeWithTag("page").getUnclippedBoundsInRoot()
                val toast = bounds("Corner")
                val name = "$position $direction"
                assertEquals(minOf(356f, (page.right - page.left).value - 32f), (toast.right - toast.left).value, 1f, name)
                val top = position.name.startsWith("Top")
                assertTrue(((toast.top - page.top).value < 120f) == top, "$name: $toast in $page")
                assertTrue(((page.bottom - toast.bottom).value < 120f) != top, "$name: $toast in $page")
                val left = (toast.left - page.left).value
                val right = (page.right - toast.right).value
                val start = if (direction == LayoutDirection.Ltr) left else right
                val end = if (direction == LayoutDirection.Ltr) right else left
                when {
                    position.name.endsWith("Start") -> assertEquals(16f, start, 1f, name)
                    position.name.endsWith("End") -> assertEquals(16f, end, 1f, name)
                    else -> assertEquals(left, right, 1f, name)
                }
            }
        }
    }

    @Test
    fun staysAboveABottomBar() = runComposeUiTest {
        var bar by mutableStateOf(true)
        setPage {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                if (bar) Box(Modifier.fillMaxWidth().height(200.dp).kuiToastsAbove().testTag("bar"))
            }
        }
        toaster.show("Above")
        waitForIdle()
        assertEquals(16f, (onNodeWithTag("bar").getUnclippedBoundsInRoot().top - bounds("Above").bottom).value, 1f)
        bar = false
        waitForIdle()
        val page = onNodeWithTag("page").getUnclippedBoundsInRoot()
        assertTrue((page.bottom - bounds("Above").bottom).value < 120f)
    }

    @Test
    fun thePageBesideTheToastsStillWorks() = runComposeUiTest {
        setPage()
        toaster.show("First")
        waitForIdle()
        onNodeWithTag("button").performClick()
        waitForIdle()
        onNodeWithText("From the button").assertIsDisplayed()
    }

    // Swiping

    private fun ComposeUiTest.swipe(title: String, by: Offset, steps: Int = 10, rest: Boolean = false) {
        toast(title).performTouchInput {
            down(center)
            repeat(steps) { moveBy(by * density / steps.toFloat(), delayMillis = 16) }
            if (rest) repeat(10) { moveBy(Offset.Zero, delayMillis = 16) }
            up()
        }
        waitForIdle()
    }

    @Test
    fun canBeSwipedToTheSidesAndTheEdge() = runComposeUiTest {
        setPage()
        for (by in listOf(Offset(120f, 0f), Offset(-120f, 0f), Offset(0f, 80f))) {
            toaster.show("Swiped")
            waitForIdle()
            swipe("Swiped", by)
            onNodeWithText("Swiped").assertDoesNotExist()
        }
    }

    @Test
    fun returnsFromAShortOrWrongSwipe() = runComposeUiTest {
        setPage()
        toaster.show("Stays", durationMillis = Int.MAX_VALUE)
        waitForIdle()
        val rest = bounds("Stays")
        swipe("Stays", Offset(35f, 0f), rest = true)
        assertEquals(rest, bounds("Stays"))
        swipe("Stays", Offset(0f, -150f))
        assertEquals(rest, bounds("Stays"))
    }

    @Test
    fun aSwipeThatStartsOnTheButtonDoesNotPressIt() = runComposeUiTest {
        var undone = 0
        setPage()
        toaster.show("Deleted", action = KuiToastAction("Undo") { undone += 1 })
        waitForIdle()
        onNodeWithText("Undo").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(-12f * density, 0f), delayMillis = 16) }
            up()
        }
        waitForIdle()
        assertEquals(0, undone)
        onNodeWithText("Deleted").assertDoesNotExist()
    }

    // Focus and accessibility

    @Test
    fun doesNotTakeTheFocus() = runComposeUiTest {
        setPage()
        onNodeWithTag("button").focusFromKeyboard()
        toaster.show("Deleted", action = KuiToastAction("Undo") {})
        waitForIdle()
        onNodeWithTag("button").assertIsFocused()
    }

    @Test
    fun theKeyboardReachesTheButtonAndComesBack() = runComposeUiTest {
        var undone = 0
        setPage()
        onNodeWithTag("button").focusFromKeyboard()
        toaster.show("Deleted", action = KuiToastAction("Undo") { undone += 1 })
        waitForIdle()
        onNodeWithTag("page").performKeyInput { pressKey(Key.F8) }
        waitForIdle()
        onNodeWithText("Undo").assertIsFocused()
        pass(20_000)
        onNodeWithText("Undo").performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(1, undone)
        onNodeWithText("Deleted").assertDoesNotExist()
        onNodeWithTag("button").assertIsFocused()
    }

    @Test
    fun isReadWhenItAppears() = runComposeUiTest {
        setPage()
        toaster.show("Calm")
        toaster.error("Urgent")
        waitForIdle()
        fun mode(title: String) = toast(title).fetchSemanticsNode().config[SemanticsProperties.LiveRegion]
        assertEquals(LiveRegionMode.Polite, mode("Calm"))
        assertEquals(LiveRegionMode.Assertive, mode("Urgent"))
        toast("Urgent").performSemanticsAction(SemanticsActions.Dismiss)
        waitForIdle()
        onNodeWithText("Urgent").assertDoesNotExist()
    }

    @Test
    fun isNotReadAgainWhileItLeaves() = runComposeUiTest {
        setPage(motion = KuiMotion.Default)
        toaster.show("Calm")
        waitForIdle()
        mainClock.autoAdvance = false
        toast("Calm").performSemanticsAction(SemanticsActions.Dismiss)
        repeat(3) { mainClock.advanceTimeByFrame() }
        assertFalse(SemanticsProperties.LiveRegion in toast("Calm").fetchSemanticsNode().config)
    }

    @Test
    fun isOverADialogAndReadOnce() = runComposeUiTest {
        setPage()
        toaster.show("Seen", action = KuiToastAction("Undo") {}, durationMillis = Int.MAX_VALUE)
        dialog = true
        waitForIdle()
        // `onNode` fails when there are two.
        toast("Seen").assertIsDisplayed()
        onNodeWithText("Undo").performClick()
        waitForIdle()
        onNodeWithText("Seen").assertDoesNotExist()
        onNodeWithTag("dialog").assertIsDisplayed()
        toaster.show("Second", durationMillis = Int.MAX_VALUE)
        waitForIdle()
        dialog = false
        waitForIdle()
        toast("Second").assertIsDisplayed()
    }

    @Test
    fun isOverADrawerAndASheet() = runComposeUiTest {
        var drawer by mutableStateOf(false)
        var sheet by mutableStateOf(false)
        var undone = 0
        setPage {
            KuiDrawer(drawer, { drawer = false }, Modifier.testTag("drawer")) { Box(Modifier.fillMaxWidth().height(300.dp)) }
            KuiSheet(sheet, { sheet = false }, Modifier.testTag("sheet"), side = KuiSheetSide.Bottom) {
                Box(Modifier.fillMaxWidth().height(300.dp))
            }
        }
        for (tag in listOf("drawer", "sheet")) {
            if (tag == "drawer") drawer = true else sheet = true
            waitForIdle()
            toaster.show("Over it", action = KuiToastAction("Undo") { undone += 1 }, durationMillis = Int.MAX_VALUE)
            waitForIdle()
            // In front of the panel, not beside it, and its button gets the click.
            val panel = onNodeWithTag(tag).getUnclippedBoundsInRoot()
            assertTrue(bounds("Over it").bottom > panel.top + 20.dp, "${bounds("Over it")} on $panel")
            onNodeWithText("Undo").performTouchInput { click() }
            waitForIdle()
            onNodeWithText("Over it").assertDoesNotExist()
            onNodeWithTag(tag).assertIsDisplayed()
            drawer = false
            sheet = false
            waitForIdle()
        }
        assertEquals(2, undone)
    }

    @Test
    fun longTextAt200PercentIsNotCutOff() = runComposeUiTest {
        setPage(fontScale = 2f)
        toaster.show("Could not upload the file", "The connection was lost. ".repeat(4), action = KuiToastAction("Try again") {})
        waitForIdle()
        val toast = bounds("Could not upload the file")
        for (text in listOf("Could not upload the file", "Try again")) {
            val part = onAllNodes(hasText(text, substring = true)).onFirst().getUnclippedBoundsInRoot()
            assertTrue(part.top >= toast.top && part.bottom <= toast.bottom, "$text: $part in $toast")
            assertTrue(part.left >= toast.left && part.right <= toast.right, "$text: $part in $toast")
        }
    }

    // Motion

    @Test
    fun entersAndLeavesWithoutAJump() = runComposeUiTest {
        mainClock.autoAdvance = false
        setPage(motion = KuiMotion(100, 100))
        mainClock.advanceTimeByFrame()
        val first = toaster.show("First", durationMillis = Int.MAX_VALUE)
        mainClock.advanceTimeByFrame()
        // It is not placed as long as nothing of it is to be seen.
        val entering = List(20) { bounds("First").top.value.also { mainClock.advanceTimeByFrame() } }.filterNot { it.isNaN() }
        assertTrue(entering.zipWithNext().all { (a, b) -> b <= a + 0.5f }, "not steady: $entering")
        assertTrue(entering.first() - entering.last() > 20f, "$entering")

        val second = toaster.show("Second", durationMillis = Int.MAX_VALUE)
        mainClock.advanceTimeByFrame()
        val pushed = List(20) { bounds("First").top.value.also { mainClock.advanceTimeByFrame() } }
        assertTrue(pushed.zipWithNext().all { (a, b) -> b <= a + 0.5f }, "not steady: $pushed")
        assertEquals(14f, pushed.first() - pushed.last(), 1.5f)

        toaster.dismiss(second)
        mainClock.advanceTimeByFrame()
        val back = List(20) { bounds("First").top.value.also { mainClock.advanceTimeByFrame() } }
        assertTrue(back.zipWithNext().all { (a, b) -> b >= a - 0.5f }, "not steady: $back")
        assertEquals(entering.last(), back.last(), 0.5f)
        toaster.dismiss(first)
        repeat(20) { mainClock.advanceTimeByFrame() }
        assertTrue(toaster.toasts.isEmpty())
    }

    @Test
    fun theShadowIsThereFromTheStart() = runComposeUiTest {
        mainClock.autoAdvance = false
        setPage(motion = KuiMotion(200, 200))
        mainClock.advanceTimeByFrame()
        toaster.show("Shadow", durationMillis = Int.MAX_VALUE)
        fun shadow(): Float {
            val toast = bounds("Shadow")
            val page = onNodeWithTag("page").captureImage().toPixelMap()
            val y = with(density) { (toast.bottom + 3.dp).roundToPx() }
            return 1f - page[with(density) { ((toast.left + toast.right) / 2).roundToPx() }, y].red
        }
        mainClock.advanceTimeBy(300)
        val before = toaster.toasts.single().presence
        assertTrue(before > 0.8f && before < 1f, "$before")
        val entering = shadow()
        mainClock.advanceTimeBy(300)
        assertTrue(shadow() > 0.01f)
        assertEquals(shadow(), entering, 0.02f)
    }

    @Test
    fun twentyAtOnceWhileTheThemeAndADialogChange() = runComposeUiTest {
        mainClock.autoAdvance = false
        setPage(motion = KuiMotion.Default)
        mainClock.advanceTimeByFrame()
        repeat(20) { round ->
            toaster.show("Toast $round")
            mainClock.advanceTimeByFrame()
            if (round == 5) dialog = true
            if (round == 9) dialog = false
            if (round % 4 == 0) dark = !dark
            if (round % 3 == 0) toaster.toasts.randomOrNull()?.let(toaster::dismiss)
        }
        mainClock.advanceTimeBy(1_000)
        assertEquals(3, seen(20).size)
        mainClock.autoAdvance = true
        pass(10_000)
        assertTrue(toaster.toasts.isEmpty(), "${toaster.toasts.size} left")
        onNode(isPopup()).assertDoesNotExist()
        onNodeWithText("Toast 19").assertDoesNotExist()
    }

    @Test
    fun toastsShownBeforeThereIsAToasterWait() = runComposeUiTest {
        toaster.show("Early")
        setPage()
        onNodeWithText("Early").assertIsDisplayed()
    }

    @Test
    fun withoutAToasterItSaysWhatIsMissing() {
        val failure = assertFailsWith<IllegalStateException> {
            runComposeUiTest { setContent { LocalKuiToaster.current.show("Lost") } }
        }
        assertTrue("KuiToaster" in failure.message.orEmpty())
    }
}
