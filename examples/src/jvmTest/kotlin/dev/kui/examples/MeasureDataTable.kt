package dev.kui.examples

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.kui.components.datatable.KuiDataTable
import dev.kui.components.datatable.KuiDataTableColumn
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
import dev.kui.theme.LocalKuiColors
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.measureTime

private class Record(val number: Int) {
    val values = List(Columns) { "Value ${number * 31 % 9973} in $it" }
}

private const val Rows = 10_000
private const val Columns = 20

/**
 * How long a data table with 10,000 rows and 20 columns takes to open and to scroll, and how much memory
 * it uses. `./gradlew :examples:measureDataTable` runs it.
 *
 * Each frame is composed, laid out, and drawn on the processor into a picture of 1280 by 800. A window
 * draws with the graphics card, so its frames are faster than these.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val records = List(Rows) { Record(it) }

    /** Opens a table, runs [use], and closes it. The time is for everything up to the end of the first frame. */
    fun open(use: (frame: (Offset) -> Duration) -> Unit = {}): Duration {
        val scene: ImageComposeScene
        val time = measureTime {
            scene = ImageComposeScene(1280, 800, Density(1f)) {
                KuiTheme(appearance = KuiAppearance.Light) {
                    Box(Modifier.fillMaxSize().background(LocalKuiColors.current.background)) {
                        val columns = remember {
                            List(Columns) { i -> KuiDataTableColumn<Record>("$i", "Column $i", 140.dp, sortable = true) { it.values[i] } }
                        }
                        KuiDataTable(records, columns, { it.number }, Modifier.fillMaxSize(), onSortChange = {}, pinFirstColumn = true)
                    }
                }
            }
            scene.render(0).close()
        }
        var frame = 0L
        use { wheel ->
            measureTime {
                scene.sendPointerEvent(PointerEventType.Scroll, Offset(640f, 400f), scrollDelta = wheel)
                scene.render(++frame * 16_666_667).close()
            }
        }
        scene.close()
        return time
    }

    val cold = open()
    repeat(20) { open() }
    val warm = List(20) { open() }.sorted()
    println("$Rows rows, $Columns columns, ${System.getProperty("os.name")}, Java ${System.getProperty("java.version")}, ${Runtime.getRuntime().availableProcessors()} threads")
    println("open, first time in the process: $cold")
    println("open, after that: median ${warm[10]}, slowest ${warm.last()}")

    /** One notch of a wheel on every frame, down and up again, so that it never stops at an end. */
    fun scroll(name: String, notch: Offset) = open { frame ->
        repeat(600) { frame(if (it % 200 < 100) notch else notch * -1f) }
        val times = List(1200) { frame(if (it % 200 < 100) notch else notch * -1f) }.sorted()
        fun at(share: Double) = times[(times.size * share).toInt()].inWholeMicroseconds / 1000.0
        val average = times.reduce(Duration::plus).inWholeNanoseconds.nanoseconds / times.size
        println("$name: average ${average.inWholeMicroseconds / 1000.0} ms, median ${at(0.5)} ms, 95% below ${at(0.95)} ms, 99% below ${at(0.99)} ms, slowest ${times.last()}")
    }
    scroll("scroll by one notch per frame", Offset(0f, 1f))
    scroll("scroll by ten notches per frame", Offset(0f, 10f))
    scroll("scroll sideways", Offset(1f, 0f))

    fun used(): Long {
        repeat(4) { System.gc(); Thread.sleep(50) }
        return Runtime.getRuntime().run { totalMemory() - freeMemory() }
    }
    val before = used()
    open { frame ->
        println("Java memory of an open table, without the data: ${(used() - before) / 1024} KB")
        repeat(1000) { frame(Offset(0f, 10f)) }
        println("after 1000 frames of scrolling: ${(used() - before) / 1024} KB")
    }
}
