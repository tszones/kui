package dev.kui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/**
 * Escape and the system back action. A desktop window turns an Escape that nobody consumed into
 * back; the test window does not, so the test sends it. On Android this presses the back key.
 */
@OptIn(ExperimentalTestApi::class)
class TestBack {
    private val input = DirectNavigationEventInput()
    private val owner = object : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher = NavigationEventDispatcher().apply { addInput(input) }
    }

    /** Has to be around the page. */
    @Composable
    fun Provide(content: @Composable () -> Unit) =
        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner, content = content)

    fun press(test: ComposeUiTest) {
        test.waitForIdle()
        send(test)
        test.waitForIdle()
    }

    /** Without waiting, for a test that stops the clock. */
    fun send(test: ComposeUiTest) {
        val pressBackKey = pressBackKey
        if (pressBackKey != null) pressBackKey() else test.runOnUiThread { input.backCompleted() }
    }
}
