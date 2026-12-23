package dev.kui.examples

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.use
import dev.kui.components.toast.KuiToaster
import dev.kui.examples.preview.PreviewPadding
import dev.kui.examples.preview.PreviewWindow
import dev.kui.examples.preview.PreviewedExample
import dev.kui.examples.preview.PreviewedScreen
import dev.kui.examples.preview.ScreenSize
import dev.kui.examples.preview.background
import dev.kui.examples.preview.previewTypography
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiMotion
import dev.kui.theme.KuiTheme
import java.io.File
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Delay
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.Runnable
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
        return Rendering(picture, scene.describe())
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
 * null when it opens nothing. A window that is dimmed is drawn from side to side. Otherwise the whole example is in the picture,
 * except with a toast.
 */
fun renderOpened(
    example: Example,
    maxWidth: Dp,
    appearance: KuiAppearance = KuiAppearance.Light,
    density: Density = Density(1f),
    layoutDirection: LayoutDirection = LayoutDirection.Ltr,
): OpenedRendering? = renderOpened(example, maxWidth, appearance, density, layoutDirection, top = 0.dp)

/** Above the example, because a tooltip prefers that side. */
private val RoomForTooltip = 96.dp

@OptIn(ExperimentalComposeUiApi::class)
private fun renderOpened(example: Example, maxWidth: Dp, appearance: KuiAppearance, density: Density, layoutDirection: LayoutDirection, top: Dp): OpenedRendering? {
    val padding = with(density) { PreviewPadding.roundToPx() }
    val window = with(density) { IntRect(0, 0, (maxWidth + PreviewPadding * 2).roundToPx(), 640.dp.roundToPx()) }
    var bounds = IntRect.Zero
    val effects = Effects()
    return try {
        ImageComposeScene(window.width, window.height, density, layoutDirection, effects) {
            KuiTheme(appearance, typography = typography) {
                KuiToaster(Modifier.fillMaxSize().background(appearance.background)) {
                    Box(Modifier.padding(top = top)) {
                        PreviewedExample(example, appearance, maxWidth, typography, Modifier.onGloballyPositioned { bounds = it.boundsInRoot().roundToIntRect() })
                    }
                }
            }
        }.use { scene ->
            val opened = scene.open({ bounds }, effects) ?: return null
            if (opened.click.button == null && top < RoomForTooltip) {
                opened.image.close()
                return renderOpened(example, maxWidth, appearance, density, layoutDirection, RoomForTooltip)
            }
            val card = opened.card ?: window
            opened.image.use { image ->
                val dims = image.backdrop(card) != appearance.background.toArgb()
                val shown = when {
                    dims -> IntRect(0, card.top - padding, window.right, card.bottom + padding)
                    // It is at the lower edge of the window, far away from the example.
                    opened.isToast -> card.inflate(padding)
                    else -> card.inflate(padding).union(bounds)
                }
                OpenedRendering(image.cut(shown.intersect(window)), dims)
            }
        }
    } finally {
        // Closing the scene cancels its recomposition on this dispatcher; run that so the scene can be collected.
        effects.drain()
    }
}

/** A preview on the page that shows its example with something open. */
class OpenPreview(
    val height: Dp,
    /** How far the example is below the upper edge. Null in the middle, which is where a dialog covers it. */
    val top: Dp?,
)

/** All of an [OpenPreview]. The areas are in pixels of [image], and [backdrop] is the color around everything. */
class OpenPreviewRendering(
    val image: Image,
    val description: String,
    val example: IntRect,
    val control: IntRect,
    val click: Click,
    val card: IntRect,
    val isToast: Boolean,
    /** Whether something of the example is under it, besides the control. */
    val coversExample: Boolean,
    /** Whether a text field in it has the focus. */
    val takesKeyboard: Boolean,
    val backdrop: Int,
)

/** Where the mouse opened something, and with which button. Without one, it only rested there. */
class Click(val at: IntOffset, val button: PointerButton?)

private val OpenPreviewMargin = 48.dp
private val MaxOpenPreviewHeight = 480.dp

/**
 * Finds the window that shows an example together with what its first control opens, with the same space above and below.
 * Returns null when it opens nothing, and when the preview should start closed: when a list covers the rest of a form, and when
 * what opens still changes, such as a list that comes from a server. [width] is that of the window.
 */
fun openPreview(example: Example, width: Dp): OpenPreview? {
    // With room on every side, so that a menu opens on the one it prefers.
    fun draw(frames: Int) = renderOpenPreview(example, width, OpenPreview(MaxOpenPreviewHeight * 2, top = null), frames = frames)?.also { it.image.close() }
    val drawn = draw(OpeningFrames) ?: return null
    val dims = drawn.backdrop != KuiAppearance.Light.background.toArgb()
    if (drawn.coversExample && !dims || draw(SettlingFrames)?.card != drawn.card) return null
    // The example is in the middle, with room for a toast below.
    if (drawn.isToast) return OpenPreview(drawn.example.height.dp + (MaxOpenPreviewHeight * 2 - drawn.card.top.dp + PreviewPadding) * 2, top = null)

    val shown = if (dims) drawn.card else drawn.card.union(drawn.example)
    return OpenPreview(
        height = minOf(shown.height.dp + OpenPreviewMargin * 2, MaxOpenPreviewHeight),
        top = if (dims) null else OpenPreviewMargin + (drawn.example.top - shown.top).dp - PreviewPadding,
    )
}

