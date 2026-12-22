package dev.kui.components.window

import androidx.compose.ui.awt.ComposeWindow
import java.awt.Component
import java.awt.MouseInfo
import java.io.File

/**
 * Linux, on X11 or on Wayland by way of XWayland. The window has no frame. The window manager still
 * moves and resizes it, so it can be dropped at an edge of the screen like any other window.
 */
internal class KuiLinuxFrame(window: ComposeWindow) : KuiWindowFrame(window) {
    override val customTitleBar get() = true
    override val customControls get() = true
    override val undecorated get() = true

    override fun startMove(): Boolean = moveOrResize(8)

    override fun startResize(edge: KuiWindowEdge): Boolean = moveOrResize(edge.ordinal)

    // https://specifications.freedesktop.org/wm-spec/latest/ar01s04.html
    private fun moveOrResize(direction: Int): Boolean {
        val sent = send("_NET_WM_MOVERESIZE") { x, y -> longArrayOf(x, y, direction.toLong(), 1, 1) }
        if (sent) releasePointer()
        return sent
    }

    override fun showMenu() {
        send("_GTK_SHOW_WINDOW_MENU") { x, y -> longArrayOf(0, x, y, 0, 0) }
    }

    /** Asks the window manager for something at the pointer. Returns `false` if it does not know [message]. */
    private fun send(message: String, data: (x: Long, y: Long) -> LongArray): Boolean = withDisplay(window) { display, handle ->
        val root = X11.defaultRootWindow.invoke(display) as Long
        val type = atom(display, message)
        if (type !in supported(display, root)) return@withDisplay false
        val location = MouseInfo.getPointerInfo()?.location ?: return@withDisplay false
        val scale = window.graphicsConfiguration.defaultTransform
        val values = data((location.x * scale.scaleX).toLong(), (location.y * scale.scaleY).toLong())

        // The button is held, and until it is released only this app gets the pointer.
        X11.ungrabPointer.invoke(display, 0L) as Int
        allowMoveAndResize(display, handle)
        val (address, event) = eventMemory
        event.putInt(0, CLIENT_MESSAGE).putLong(32, handle).putLong(40, type).putInt(48, 32)
        values.forEachIndexed { index, value -> event.putLong(56 + index * 8, value) }
        X11.sendEvent.invoke(display, root, 0, SUBSTRUCTURE_REDIRECT or SUBSTRUCTURE_NOTIFY, address) as Int
        X11.flush.invoke(display) as Int
        true
    } ?: false

    /** Java says that a window without a frame cannot be moved or resized, and KWin takes its word for it. */
    private fun allowMoveAndResize(display: Long, handle: Long) {
        val (address, hints) = hintMemory
        val functions = if (window.isResizable) MWM_FUNC_ALL else MWM_FUNC_ALL or MWM_FUNC_RESIZE or MWM_FUNC_MAXIMIZE
        hints.putLong(0, MWM_HINTS_FUNCTIONS or MWM_HINTS_DECORATIONS).putLong(8, functions)
        val property = atom(display, "_MOTIF_WM_HINTS")
        X11.changeProperty.invoke(display, handle, property, property, 32, 0, address, 5) as Int
    }

