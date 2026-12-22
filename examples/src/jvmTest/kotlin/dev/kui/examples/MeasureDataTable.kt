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
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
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
    val few = records.take(30)

    // Without this, the first table would also pay for loading Compose, Skia, and the fonts.
    val start = measureTime {
        ImageComposeScene(1280, 800, Density(1f)) { KuiTheme { KuiButton({}) { KuiButtonText("Open") } } }.run { render(0).close(); close() }
    }

    /** Opens a table, runs [use], and closes it. The time is for everything up to the end of the first frame. */
    fun open(records: List<Record>, use: (frame: (Offset) -> Duration) -> Unit = {}): Duration {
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

    val cold = open(records)
    repeat(20) { open(records) }
    val warm = List(20) { open(records) }.sorted()
    println("$Rows rows, $Columns columns, ${System.getProperty("os.name")}, Java ${System.getProperty("java.version")}, ${Runtime.getRuntime().availableProcessors()} threads")
    println("first frame of a button, which loads Compose: $start")
    println("open the first table after that: $cold")
    println("open the next ones: median ${warm[10]}, slowest ${warm.last()}")

    /** One notch of a wheel on every frame, down and up again, so that it never stops at an end. */
    fun scroll(name: String, notch: Offset) = open(records) { frame ->
        repeat(600) { frame(if (it % 200 < 100) notch else notch * -1f) }
        val times = List(1200) { frame(if (it % 200 < 100) notch else notch * -1f) }.sorted()
        fun at(share: Double) = times[(times.size * share).toInt()].inWholeMicroseconds / 1000.0
        val average = times.reduce(Duration::plus).inWholeNanoseconds.nanoseconds / times.size
        println("$name: average ${average.inWholeMicroseconds / 1000.0} ms, median ${at(0.5)} ms, 95% below ${at(0.95)} ms, 99% below ${at(0.99)} ms, slowest ${times.last()}")
    }
    scroll("scroll by one notch per frame", Offset(0f, 1f))
    scroll("scroll by ten notches per frame", Offset(0f, 10f))
    scroll("scroll sideways", Offset(1f, 0f))

    /** What is left after collecting, with a table open that has been scrolled for 300 frames. */
    fun memory(records: List<Record>): Long {
        var used = 0L
        open(records) { frame ->
            repeat(300) { frame(if (it % 100 < 50) Offset(0f, 10f) else Offset(0f, -10f)) }
            used = List(5) {
                System.gc()
                Thread.sleep(100)
                Runtime.getRuntime().run { totalMemory() - freeMemory() }
            }.min()
        }
        return used / 1024
    }
    memory(records)
    println("Java memory with a table of ${few.size} rows open: ${memory(few)} KB, with $Rows rows: ${memory(records)} KB. Both include the data.")
}
