package dev.kui.components.window

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.ComposeWindow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.input.KuiInput
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemDescription
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.item.KuiItemValue
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.separator.KuiSeparatorOrientation
import dev.kui.components.text.KuiText
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiSpacing
import java.awt.Point
import java.awt.Rectangle
import java.awt.Robot
import java.awt.Toolkit
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import javax.swing.SwingUtilities
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.system.exitProcess

/**
 * Opens a real window, uses it with a real pointer, and writes down what happened. It needs a
 * screen that nobody else uses.
 */
fun main(args: Array<String>) {
    val out = File(args.getOrElse(0) { "window-lab" }).apply { mkdirs() }
    val part = args.getOrElse(1) { "custom" }
    val native = part == "native" || part == "plain"
    thread(isDaemon = true) {
        Thread.sleep(150_000)
        Thread.getAllStackTraces().forEach { (thread, stack) -> println("$thread\n  ${stack.joinToString("\n  ")}") }
        println("TIMEOUT")
        Runtime.getRuntime().halt(3)
    }
    println("os ${System.getProperty("os.name")} ${System.getProperty("os.version")} ${System.getProperty("os.arch")}")
    println("java ${System.getProperty("java.version")} ${System.getProperty("java.vendor")} native calls ${KuiNativeCalls.isAvailable}")

    val home = home()
    val state = WindowState(position = WindowPosition(home.x.dp, home.y.dp), size = DpSize(home.width.dp, home.height.dp))
    var dark by mutableStateOf(false)
    var clicks by mutableIntStateOf(0)
    var closing by mutableIntStateOf(0)
    lateinit var window: ComposeWindow
    thread {
        try {
            Lab(out, state, { window }, { dark = it }, { clicks }, { closing }).run(part)
        } catch (error: Throwable) {
            error.printStackTrace()
            exitProcess(2)
        }
        exitProcess(0)
    }
    application(exitProcessOnExit = false) {
        KuiTheme(appearance = if (dark) KuiAppearance.Dark else KuiAppearance.Light) {
            if (native) {
                Window(onCloseRequest = { closing++ }, state = state, title = "Native title bar") {
                    window = this.window
                    if (part == "native") KuiWindowAppearance()
                    Box(Modifier.fillMaxSize().background(LocalKuiColors.current.background)) { KuiText("Content", Modifier.padding(16.dp)) }
                }
            } else if (part == "picture") {
                KuiWindow(onCloseRequest = { closing++ }, state = state, title = "Mail") {
                    window = this.window
                    Mail()
                }
            } else {
                // On top, because the machines of GitHub open windows of their own.
                KuiWindow(onCloseRequest = { closing++ }, state = state, title = "Lab", alwaysOnTop = part == "custom") {
                    window = this.window
                    Column(Modifier.fillMaxSize()) {
                        KuiTitleBar(
                            leading = {
                                KuiButton(onClick = { clicks++ }, size = KuiButtonSize.Small, variant = KuiButtonVariant.Ghost) {
                                    KuiButtonText("File")
                                }
                            },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                KuiTitleBarText("Lab")
                                KuiInput(rememberTextFieldState(), Modifier.padding(start = 200.dp).width(160.dp), placeholder = "Search")
                            }
                        }
                        KuiText("Clicks: $clicks", Modifier.padding(16.dp))
                    }
                }
            }
        }
    }
}

/** Where the window starts. With a scale of 200%, a screen has room for little more than the window. */
private fun home() = if (Toolkit.getDefaultToolkit().screenSize.height < 700) Rectangle(100, 40, 720, 440) else Rectangle(200, 120, 720, 440)

