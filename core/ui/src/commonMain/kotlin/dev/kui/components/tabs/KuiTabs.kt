package dev.kui.components.tabs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.rovingfocus.KuiRovingKeys
import dev.kui.components.rovingfocus.kuiRovingFocusGroup
import dev.kui.components.rovingfocus.kuiRovingFocusItem
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography
import dev.kui.theme.collectIsFocusVisibleAsState
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull

/** Between the bar and the field behind the selected tab. */
private val FieldInset = 3.dp

/** How much of the next tab stays in view, as a hint that there are more, and to click on. */
private val Peek = 32.dp

private val LocalTabs = compositionLocalOf<Pair<KuiTabsState, TabsOptions>?> { null }

private data class TabsOptions(val variant: KuiTabsVariant, val activateOnFocus: Boolean)

/**
 * A row of tabs that switches between views in the same place.
 *
 * ```
 * KuiTabs {
 *     KuiTab(selected = tab == Tab.Account, onClick = { tab = Tab.Account }, label = "Account")
 *     KuiTab(selected = tab == Tab.Password, onClick = { tab = Tab.Password }, label = "Password")
 * }
 * KuiTabContent(tab) { shown -> ... }
 * ```
 *
 * The bar is as wide as its tabs. With `Modifier.fillMaxWidth()` the tabs share the width. Tabs that
 * do not fit scroll sideways, and the selected one is always scrolled into view.
 *
 * The bar is one stop for the Tab key, at the selected tab. The left and right arrow keys, Home, and
 * End move between the tabs, and disabled ones are skipped. Accessibility services read each one as
 * a tab with its position, such as "Password, tab, 2 of 3".
 *
 * To follow a pager that is swiped, pass its [position]:
 *
 * ```
 * KuiTabs(position = { pager.currentPage + pager.currentPageOffsetFraction }) {
 *     pages.forEachIndexed { index, page ->
 *         KuiTab(
 *             selected = pager.targetPage == index,
 *             onClick = { scope.launch { pager.animateScrollToPage(index) } },
 *             label = page.name,
 *         )
 *     }
 * }
 * ```
 *
 * @param modifier applied to the bar.
 * @param variant a bar with a field behind the selected tab, or a line under it.
 * @param activateOnFocus whether the arrow keys select a tab at once. Pass false when showing a tab
 *   is slow, for example because it loads something. The keys then only move the focus, and Enter or
 *   Space selects.
 * @param position where the mark of the selected tab is, counted in tabs: 0 is the first tab, and
 *   1.5 is halfway between the second and the third. Without it, the mark slides to the selected
 *   tab by itself.
 * @param scrollState how far the tabs are scrolled.
 * @param content one [KuiTab] for each view.
 */
@Composable
fun KuiTabs(
    modifier: Modifier = Modifier,
    variant: KuiTabsVariant = KuiTabsVariant.Default,
    activateOnFocus: Boolean = true,
    position: (() -> Float)? = null,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val spacing = LocalKuiSpacing.current
    val motion = LocalKuiMotion.current
    val state = remember { KuiTabsState() }
    val policy = remember(state, scrollState) { TabsMeasurePolicy(state, scrollState) }
    val filled = variant == KuiTabsVariant.Default

    KeepSelectedInView(state, scrollState, motion.baseMillis)

    val shape = RoundedCornerShape(radius.lg)
    Layout(
        modifier = modifier
            .selectableGroup()
            .semantics { isTraversalGroup = true }
            .then(
                if (filled) {
                    Modifier.clip(shape).background(colors.muted)
                } else {
                    Modifier.drawBehind {
                        val line = 1.dp.roundToPx().toFloat()
                        drawRect(colors.border, Offset(0f, size.height - line), Size(size.width, line))
                    }
                },
            )
            .layout { measurable, constraints ->
                policy.barWidth = constraints.maxWidth
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            }
            .horizontalScroll(scrollState)
            // Inside of the scroll container, which would take Page Up and Page Down.
            .kuiRovingFocusGroup(KuiRovingKeys.LeftRight)
            .onPlaced { state.coordinates = it }
            .kuiTabIndicator(state, position, motion.baseMillis) { tab ->
                if (filled) drawField(tab, colors.background, colors.border, radius.lg) else drawLine(tab, colors.foreground)
            },
        content = {
            CompositionLocalProvider(LocalTabs provides (state to TabsOptions(variant, activateOnFocus)), content = content)
        },
        measurePolicy = policy.also {
            it.edge = if (filled) FieldInset else 0.dp
            it.gap = if (filled) 0.dp else spacing.xs
        },
    )
}

