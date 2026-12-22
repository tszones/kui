package dev.kui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction

/**
 * Reads until the value is what the test [expects], for up to 5 seconds, and returns the last one. Use it after a
 * change of focus on Android: a busy device moves focus and draws a moment after the test is told that it is idle.
 */
@OptIn(ExperimentalTestApi::class)
fun <T> ComposeUiTest.readUntil(expects: (T) -> Boolean, read: () -> T): T {
    var value = read()
    if (expects(value)) return value
    try {
        waitUntil(timeoutMillis = 5_000) {
            value = read()
            expects(value)
        }
    } catch (_: ComposeTimeoutException) {
        // The assertion of the test says what is wrong.
    }
    return value
}

/** For the message of a test that fails. */
fun SemanticsNodeInteraction.isFocused(): Boolean = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true