/** What the picture on the site shows. */
@Composable
private fun FrameWindowScope.Mail() {
    val spacing = LocalKuiSpacing.current
    Row(Modifier.fillMaxSize().background(LocalKuiColors.current.background)) {
        Column(Modifier.width(184.dp)) {
            KuiTitleBar(windowControls = false, showDivider = false) { KuiTitleBarText("Mail") }
            Column(Modifier.padding(spacing.sm)) {
                listOf("Inbox" to "3", "Drafts" to "", "Sent" to "", "Archive" to "").forEachIndexed { index, (name, count) ->
                    KuiItem(selected = index == 0, onClick = {}, trailing = { KuiItemValue(count) }) { KuiItemTitle(name) }
                }
            }
        }
        KuiSeparator(orientation = KuiSeparatorOrientation.Vertical)
        Column {
            KuiTitleBar(
                leading = {
                    KuiButton(onClick = {}, size = KuiButtonSize.Small, variant = KuiButtonVariant.Ghost) { KuiButtonText("New") }
                },
            ) { KuiInput(rememberTextFieldState(), Modifier.width(220.dp), placeholder = "Search") }
            Column(Modifier.padding(spacing.sm)) {
                listOf(
                    Triple("Maya Chen", "The new title bar is in the build from this morning.", "9:41"),
                    Triple("Noah Weber", "Can we move the review to Thursday?", "8:15"),
                    Triple("Build", "All checks have passed.", "Mon"),
                    Triple("Ana Ruiz", "Thanks, the menu works now.", "Sun"),
                ).forEach { (name, text, time) ->
                    KuiItem(onClick = {}, trailing = { KuiItemValue(time) }) {
                        KuiItemTitle(name)
                        KuiItemDescription(text, maxLines = 1)
                    }
                }
            }
        }
    }
}

