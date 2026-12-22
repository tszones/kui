package dev.kui.examples

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.use
import dev.kui.components.toast.KuiToaster
import dev.kui.examples.preview.PreviewPadding
import dev.kui.examples.preview.PreviewedExample
import dev.kui.examples.preview.PreviewedScreen
import dev.kui.examples.preview.ScreenSize
import dev.kui.examples.preview.background
import dev.kui.examples.preview.previewTypography
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiTheme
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
        KuiTheme(appearance, typography = typography) {
            KuiToaster(Modifier.background(appearance.background)) {
                PreviewedExample(example, appearance, maxWidth, typography, Modifier.onGloballyPositioned { bounds = it.boundsInRoot().roundToIntRect() })
            }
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

/** Draws a screen in a window of its own, once it has stopped moving. */
@OptIn(ExperimentalComposeUiApi::class)
fun renderScreen(
    screen: Example,
    size: ScreenSize,
    appearance: KuiAppearance = KuiAppearance.Light,
    density: Density = Density(1f),
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
): Image {
    val (width, height) = with(density) { size.width.roundToPx() to size.height.roundToPx() }
    return ImageComposeScene(width, height, density, layoutDirection) {
        PreviewedScreen(screen, size, appearance, typography)
    }.use { scene ->
        repeat(40) { scene.render(it * 16_000_000L).close() }
        scene.render(40 * 16_000_000L)
    }
}

/** @param dims whether the rest of the window is darker, as behind a dialog. */
class OpenedRendering(val image: Image, val dims: Boolean)

/**
 * Draws what a click on the first control of an example opens, such as a dialog or a menu, once it has stopped moving. Returns
 * null when it opens nothing. A window that is dimmed is drawn from side to side, and otherwise the whole example is in the picture.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun renderOpened(
    example: Example,
    maxWidth: Dp,
    appearance: KuiAppearance = KuiAppearance.Light,
    density: Density = Density(1f),
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
): OpenedRendering? {
    val padding = with(density) { PreviewPadding.roundToPx() }
    val window = with(density) { IntRect(0, 0, (maxWidth + PreviewPadding * 2).roundToPx(), 640.dp.roundToPx()) }
    var bounds = IntRect.Zero
    ImageComposeScene(window.width, window.height, density, layoutDirection) {
        KuiTheme(appearance, typography = typography) {
            KuiToaster(Modifier.fillMaxSize().background(appearance.background)) {
                Box { PreviewedExample(example, appearance, maxWidth, typography, Modifier.onGloballyPositioned { bounds = it.boundsInRoot().roundToIntRect() }) }
            }
        }
    }.use { scene ->
        var drawn = 0
        fun frame() = scene.render(drawn++ * 16_000_000L)
        repeat(4) { frame().close() }
        val page = scene.semanticsOwners.single()
        val control = page.rootSemanticsNode.all().firstOrNull { SemanticsActions.OnClick in it.config && SemanticsProperties.Disabled !in it.config }
        control?.config?.get(SemanticsActions.OnClick)?.action?.invoke() ?: return null
        repeat(4) { frame().close() }
        if (scene.semanticsOwners.size == 1) return null

        repeat(60) { frame().close() }
        // The popup may fill the window, and so may what only arranges its content.
        val opened = (scene.semanticsOwners - page).flatMap { it.rootSemanticsNode.all() }.filter { node -> node.config.any { it.key !in Arranging } }
            .map { it.boundsInRoot.roundToIntRect() }.reduceOrNull(IntRect::union) ?: window
        return frame().use { image ->
            val dims = image.cut(IntRect(0, 0, 1, 1)).use { corner -> Bitmap.makeFromImage(corner).use { it.getColor(0, 0) } } != appearance.background.toArgb()
            val shown = if (dims) IntRect(0, opened.top - padding, window.right, opened.bottom + padding) else opened.inflate(padding).union(bounds)
            OpenedRendering(image.cut(shown.intersect(window)), dims)
        }
    }
}

private val Arranging = setOf(SemanticsProperties.IsPopup, SemanticsProperties.IsTraversalGroup)

private fun SemanticsNode.all(): List<SemanticsNode> = listOf(this) + children.flatMap { it.all() }

private fun IntRect.union(other: IntRect) = IntRect(minOf(left, other.left), minOf(top, other.top), maxOf(right, other.right), maxOf(bottom, other.bottom))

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
