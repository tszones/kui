package dev.kui.components.sidebar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.iconbutton.LocalKuiIconButtonContentColor
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.KuiColors
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.collectIsFocusVisibleAsState
import kotlin.math.roundToInt

/**
 * How far the sidebar around an item is open.
 *
 * @property progress 0 when only icons show, 1 when labels show.
 * @property itemWidth width of an item when the sidebar is open. Labels are laid out in it all the
 *   time, so that their lines do not break differently while the width changes.
 */
@Immutable
internal class SidebarLayout(val progress: State<Float>, val itemWidth: Dp)

internal fun lerp(from: Int, to: Int, fraction: Float): Int = from + ((to - from) * fraction).roundToInt()

internal val LocalSidebarLayout = compositionLocalOf<SidebarLayout?> { null }

/**
 * Navigation at the side of a window, for tablets and desktop apps.
 *
 * ```
 * KuiSidebar(
 *     collapsed = collapsed,
 *     header = { KuiSidebarItem("Acme", icon = { Logo() }) },
 *     footer = {
 *         KuiSidebarItem(
 *             onClick = ::openAccount,
 *             label = "Maya Chen",
 *             description = "maya@example.com",
 *             icon = { Avatar(user) },
 *         )
 *     },
 * ) {
 *     KuiSidebarGroup("Workspace") {
 *         KuiSidebarItem(page == Inbox, onClick = { page = Inbox }, label = "Inbox", icon = { Icon(InboxIcon) })
 *         KuiSidebarItem(page == Drafts, onClick = { page = Drafts }, label = "Drafts", icon = { Icon(DraftsIcon) })
 *     }
 * }
 * ```
 *
 * [collapsed] leaves only the icons. They stay where they are while the width changes. A tooltip
 * shows the label of the item under the mouse, with keyboard focus, or under a finger that rests on
 * it. Accessibility services still read all labels.
 *
 * In a window that has no space for it, put it in a [KuiSidebarSheet].
 *
 * Fills the height. [header] and [footer] stay in place, and [content] scrolls between them. The
 * background reaches behind the system bars and a camera cutout, and the content stays clear of
 * them. Insets that a parent has already handled are not added again.
 *
 * The up and down arrow keys move focus between the items, and Home and End go to the first and
 * the last one. Tab stops at every item too.
 *
 * @param modifier applied to the sidebar.
 * @param collapsed whether only icons are shown.
 * @param width width while it is open, without insets.
 * @param onWidthChange lets people drag the edge of the open sidebar, or move it with the left and
 *   right arrow keys. Called with the new width, from 192 to 400dp. Set [width] to it.
 * @param header app name or a workspace switcher.
 * @param footer usually the signed-in user.
 * @param windowInsets space to keep clear at the top, the bottom, and the start.
 * @param content [KuiSidebarGroup] sections with [KuiSidebarItem] rows.
 */
@Composable
fun KuiSidebar(
    modifier: Modifier = Modifier,
    collapsed: Boolean = false,
    width: Dp = 256.dp,
    onWidthChange: ((Dp) -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    windowInsets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Start + WindowInsetsSides.Vertical),
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val spacing = LocalKuiSpacing.current
    val focusManager = LocalFocusManager.current

    val progress = animateFloatAsState(
        targetValue = if (collapsed) 0f else 1f,
        animationSpec = tween(LocalKuiMotion.current.baseMillis),
        label = "kui-sidebar",
    )
    val collapsedWidth = LocalKuiControlSizes.current.medium + spacing.sm * 2
    val layout = remember(progress, width, spacing) { SidebarLayout(progress, width - spacing.sm * 2) }

    CompositionLocalProvider(LocalSidebarLayout provides layout) {
        Box(
            modifier = modifier
                .semantics { isTraversalGroup = true }
                .background(colors.sidebar)
                .drawWithContent {
                    drawContent()
                    val line = 1.dp.roundToPx().toFloat()
                    val x = if (layoutDirection == LayoutDirection.Ltr) size.width - line else 0f
                    drawRect(colors.border, Offset(x, 0f), Size(line, size.height))
                }
                .windowInsetsPadding(windowInsets)
                .fillMaxHeight()
                .layout { measurable, constraints ->
                    // Here and not in composition, so that opening only lays out again.
                    val target = lerp(collapsedWidth.roundToPx(), width.roundToPx(), progress.value)
                    val fixed = target.coerceIn(constraints.minWidth, constraints.maxWidth)
                    val placeable = measurable.measure(constraints.copy(minWidth = fixed, maxWidth = fixed))
                    layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
                }
                .clipToBounds(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties {
                        onExit = {
                            // The arrow keys stay in the sidebar; Tab leaves it.
                            if (requestedFocusDirection.isVertical) cancelFocusChange()
                        }
                    }
                    .focusGroup()
                    .onKeyEvent { event ->
                        event.type == KeyEventType.KeyDown && focusManager.moveInSidebar(event.key)
                    },
            ) {
                if (header != null) SidebarEdge(header)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .selectableGroup()
                        .padding(vertical = spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    content()
                }
                if (footer != null) SidebarEdge(footer)
            }
            if (onWidthChange != null && !collapsed) {
                SidebarHandle(width, onWidthChange, Modifier.align(Alignment.CenterEnd))
            }
        }
    }
}