/** Draws a preview as the page shows it once its example runs and has opened something. Returns null when it opens nothing. */
@OptIn(ExperimentalComposeUiApi::class)
fun renderOpenPreview(
    example: Example,
    width: Dp,
    preview: OpenPreview,
    appearance: KuiAppearance = KuiAppearance.Light,
    density: Density = Density(1f),
    frames: Int = OpeningFrames,
): OpenPreviewRendering? {
    val padding = with(density) { PreviewPadding.roundToPx() }
    val window = with(density) { IntRect(0, 0, width.roundToPx(), preview.height.roundToPx()) }
    var bounds = IntRect.Zero
    val effects = Effects()
    return try {
        ImageComposeScene(window.width, window.height, density, coroutineContext = effects) {
            val measured = Modifier.onGloballyPositioned { bounds = it.boundsInRoot().roundToIntRect() }
            PreviewWindow(example, appearance, typography, exampleModifier = measured, top = preview.top, motion = KuiMotion(0, 0))
        }.use { scene ->
            val opened = scene.open({ bounds }, effects, frames) ?: return null
            val card = opened.card ?: window
            opened.image.use { image ->
                OpenPreviewRendering(
                    image.cut(window),
                    scene.describe(),
                    bounds.deflate(padding),
                    opened.control,
                    opened.click,
                    card,
                    opened.isToast,
                    // A toast is among them itself.
                    !opened.isToast && scene.semanticsOwners.first().rootSemanticsNode.all().any { node ->
                        val area = node.boundsInRoot.roundToIntRect()
                        node.config.any { it.key in Shown } && area.overlaps(card) && !opened.control.encloses(area)
                    },
                    scene.semanticsOwners.flatMap { it.rootSemanticsNode.all() }.any { SemanticsActions.SetText in it.config && it.config.getOrNull(SemanticsProperties.Focused) == true },
                    image.backdrop(card),
                )
            }
        }
    } finally {
        // Closing the scene cancels its recomposition on this dispatcher; run that so the scene can be collected.
        effects.drain()
    }
}

/** What the first control of an example has opened. [card] is null when it fills the window. */
private class Opened(val control: IntRect, val click: Click, val card: IntRect?, val isToast: Boolean, val image: Image)

/**
 * Runs effects after each frame, as an app does. The scene would run them at once, when the control that a dialog wants to give
 * the focus to is not there yet. A `delay` takes as long as the frames do.
 */
@OptIn(InternalCoroutinesApi::class)
private class Effects : CoroutineDispatcher(), Delay {
    private val waiting = ConcurrentLinkedQueue<Runnable>()
    private val timers = mutableListOf<Pair<Long, CancellableContinuation<Unit>>>()
    private var now = 0L

    val timersRunning get() = timers.count { (_, timer) -> timer.isActive }

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        waiting += block
    }

    override fun scheduleResumeAfterDelay(timeMillis: Long, continuation: CancellableContinuation<Unit>) {
        timers += now + timeMillis to continuation
    }

    fun run(millis: Long) {
        now += millis
        val due = timers.filter { (at, _) -> at <= now }
        timers -= due.toSet()
        due.forEach { (_, timer) -> timer.resume(Unit) }
        while (true) (waiting.poll() ?: return).run()
    }

    /** Runs what closing a scene dispatched, so that it leaves the recomposers and is collected. */
    fun drain() {
        while (true) {
            val due = timers.filter { (at, _) -> at <= now }
            timers -= due.toSet()
            due.forEach { (_, timer) -> timer.resume(Unit) }
            val task = waiting.poll()
            if (task != null) task.run() else if (due.isEmpty()) return
        }
    }
}

private const val FrameMillis = 16L

/** After so many frames, the page shows what has opened without animation. `mount` in `web/Main.kt` waits as long. */
private const val OpeningFrames = 8

/** After so many frames, everything has stopped moving. */
private const val SettlingFrames = 60

/** So long the mouse rests on a control to see whether it has a tooltip. */
private const val HoverMillis = 600L

/**
 * Opens what the first control opens and draws [frames], in which everything stops moving. First the mouse rests on the control,
 * for a tooltip, then it clicks the first one that is not a text field. Without a control, it clicks the first thing that can be
 * held with the right mouse button, which opens a context menu; a text field keeps that press for its own cut and paste menu.
 * Returns null when nothing opens.
 */
