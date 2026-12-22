package dev.kui.components.window

import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.awt.EventQueue
import java.awt.MouseInfo
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * macOS. The content reaches behind the title bar, and the system keeps drawing its three buttons.
 *
 * The system moves a window by its top 28dp, also when a button or a text field of the app is there.
 * With Java 21 or newer this is turned off, and the window moves only by what the app says.
 */
internal class KuiMacFrame(window: ComposeWindow) : KuiWindowFrame(window) {
    override val customTitleBar get() = true
    override val systemControlsWidth: Dp get() = 78.dp

    init {
        window.rootPane.putClientProperty("apple.awt.fullWindowContent", true)
        window.rootPane.putClientProperty("apple.awt.transparentTitleBar", true)
        window.rootPane.putClientProperty("apple.awt.windowTitleVisible", false)
    }

    override fun attach() {
        if (KuiNativeCalls.isAvailable) Cocoa.onMainThread { Cocoa.send(window.windowHandle, "setMovable:", 0L) }
    }

    override fun startMove(): Boolean {
        if (!KuiNativeCalls.isAvailable) {
            // Above this line the system is moving it already.
            val pointer = MouseInfo.getPointerInfo()?.location ?: return false
            return pointer.y - window.y < SYSTEM_TITLE_BAR
        }
        Cocoa.onMainThread {
            val event = Cocoa.send(Cocoa.app, "currentEvent")
            // The button can be released by now.
            val isPressed = event != 0L && Cocoa.send(event, "type") in listOf(LEFT_MOUSE_DOWN, LEFT_MOUSE_DRAGGED)
            if (isPressed) Cocoa.send(window.windowHandle, "performWindowDragWithEvent:", event)
            EventQueue.invokeLater { releasePointer() }
        }
        return true
    }

    /** Does what is chosen in System Settings, under Desktop & Dock. */
    override fun doubleClick() {
        if (!KuiNativeCalls.isAvailable) return super.doubleClick()
        Cocoa.onMainThread {
            val settings = Cocoa.send(Cocoa.type("NSUserDefaults"), "standardUserDefaults")
            when (Cocoa.text(Cocoa.send(settings, "stringForKey:", Cocoa.string("AppleActionOnDoubleClick")))) {
                "None" -> {}
                "Minimize" -> Cocoa.send(window.windowHandle, "performMiniaturize:", 0L)
                else -> Cocoa.send(window.windowHandle, "performZoom:", 0L)
            }
        }
    }

    private var toolbarStyle = 0L

    /** The buttons of the system are in the middle of its title bar, and an empty toolbar makes that one higher. */
    override fun setTitleBar(height: Dp, fullscreen: Boolean) {
        if (!KuiNativeCalls.isAvailable) return
        // In fullscreen a toolbar would stay in front of the content.
        val style = if (fullscreen || height < 34.dp) 0L else if (height < 46.dp) UNIFIED_COMPACT else UNIFIED
        if (style == toolbarStyle) return
        toolbarStyle = style
        Cocoa.onMainThread {
            val handle = window.windowHandle
            if (style == 0L) {
                Cocoa.send(handle, "setToolbar:", 0L)
            } else {
                val toolbar = Cocoa.send(Cocoa.send(Cocoa.type("NSToolbar"), "alloc"), "init")
                Cocoa.send(handle, "setTitlebarSeparatorStyle:", SEPARATOR_NONE)
                Cocoa.send(handle, "setToolbar:", toolbar)
                Cocoa.send(handle, "setToolbarStyle:", style)
                Cocoa.send(toolbar, "release")
            }
        }
    }

    companion object {
        /** Works for every window, also one that keeps its title bar. */
        fun setTitleBarDark(window: ComposeWindow, dark: Boolean) {
            if (!KuiNativeCalls.isAvailable) return
            Cocoa.onMainThread {
                val name = Cocoa.string(if (dark) "NSAppearanceNameDarkAqua" else "NSAppearanceNameAqua")
                Cocoa.send(window.windowHandle, "setAppearance:", Cocoa.send(Cocoa.type("NSAppearance"), "appearanceNamed:", name))
            }
        }

        private const val SYSTEM_TITLE_BAR = 28
        private const val LEFT_MOUSE_DOWN = 1L
        private const val LEFT_MOUSE_DRAGGED = 6L
        private const val SEPARATOR_NONE = 1L
        private const val UNIFIED = 3L
        private const val UNIFIED_COMPACT = 4L
    }
}

/** Sends messages to objects of the system, which only takes them on its main thread. */
private object Cocoa {
    private val long = Long::class.java

    private fun of(name: String, vararg parameters: Class<*>) =
        KuiNativeCalls.function("/usr/lib/libobjc.A.dylib", name, long, *parameters)

    private val getClass = of("objc_getClass", long)
    private val registerName = of("sel_registerName", long)
    private val send0 = of("objc_msgSend", long, long)
    private val send1 = of("objc_msgSend", long, long, long)

    private const val SYSTEM = "/usr/lib/libSystem.B.dylib"
    private val mainQueue = KuiNativeCalls.address(SYSTEM, "_dispatch_main_q")
    private val dispatch = KuiNativeCalls.function(SYSTEM, "dispatch_async_f", null, long, long, long)

    private val actions = ConcurrentLinkedQueue<() -> Unit>()
    private val runNext = KuiNativeCalls.callback(long, long) {
        try {
            actions.poll()?.invoke()
        } catch (error: Throwable) {
            // It must not reach the system.
            error.printStackTrace()
        }
        0L
    }

    fun onMainThread(action: () -> Unit) {
        actions += action
        dispatch.invoke(mainQueue, 0L, runNext)
    }

    val app: Long get() = send(type("NSApplication"), "sharedApplication")

    fun type(name: String) = getClass.invoke(KuiNativeCalls.text(name)) as Long
    fun send(receiver: Long, name: String) = send0.invoke(receiver, registerName.invoke(KuiNativeCalls.text(name)) as Long) as Long
    fun send(receiver: Long, name: String, argument: Long) =
        send1.invoke(receiver, registerName.invoke(KuiNativeCalls.text(name)) as Long, argument) as Long

    fun string(value: String) = send(type("NSString"), "stringWithUTF8String:", KuiNativeCalls.text(value))

    fun text(string: Long): String? {
        if (string == 0L) return null
        val length = send(string, "lengthOfBytesUsingEncoding:", 4L)
        val bytes = ByteArray(length.toInt())
        KuiNativeCalls.memory(send(string, "UTF8String"), length).get(bytes)
        return bytes.decodeToString()
    }
}
