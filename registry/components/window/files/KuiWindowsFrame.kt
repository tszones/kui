package dev.kui.components.window

import androidx.compose.ui.awt.ComposeWindow
import java.awt.EventQueue
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.util.concurrent.ConcurrentHashMap

/**
 * Windows 10 and 11. The window keeps its frame, so shadow, rounded corners, snapping, and
 * animations are those of the system. Only the title bar is taken out of it, by telling the system
 * that it belongs to the content.
 */
internal class KuiWindowsFrame(window: ComposeWindow) : KuiWindowFrame(window) {
    override val customTitleBar get() = true
    override val customControls get() = true

    /** The window itself. */
    private var frame = 0L

    /** What the window did with a message before. */
    private var frameProcedure = 0L

    /** The same for the part that Compose draws on, which is a window for the system. */
    private var content = 0L
    private var contentProcedure = 0L

    @Volatile
    private var maximizeButton = intArrayOf(0, 0, 0, 0)

    override fun attach() {
        val handle = window.windowHandle
        if (handle == 0L || handle == frame) return
        frame = handle
        content = User32.getWindow.invoke(frame, GW_CHILD) as Long
        frames[frame] = this
        frameProcedure = User32.setWindowLong.invoke(frame, GWLP_WNDPROC, procedure) as Long
        if (content != 0L) {
            frames[content] = this
            contentProcedure = User32.setWindowLong.invoke(content, GWLP_WNDPROC, procedure) as Long
        }
        updateFrame()
        window.removeComponentListener(resizeListener)
        window.addComponentListener(resizeListener)
    }

    private var wasFullscreen = false
    private val resizeListener = object : ComponentAdapter() {
        override fun componentResized(event: ComponentEvent) {
            // Java gives a fullscreen window its old size back while it still counts as fullscreen.
            if (isFullscreen() == wasFullscreen) return
            wasFullscreen = !wasFullscreen
            updateFrame()
        }
    }

    override fun startMove(): Boolean {
        post(KUI_MOVE, 0)
        releasePointer()
        return true
    }

    override fun showMenu() {
        post(KUI_MENU, 0)
    }

    override fun setMaximizeButton(left: Int, top: Int, right: Int, bottom: Int) {
        maximizeButton = intArrayOf(left, top, right, bottom)
    }

    private fun post(message: Int, value: Long) {
        User32.postMessage.invoke(frame, message, value, 0L) as Int
    }

    private fun updateFrame() {
        val flags = SWP_NOSIZE or SWP_NOMOVE or SWP_NOZORDER or SWP_NOACTIVATE or SWP_FRAMECHANGED
        // AWT reads the size of the frame before the new one is in place, so the second time counts.
        repeat(2) { User32.setWindowPos.invoke(frame, 0L, 0, 0, 0, 0, flags) as Int }
    }

    private fun onMessage(handle: Long, message: Int, w: Long, l: Long): Long {
        if (handle == content) {
            if (message == WM_NCHITTEST && hitTest(l) != HTCLIENT) return HTTRANSPARENT
            return pass(handle, message, w, l)
        }
        when (message) {
            // Without a frame in fullscreen: the content is as large as the window.
            WM_NCCALCSIZE -> if (w != 0L && isFullscreen()) {
                return 0
            } else if (w != 0L) {
                val rect = KuiNativeCalls.memory(l, 16)
                val top = rect.getInt(4)
                val result = pass(handle, message, w, l)
                // Left as it is, the top of the content is the top of the window. A maximized
                // window is larger than the screen by its frame.
                rect.putInt(4, if (isMaximized()) top + frameHeight() else top)
                return result
            }

            WM_NCHITTEST -> {
                val result = pass(handle, message, w, l)
                return if (result == HTCLIENT) hitTest(l) else result
            }

            WM_NCMOUSEMOVE -> {
                setMaximizeState(hovered = w == HTMAXBUTTON, pressed = null)
                if (w == HTMAXBUTTON) {
                    trackLeaving()
                    return 0
                }
            }

            WM_NCMOUSELEAVE -> setMaximizeState(hovered = false, pressed = false)

            WM_NCLBUTTONDOWN, WM_NCLBUTTONDBLCLK -> if (w == HTMAXBUTTON) {
                setMaximizeState(hovered = true, pressed = true)
                return 0
            }

            WM_NCLBUTTONUP -> if (w == HTMAXBUTTON) {
                if (pressed) EventQueue.invokeLater { toggleMaximized() }
                setMaximizeState(hovered = true, pressed = false)
                return 0
            }

            KUI_MOVE -> {
                // Now it is as if the title bar of the system had been pressed.
                User32.releaseCapture.invoke() as Int
                return pass(handle, WM_NCLBUTTONDOWN, HTCAPTION, pointer())
            }

            KUI_MENU -> return pass(handle, WM_POPUPSYSTEMMENU, 0, pointer())
        }
        return pass(handle, message, w, l)
    }

