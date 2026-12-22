package dev.kui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/**
 * Makes sizes the same on every device: a dp is a pixel, and components see no system bars. Leave the
 * [systemBars] in when a test passes insets of its own, because insets that are used up count for those too.
 */
@Composable
fun TestWindow(
    fontScale: Float = 1f,
    direction: LayoutDirection = LayoutDirection.Ltr,
    systemBars: Boolean = false,
    content: @Composable () -> Unit,
) = CompositionLocalProvider(LocalDensity provides Density(1f, fontScale), LocalLayoutDirection provides direction) {
    Box(if (systemBars) Modifier else Modifier.consumeWindowInsets(WindowInsets.safeDrawing)) { content() }
}
