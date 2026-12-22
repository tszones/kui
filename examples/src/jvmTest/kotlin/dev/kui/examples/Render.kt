package dev.kui.examples

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.use
import dev.kui.examples.preview.PreviewPadding
import dev.kui.examples.preview.PreviewedExample
import dev.kui.examples.preview.background
import dev.kui.examples.preview.previewTypography
import dev.kui.theme.KuiAppearance
import java.io.File
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image

/** A picture of an example, and in words what a screen reader would find in it. */
class Rendering(val image: Image, val description: String)

private val typography by lazy { previewTypography(File("font/Geist.ttf").readBytes()) }

/**
 * Draws an example after its effects have run, at a fixed point in time, so that the same source always gives the same pixels.
 * The picture has [PreviewPadding] on every side.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun render(
    example: Example,
    maxWidth: Dp,
    appearance: KuiAppearance = KuiAppearance.Light,
    density: Density = Density(1f),
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
): Rendering {
    val width = with(density) { (maxWidth + PreviewPadding * 2).roundToPx() }
    val height = width * 3
    var bounds = IntRect.Zero
    ImageComposeScene(width, height, density, layoutDirection) {
        Box(Modifier.background(appearance.background)) {
            PreviewedExample(example, appearance, maxWidth, typography, Modifier.onGloballyPositioned { bounds = it.boundsInRoot().roundToIntRect() })
        }
    }.use { scene ->
        // Images are not on the Java heap, so without closing them gigabytes pile up before a garbage collection.
        fun frame(number: Int) = scene.render(number * 16_000_000L)
        repeat(4) { frame(it).close() }
        check(bounds.height < height) { "${example.name} is too tall for the picture" }
        val picture = frame(4).use { it.cut(bounds) }
        val nodes = scene.semanticsOwners.flatMap { it.rootSemanticsNode.children }
        return Rendering(picture, nodes.flatMap(::describe).distinct().joinToString(", "))
    }
}

private fun Image.cut(area: IntRect): Image = Bitmap().use { bitmap ->
    bitmap.allocN32Pixels(area.width, area.height)
    check(readPixels(bitmap, area.left, area.top))
    Image.makeFromBitmap(bitmap.setImmutable())
}

/** "Save changes button", "Email text field", "Remember me checkbox, checked". */
private fun describe(node: SemanticsNode): List<String> {
    val config = node.config
    val name = config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")
        ?: config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }
    val kind = when {
        SemanticsActions.SetText in config || SemanticsProperties.EditableText in config -> "text field"
        SemanticsProperties.ProgressBarRangeInfo in config -> "progress"
        else -> config.getOrNull(SemanticsProperties.Role)?.toString()?.replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")?.lowercase()
    }
    val states = listOfNotNull(
        config.getOrNull(SemanticsProperties.EditableText)?.text?.takeIf { it.isNotEmpty() }?.let { "filled with $it" },
        when (config.getOrNull(SemanticsProperties.ToggleableState)) {
            ToggleableState.On -> "on"
            ToggleableState.Off -> "off"
            ToggleableState.Indeterminate -> "partly on"
            null -> null
        },
        "selected".takeIf { config.getOrNull(SemanticsProperties.Selected) == true },
        "disabled".takeIf { SemanticsProperties.Disabled in config },
        config.getOrNull(SemanticsProperties.StateDescription)?.lowercase(),
    )
    val self = listOfNotNull(name?.ifBlank { null }, kind).joinToString(" ")
    val described = if (self.isEmpty()) null else self + if (states.isEmpty()) "" else states.joinToString(" and ", " (", ")")
    return listOfNotNull(described) + node.children.flatMap(::describe)
}