@OptIn(ExperimentalComposeUiApi::class)
private fun ImageComposeScene.open(example: () -> IntRect, effects: Effects, frames: Int = SettlingFrames): Opened? {
    var drawn = 0L
    fun frame() = render(drawn++ * FrameMillis * 1_000_000).also { effects.run(FrameMillis) }
    fun frames(count: Int) = repeat(count) { frame().close() }
    frames(4)
    val page = semanticsOwners.single()
    fun opened(control: IntRect, click: Click, toasts: List<SemanticsNode>? = null): Opened {
        // The popup may fill the window, and so may what only arranges its content.
        val nodes = toasts ?: (semanticsOwners - page).flatMap { it.rootSemanticsNode.all() }.filter { node -> node.config.any { it.key !in Arranging } }
        return Opened(control, click, nodes.map { it.boundsInRoot.roundToIntRect() }.reduceOrNull(IntRect::union), toasts != null, frame())
    }

    val controls = page.rootSemanticsNode.all()
    // Also a control that is disabled can have a tooltip.
    controls.firstOrNull { SemanticsActions.OnClick in it.config }?.let { control ->
        val area = control.boundsInRoot.roundToIntRect()
        val hover = Click(area.center, button = null)
        val before = effects.timersRunning
        sendPointerEvent(PointerEventType.Move, hover.at.toOffset())
        frames(2)
        if (effects.timersRunning > before) frames((HoverMillis / FrameMillis).toInt())
        if (semanticsOwners.size > 1) {
            frames(frames)
            return opened(area, hover)
        }
        sendPointerEvent(PointerEventType.Exit, hover.at.toOffset())
        frames(2)
    }

    val enabled = controls.filter { SemanticsProperties.Disabled !in it.config }
    // A click on a text field only gives it the focus. A date picker has a button in it.
    val control = enabled.firstOrNull { SemanticsActions.OnClick in it.config && SemanticsActions.SetText !in it.config }
    val area = (control ?: enabled.firstOrNull { SemanticsActions.OnLongClick in it.config && SemanticsActions.SetText !in it.config } ?: return null).boundsInRoot.roundToIntRect()
    // A context menu opens at the mouse, and must not cover what is in the middle.
    val below = IntOffset(area.center.x, (area.center.y + area.bottom) / 2)
    val click = if (control != null) Click(area.center, PointerButton.Primary) else Click(below, PointerButton.Secondary)
    // A toast is part of the page, but not of the example. Screen readers say it when it comes.
    fun toasts() = page.rootSemanticsNode.all().filter { SemanticsProperties.LiveRegion in it.config }
        .filterNot { example().encloses(it.boundsInRoot.roundToIntRect()) }
    val before = toasts().map { it.id }
    click(click)
    frames(4)
    val isToast = semanticsOwners.size == 1
    if (isToast && toasts().all { it.id in before }) return null

    frames(frames)
    return opened(area, click, if (isToast) toasts() else null)
}

@OptIn(ExperimentalComposeUiApi::class)
private fun ImageComposeScene.click(click: Click) {
    val position = click.at.toOffset()
    val pressed = PointerButtons(isPrimaryPressed = click.button == PointerButton.Primary, isSecondaryPressed = click.button == PointerButton.Secondary)
    sendPointerEvent(PointerEventType.Enter, position)
    sendPointerEvent(PointerEventType.Press, position, buttons = pressed, button = click.button)
    sendPointerEvent(PointerEventType.Release, position, buttons = PointerButtons(), button = click.button)
    sendPointerEvent(PointerEventType.Exit, position)
}

/** What something in an example has that people read or use. */
private val Shown = setOf(SemanticsProperties.Text, SemanticsProperties.EditableText, SemanticsActions.OnClick)

private val Arranging = setOf(SemanticsProperties.IsPopup, SemanticsProperties.IsTraversalGroup)

private fun SemanticsNode.all(): List<SemanticsNode> = listOf(this) + children.flatMap { it.all() }

private fun IntRect.union(other: IntRect) = IntRect(minOf(left, other.left), minOf(top, other.top), maxOf(right, other.right), maxOf(bottom, other.bottom))

private fun IntRect.encloses(other: IntRect) = left <= other.left && top <= other.top && right >= other.right && bottom >= other.bottom

/** The color around [card], from a corner of the window that it does not cover. */
private fun Image.backdrop(card: IntRect): Int {
    val corners = listOf(IntOffset(0, 0), IntOffset(width - 1, 0), IntOffset(0, height - 1), IntOffset(width - 1, height - 1))
    val corner = corners.firstOrNull { !card.contains(it) } ?: corners.first()
    return cut(IntRect(corner, IntSize(1, 1))).use { pixel -> Bitmap.makeFromImage(pixel).use { it.getColor(0, 0) } }
}

private fun Image.cut(area: IntRect): Image = Bitmap().use { bitmap ->
    bitmap.allocN32Pixels(area.width, area.height)
    check(readPixels(bitmap, area.left, area.top))
    Image.makeFromBitmap(bitmap.setImmutable())
}

@OptIn(ExperimentalComposeUiApi::class)
private fun ImageComposeScene.describe() =
    semanticsOwners.flatMap { it.rootSemanticsNode.children }.flatMap(::describe).distinct().joinToString(", ")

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
