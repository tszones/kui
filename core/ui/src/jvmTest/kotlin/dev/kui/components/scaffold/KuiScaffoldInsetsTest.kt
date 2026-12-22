package dev.kui.components.scaffold

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalPlatformWindowInsets
import androidx.compose.ui.platform.PlatformInsets
import androidx.compose.ui.platform.PlatformWindowInsets
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.input.KuiInput
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** System bars, cutouts, and the keyboard of a phone, which the desktop does not have. */
@OptIn(ExperimentalTestApi::class, InternalComposeUiApi::class)
class KuiScaffoldInsetsTest {

    private class Insets(
        override val left: Int = 0,
        override val top: Int = 0,
        override val right: Int = 0,
        override val bottom: Int = 0,
    ) : PlatformInsets

    /** The keyboard is read during layout, as on a real phone. */
    private inner class Phone(
        override val statusBars: PlatformInsets,
        override val navigationBars: PlatformInsets,
        override val displayCutout: PlatformInsets = Insets(),
    ) : PlatformWindowInsets {
        var keyboard by mutableStateOf(0)
        override val systemBars = Insets(
            maxOf(statusBars.left, navigationBars.left),
            maxOf(statusBars.top, navigationBars.top),
            maxOf(statusBars.right, navigationBars.right),
            maxOf(statusBars.bottom, navigationBars.bottom),
        )
        override val ime = object : PlatformInsets {
            override val left = 0
            override val top = 0
            override val right = 0
            override val bottom get() = keyboard
        }
    }

    private fun portrait() = Phone(statusBars = Insets(top = 40), navigationBars = Insets(bottom = 24))

    /** The cutout is at the left, as when a phone is turned counterclockwise. */
    private fun landscape() = Phone(
        statusBars = Insets(top = 30),
        navigationBars = Insets(bottom = 20),
        displayCutout = Insets(left = 45, right = 12),
    )

    private val pages = listOf("Inbox", "Settings").map { page ->
        KuiNavigationItem(page, page == "Inbox", {}) { Box(Modifier.testTag("$page-icon").size(20.dp)) }
    }

    private fun ComposeUiTest.setPhone(phone: Phone, width: Dp, height: Dp, content: @Composable () -> Unit) = setContent {
        CompositionLocalProvider(LocalPlatformWindowInsets provides phone) {
            KuiTheme(motion = KuiMotion(0, 0)) {
                Box(Modifier.requiredSize(width, height).background(Color.White)) { content() }
            }
        }
    }

    private fun ComposeUiTest.bounds(tag: String) = onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun PaddingValues.sides() = listOf(
        calculateLeftPadding(LayoutDirection.Ltr),
        calculateTopPadding(),
        calculateRightPadding(LayoutDirection.Ltr),
        calculateBottomPadding(),
    )

    private val bar: @Composable () -> Unit = {
        KuiTopBar(Modifier.testTag("bar")) { KuiTopBarTitle("Inbox", Modifier.testTag("title")) }
    }

    @Test
    fun portraitWithBars() = runComposeUiTest {
        lateinit var padding: PaddingValues
        setPhone(portrait(), 360.dp, 740.dp) {
            KuiScaffold(navigation = pages, topBar = bar) {
                padding = it
                Box(Modifier.testTag("page").fillMaxSize())
            }
        }
        assertEquals(DpRect(0.dp, 0.dp, 360.dp, 96.dp), bounds("bar"))
        assertTrue(bounds("title").top >= 40.dp)
        assertEquals(96.dp, bounds("page").top)
        assertTrue(bounds("Inbox-icon").bottom < (740 - 24).dp)
        assertTrue(bounds("page").bottom < bounds("Inbox-icon").top)
        assertEquals(listOf(0.dp, 0.dp, 0.dp, 0.dp), padding.sides())
    }

    @Test
    fun portraitWithoutBarsLeavesTheInsetsToThePage() = runComposeUiTest {
        lateinit var padding: PaddingValues
        setPhone(portrait(), 360.dp, 740.dp) {
            KuiScaffold(navigation = pages, showTabBar = false) {
                padding = it
                Box(Modifier.testTag("page").fillMaxSize())
            }
        }
        assertEquals(DpRect(0.dp, 0.dp, 360.dp, 740.dp), bounds("page"))
        assertEquals(listOf(0.dp, 40.dp, 0.dp, 24.dp), padding.sides())
    }

