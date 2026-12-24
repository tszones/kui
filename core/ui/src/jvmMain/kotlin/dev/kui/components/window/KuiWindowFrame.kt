package dev.kui.components.window

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.awt.Component
import java.awt.Container
import java.awt.Frame
import java.awt.MouseInfo
import java.awt.Point
import java.awt.Window
import java.awt.event.MouseEvent
import java.awt.event.WindowEvent
import javax.swing.SwingUtilities

internal enum class KuiWindowEdge(val left: Boolean, val top: Boolean, val right: Boolean, val bottom: Boolean) {
    TopLeft(true, true, false, false),
    Top(false, true, false, false),
    TopRight(false, true, true, false),
    Right(false, false, true, false),
    BottomRight(false, false, true, true),
    Bottom(false, false, false, true),
    BottomLeft(true, false, false, true),
    Left(true, false, false, false),
}

/**
 * What the system does for a window whose title bar the app draws. There is one for each system.
 *
 * This one is for a system without support: it keeps its own title bar.
 */
internal open class KuiWindowFrame(val window: ComposeWindow) {
    /** Whether the content reaches the top edge, so that the app draws the title bar. */
    open val customTitleBar: Boolean get() = false

    /** Whether the app draws the buttons to minimize, maximize, and close. */
    open val customControls: Boolean get() = false

    /** Whether the window has no frame of the system at all, so that the app draws a border. */
    open val undecorated: Boolean get() = false

    /** Width that the buttons of the system take at the left end of the title bar. */
    open val systemControlsWidth: Dp get() = 0.dp

    /** The pointer is on the maximize button, which only the system is told about. */
    var maximizeHovered by mutableStateOf(false)
    var maximizePressed by mutableStateOf(false)

    /** Called when the window exists for the system, before it is shown. */
    open fun attach() {}

    /** Height of the title bar that the app draws, for what the system draws in it. */
    open fun setTitleBar(height: Dp, fullscreen: Boolean) {}

    /** Hands a drag that began on the title bar to the system. Returns `false` if it cannot. */
    open fun startMove(): Boolean = false

    /** Hands a drag of an [edge] to the system. Returns `false` if it cannot. */
    open fun startResize(edge: KuiWindowEdge): Boolean = false

    /** Opens the window menu of the system at the pointer. */
    open fun showMenu() {}

    /** Bounds of the maximize button in pixels of the window content, or null when there is none. */
    open fun setMaximizeButton(left: Int, top: Int, right: Int, bottom: Int) {}

    /** What a double-click on the title bar does. */
    open fun doubleClick() = toggleMaximized()

    fun toggleMaximized() {
        if (!window.isResizable) return
        window.extendedState = window.extendedState xor Frame.MAXIMIZED_BOTH
    }

    fun minimize() {
        window.extendedState = window.extendedState or Frame.ICONIFIED
    }

    /** Closes the window like the system does, by asking the app. */
    fun close() {
        window.dispatchEvent(WindowEvent(window, WindowEvent.WINDOW_CLOSING))
    }

    /**
     * Tells Compose that the button was released. The system keeps the pointer until the end of a
     * move that it does, so the real event never arrives.
     */
    protected fun releasePointer() {
        val location = MouseInfo.getPointerInfo()?.location ?: return
        SwingUtilities.convertPointFromScreen(location, window)
        val target = SwingUtilities.getDeepestComponentAt(window, location.x, location.y) ?: window.canvas() ?: return
        val point = SwingUtilities.convertPoint(window, location, target)
        target.dispatchEvent(
            MouseEvent(
                target, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(), 0,
                point.x, point.y, 1, false, MouseEvent.BUTTON1,
            ),
        )
    }

    companion object {
        fun of(window: ComposeWindow): KuiWindowFrame =
            when (kuiWindowFrameKind(System.getProperty("os.name"), KuiNativeCalls.isAvailable)) {
                KuiWindowFrameKind.Java -> KuiJavaFrame(window)
                KuiWindowFrameKind.Windows -> KuiWindowsFrame(window)
                KuiWindowFrameKind.Mac -> KuiMacFrame(window)
                KuiWindowFrameKind.Linux -> KuiLinuxFrame(window)
                KuiWindowFrameKind.System -> KuiWindowFrame(window)
            }
    }
}

/** Which [KuiWindowFrame] a window of [os] gets. */
internal enum class KuiWindowFrameKind { Java, Windows, Mac, Linux, System }

/** The frame of a window on [os], where [nativeCalls] is whether Java can call the system. */
internal fun kuiWindowFrameKind(os: String, nativeCalls: Boolean): KuiWindowFrameKind {
    val system = os.lowercase()
    return when {
        // Before Java 21, or when the app may not call native code, Java does it all.
        !nativeCalls -> KuiWindowFrameKind.Java
        system.startsWith("windows") -> KuiWindowFrameKind.Windows
        system.startsWith("mac") -> KuiWindowFrameKind.Mac
        system.startsWith("linux") -> KuiWindowFrameKind.Linux
        else -> KuiWindowFrameKind.System
    }
}

/** The component that Compose draws on. */
internal fun Container.canvas(): Component? = components.firstNotNullOfOrNull { child ->
    if (child is java.awt.Canvas) child else (child as? Container)?.canvas()
}
