package dev.kui.examples

import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import dev.kui.examples.preview.PreviewPadding
import dev.kui.examples.preview.PreviewWidths
import dev.kui.examples.preview.ScreenSize
import dev.kui.theme.KuiAppearance
import java.io.File
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.math.roundToInt
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/**
 * Writes the pictures the site shows until a live preview takes over, and `examples.json`, which describes them.
 * `./gradlew :examples:web` runs it.
 */
fun main(args: Array<String>) {
    val output = File(args.single()).apply { mkdirs() }
    val groups = ExampleGroups.map { group ->
        json(
            "file" to json(group.file),
            "sha256" to json(sha256(group.file)),
            "examples" to json(*group.examples.map { it.name to draw(it, group.title, output) }.toTypedArray()),
            "opened" to drawOpened(group.examples.first(), output),
        )
    }
    output.resolve("examples.json").writeText(groups.joinToString(",\n", "[", "]\n"))
    output.resolve("screens.json").writeText(json("sha256" to json(sha256OfScreens()), "screens" to json(*ScreenPreviews.map { it.name to drawScreen(it, output) }.toTypedArray())) + "\n")
}

/** Lets the site check that the source it is about to show is the one that was drawn. */
private fun sha256(file: String): String {
    val source = File("src/commonMain/kotlin/dev/kui/examples/$file").readBytes()
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(source))
}

/** The same for the source of all screens, whose previews can show each other. */
private fun sha256OfScreens(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val sources = File("src/commonMain/kotlin/dev/kui")
    val files = listOf("previews", "screens").flatMap { sources.resolve(it).walk().filter(File::isFile) }.map { it.relativeTo(sources).invariantSeparatorsPath }
    for (file in files.sorted()) digest.update("$file\n".toByteArray() + sources.resolve(file).readBytes())
    return HexFormat.of().formatHex(digest.digest())
}

/** A screen in every window that the site shows it in. The largest is shown smaller than it is, so it needs fewer pixels. */
private fun drawScreen(screen: Example, output: File): String = json(
    *ScreenSize.entries.map { size ->
        val density = Density(if (size == ScreenSize.Desktop) 1.5f else 2f)
        val files = listOf(KuiAppearance.Light, KuiAppearance.Dark).map { appearance ->
            val file = "${screen.name}-${size.name}-${appearance.name}.png".lowercase()
            output.resolve(file).writeBytes(renderScreen(screen, size, appearance, density).use(::encode))
            json(file)
        }
        size.name.lowercase() to json("width" to "${size.width.value.roundToInt()}", "height" to "${size.height.value.roundToInt()}", "light" to files[0], "dark" to files[1])
    }.toTypedArray(),
)

/** Ordinary screens, laptops, and phones. */
private val Scales = 1..3

/** A picture for every width at which the example looks different from the narrower one. */
private fun draw(example: Example, title: String, output: File): String {
    drawOpen(example, output)?.let { return it }

    var previous: List<ByteArray>? = null
    var description = ""
    val pictures = PreviewWidths.mapNotNull { width ->
        val renderings = listOf(KuiAppearance.Light, KuiAppearance.Dark).flatMap { appearance ->
            Scales.map { scale -> render(example, width, appearance, Density(scale.toFloat())) }
        }
        description = renderings.first().description
        val sizes = sizes(renderings.map { it.image })
        val files = renderings.map { it.image.use(::encode) }
        if (previous?.zip(files)?.all { (a, b) -> a.contentEquals(b) } == true) return@mapNotNull null
        previous = files

        json("container" to "${(width + PreviewPadding * 2).value.roundToInt()}", *write("${example.name}-${width.value.roundToInt()}", sizes, files, output))
    }
    // A skeleton, for one, says nothing to a screen reader.
    return json("alt" to json(description.ifEmpty { title }), "pictures" to list(pictures))
}

/**
 * How wide the windows are in the pictures of previews with something open. A dialog on a phone is as wide as its window lets it,
 * and a sheet is at the edge. To need few pictures, the page rounds the width of the window up to [WindowStep] and lets the
 * preview cut off the rest. These are the widths that phones, tablets, and desktops get, and the ones where an example grows. A
 * window of another width shows the next narrower picture, and what opens can then move a little when the example starts.
 */
private val OpenWindows = listOf(320, 336, 352, 368, 384, 400, 448, 464, 512, 528, 544, 672, 720, 736, 752).map { it.dp }
private val WindowStep = 16.dp

/**
 * Pictures of whole previews in which the first control has opened something. The page opens it too before the live version
 * takes over, by clicking or resting at `click`: x, y, and the button. The areas are x, y, width, and height. Every
 * x is counted from the middle. Returns null when nothing opens, or when the example should start closed in one of the windows.
 */