private fun DrawScope.drawField(tab: Rect, color: Color, border: Color, barRadius: Dp) {
    val inset = FieldInset.toPx()
    val line = 1.dp.toPx()
    val corner = maxOf(0f, barRadius.toPx() - inset)
    val top = Offset(tab.left, tab.top + inset)
    val size = Size(tab.width, tab.height - inset * 2)
    drawRoundRect(color, top, size, CornerRadius(corner))
    drawRoundRect(
        color = border,
        topLeft = top + Offset(line / 2, line / 2),
        size = Size(size.width - line, size.height - line),
        cornerRadius = CornerRadius(maxOf(0f, corner - line / 2)),
        style = Stroke(line),
    )
}

private fun DrawScope.drawLine(tab: Rect, color: Color) {
    val height = 2.dp.toPx()
    drawRect(color, Offset(tab.left, tab.bottom - height), Size(tab.width, height))
}

/**
 * One tab in a [KuiTabs].
 *
 * @param selected whether this view is shown.
 * @param onClick called on click, Enter, or Space, also when the tab is already selected, and when
 *   the arrow keys arrive here, unless the bar has `activateOnFocus = false`.
 * @param label name of the view, one or two words. It stays on one line and ends in an ellipsis
 *   when it is wider than the bar.
 * @param modifier applied to the tab.
 * @param enabled when false, the tab is dimmed and ignores input.
 * @param badge shown after the label, usually a
 *   [KuiCountBadge][dev.kui.components.badge.KuiCountBadge].
 * @param icon shown before the label. It follows [LocalKuiContentColor].
 */
@Composable
fun KuiTab(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    badge: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
) {
    val (state, options) = checkNotNull(LocalTabs.current) { "KuiTab has to be inside KuiTabs" }
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current
    val spacing = LocalKuiSpacing.current
    val filled = options.variant == KuiTabsVariant.Default

    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val focusVisible by source.collectIsFocusVisibleAsState()

    val handle = remember { KuiTabHandle() }
    handle.selected = selected
    // While composing, so that the bar knows its tabs in the first frame.
    remember(state) { state.tabs += handle }
    DisposableEffect(state) {
        onDispose { state.tabs -= handle }
    }

    val color by animateColorAsState(
        targetValue = if (selected || (enabled && (hovered || pressed))) colors.foreground else colors.mutedForeground,
        animationSpec = tween(LocalKuiMotion.current.fastMillis),
        label = "kui-tab-content",
    )
    val currentOnClick by rememberUpdatedState(onClick)
    val onArrow = remember(options) { { if (options.activateOnFocus) currentOnClick() } }

    Row(
        modifier = modifier
            .then(TabParentData(handle))
            .onGloballyPositioned { tab ->
                val bar = state.coordinates
                if (bar != null && bar.isAttached) handle.bounds = bar.localBoundingBoxOf(tab, clipBounds = false)
            }
            .alpha(if (enabled) 1f else 0.5f)
            .kuiRovingFocusItem(selected, enabled, onArrow)
            .selectable(
                selected = selected,
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Tab,
                onClick = onClick,
            )
            .drawBehind {
                if (focusVisible && enabled) {
                    val inset = 1.dp.toPx()
                    val above = inset + if (filled) FieldInset.toPx() else 0f
                    val below = inset + if (filled) FieldInset.toPx() else 2.dp.toPx()
                    val corner = if (filled) radius.lg.toPx() - FieldInset.toPx() else radius.md.toPx()
                    drawRoundRect(
                        color = colors.ring,
                        topLeft = Offset(inset, above),
                        size = Size(size.width - inset * 2, size.height - above - below),
                        cornerRadius = CornerRadius(maxOf(0f, corner - inset)),
                        style = Stroke(2.dp.toPx()),
                    )
                }
            }
            .heightIn(min = LocalKuiControlSizes.current.medium)
            .padding(horizontal = spacing.md, vertical = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalKuiContentColor provides color) {
            icon?.invoke()
            BasicText(
                text = label,
                modifier = Modifier.weight(1f, fill = false),
                style = LocalKuiTypography.current.label.copy(color = color),
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
            )
            badge?.invoke()
        }
    }
}

private data class TabParentData(val handle: KuiTabHandle) : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?): Any = handle
}

/** Scrolls when another tab is selected. What the bar shows first is up to [TabsMeasurePolicy]. */
@Composable
private fun KeepSelectedInView(state: KuiTabsState, scrollState: ScrollState, durationMillis: Int) {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    LaunchedEffect(state, scrollState, durationMillis, density, direction) {
        var first = true
        snapshotFlow { state.selected?.takeIf { it.bounds != null } }.filterNotNull().collectLatest { tab ->
            val bounds = tab.bounds
            val bar = state.coordinates
            if (bounds != null && bar != null && bar.isAttached) {
                val start = if (direction == LayoutDirection.Rtl) bar.size.width - bounds.right else bounds.left
                val by = scrollState.distanceTo(start, start + bounds.width, scrollState.viewportSize, with(density) { Peek.toPx() })
                if (first || durationMillis == 0) {
                    scrollState.scrollBy(by)
                } else {
                    scrollState.glideBy(by, durationMillis)
                }
            }
            first = false
        }
    }
}

