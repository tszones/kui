package dev.kui.components.window

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.awtEventOrNull
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiSpacing
import java.awt.MouseInfo
import java.awt.Point

/**
 * What a screen reader says about the buttons of a [KuiTitleBar]. Translate it with your app. On
 * macOS the system draws the buttons and names them itself.
 */
@Immutable
data class KuiWindowControlLabels(
    val minimize: String = "Minimize",
    val maximize: String = "Maximize",
    val restore: String = "Restore",
    val close: String = "Close",
)

/**
 * Title bar of a [KuiWindow]. Place it at the top edge of the window. Dragging it moves the window,
 * a double-click maximizes it, and a right-click opens the menu of the system, wherever no control
 * is under the pointer.
 *
 * ```
 * KuiTitleBar(
 *     leading = { FileMenu() },
 *     trailing = { ThemeButton() },
 * ) {
 *     KuiTitleBarText("Mail")
 * }
 * ```
 *
 * Next to a sidebar that reaches the top edge, use two of them: one above the sidebar with
 * `windowControls = false`, and one above the page. On macOS each leaves space for the buttons of
 * the system if it is below them.
 *
 * Buttons, fields, and other controls in it are smaller than usual, so that they fit: 28dp in a bar of
 * 40dp, and as in the rest of the app from 48dp on. The text in them stays the same. A dialog or popover
 * gets these sizes too if it is in the bar, so put it next to the bar instead. For other sizes, provide
 * [LocalKuiControlSizes] in the content.
 *
 * @param modifier applied to the bar.
 * @param height of the bar. On macOS the system draws its buttons for a height of 28dp, near the top.
 * @param windowControls whether the buttons to minimize, maximize, and close the window are at the
 *   right end. macOS has its own and ignores this.
 * @param windowControlLabels names of these buttons for screen readers.
 * @param showDivider draws a line at the bottom.
 * @param leading for example the icon of the app or a menu.
 * @param trailing for example a button for the theme.
 * @param content usually a [KuiTitleBarText], but it can also be tabs or a search field. It takes
 *   the space between [leading] and [trailing].
 */