    private fun pass(handle: Long, message: Int, w: Long, l: Long): Long {
        val procedure = if (handle == content) contentProcedure else frameProcedure
        return User32.callWindowProc.invoke(procedure, handle, message, w, l) as Long
    }

    /** What the point on the screen in [l] is, if it is inside of the content. */
    private fun hitTest(l: Long): Long {
        point.putInt(0, l.toShort().toInt()).putInt(4, (l shr 16).toShort().toInt())
        User32.screenToClient.invoke(frame, pointAddress) as Int
        val x = point.getInt(0)
        val y = point.getInt(4)
        if (window.isResizable && !isMaximized() && !isFullscreen()) {
            val height = frameHeight()
            User32.getClientRect.invoke(frame, rectAddress) as Int
            if (y in 0 until height) {
                return if (x < height) HTTOPLEFT else if (x >= rect.getInt(8) - height) HTTOPRIGHT else HTTOP
            }
        }
        val (left, top, right, bottom) = maximizeButton
        return if (x in left until right && y in top until bottom) HTMAXBUTTON else HTCLIENT
    }

    private var hovered = false
    private var pressed = false

    private fun setMaximizeState(hovered: Boolean, pressed: Boolean?) {
        val nextPressed = pressed ?: (this.pressed && hovered)
        if (hovered == this.hovered && nextPressed == this.pressed) return
        this.hovered = hovered
        this.pressed = nextPressed
        EventQueue.invokeLater {
            maximizeHovered = hovered
            maximizePressed = nextPressed
        }
    }

    private fun trackLeaving() {
        tracking.putInt(0, 24).putInt(4, TME_LEAVE or TME_NONCLIENT).putLong(8, frame).putInt(16, 0)
        User32.trackMouseEvent.invoke(trackingAddress) as Int
    }

    private fun pointer(): Long {
        User32.getCursorPos.invoke(pointAddress) as Int
        return (point.getInt(0).toLong() and 0xFFFF) or ((point.getInt(4).toLong() and 0xFFFF) shl 16)
    }

    private fun isMaximized() = User32.isZoomed.invoke(frame) as Int != 0

    private fun isFullscreen() = window.graphicsConfiguration.device.fullScreenWindow === window

    private fun frameHeight(): Int {
        val dpi = User32.getDpiForWindow.invoke(frame) as Int
        return (User32.getSystemMetrics.invoke(SM_CYSIZEFRAME, dpi) as Int) +
            (User32.getSystemMetrics.invoke(SM_CXPADDEDBORDER, dpi) as Int)
    }