/**
 * Moves like `animateScrollBy`, but not as a scroll. While something scrolls, Compose takes a touch as
 * a wish to stop it, so a quick second tap would not select a tab.
 */
private suspend fun ScrollState.glideBy(distance: Float, durationMillis: Int) {
    if (distance == 0f) return
    // Ends a scroll that is under way, such as the one of the focus.
    scrollBy(0f)
    var moved = 0f
    var stopped = false
    animate(0f, distance, animationSpec = tween(durationMillis)) { value, _ ->
        // Somebody scrolls the bar.
        if (isScrollInProgress) stopped = true
        if (!stopped) {
            dispatchRawDelta(value - moved)
            moved = value
        }
    }
}

/** How far to scroll until a tab is in view, together with a part of the tabs next to it. */
private fun ScrollState.distanceTo(start: Float, end: Float, viewport: Int, peek: Float): Float {
    // A tab that is nearly as wide as the bar leaves less room for its neighbors.
    val around = minOf(peek, (viewport - (end - start)) / 2).coerceAtLeast(0f)
    return when {
        start - around < value -> start - around - value
        end + around > value + viewport -> end + around - viewport - value
        else -> 0f
    }
}

/**
 * Places the tabs in a row. When there is room to spare, they share it like equal columns, as far as
 * the longest labels allow that.
 */
private class TabsMeasurePolicy(private val state: KuiTabsState, private val scrollState: ScrollState) : MeasurePolicy {
    var barWidth = Constraints.Infinity
    var edge = 0.dp
    var gap = 0.dp

    private var revealedAt: Int? = null

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val edge = edge.roundToPx()
        val gap = gap.roundToPx()
        val around = edge * 2 + gap * maxOf(0, measurables.size - 1)
        val widest = if (barWidth == Constraints.Infinity) barWidth else maxOf(0, barWidth - edge * 2)
        val natural = measurables.map { minOf(it.maxIntrinsicWidth(Constraints.Infinity), widest) }
        val widths = share(constraints.minWidth - around, natural)
        val height = measurables.zip(widths) { tab, width -> tab.maxIntrinsicHeight(width) }
            .maxOrNull().let { maxOf(it ?: 0, constraints.minHeight) }.coerceAtMost(constraints.maxHeight)
        val tabs = measurables.zip(widths) { tab, width -> tab.measure(Constraints.fixed(width, height)) }
        val contentWidth = maxOf(constraints.minWidth, widths.sum() + around)

        // Only now, not when the tabs are placed: the scroll container is about to place them, and would show one
        // frame with the selected tab outside of the bar. A resized window can push it out as well.
        if (barWidth != Constraints.Infinity && revealedAt != barWidth) {
            val selected = Snapshot.withoutReadObservation {
                measurables.indexOfFirst { (it.parentData as? KuiTabHandle)?.selected == true }
            }
            if (selected >= 0) {
                revealedAt = barWidth
                val start = edge + widths.take(selected).sum() + gap * selected
                Snapshot.withoutReadObservation {
                    val viewport = minOf(barWidth, contentWidth)
                    val by = scrollState.distanceTo(start.toFloat(), (start + widths[selected]).toFloat(), viewport, Peek.toPx())
                    // The scroll container has not seen the new width yet, and does not limit this.
                    scrollState.dispatchRawDelta((scrollState.value + by).coerceIn(0f, (contentWidth - viewport).toFloat()) - scrollState.value)
                }
            }
        }

        return layout(contentWidth, height) {
            var x = edge
            for (tab in tabs) {
                tab.placeRelative(x, 0)
                x += tab.width + gap
            }
        }
    }

    /** Widths that add up to [width], or [natural] when that is more. No tab gets less than its natural width. */
    private fun share(width: Int, natural: List<Int>): List<Int> {
        if (natural.isEmpty() || natural.sum() >= width) return natural
        val widths = natural.toMutableList()
        var open = natural.indices.toList()
        var left = width
        while (open.isNotEmpty()) {
            val (long, rest) = open.partition { natural[it] > left / open.size }
            if (long.isEmpty()) {
                open.forEachIndexed { at, tab -> widths[tab] = left / open.size + if (at < left % open.size) 1 else 0 }
                break
            }
            left -= long.sumOf { natural[it] }
            open = rest
        }
        return widths
    }
}