    @Test
    fun landscapeKeepsClearOfTheCutout() = runComposeUiTest {
        lateinit var padding: PaddingValues
        setPhone(landscape(), 800.dp, 360.dp) {
            KuiScaffold(navigation = pages, topBar = bar) {
                padding = it
                Box(Modifier.testTag("page").fillMaxSize())
            }
        }
        // The cutout, then the narrow sidebar.
        assertEquals((45 + 52).dp, bounds("page").left)
        assertEquals((45 + 16).dp, bounds("Inbox-icon").left)
        assertTrue(bounds("Inbox-icon").top >= 30.dp)
        // Already right of the cutout, so that the title only has its own padding.
        assertEquals((45 + 52 + 16).dp, bounds("title").left)
        assertEquals(listOf(0.dp, 0.dp, 12.dp, 20.dp), padding.sides())
    }

    @Test
    fun insetsAreNotAddedTwiceInNestedScaffolds() = runComposeUiTest {
        lateinit var padding: PaddingValues
        setPhone(portrait(), 360.dp, 740.dp) {
            KuiScaffold(navigation = pages) {
                KuiScaffold(topBar = bar) {
                    padding = it
                    Box(Modifier.testTag("page").fillMaxSize().safeDrawingPadding()) {
                        Box(Modifier.testTag("inner").fillMaxSize())
                    }
                }
            }
        }
        assertEquals(96.dp, bounds("page").top)
        assertEquals(bounds("page"), bounds("inner"))
        assertEquals(listOf(0.dp, 0.dp, 0.dp, 0.dp), padding.sides())
    }

    @Test
    fun keyboardCoversTheTabBarAndNotThePage() = runComposeUiTest {
        val phone = portrait()
        lateinit var padding: PaddingValues
        setPhone(phone, 360.dp, 740.dp) {
            KuiScaffold(navigation = pages, topBar = bar) {
                padding = it
                Box(Modifier.testTag("page").fillMaxSize())
            }
        }
        val closed = bounds("page").bottom
        val icon = bounds("Inbox-icon")
        phone.keyboard = 30
        waitForIdle()
        assertEquals(closed, bounds("page").bottom, "the page does not move until the keyboard is above the tab bar")
        phone.keyboard = 300
        waitForIdle()
        assertEquals((740 - 300).dp, bounds("page").bottom)
        assertEquals(icon, bounds("Inbox-icon"), "the tab bar stays in place")
        assertEquals(0.dp, padding.calculateBottomPadding())
    }

    @Test
    fun keyboardWithoutATabBar() = runComposeUiTest {
        val phone = portrait()
        lateinit var padding: PaddingValues
        setPhone(phone, 360.dp, 740.dp) {
            KuiScaffold {
                KuiScaffold {
                    padding = it
                    Box(Modifier.testTag("page").fillMaxSize())
                }
            }
        }
        assertEquals(740.dp, bounds("page").bottom)
        assertEquals(24.dp, padding.calculateBottomPadding())
        phone.keyboard = 300
        waitForIdle()
        assertEquals((740 - 300).dp, bounds("page").bottom)
        assertEquals(0.dp, padding.calculateBottomPadding())
    }

    @Test
    fun aFocusedFieldMovesAboveTheKeyboard() = runComposeUiTest {
        val phone = portrait()
        setPhone(phone, 360.dp, 740.dp) {
            KuiScaffold(navigation = pages, topBar = bar) { padding ->
                Column(Modifier.testTag("page").fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
                    Box(Modifier.fillMaxWidth().height(560.dp))
                    KuiInput("", {}, Modifier.testTag("field"))
                    Box(Modifier.fillMaxWidth().height(200.dp))
                }
            }
        }
        onNodeWithTag("field").performScrollTo().requestFocus()
        waitForIdle()
        for (height in 20..320 step 20) {
            phone.keyboard = height
            waitForIdle()
        }
        assertTrue(bounds("field").bottom <= (740 - 320).dp, "the field ends at ${bounds("field").bottom}")
        assertTrue(bounds("field").top >= bounds("bar").bottom)
    }
}
