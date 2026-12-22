package dev.kui.showcase.mobile

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Scroll containers in [content] keep a margin around the focused item. Text fields only ask for
 * the cursor to be visible, so without it the keyboard covers the lower border of the field.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ScrollFieldsClearOfKeyboard(content: @Composable () -> Unit) {
    val margin = with(LocalDensity.current) { 24.dp.toPx() }
    val spec = remember(margin) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val start = offset - margin
                val end = offset + size + margin
                return when {
                    end - start > containerSize -> super.calculateScrollDistance(offset, size, containerSize)
                    start < 0f -> start
                    end > containerSize -> end - containerSize
                    else -> 0f
                }
            }
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec, content = content)
}
