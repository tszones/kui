import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.icon.KuiIcon
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.system.exitProcess

/** One picture with every icon in a grid, all of them [size] pixels wide. */
private fun draw(icons: List<Pair<String, () -> ImageVector>>, size: Int, columns: Int, direction: LayoutDirection): BufferedImage {
    val rows = (icons.size + columns - 1) / columns
    val scene = ImageComposeScene(columns * size, rows * size, Density(1f)) {
        Box(Modifier.fillMaxSize().background(Color.White)) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                Layout(content = { icons.forEach { (_, icon) -> KuiIcon(icon(), contentDescription = null, size = size.dp, color = Color.Black) } }) { measurables, _ ->
                    val placeables = measurables.map { it.measure(Constraints()) }
                    layout(columns * size, rows * size) {
                        placeables.forEachIndexed { index, placeable -> placeable.place(index % columns * size, index / columns * size) }
                    }
                }
            }
        }
    }
    val bytes = scene.render().encodeToData()!!.bytes
    scene.close()
    return ImageIO.read(bytes.inputStream())
}

private fun BufferedImage.gray(x: Int, y: Int) = getRGB(x, y) and 0xff

/**
 * Prints one line for each icon: the size and direction of the picture, the name, the largest
 * difference of one pixel (0 to 255), and the sum of all differences as a share of the ink.
 */
fun main(args: Array<String>) {
    val (directory, columnsText) = args
    val columns = columnsText.toInt()
    val report = File(directory, "report.tsv").printWriter()
    for (reference in File(directory).listFiles()!!.filter { it.name.startsWith("browser-") && it.extension == "png" }.sortedBy { it.name }) {
        val (_, sizeText, directionText) = reference.nameWithoutExtension.split("-")
        val size = sizeText.toInt()
        val expected = ImageIO.read(reference)
        val actual = draw(allIcons(), size, columns, if (directionText == "rtl") LayoutDirection.Rtl else LayoutDirection.Ltr)
        ImageIO.write(actual, "png", File(directory, reference.name.replace("browser", "compose")))
        check(expected.width == actual.width && expected.height == actual.height) {
            "${reference.name} is ${expected.width} x ${expected.height}, Compose drew ${actual.width} x ${actual.height}"
        }
        allIcons().forEachIndexed { index, (name, _) ->
            var largest = 0
            var sum = 0L
            var ink = 0L
            for (y in index / columns * size until (index / columns + 1) * size) {
                for (x in index % columns * size until (index % columns + 1) * size) {
                    val difference = abs(expected.gray(x, y) - actual.gray(x, y))
                    largest = maxOf(largest, difference)
                    sum += difference
                    ink += 255 - expected.gray(x, y)
                }
            }
            report.println("$size\t$directionText\t$name\t$largest\t${sum.toDouble() / ink}")
        }
    }
    report.close()
    exitProcess(0)
}