private fun drawOpen(example: Example, output: File): String? {
    val previews = OpenWindows.map { width -> width to (openPreview(example, width) ?: return null) }
    var previous: List<ByteArray>? = null
    var description = ""
    val pictures = previews.mapNotNull { (width, preview) ->
        val renderings = listOf(KuiAppearance.Light, KuiAppearance.Dark).flatMap { appearance ->
            Scales.map { scale -> checkNotNull(renderOpenPreview(example, width, preview, appearance, Density(scale.toFloat()))) }
        }
        val first = renderings.first()
        description = first.description
        val sizes = sizes(renderings.map { it.image })
        // On an ordinary screen. On finer ones, a shadow at another place can differ by 1 of 255.
        val same = previous?.let { narrower ->
            listOf(0, Scales.count()).all { index ->
                Image.makeFromEncoded(narrower[index]).use { looksTheSame(it, renderings[index]) }
            }
        }
        if (same == true) {
            renderings.forEach { it.image.close() }
            return@mapNotNull null
        }
        val middle = first.image.width / 2
        val files = renderings.map { it.image.use(::encode) }
        previous = files

        fun area(rect: IntRect) = "[${rect.left - middle},${rect.top},${rect.width},${rect.height}]"
        val open = json(
            "top" to "${preview.top?.value?.roundToInt()}",
            "click" to "[${first.click.at.x - middle},${first.click.at.y},${first.click.button.inBrowser()}]",
            "control" to area(first.control),
            "card" to area(first.card),
            "takesKeyboard" to "${first.takesKeyboard}",
            "backdrop" to list(listOf(first, renderings.last()).map { json("#%06x".format(it.backdrop and 0xFFFFFF)) }),
        )
        // The narrowest preview that gets this window. The width of a preview is even.
        val container = width - WindowStep + 2.dp
        json("container" to "${container.value.roundToInt()}", "open" to open, *write("${example.name}-open-${width.value.roundToInt()}", sizes, files, output))
    }
    return json("alt" to json(description), "pictures" to list(pictures))
}

/** As in `MouseEvent.button`, where -1 is for a mouse that only moved. */
private fun PointerButton?.inBrowser() = when (this) {
    null -> -1
    PointerButton.Secondary -> 2
    else -> 0
}

/** Whether the page would show the same in the wider preview with the narrower picture, which has the backdrop around it there. */
private fun looksTheSame(narrower: Image, wider: OpenPreviewRendering): Boolean {
    if (narrower.height != wider.image.height) return false
    val widened = Bitmap().use { bitmap ->
        bitmap.allocN32Pixels(wider.image.width, wider.image.height)
        Canvas(bitmap).clear(wider.backdrop).drawImage(narrower, (wider.image.width - narrower.width) / 2f, 0f)
        Image.makeFromBitmap(bitmap.setImmutable())
    }
    return widened.use { encode(it).contentEquals(encode(wider.image)) }
}

/** What the tile of a component shows when its first example opens something, such as a dialog. */
private fun drawOpened(example: Example, output: File): String {
    val renderings = listOf(KuiAppearance.Light, KuiAppearance.Dark).flatMap { appearance ->
        Scales.map { scale -> renderOpened(example, PreviewWidths.first(), appearance, Density(scale.toFloat())) ?: return "null" }
    }
    val sizes = sizes(renderings.map { it.image })
    return json("dims" to "${renderings.first().dims}", *write("${example.name}-opened", sizes, renderings.map { it.image.use(::encode) }, output))
}

/** Not WebP, which Skia always writes with losses. */
private fun encode(image: Image) = checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).use { it.bytes }

/** Writes the pictures in light, then in dark, each in all [Scales], and returns what `examples.json` says about them. */
private fun write(name: String, sizes: String, files: List<ByteArray>, output: File): Array<Pair<String, String>> {
    val names = listOf("light", "dark").flatMap { theme -> Scales.map { "$name-$theme@${it}x.png" } }
    names.zip(files).forEach { (file, bytes) -> output.resolve(file).writeBytes(bytes) }
    return arrayOf(
        "sizes" to sizes,
        "light" to list(names.take(Scales.count()).map(::json)),
        "dark" to list(names.drop(Scales.count()).map(::json)),
    )
}

/** In CSS pixels, the same in light and dark. */
private fun sizes(images: List<Image>) = list(Scales.map { scale -> images[scale - 1].let { "[${it.width / scale},${it.height / scale}]" } })

private fun list(items: List<String>) = items.joinToString(",", "[", "]")

private fun json(vararg members: Pair<String, String>) = members.joinToString(",", "{", "}") { (key, value) -> "${json(key)}:$value" }

private fun json(text: String) = buildString {
    append('"')
    for (char in text) if (char == '"' || char == '\\' || char < ' ') append("\\u%04x".format(char.code)) else append(char)
    append('"')
}
