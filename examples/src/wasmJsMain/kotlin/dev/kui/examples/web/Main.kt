@file:OptIn(ExperimentalWasmJsInterop::class, ExperimentalJsExport::class)

package dev.kui.examples.web

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import dev.kui.components.toast.KuiToaster
import dev.kui.examples.ExampleGroups
import dev.kui.examples.ScreenPreviews
import dev.kui.examples.preview.PreviewPadding
import dev.kui.examples.preview.PreviewWidths
import dev.kui.examples.preview.PreviewedExample
import dev.kui.examples.preview.PreviewedScreen
import dev.kui.examples.preview.ScreenSize
import dev.kui.examples.preview.background
import dev.kui.examples.preview.previewTypography
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsExport
import kotlin.math.roundToInt
import kotlinx.browser.window
import org.khronos.webgl.Int8Array
import org.khronos.webgl.toByteArray
import org.w3c.dom.Element

// What the site calls to run examples. See `apps/docs/src/components/docs/live-preview.tsx`.

private lateinit var font: ByteArray
private val typography by lazy { previewTypography(font) }
private var appearance by mutableStateOf(KuiAppearance.Light)

/** Comes before everything else. [geist] is the content of `font/Geist.ttf`. */
@JsExport
fun start(geist: Int8Array) {
    font = geist.toByteArray()
}

/** Changes every preview on the page. */
@JsExport
fun setDark(dark: Boolean) {
    appearance = if (dark) KuiAppearance.Dark else KuiAppearance.Light
}

/** Runs an example in [host] until [host] leaves the page. Calls [onReady] when its first frame is on screen. */
@JsExport
fun mount(host: Element, name: String, onReady: () -> Unit) {
    val example = ExampleGroups.firstNotNullOf { group -> group.examples.find { it.name == name } }
    val motion = if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) KuiMotion(0, 0) else KuiMotion.Default
    ComposeViewport(host) {
        LaunchedEffect(Unit) {
            typeAfterLastLineBreak(host)
            withFrameNanos { }
            withFrameNanos { }
            onReady()
        }
        BoxWithConstraints(Modifier.fillMaxSize().background(appearance.background).tabLeavesPreview(host)) {
            // The page counts in whole CSS pixels, which are not whole pixels on every screen.
            val space = maxWidth.value.roundToInt().dp - PreviewPadding * 2
            val density = LocalDensity.current
            KuiTheme(appearance, typography = typography, motion = motion) {
                // Toasts are at the edge of the preview, as they would be in a window.
                KuiToaster(Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
                        contentAlignment = Alignment { size, available, _ ->
                            // Where the browser puts the picture.
                            fun Int.css() = with(density) { toDp().value.roundToInt() }
                            fun center(size: Int, available: Int) = with(density) { ((available.css() - size.css()) / 2).dp.roundToPx() }
                            IntOffset(center(size.width, available.width), center(size.height, available.height))
                        },
                    ) {
                        PreviewedExample(example, appearance, PreviewWidths.lastOrNull { it <= space } ?: space, typography, motion = motion)
                    }
                }
            }
        }
    }
}

/** The window that [mountScreen] pretends to be. */
private var screenSize by mutableStateOf(ScreenSize.Desktop)

/** Changes the width of the screen on the page, which keeps what is in it. [size] is `phone`, `tablet`, or `desktop`. */
@JsExport
fun setScreenSize(size: String) {
    screenSize = ScreenSize.entries.first { it.name.lowercase() == size }
}

/** Runs a whole screen in [host], which has the shape of the window from [setScreenSize] and may be smaller. */
@JsExport
fun mountScreen(host: Element, name: String, onReady: () -> Unit) {
    val screen = ScreenPreviews.first { it.name == name }
    val motion = if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) KuiMotion(0, 0) else KuiMotion.Default
    ComposeViewport(host) {
        LaunchedEffect(Unit) {
            typeAfterLastLineBreak(host)
            withFrameNanos { }
            withFrameNanos { }
            onReady()
        }
        BoxWithConstraints(Modifier.fillMaxSize().background(appearance.background).tabLeavesPreview(host)) {
            // Smaller instead of narrower: the screen lays itself out for the whole width of its window.
            val density = Density(constraints.maxWidth / screenSize.width.value, LocalDensity.current.fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                PreviewedScreen(screen, screenSize, appearance, typography, motion)
            }
        }
    }
}

/** Moves the keyboard to the first control of a preview. */
@JsExport
fun focus(host: Element) = host.focusCanvas()
