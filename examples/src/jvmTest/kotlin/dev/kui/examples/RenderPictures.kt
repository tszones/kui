package dev.kui.examples

import androidx.compose.ui.unit.Density
import dev.kui.examples.preview.PreviewPadding
import dev.kui.examples.preview.PreviewWidths
import dev.kui.theme.KuiAppearance
import java.io.File
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.math.roundToInt
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

/**
 * Writes the pictures the site shows until a live preview takes over, and `examples.json`, which describes them.
 * `./gradlew :examples:web` runs it.
 */
fun main(args: Array<String>) {
    val output = File(args.single()).apply { mkdirs() }
    val groups = ExampleGroups.map { group ->
        val file = "${group.title.replace(" ", "")}.kt"
        json("file" to json(file), "sha256" to json(sha256(file)), "examples" to json(*group.examples.map { it.name to draw(it, output) }.toTypedArray()))
    }
    output.resolve("examples.json").writeText(groups.joinToString(",\n", "[", "]\n"))
}

/** Lets the site check that the source it is about to show is the one that was drawn. */
private fun sha256(file: String): String {
    val source = File("src/commonMain/kotlin/dev/kui/examples/$file").readBytes()
    return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(source))
}

/** Ordinary screens, laptops, and phones. */
private val Scales = 1..3

/** A picture for every width at which the example looks different from the narrower one. */
private fun draw(example: Example, output: File): String {
    var previous: List<ByteArray>? = null
    var description = ""
    val pictures = PreviewWidths.mapNotNull { width ->
        val renderings = listOf(KuiAppearance.Light, KuiAppearance.Dark).flatMap { appearance ->
            Scales.map { scale -> render(example, width, appearance, Density(scale.toFloat())) }
        }
        description = renderings.first().description
        val sizes = Scales.map { size(renderings[it - 1].image, it) }
        val files = renderings.map { it.image.use(::encode) }
        if (previous?.zip(files)?.all { (a, b) -> a.contentEquals(b) } == true) return@mapNotNull null
        previous = files

        val names = listOf("light", "dark").flatMap { theme -> Scales.map { "${example.name}-${width.value.roundToInt()}-$theme@${it}x.png" } }
        names.zip(files).forEach { (name, bytes) -> output.resolve(name).writeBytes(bytes) }
        json(
            "container" to "${(width + PreviewPadding * 2).value.roundToInt()}",
            "sizes" to list(sizes),
            "light" to list(names.take(Scales.count()).map(::json)),
            "dark" to list(names.drop(Scales.count()).map(::json)),
        )
    }
    return json("alt" to json(description), "pictures" to list(pictures))
}

/** Not WebP, which Skia always writes with losses. */
private fun encode(image: Image) = checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).use { it.bytes }

private fun size(image: Image, scale: Int) = "[${image.width / scale},${image.height / scale}]"

private fun list(items: List<String>) = items.joinToString(",", "[", "]")

private fun json(vararg members: Pair<String, String>) = members.joinToString(",", "{", "}") { (key, value) -> "${json(key)}:$value" }

private fun json(text: String) = buildString {
    append('"')
    for (char in text) if (char == '"' || char == '\\' || char < ' ') append("\\u%04x".format(char.code)) else append(char)
    append('"')
}