@Composable
fun KuiTitleBar(
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
    windowControls: Boolean = true,
    windowControlLabels: KuiWindowControlLabels = KuiWindowControlLabels(),
    showDivider: Boolean = true,
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable () -> Unit = {},
) {
    val info = LocalKuiWindow.current
    val colors = LocalKuiColors.current
    val spacing = LocalKuiSpacing.current
    val focused = LocalWindowInfo.current.isWindowFocused
    val placement = info?.state?.placement ?: WindowPlacement.Floating
    val contentColor by animateColorAsState(
        targetValue = if (focused) colors.foreground else colors.mutedForeground,
        animationSpec = tween(LocalKuiMotion.current.fastMillis),
        label = "kui-title-bar",
    )
    // Where the bar begins, because it can be next to a sidebar.
    var left by remember { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val systemControls = if (info == null || placement == WindowPlacement.Fullscreen) 0.dp else info.frame.systemControlsWidth
    val layoutDirection = LocalLayoutDirection.current
    if (info != null) {
        LaunchedEffect(info, height, placement) { info.frame.setTitleBar(height, placement == WindowPlacement.Fullscreen) }
    }

    val room = (height - 12.dp).coerceAtLeast(24.dp)
    val sizes = LocalKuiControlSizes.current.let {
        it.copy(small = minOf(it.small, room), medium = minOf(it.medium, room), large = minOf(it.large, room + 4.dp))
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .onGloballyPositioned { left = with(density) { it.positionInWindow().x.toDp() } }
                .background(colors.background)
                .drawWithContent {
                    drawContent()
                    if (!showDivider) return@drawWithContent
                    val line = 1.dp.roundToPx().toFloat()
                    drawRect(colors.border, Offset(0f, size.height - line), Size(size.width, line))
                }
                .kuiWindowDragArea()
                .absolutePadding(left = (systemControls - left).coerceAtLeast(0.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(
                LocalLayoutDirection provides layoutDirection,
                LocalKuiContentColor provides contentColor,
                LocalKuiControlSizes provides sizes,
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(start = spacing.md, end = spacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leading?.invoke(this)
                    Box(Modifier.weight(1f)) { content() }
                    trailing?.invoke(this)
                }
            }
            if (windowControls && info != null && info.frame.customControls) {
                val frame = info.frame
                WindowControls(
                    restores = placement != WindowPlacement.Floating,
                    color = contentColor,
                    labels = windowControlLabels,
                    onMinimize = frame::minimize,
                    onMaximize = {
                        if (placement == WindowPlacement.Fullscreen) info.state.placement = WindowPlacement.Floating
                        else frame.toggleMaximized()
                    }.takeIf { frame.window.isResizable },
                    onClose = frame::close,
                    maximizeModifier = Modifier.onGloballyPositioned {
                        val bounds = it.boundsInWindow()
                        frame.setMaximizeButton(bounds.left.toInt(), bounds.top.toInt(), bounds.right.toInt(), bounds.bottom.toInt())
                    },
                    maximizeHovered = frame.maximizeHovered,
                    maximizePressed = frame.maximizePressed,
                )
            }
        }
    }
}

/**
 * Name of the app or the document in a [KuiTitleBar], on one line. It is fainter while the window
 * does not have the focus.
 *
 * @param text the name.
 * @param modifier applied to the text.
 * @param color text color.
 */
@Composable
fun KuiTitleBarText(text: String, modifier: Modifier = Modifier, color: Color = LocalKuiContentColor.current) {
    KuiText(
        text = text,
        modifier = modifier,
        variant = KuiTextVariant.Label,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Moves a [KuiWindow] by the background of this element, like a title bar. A double-click maximizes
 * the window, and a right-click opens the menu of the system. Whatever a child uses itself, such as
 * a click on a button, is left to it. It does nothing in other windows.
 *
 * [KuiTitleBar] has it already. Use it for other parts of the window that should move it.
 */
fun Modifier.kuiWindowDragArea(): Modifier = composed {
    val info = LocalKuiWindow.current
    if (info == null || !info.frame.customTitleBar || info.state.placement == WindowPlacement.Fullscreen) {
        return@composed Modifier
    }
    val frame = info.frame
    pointerInput(frame) {
        awaitPointerEventScope {
            var start: Offset? = null
            // Where the pointer and the window were, while the app itself moves the window.
            var moving: Pair<Point, Point>? = null
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.first()
                when {
                    event.type == PointerEventType.Press && change.isConsumed -> start = null

                    event.type == PointerEventType.Press && event.buttons.isPrimaryPressed -> {
                        if (event.awtEventOrNull?.clickCount == 2) {
                            start = null
                            frame.doubleClick()
                        } else {
                            start = change.position
                        }
                    }

                    event.type == PointerEventType.Press && event.buttons.isSecondaryPressed -> frame.showMenu()

                    event.type == PointerEventType.Release -> {
                        start = null
                        moving = null
                    }

                    event.type == PointerEventType.Move -> {
                        moving?.let { (pointer, position) ->
                            val now = MouseInfo.getPointerInfo().location
                            frame.window.setLocation(position.x + now.x - pointer.x, position.y + now.y - pointer.y)
                        }
                        val from = start ?: continue
                        if (change.isConsumed) {
                            start = null
                        } else if ((change.position - from).getDistance() > 4.dp.toPx()) {
                            start = null
                            if (!frame.startMove() && info.state.placement == WindowPlacement.Floating) {
                                moving = MouseInfo.getPointerInfo().location to frame.window.location
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The buttons at the right end of the title bar, on systems that do not draw their own. */
@Composable
internal fun WindowControls(
    restores: Boolean,
    color: Color,
    labels: KuiWindowControlLabels,
    onMinimize: () -> Unit,
    /** Null in a window that cannot be resized. */
    onMaximize: (() -> Unit)?,
    onClose: () -> Unit,
    maximizeModifier: Modifier = Modifier,
    maximizeHovered: Boolean = false,
    maximizePressed: Boolean = false,
) {
    Row(Modifier.fillMaxHeight()) {
        Control(labels.minimize, color, onClick = onMinimize) {
            drawLine(it, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.dp.toPx())
        }
        if (onMaximize != null) {
            Control(
                name = if (restores) labels.restore else labels.maximize,
                color = color,
                onClick = onMaximize,
                modifier = maximizeModifier,
                hovered = maximizeHovered,
                pressed = maximizePressed,
            ) {
                val stroke = Stroke(1.dp.toPx())
                if (restores) {
                    val gap = 2.dp.toPx()
                    drawRect(it, Offset(0f, gap), Size(size.width - gap, size.height - gap), style = stroke)
                    drawLine(it, Offset(gap, 0f), Offset(size.width, 0f), stroke.width)
                    drawLine(it, Offset(size.width, 0f), Offset(size.width, size.height - gap), stroke.width)
                } else {
                    drawRect(it, style = stroke)
                }
            }
        }
        Control(labels.close, color, hover = Color(0xFFC42B1C), hoverContent = Color.White, onClick = onClose) {
            drawLine(it, Offset.Zero, Offset(size.width, size.height), 1.dp.toPx())
            drawLine(it, Offset(size.width, 0f), Offset(0f, size.height), 1.dp.toPx())
        }
    }
}

@Composable
private fun Control(
    name: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hovered: Boolean = false,
    pressed: Boolean = false,
    hover: Color = LocalKuiColors.current.accent,
    hoverContent: Color = LocalKuiColors.current.accentForeground,
    draw: DrawScope.(Color) -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val active = hovered || interactions.collectIsHoveredAsState().value
    val down = pressed || interactions.collectIsPressedAsState().value
    Box(
        modifier = modifier
            .width(46.dp)
            .fillMaxHeight()
            .background(if (active) hover.copy(alpha = if (down) 0.8f else 1f) else Color.Transparent)
            .focusProperties { canFocus = false }
            .clickable(interactions, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(10.dp)) { draw(if (active) hoverContent else color) }
    }
}
