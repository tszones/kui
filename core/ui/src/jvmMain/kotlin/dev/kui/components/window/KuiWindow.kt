package dev.kui.components.window

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.rememberWindowState
import dev.kui.theme.LocalKuiColors
import java.awt.Container
import java.awt.Cursor
import java.awt.event.HierarchyEvent
import java.awt.event.HierarchyListener

/** The window around a [KuiTitleBar], or null in a window that is not a [KuiWindow]. */
internal val LocalKuiWindow = staticCompositionLocalOf<KuiWindowInfo?> { null }

internal class KuiWindowInfo(val frame: KuiWindowFrame, val state: WindowState)

/**
 * Window for a desktop app that draws its own title bar.
 *
 * ```
 * fun main() = application {
 *     KuiTheme {
 *         KuiWindow(onCloseRequest = ::exitApplication, title = "Mail") {
 *             Column {
 *                 KuiTitleBar { KuiTitleBarText("Mail") }
 *                 Inbox()
 *             }
 *         }
 *     }
 * }
 * ```
 *
 * The content fills the window up to its top edge. Put a [KuiTitleBar] there: it moves the window
 * and has the buttons to minimize, maximize, and close it. The system still does what it does for
 * other windows: shadow, snapping at the edges of the screen, animations, and shortcuts.
 *
 * With Java 21 or newer the window asks the system to move, snap, and maximize it. Before Java 21
 * it has no frame of the system: the app draws the bar, its buttons, and the border, and moves and
 * resizes the window itself, so it does not snap. Dragging a maximized window does not restore it
 * before Java 21; a double-click or the button does.
 *
 * The parameters are those of `Window`.
 *
 * @param onCloseRequest called by the close button and by the system. The window stays open until
 *   you remove it.
 * @param state size, position, and whether the window is maximized or fullscreen.
 * @param visible hides the window but keeps its content.
 * @param title shown by the system, for example in the task bar.
 * @param icon shown by the system.
 * @param resizable whether the user can resize the window. Otherwise there is no maximize button.
 * @param enabled whether the window reacts to input.
 * @param focusable whether the window can get the focus.
 * @param alwaysOnTop keeps the window above others.
 * @param onPreviewKeyEvent called for a key before the content gets it. Return `true` to stop there.
 * @param onKeyEvent called for a key that the content has not used.
 * @param content the window, with a [KuiTitleBar] at the top.
 */
@Composable
fun KuiWindow(
    onCloseRequest: () -> Unit,
    state: WindowState = rememberWindowState(),
    visible: Boolean = true,
    title: String = "Untitled",
    icon: Painter? = null,
    resizable: Boolean = true,
    enabled: Boolean = true,
    focusable: Boolean = true,
    alwaysOnTop: Boolean = false,
    onPreviewKeyEvent: (KeyEvent) -> Boolean = { false },
    onKeyEvent: (KeyEvent) -> Boolean = { false },
    content: @Composable FrameWindowScope.() -> Unit,
) {
    Window(
        onCloseRequest = onCloseRequest,
        state = state,
        visible = visible,
        title = title,
        icon = icon,
        undecorated = !KuiNativeCalls.isAvailable || System.getProperty("os.name").startsWith("Linux"),
        resizable = resizable,
        enabled = enabled,
        focusable = focusable,
        alwaysOnTop = alwaysOnTop,
        onPreviewKeyEvent = onPreviewKeyEvent,
        onKeyEvent = onKeyEvent,
    ) {
        val frame = remember(window) { KuiWindowFrame.of(window) }
        val colors = LocalKuiColors.current
        OnDisplayable(window) { frame.attach() }
        KuiWindowAppearance()

        val floating = state.placement == WindowPlacement.Floating
        CompositionLocalProvider(LocalKuiWindow provides remember(frame, state) { KuiWindowInfo(frame, state) }) {
            Box(Modifier.fillMaxSize().background(colors.background)) {
                content()
                if (frame.undecorated && floating) {
                    Box(Modifier.fillMaxSize().border(1.dp, colors.border))
                }
                if (frame.undecorated) {
                    // Compose has handles of its own. They work without help of the window manager,
                    // but they cover the buttons in the corner, also in a maximized window.
                    val byWindowManager = KuiNativeCalls.isAvailable
                    SideEffect {
                        window.undecoratedResizerThickness = if (floating && !byWindowManager) 4.dp else 0.dp
                    }
                    if (floating && resizable && byWindowManager) ResizeHandles(frame)
                }
            }
        }
    }
}

