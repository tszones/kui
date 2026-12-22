package dev.kui.examples

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.examples.preview.ScreenSize
import dev.kui.theme.KuiAppearance
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.fail
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.IRect
import org.jetbrains.skia.Image

/**
 * Compares every example with its sheet in `examples/screenshots`: light, dark, text at 200%, and right to left, from top to
 * bottom. An example whose first control opens something is drawn with that open. `./gradlew :examples:recordScreenshots`
 * replaces the sheets.
 *
 * The sheet of a screen has the phone from left to right in the same four, then the tablet and the desktop, and then
 * its other states on the phone.
 *
 * Text comes out slightly different on macOS and Windows, so this runs on Linux only.
 */
class ScreenshotTest {
    private val recorded = File("screenshots")
    private val failures = File("build/screenshots")

    @Test
    fun examplesLookLikeTheirScreenshots() {
        if (System.getProperty("os.name") != "Linux") return println("Skipped: the screenshots were taken on Linux")
        val sheets = ExampleGroups.flatMap { it.examples }.associate { "${it.name}.png" to sheet(it) } +
            ScreenPreviews.associate { "${it.name}.png" to screenSheet(it) }
        if (System.getProperty("kui.record") == "true") {
            recorded.deleteRecursively()
            sheets.forEach { (name, sheet) -> recorded.resolve(name).write(sheet) }
            return
        }

        failures.deleteRecursively()
        val unknown = (recorded.list().orEmpty().toSet() - sheets.keys).map { "$it belongs to no example" }
        val problems = unknown + sheets.mapNotNull { (name, sheet) ->
            val before = recorded.resolve(name)
            val problem = if (before.exists()) compare(name, Image.makeFromEncoded(before.readBytes()), sheet) else "$name has not been recorded"
            problem?.also { failures.resolve("new/$name").write(sheet) }
        }
        if (problems.isNotEmpty()) {
            fail(
                problems.joinToString("\n", postfix = "\n") +
                    "examples/build/screenshots shows the recorded, current, and differing pixels side by side. If the change is " +
                    "intended, run ./gradlew :examples:recordScreenshots, or copy the pictures in its folder new, and commit examples/screenshots.",
            )
        }
    }

    private fun sheet(example: Example): Image {
        fun draw(appearance: KuiAppearance = KuiAppearance.Light, fontScale: Float = 1f, direction: LayoutDirection = LayoutDirection.Ltr): Image {
            val density = Density(1f, fontScale)
            return renderOpened(example, Width, appearance, density, direction)?.image ?: render(example, Width, appearance, density, direction).image
        }
        return arrange(listOf(draw(), draw(KuiAppearance.Dark), draw(fontScale = 2f), draw(direction = LayoutDirection.Rtl)), vertically = true)
    }

    private fun screenSheet(screen: Example): Image {
        fun draw(size: ScreenSize = ScreenSize.Phone, appearance: KuiAppearance = KuiAppearance.Light, fontScale: Float = 1f, direction: LayoutDirection = LayoutDirection.Ltr) =
            renderScreen(screen, size, appearance, Density(1f, fontScale), direction)
        val phones = listOf(draw(), draw(appearance = KuiAppearance.Dark), draw(fontScale = 2f), draw(direction = LayoutDirection.Rtl))
        val states = ScreenStates.filter { it.name.startsWith("${screen.name}-") }.map { renderScreen(it, ScreenSize.Phone) }
        return arrange(phones + draw(ScreenSize.Tablet) + draw(ScreenSize.Desktop) + states, vertically = false)
    }

    /** Returns what is wrong, or null when no channel of any pixel is off by more than [Tolerance]. */
    private fun compare(name: String, expected: Image, actual: Image): String? {
        val before = expected.pixels()
        val after = actual.pixels()
        val difference = Bitmap().apply { allocN32Pixels(max(before.width, after.width), max(before.height, after.height)) }
        difference.erase(Color.WHITE)
        var count = 0
        var largest = 0
        for (y in 0 until difference.height) for (x in 0 until difference.width) {
            val distance = distance(before.colorAt(x, y), after.colorAt(x, y))
            if (distance <= Tolerance) continue
            count++
            largest = max(largest, distance)
            difference.erase(Color.RED, IRect.makeXYWH(x, y, 1, 1))
        }
        if (count == 0) return null
        failures.resolve(name).write(arrange(listOf(expected, actual, Image.makeFromBitmap(difference)), vertically = false))
        return "$name: $count pixels differ, by up to $largest of 255"
    }

    private fun Bitmap.colorAt(x: Int, y: Int) = if (x < width && y < height) getColor(x, y) else Color.TRANSPARENT

    private fun distance(a: Int, b: Int) = maxOf(
        abs(Color.getA(a) - Color.getA(b)),
        abs(Color.getR(a) - Color.getR(b)),
        abs(Color.getG(a) - Color.getG(b)),
        abs(Color.getB(a) - Color.getB(b)),
    )

    private fun Image.pixels() = Bitmap().also { check(it.allocN32Pixels(width, height) && readPixels(it)) }

    /** Puts images in a column or a row on gray, 8 pixels apart. */
    private fun arrange(images: List<Image>, vertically: Boolean): Image {
        val gap = 8
        val width = if (vertically) images.maxOf { it.width } else images.sumOf { it.width + gap } - gap
        val height = if (vertically) images.sumOf { it.height + gap } - gap else images.maxOf { it.height }
        val bitmap = Bitmap().apply { allocN32Pixels(width, height) }
        val canvas = Canvas(bitmap).apply { clear(Color.makeRGB(128, 128, 128)) }
        var offset = 0
        for (image in images) {
            if (vertically) canvas.drawImage(image, 0f, offset.toFloat()) else canvas.drawImage(image, offset.toFloat(), 0f)
            offset += gap + if (vertically) image.height else image.width
        }
        return Image.makeFromBitmap(bitmap)
    }

    /** Not WebP, which Skia always writes with losses. */
    private fun File.write(image: Image) {
        parentFile.mkdirs()
        writeBytes(checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes)
    }

    private companion object {
        val Width = 416.dp

        /** Out of 255, for rounding that differs between processors. */
        const val Tolerance = 2
    }
}
