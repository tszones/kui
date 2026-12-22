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
 * What a desktop window does with an Escape that nobody consumed. The test window has no such
 * input, so tests wrap their page in [Provide] and call [press]. On Android this is the back key.
 */
@OptIn(ExperimentalTestApi::class)
class TestBack {
    private val input = DirectNavigationEventInput()
    private val owner = object : NavigationEventDispatcherOwner {
        override val navigationEventDispatcher = NavigationEventDispatcher().apply { addInput(input) }
    }

    @Composable
    fun Provide(content: @Composable () -> Unit) =
        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides owner, content = content)

    /** Does not wait, for tests that control the clock. */
    fun send(test: ComposeUiTest) {
        val pressBackKey = pressBackKey
        if (pressBackKey != null) pressBackKey() else test.runOnUiThread { input.backCompleted() }
    }

    fun press(test: ComposeUiTest) {
        test.waitForIdle()
        send(test)
        test.waitForIdle()
    }
}