/**
 * Makes what the system draws of a window follow [KuiTheme][dev.kui.theme.KuiTheme]: the title bar
 * becomes dark or light, and the edge that shows for a moment while a window grows gets the
 * background of the theme. Call it anywhere in a `Window`:
 *
 * ```
 * Window(onCloseRequest = ::exitApplication, title = "Mail") {
 *     KuiTheme {
 *         KuiWindowAppearance()
 *         Inbox()
 *     }
 * }
 * ```
 *
 * [KuiWindow] does this by itself. It does nothing before Java 21, where the window has no frame of
 * the system.
 */
@Composable
fun FrameWindowScope.KuiWindowAppearance() {
    val background = LocalKuiColors.current.background
    val dark = background.luminance() < 0.5f
    OnDisplayable(window, background) {
        setTitleBarDark(window, dark)
        window.setBackgrounds(java.awt.Color(background.toArgb()))
        if (System.getProperty("os.name").startsWith("Linux")) KuiLinuxFrame.setBackground(window, background.toArgb())
    }
}

private fun setTitleBarDark(window: ComposeWindow, dark: Boolean) {
    if (!KuiNativeCalls.isAvailable) return
    val system = System.getProperty("os.name")
    when {
        system.startsWith("Windows") -> KuiWindowsFrame.setTitleBarDark(window, dark)
        system.startsWith("Mac") -> KuiMacFrame.setTitleBarDark(window, dark)
        system.startsWith("Linux") -> KuiLinuxFrame.setTitleBarDark(window, dark)
    }
}

private fun Container.setBackgrounds(color: java.awt.Color) {
    background = color
    for (child in components) {
        if (child is Container) child.setBackgrounds(color) else child.background = color
    }
}

/** Runs [action] as soon as the system has a window for [window], which is before it is visible. */
@Composable
private fun OnDisplayable(window: ComposeWindow, key: Any? = null, action: () -> Unit) {
    DisposableEffect(window, key) {
        val listener = HierarchyListener { event ->
            if (event.changeFlags and HierarchyEvent.DISPLAYABILITY_CHANGED.toLong() != 0L && window.isDisplayable) action()
        }
        window.addHierarchyListener(listener)
        if (window.isDisplayable) action()
        onDispose { window.removeHierarchyListener(listener) }
    }
}

/** The edges and corners of a window without a frame. */
@Composable
private fun ResizeHandles(frame: KuiWindowFrame) {
    val thickness = 4.dp
    val corner = 8.dp
    @Composable
    fun Handle(edge: KuiWindowEdge, cursor: Int, alignment: Alignment, size: Modifier) {
        Box(Modifier.fillMaxSize(), contentAlignment = alignment) {
            Box(
                size
                    .pointerHoverIcon(PointerIcon(Cursor(cursor)))
                    .pointerInput(frame) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type != PointerEventType.Press || !event.buttons.isPrimaryPressed) continue
                                event.changes.forEach { it.consume() }
                                frame.startResize(edge)
                            }
                        }
                    },
            )
        }
    }
    val row = Modifier.fillMaxWidth().height(thickness)
    val column = Modifier.fillMaxHeight().width(thickness)
    val square = Modifier.size(corner)
    Handle(KuiWindowEdge.Top, Cursor.N_RESIZE_CURSOR, AbsoluteAlignment.TopLeft, row)
    Handle(KuiWindowEdge.Bottom, Cursor.S_RESIZE_CURSOR, AbsoluteAlignment.BottomLeft, row)
    Handle(KuiWindowEdge.Left, Cursor.W_RESIZE_CURSOR, AbsoluteAlignment.TopLeft, column)
    Handle(KuiWindowEdge.Right, Cursor.E_RESIZE_CURSOR, AbsoluteAlignment.TopRight, column)
    Handle(KuiWindowEdge.TopLeft, Cursor.NW_RESIZE_CURSOR, AbsoluteAlignment.TopLeft, square)
    Handle(KuiWindowEdge.TopRight, Cursor.NE_RESIZE_CURSOR, AbsoluteAlignment.TopRight, square)
    Handle(KuiWindowEdge.BottomLeft, Cursor.SW_RESIZE_CURSOR, AbsoluteAlignment.BottomLeft, square)
    Handle(KuiWindowEdge.BottomRight, Cursor.SE_RESIZE_CURSOR, AbsoluteAlignment.BottomRight, square)
}
