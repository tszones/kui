@file:OptIn(ExperimentalWasmJsInterop::class, ExperimentalJsExport::class)

package dev.kui.examples.web

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import dev.kui.examples.ExampleGroups
import dev.kui.examples.preview.PreviewWindow
import dev.kui.examples.preview.previewTypography
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsExport
import kotlinx.browser.window
import kotlinx.coroutines.delay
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

/**
 * Runs an example in [host] until [host] leaves the page. [top] is how far below the upper edge it is, or -1 for the middle.
 * If [x] is not -1, it is clicked at [x] and [y] with [button] first, to open something, or if that is -1, the mouse rests there.
 * Calls [onReady] when it is on screen.
 */
@JsExport
fun mount(host: Element, name: String, top: Int, x: Int, y: Int, button: Int, onReady: () -> Unit) {
    val example = ExampleGroups.firstNotNullOf { group -> group.examples.find { it.name == name } }
    val motion = if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) KuiMotion(0, 0) else KuiMotion.Default
    ComposeViewport(host) {
        // The picture on the page already shows it open, so it opens without moving.
        var opening by remember { mutableStateOf(x != -1) }
        LaunchedEffect(Unit) {
            typeAfterLastLineBreak(host)
            repeat(2) { withFrameNanos { } }
            if (opening) {
                if (button == -1) {
                    host.hoverCanvas(x, y)
                    // A tooltip waits a moment.
                    delay(600)
                } else {
                    host.clickCanvas(x, y, button, "mouse")
                }
                repeat(8) { withFrameNanos { } }
                opening = false
            }
            onReady()
        }
        PreviewWindow(
            example,
            appearance,
            typography,
            Modifier.tabLeavesPreview(host),
            top = if (top == -1) null else top.dp,
            motion = if (opening) KuiMotion(0, 0) else motion,
        )
    }
}

/**
 * Clicks at a point of the preview, counted from its upper left corner, with the left (0) or the right (2) [button]. [pointer] is
 * `mouse`, `touch`, or `pen`.
 */
@JsExport
fun click(host: Element, x: Int, y: Int, button: Int, pointer: String) {
    host.focusCanvas("none")
    host.clickCanvas(x, y, button, pointer)
}

/** Takes the mouse away that [mount] has put on a control. */
@JsExport
fun leave(host: Element) = host.leaveCanvas()

/**
 * Moves the keyboard into a preview: to its `first` or `last` control, or with `none` to what is open over it, which knows itself
 * where it starts.
 */
@JsExport
fun focus(host: Element, control: String) = host.focusCanvas(control)
