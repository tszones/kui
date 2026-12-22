package dev.kui

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.InternalTestApi
import androidx.compose.ui.test.runInternalSkikoComposeUiTest
import kotlinx.coroutines.test.StandardTestDispatcher

/**
 * Stands in for `v2.runComposeUiTest`, which came with Compose 1.11. The one before it runs coroutines at once.
 * In an app they wait for their turn, and in the new one too.
 */
@OptIn(ExperimentalTestApi::class, InternalComposeUiApi::class, InternalTestApi::class)
fun runComposeUiTest(block: ComposeUiTest.() -> Unit) =
    runInternalSkikoComposeUiTest(coroutineDispatcher = StandardTestDispatcher()) { block() }