private class Lab(
    private val out: File,
    private val state: WindowState,
    private val getWindow: () -> ComposeWindow,
    private val setDark: (Boolean) -> Unit,
    private val clicks: () -> Int,
    private val closing: () -> Int,
) {
    private val robot = Robot().apply { autoDelay = 15 }
    private val window get() = getWindow()
    private val mac = System.getProperty("os.name").startsWith("Mac")
    private var number = 0

    private fun <T> ui(block: () -> T): T {
        var result: T? = null
        SwingUtilities.invokeAndWait { result = block() }
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    private fun bounds(): Rectangle = ui { window.bounds }
    private fun origin(): Point = ui { window.canvas()!!.locationOnScreen }
    private fun pause(millis: Long = 600) = Thread.sleep(millis)

    private fun shot(name: String) {
        val area = Rectangle(Toolkit.getDefaultToolkit().screenSize)
        ImageIO.write(pixels(area), "png", File(out, "%02d-%s.png".format(++number, name)))
    }

    /** Every pixel, also with a scale of more than 100%. */
    private fun pixels(area: Rectangle) = robot.createMultiResolutionScreenCapture(area).resolutionVariants.last() as BufferedImage

    private fun check(name: String, passed: Boolean, detail: Any = "") = println("${if (passed) "ok  " else "FAIL"} $name  $detail")

    private fun move(x: Int, y: Int) {
        val from = java.awt.MouseInfo.getPointerInfo().location
        for (step in 1..12) robot.mouseMove(from.x + (x - from.x) * step / 12, from.y + (y - from.y) * step / 12)
    }

    private fun press() = robot.mousePress(InputEvent.BUTTON1_DOWN_MASK)
    private fun release() = robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK)
    private fun click() { press(); release() }

    private fun drag(from: Point, to: Point, hold: Long = 300) {
        move(from.x, from.y); pause(150)
        press(); pause(80)
        move(to.x, to.y); pause(hold)
        release(); pause()
    }

    /** A place in the title bar without a control. */
    private fun grip() = origin().let { Point(it.x + 200, it.y + 20) }

    private fun reset() {
        ui { state.placement = WindowPlacement.Floating }
        pause()
        ui { window.bounds = home() }
        pause()
    }

    /** Drags the right edge of a dark window, and looks for the light color that Java fills new space with. */
    private fun lightEdge() {
        val area = bounds().let { Rectangle(it.x + 300, it.y + 200, 700, 1) }
        var stop = false
        var frames = 0
        val light = mutableListOf<Int>()
        val colors = mutableSetOf<String>()
        val watcher = thread {
            val eyes = Robot()
            while (!stop) {
                val before = window.bounds
                val row = eyes.createScreenCapture(area)
                frames++
                val end = minOf(before.x + before.width - window.insets.right, area.x + area.width) - area.x - 2
                val bright = (0 until end).map { x -> row.getRGB(x, 0) }.filter { rgb -> (rgb and 0xFF) > 0xB0 && (rgb shr 8 and 0xFF) > 0xB0 && (rgb shr 16 and 0xFF) > 0xB0 }
                if (bright.isNotEmpty()) light += bright.size
                bright.mapTo(colors) { Integer.toHexString(it).drop(2) }
            }
        }
        val before = bounds()
        val edge = ui { window.canvas()!!.let { Point(it.locationOnScreen.x + it.width, it.locationOnScreen.y + 240) } }
        move(edge.x + if (window.insets.right > 1) 3 else -1, edge.y); pause(200)
        press()
        for (step in 1..60) robot.mouseMove(edge.x + step * 4, edge.y)
        release(); pause()
        val byHand = bounds().width > before.width + 100
        if (!byHand) for (step in 1..60) { ui { window.setSize(before.width + step * 4, before.height) }; Thread.sleep(16) }
        stop = true
        watcher.join()
        println("edge     dragged $byHand, $frames frames, ${light.size} with light pixels, at most ${light.maxOrNull() ?: 0} wide ${colors.take(5)}")
    }

    private fun fullscreen() {
        // The Mac that GitHub has with an Intel processor needs more than five seconds.
        val slow = if (mac) (if (System.getProperty("os.arch") == "x86_64") 12_000L else 5000L) else 2000L
        ui { state.placement = WindowPlacement.Fullscreen }; pause(slow)
        shot("fullscreen")
        println("fullscreen ${ui { state.placement }} ${bounds()} content at ${origin()}")
        ui { state.placement = WindowPlacement.Floating }; pause(slow)
        println("after    ${ui { state.placement }} ${bounds()} content at ${origin()}")
    }

    private fun press(vararg keys: Int) {
        keys.forEach(robot::keyPress)
        keys.reversed().forEach(robot::keyRelease)
        pause(1500)
    }

    private fun keys() {
        val system = System.getProperty("os.name")
        val command = if (system.startsWith("Mac")) KeyEvent.VK_META else KeyEvent.VK_WINDOWS
        val names = if (system.startsWith("Mac")) {
            mapOf("Control+Command+F" to intArrayOf(KeyEvent.VK_CONTROL, command, KeyEvent.VK_F))
        } else {
            mapOf(
                "Super+Left" to intArrayOf(command, KeyEvent.VK_LEFT),
                "Super+Up" to intArrayOf(command, KeyEvent.VK_UP),
                "Super+Down" to intArrayOf(command, KeyEvent.VK_DOWN),
            )
        }
        for ((name, codes) in names) {
            press(*codes)
            println("keys     $name  ${ui { state.placement }} ${bounds()}")
            shot(name.replace("+", "-").lowercase())
            press(KeyEvent.VK_ESCAPE)
            reset()
        }
        if (system.startsWith("Mac")) return
        // Snapping has moved the focus to what the system offers for the other half.
        ui { window.toFront() }
        origin().let { move(it.x + 300, it.y + 300) }
        click(); pause()
        press(KeyEvent.VK_ALT, KeyEvent.VK_F4)
        println("keys     Alt+F4  asked to close ${closing()} times")
        press(KeyEvent.VK_ALT, KeyEvent.VK_SPACE)
        shot("alt-space")
        press(KeyEvent.VK_ESCAPE)
    }

    fun run(part: String) {
        val native = part == "native" || part == "plain"
        pause(4000)
        println("insets ${ui { window.insets }}  bounds ${bounds()}  content at ${origin()}  scale ${ui { window.graphicsConfiguration.defaultTransform.scaleX }}  render ${ui { window.renderApi }}")
        robot.mouseMove(10, 500); pause(200)
        shot("light")
        setDark(true); pause()
        shot("dark")
        if (part == "picture") return
        if (part == "keys") return keys()
        if (native) {
            // What the system does with its own title bar, to compare with.
            val before = bounds()
            val bar = Point(before.x + 300, before.y + ui { window.insets.top } / 2)
            drag(bar, Point(bar.x + 90, bar.y + 50))
            check("dragging the title bar of the system moves the window", bounds().x > before.x + 60, "$before -> ${bounds()}")
            reset()
            lightEdge()
            return fullscreen()
        }

        val file = origin().let { Point(it.x + (if (System.getProperty("os.name").startsWith("Mac")) 112 else 34), it.y + 20) }
        move(file.x, file.y); click(); pause()
        check("a button in the title bar is clicked", clicks() == 1, clicks())

        // 28dp high, in the middle of a bar of 40dp.
        origin().let {
            for ((y, count) in listOf(it.y + 8 to 2, it.y + 32 to 3, it.y + 3 to 3, it.y + 37 to 3)) {
                pause(400)
                move(file.x, y); click(); pause(400)
                check("the button is where it is drawn, ${y - it.y} below the top", clicks() == count, clicks())
            }
        }
        reset()
        val scale = ui { window.graphicsConfiguration.defaultTransform.scaleX }
        // To the right of the field, from the middle of the bar down to its line.
        val column = pixels(Rectangle(origin().x + 565, origin().y, 1, 60))
        val background = column.getRGB(0, (4 * scale).toInt())
        val line = (0 until column.height).firstOrNull { y -> y > 4 * scale && column.getRGB(0, y) != background } ?: -1
        check("the bar is 40dp high", abs(line + 1 - 40 * scale) <= 1.5, "$line, scale $scale")

        var before = bounds()
        drag(file, Point(file.x + 60, file.y + 60))
        check("dragging a button does not move the window", bounds() == before, bounds())

        before = bounds()
        drag(grip(), grip().let { Point(it.x + 90, it.y + 50) })
        check("dragging the title bar moves the window", bounds().let { it.x - before.x in 60..100 && it.y - before.y in 30..60 }, "$before -> ${bounds()}")
        move(file.x + 90, file.y + 50); click(); pause()
        check("the button works after a move", clicks() >= 4, clicks())

        reset()
        val normal = bounds()
        grip().let { move(it.x, it.y) }; click(); click(); pause(1000)
        check("a double-click maximizes", ui { state.placement } == WindowPlacement.Maximized, "${ui { state.placement }} ${bounds()} content at ${origin()}")
        shot("maximized")
        grip().let { move(it.x, it.y) }; click(); click(); pause(1000)
        check("a double-click restores", bounds() == normal, "$normal -> ${bounds()}")

        ui { state.placement = WindowPlacement.Maximized }; pause(1000)
        drag(grip(), grip().let { Point(it.x + 60, it.y + 160) })
        check("dragging a maximized window restores it", ui { state.placement } == WindowPlacement.Floating && bounds().width < 900, "${ui { state.placement }} ${bounds()}")
        shot("dragged-from-maximized")

        reset()
        val screen = Toolkit.getDefaultToolkit().screenSize
        drag(grip(), Point(0, screen.height / 2), hold = 1200)
        check("dropped at the left edge it takes half of the screen", bounds().let { it.width in screen.width / 2 - 40..screen.width / 2 + 40 && it.height > screen.height - 150 }, bounds())
        shot("snapped-left")

        reset()
        drag(grip(), Point(screen.width / 2, 0), hold = 1200)
        check("dropped at the top edge it is maximized", ui { state.placement } == WindowPlacement.Maximized, "${ui { state.placement }} ${bounds()}")

        reset()
        before = bounds()
        val top = origin()
        drag(Point(top.x + 300, top.y + 2), Point(top.x + 300, top.y - 38))
        check("the top edge resizes", bounds().let { it.y < before.y - 20 && it.height > before.height + 20 }, "$before -> ${bounds()}")

        reset()
        grip().let { move(it.x, it.y) }
        robot.mousePress(InputEvent.BUTTON3_DOWN_MASK); robot.mouseRelease(InputEvent.BUTTON3_DOWN_MASK)
        pause(1000)
        shot("menu")
        robot.keyPress(KeyEvent.VK_ESCAPE); robot.keyRelease(KeyEvent.VK_ESCAPE); pause()

        if (mac) {
            // The red button of the system.
            origin().let { move(it.x + 19, it.y + 20) }; click(); pause()
        } else {
            val right = ui { window.canvas()!!.let { Point(it.locationOnScreen.x + it.width, it.locationOnScreen.y) } }
            move(right.x - 69, right.y + 20); pause(2500)
            shot("maximize-hover")
            click(); pause(1000)
            check("the maximize button maximizes", ui { state.placement } == WindowPlacement.Maximized, ui { state.placement })
            reset()
            // Each is 46dp wide. The last pixels at both ends belong to it.
            for (x in listOf(right.x - 90, right.x - 48)) {
                move(x, right.y + 20); pause()
                click(); pause(1000)
                check("the maximize button ends where it is drawn, ${right.x - x} from the right", ui { state.placement } == WindowPlacement.Maximized)
                reset()
            }
            move(right.x - 23, right.y + 20); pause()
            shot("close-hover")
            click(); pause()
        }
        check("the close button asks the app", closing() == 1, closing())

        move(20, 400)

        val other = ui { javax.swing.JFrame("Other").apply { setBounds(screen.width - 380, screen.height - 300, 240, 160); isVisible = true } }
        pause(1200)
        ui { other.toFront(); other.requestFocus() }; pause(1000)
        shot("unfocused")
        ui { other.dispose() }
        reset()
        lightEdge()
        setDark(false); pause(800)
        ui { window.toFront(); window.requestFocus() }; pause()
        shot("light-end")
        fullscreen()
        println("done")
    }
}