    companion object {
        private val eventMemory by lazy { KuiNativeCalls.allocate(192) }
        private val hintMemory by lazy { KuiNativeCalls.allocate(40) }
        private val resultMemory by lazy { KuiNativeCalls.allocate(40) }

        /**
         * Java draws in a window inside of the window. When that one grows, it shows a light gray that
         * Java has given it in the beginning, and that `setBackground` does not change.
         */
        fun setBackground(window: ComposeWindow, color: Int) {
            withDisplay(window) { display, handle ->
                for (child in relatives(display, handle).children) {
                    X11.setWindowBackground.invoke(display, child, color.toLong() and 0xFFFFFF) as Int
                }
                X11.flush.invoke(display) as Int
            }
        }

        /**
         * Works for every window, also one that keeps its title bar, but only on KDE. GNOME colors its
         * title bars by the setting of the system and lets no app change that.
         */
        fun setTitleBarDark(window: ComposeWindow, dark: Boolean) {
            val colors = "/usr/share/color-schemes/${if (dark) "BreezeDark" else "BreezeLight"}.colors"
            if (!File(colors).exists()) return
            withDisplay(window) { display, handle ->
                X11.changeProperty.invoke(
                    display, handle, atom(display, "_KDE_NET_WM_COLOR_SCHEME"), atom(display, "STRING"),
                    8, 0, KuiNativeCalls.text(colors), colors.length,
                ) as Int
                X11.flush.invoke(display) as Int
            }
        }

        private class Relatives(val root: Long, val parent: Long, val children: List<Long>)

        private fun relatives(display: Long, handle: Long): Relatives {
            val (address, results) = resultMemory
            val found = X11.queryTree.invoke(display, handle, address, address + 8, address + 16, address + 24) as Int
            if (found == 0) return Relatives(0, 0, emptyList())
            val list = results.getLong(16)
            val count = if (list == 0L) 0 else results.getInt(24)
            val children = List(count) { KuiNativeCalls.memory(list, count * 8L).getLong(it * 8) }
            if (list != 0L) X11.free.invoke(list) as Int
            return Relatives(results.getLong(0), results.getLong(8), children)
        }

        /**
         * The window of Java that [handle] is in. Most window managers put it into a window of their
         * own, so it is not always the outermost one. They mark it with `WM_STATE`.
         */
        private fun managedWindow(display: Long, handle: Long): Long {
            val (address, results) = resultMemory
            val state = atom(display, "WM_STATE")
            var current = handle
            while (true) {
                X11.getWindowProperty.invoke(
                    display, current, state, 0L, 0L, 0, ANY_TYPE,
                    address, address + 8, address + 16, address + 24, address + 32,
                ) as Int
                val isManaged = results.getLong(0) != 0L
                results.getLong(32).let { if (it != 0L) X11.free.invoke(it) as Int }
                if (isManaged) return current
                val relatives = relatives(display, current)
                // Not shown yet.
                if (relatives.parent == 0L || relatives.parent == relatives.root) return current
                current = relatives.parent
            }
        }

        private fun atom(display: Long, name: String) = X11.internAtom.invoke(display, KuiNativeCalls.text(name), 0) as Long

        private var supportedAtoms: Set<Long>? = null

        private fun supported(display: Long, root: Long): Set<Long> = supportedAtoms ?: run {
            val (address, results) = resultMemory
            X11.getWindowProperty.invoke(
                display, root, atom(display, "_NET_SUPPORTED"), 0L, 4096L, 0, ATOM,
                address, address + 8, address + 16, address + 24, address + 32,
            ) as Int
            val count = results.getLong(16)
            val list = results.getLong(32)
            if (list == 0L) return@run emptySet()
            val atoms = KuiNativeCalls.memory(list, count * 8)
            val found = (0 until count.toInt()).mapTo(mutableSetOf()) { atoms.getLong(it * 8) }
            X11.free.invoke(list) as Int
            found
        }.also { supportedAtoms = it }

        /**
         * Runs [block] with the connection of AWT to the X server, and the window there. It has to be that
         * connection, because only the app that holds the pointer can let go of it. Skiko, which Compose
         * draws with, knows it.
         */
        private fun <T> withDisplay(window: ComposeWindow, block: (display: Long, handle: Long) -> T): T? {
            if (!KuiNativeCalls.isAvailable) return null
            val canvas = window.canvas() ?: return null
            return try {
                val layerClass = Class.forName("org.jetbrains.skiko.HardwareLayer")
                val functions = Class.forName("org.jetbrains.skiko.AWTLinuxDrawingSurfaceKt")
                val surface = functions.getMethod("lockLinuxDrawingSurface", layerClass).invoke(null, canvas)
                try {
                    val display = surface.javaClass.getMethod("getDisplay").invoke(surface) as Long
                    block(display, managedWindow(display, surface.javaClass.getMethod("getWindow").invoke(surface) as Long))
                } finally {
                    functions.getMethod("unlockLinuxDrawingSurface", surface.javaClass).invoke(null, surface)
                }
            } catch (error: ReflectiveOperationException) {
                if (System.getProperty("kui.window.log") != null) error.printStackTrace()
                null
            } catch (error: IllegalArgumentException) {
                if (System.getProperty("kui.window.log") != null) error.printStackTrace()
                null
            }
        }

        private val long = Long::class.java
        private val int = Int::class.java

        private object X11 {
            private fun of(name: String, returns: Class<*>, vararg parameters: Class<*>) =
                KuiNativeCalls.function("libX11.so.6", name, returns, *parameters)

            val changeProperty = of("XChangeProperty", int, long, long, long, long, int, int, long, int)
            val defaultRootWindow = of("XDefaultRootWindow", long, long)
            val flush = of("XFlush", int, long)
            val free = of("XFree", int, long)
            val getWindowProperty =
                of("XGetWindowProperty", int, long, long, long, long, long, int, long, long, long, long, long, long)
            val internAtom = of("XInternAtom", long, long, long, int)
            val queryTree = of("XQueryTree", int, long, long, long, long, long, long)
            val setWindowBackground = of("XSetWindowBackground", int, long, long, long)
            val sendEvent = of("XSendEvent", int, long, long, int, long, long)
            val ungrabPointer = of("XUngrabPointer", int, long, long)
        }

        private const val CLIENT_MESSAGE = 33
        private const val ANY_TYPE = 0L
        private const val ATOM = 4L
        private const val MWM_HINTS_FUNCTIONS = 1L
        private const val MWM_HINTS_DECORATIONS = 2L

        // With this one, the others are what is not allowed.
        private const val MWM_FUNC_ALL = 1L
        private const val MWM_FUNC_RESIZE = 2L
        private const val MWM_FUNC_MAXIMIZE = 16L
        private const val SUBSTRUCTURE_NOTIFY = 1L shl 19
        private const val SUBSTRUCTURE_REDIRECT = 1L shl 20
    }
}