/** The end edge of the sidebar, to drag with a mouse or a finger, or to move with the arrow keys. */
@Composable
private fun SidebarHandle(width: Dp, onWidthChange: (Dp) -> Unit, modifier: Modifier) {
    val density = LocalDensity.current
    val toEnd = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    val currentWidth by rememberUpdatedState(width)
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val dragged by source.collectIsDraggedAsState()
    val focusVisible by source.collectIsFocusVisibleAsState()
    val color = LocalKuiColors.current.ring

    // How far the edge would be without the limits, so that it meets the mouse again on the way back.
    var reached by remember { mutableStateOf(width) }
    fun changeTo(value: Dp) = onWidthChange(value.coerceIn(MinWidth, MaxWidth))

    Box(
        modifier
            .fillMaxHeight()
            .width(8.dp)
            .hoverable(source)
            .draggable(
                state = rememberDraggableState { delta ->
                    reached += with(density) { delta.toDp() } * toEnd
                    changeTo(reached)
                },
                orientation = Orientation.Horizontal,
                interactionSource = source,
                startDragImmediately = true,
                onDragStarted = { reached = currentWidth },
            )
            .onKeyEvent { event ->
                val step = when (event.key) {
                    Key.DirectionRight -> KeyStep * toEnd
                    Key.DirectionLeft -> KeyStep * -toEnd
                    else -> return@onKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown) changeTo(currentWidth + step)
                true
            }
            .focusable(interactionSource = source)
            // The width is only something to see.
            .clearAndSetSemantics { }
            .drawBehind {
                if (!hovered && !dragged && !focusVisible) return@drawBehind
                val line = 2.dp.toPx()
                val x = if (layoutDirection == LayoutDirection.Ltr) size.width - line else 0f
                drawRect(color, Offset(x, 0f), Size(line, size.height))
            },
    )
}

/** The labels need the smaller one, and the page beside the sidebar is squeezed by more than the larger one. */
private val MinWidth = 192.dp
private val MaxWidth = 400.dp

private val KeyStep = 16.dp

/** The background, also behind the system bars. */
internal val KuiColors.sidebar: Color
    get() = muted.copy(alpha = muted.alpha * 0.5f).compositeOver(background)

private val FocusDirection.isVertical: Boolean
    get() = this == FocusDirection.Up || this == FocusDirection.Down

private fun FocusManager.moveInSidebar(key: Key): Boolean = when (key) {
    Key.DirectionDown -> moveFocus(FocusDirection.Down)
    Key.DirectionUp -> moveFocus(FocusDirection.Up)
    Key.MoveEnd -> moveAllTheWay(FocusDirection.Down)
    Key.MoveHome -> moveAllTheWay(FocusDirection.Up)
    else -> false
}

private fun FocusManager.moveAllTheWay(direction: FocusDirection): Boolean {
    var moved = false
    while (moveFocus(direction)) moved = true
    return moved
}

/** The header or the footer. */
@Composable
private fun SidebarEdge(content: @Composable () -> Unit) {
    val spacing = LocalKuiSpacing.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(spacing.sm),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        content()
    }
}

/**
 * Section of a [KuiSidebar] with an optional [label]. The label hides while the sidebar is
 * collapsed.
 *
 * @param label name of the section, a heading for accessibility services.
 * @param modifier applied to the section.
 * @param content [KuiSidebarItem] rows.
 */
@Composable
fun KuiSidebarGroup(
    label: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val spacing = LocalKuiSpacing.current
    val sidebar = LocalSidebarLayout.current
    Column(modifier.fillMaxWidth().padding(horizontal = spacing.sm)) {
        if (label != null) {
            KuiText(
                text = label,
                modifier = Modifier
                    .semantics { heading() }
                    .layout { measurable, constraints ->
                        val open = sidebar?.progress?.value ?: 1f
                        val width = sidebar?.itemWidth?.roundToPx() ?: constraints.maxWidth
                        val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = width))
                        layout(minOf(placeable.width, constraints.maxWidth), (placeable.height * open).toInt()) {
                            placeable.placeRelativeWithLayer(0, 0) { alpha = open }
                        }
                    }
                    .padding(horizontal = spacing.sm, vertical = 6.dp),
                variant = KuiTextVariant.Caption,
                color = LocalKuiColors.current.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            content()
        }
    }
}

/**
 * Button that opens and collapses a [KuiSidebar], usually at the start of a top bar.
 *
 * @param collapsed whether the sidebar is collapsed now.
 * @param onCollapsedChange called with the new value.
 * @param contentDescription name for accessibility services, in the language of the app.
 */
@Composable
fun KuiSidebarToggle(
    collapsed: Boolean,
    onCollapsedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = if (collapsed) "Expand sidebar" else "Collapse sidebar",
) {
    KuiIconButton(
        contentDescription = contentDescription,
        onClick = { onCollapsedChange(!collapsed) },
        modifier = modifier,
        variant = KuiIconButtonVariant.Ghost,
    ) {
        val color = LocalKuiIconButtonContentColor.current
        Canvas(Modifier.size(20.dp)) {
            val stroke = 1.5.dp.toPx()
            val edge = 3.dp.toPx()
            drawRoundRect(
                color = color,
                topLeft = Offset(edge, edge),
                size = Size(size.width - edge * 2, size.height - edge * 2),
                cornerRadius = CornerRadius(2.dp.toPx()),
                style = Stroke(stroke),
            )
            val x = if (layoutDirection == LayoutDirection.Ltr) 8.dp.toPx() else size.width - 8.dp.toPx()
            drawLine(color, Offset(x, edge), Offset(x, size.height - edge), stroke)
        }
    }
}