    companion object {
        private val frames = ConcurrentHashMap<Long, KuiWindowsFrame>()

        // All of this is used on the one thread that has the windows.
        private val pointMemory = KuiNativeCalls.allocate(8)
        private val pointAddress = pointMemory.first
        private val point = pointMemory.second
        private val rectMemory = KuiNativeCalls.allocate(16)
        private val rectAddress = rectMemory.first
        private val rect = rectMemory.second
        private val trackingMemory = KuiNativeCalls.allocate(24)
        private val trackingAddress = trackingMemory.first
        private val tracking = trackingMemory.second

        private val long = Long::class.java
        private val int = Int::class.java

        private val procedure = KuiNativeCalls.callback(long, long, int, long, long) { (handle, message, w, l) ->
            val frame = frames.getValue(handle as Long)
            try {
                frame.onMessage(handle, message as Int, w as Long, l as Long)
            } catch (error: Throwable) {
                // It must not reach the system.
                error.printStackTrace()
                frame.pass(handle, message as Int, w as Long, l as Long)
            }
        }

        private val darkMemory = KuiNativeCalls.allocate(4)

        /** Works for every window, also one that keeps its title bar. */
        fun setTitleBarDark(window: ComposeWindow, dark: Boolean) {
            val (address, value) = darkMemory
            value.putInt(0, if (dark) 1 else 0)
            // Fails without consequences on versions of Windows that have no dark title bars.
            Dwm.setWindowAttribute.invoke(window.windowHandle, DWMWA_USE_IMMERSIVE_DARK_MODE, address, 4) as Int
        }

        private object User32 {
            private fun of(name: String, returns: Class<*>, vararg parameters: Class<*>) =
                KuiNativeCalls.function("user32", name, returns, *parameters)

            val callWindowProc = of("CallWindowProcW", long, long, long, int, long, long)
            val getClientRect = of("GetClientRect", int, long, long)
            val getCursorPos = of("GetCursorPos", int, long)
            val getDpiForWindow = of("GetDpiForWindow", int, long)
            val getSystemMetrics = of("GetSystemMetricsForDpi", int, int, int)
            val getWindow = of("GetWindow", long, long, int)
            val isZoomed = of("IsZoomed", int, long)
            val postMessage = of("PostMessageW", int, long, int, long, long)
            val releaseCapture = of("ReleaseCapture", int)
            val screenToClient = of("ScreenToClient", int, long, long)
            val setWindowLong = of("SetWindowLongPtrW", long, long, int, long)
            val setWindowPos = of("SetWindowPos", int, long, long, int, int, int, int, int)
            val trackMouseEvent = of("TrackMouseEvent", int, long)
        }

        private object Dwm {
            val setWindowAttribute = KuiNativeCalls.function("dwmapi", "DwmSetWindowAttribute", int, long, int, long, int)
        }

        private const val WM_NCCALCSIZE = 0x0083
        private const val WM_NCHITTEST = 0x0084
        private const val WM_NCMOUSEMOVE = 0x00A0
        private const val WM_NCLBUTTONDOWN = 0x00A1
        private const val WM_NCLBUTTONUP = 0x00A2
        private const val WM_NCLBUTTONDBLCLK = 0x00A3
        private const val WM_NCMOUSELEAVE = 0x02A2
        private const val WM_POPUPSYSTEMMENU = 0x0313
        private const val KUI_MOVE = 0x8000 + 0x4B55
        private const val KUI_MENU = KUI_MOVE + 1

        private const val HTTRANSPARENT = -1L
        private const val HTCLIENT = 1L
        private const val HTCAPTION = 2L
        private const val HTMAXBUTTON = 9L
        private const val HTTOP = 12L
        private const val HTTOPLEFT = 13L
        private const val HTTOPRIGHT = 14L

        private const val GWLP_WNDPROC = -4
        private const val GW_CHILD = 5
        private const val SM_CYSIZEFRAME = 33
        private const val SM_CXPADDEDBORDER = 92
        private const val SWP_NOSIZE = 0x0001
        private const val SWP_NOMOVE = 0x0002
        private const val SWP_NOZORDER = 0x0004
        private const val SWP_NOACTIVATE = 0x0010
        private const val SWP_FRAMECHANGED = 0x0020
        private const val TME_LEAVE = 0x0002
        private const val TME_NONCLIENT = 0x0010
        private const val DWMWA_USE_IMMERSIVE_DARK_MODE = 20
    }
}
