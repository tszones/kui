@file:OptIn(ExperimentalWasmJsInterop::class, ExperimentalJsExport::class)

package dev.kui.examples.web

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import dev.kui.examples.ExampleGroups
import dev.kui.examples.ScreenPreviews
import dev.kui.examples.preview.PreviewWindow
import dev.kui.examples.preview.PreviewedScreen
import dev.kui.examples.preview.PreviewedTheme
import dev.kui.examples.preview.ScreenSize
import dev.kui.examples.preview.background
import dev.kui.examples.preview.previewTypography
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiColors
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiRadius
import dev.kui.theme.KuiSpacing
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
    fixPreviewAccessibility(host)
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
    val content: @Composable (KuiMotion) -> Unit = { motion ->
        BoxWithConstraints(Modifier.fillMaxSize().background(appearance.background).tabLeavesPreview(host)) {
            // Smaller instead of narrower: the screen lays itself out for the whole width of its window.
            val density = Density(constraints.maxWidth / screenSize.width.value, LocalDensity.current.fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                PreviewedScreen(screen(name), screenSize, appearance, typography, motion)
            }
        }
    }
    mountScreenContent(host, onReady, content)
}

private var theme by mutableStateOf<PreviewedTheme?>(null)

/**
 * The theme for [mountThemed]. [light] and [dark] are 17 colors of six digits in the order of `KuiColors`, with spaces
 * between them. [spacing] and [controlSizes] are names of what these classes have, such as `Compact`.
 */
@JsExport
fun setTheme(light: String, dark: String, sm: Int, md: Int, lg: Int, spacing: String, controlSizes: String) {
    theme = PreviewedTheme(
        light = colors(light),
        dark = colors(dark),
        radius = KuiRadius(sm.dp, md.dp, lg.dp),
        spacing = when (spacing) {
            "Default" -> KuiSpacing.Default
            "Compact" -> KuiSpacing.Compact
            else -> error("No KuiSpacing.$spacing")
        },
        controlSizes = when (controlSizes) {
            "Default" -> KuiControlSizes.Default
            "Compact" -> KuiControlSizes.Compact
            "Touch" -> KuiControlSizes.Touch
            else -> error("No KuiControlSizes.$controlSizes")
        },
    )
}

private fun colors(values: String): KuiColors {
    val c = values.split(" ").map { Color(0xFF000000 or it.toLong(16)) }
    return KuiColors(c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], c[8], c[9], c[10], c[11], c[12], c[13], c[14], c[15], c[16])
}

/** Runs a whole screen in [host] at its real size, in the theme from [setTheme]. */
@JsExport
fun mountThemed(host: Element, name: String, onReady: () -> Unit) = mountScreenContent(host, onReady) { motion ->
    Box(Modifier.fillMaxSize().tabLeavesPreview(host), propagateMinConstraints = true) {
        PreviewedScreen(screen(name), ScreenSize.Desktop, appearance, typography, motion, theme)
    }
}

private fun screen(name: String) = ScreenPreviews.first { it.name == name }

private fun mountScreenContent(host: Element, onReady: () -> Unit, content: @Composable (KuiMotion) -> Unit) {
    val motion = if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) KuiMotion(0, 0) else KuiMotion.Default
    ComposeViewport(host) {
        LaunchedEffect(Unit) {
            typeAfterLastLineBreak(host)
            withFrameNanos { }
            withFrameNanos { }
            onReady()
        }
        content(motion)
    }
    fixPreviewAccessibility(host)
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
