package dev.kui.components.carousel

import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography
import dev.kui.theme.collectIsFocusVisibleAsState
import dev.kui.theme.kuiFocusRing
import kotlinx.coroutines.launch

/**
 * One page at a time, with a horizontal swipe or the controls below it. Give it a bounded width.
 *
 * ```
 * val pager = rememberPagerState { photos.size }
 * KuiCarousel(pager) { index -> Photo(photos[index]) }
 * ```
 *
 * [state] owns the page count and zero-based position. [summary] receives the one-based page
 * number and the count. The controls disappear for a single page. An empty list takes no space.
 * [previousLabel] and [nextLabel] name the buttons for accessibility services.
 */
@Composable
fun KuiCarousel(
    state: PagerState,
    modifier: Modifier = Modifier,
    previousLabel: String = "Previous slide",
    nextLabel: String = "Next slide",
    summary: (page: Int, count: Int) -> String = { page, count -> "Slide $page of $count" },
    content: @Composable (page: Int) -> Unit,
) {
    val count = state.pageCount
    if (count <= 0) return

    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val duration = LocalKuiMotion.current.baseMillis
    val scope = rememberCoroutineScope()
    fun goTo(page: Int) {
        if (page !in 0 until state.pageCount) return
        scope.launch {
            if (duration == 0) state.scrollToPage(page)
            else state.animateScrollToPage(page, animationSpec = tween(duration))
        }
    }

    val gap = LocalKuiSpacing.current.sm
    Layout(modifier = modifier.semantics { isTraversalGroup = true }, content = {
        HorizontalPager(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            userScrollEnabled = count > 1,
            flingBehavior = PagerDefaults.flingBehavior(state, snapAnimationSpec = tween(duration)),
        ) { page -> content(page) }
        if (count == 1) return@Layout

        val current = state.settledPage.coerceIn(0, count - 1)
        // Only handle keys on the controls. A field inside a slide needs its own arrow keys.
        Row(
            Modifier.fillMaxWidth().padding(4.dp).onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || event.isAltPressed || event.isCtrlPressed ||
                    event.isMetaPressed || event.isShiftPressed
                ) return@onKeyEvent false
                val target = state.targetPage
                when (event.key) {
                    Key.DirectionRight -> goTo(if (rtl) target - 1 else target + 1)
                    Key.DirectionLeft -> goTo(if (rtl) target + 1 else target - 1)
                    Key.MoveHome -> goTo(0)
                    Key.MoveEnd -> goTo(count - 1)
                    else -> return@onKeyEvent false
                }
                true
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Step(previousLabel, right = rtl, enabled = current > 0) { goTo(state.targetPage - 1) }
            BasicText(
                summary(current + 1, count),
                Modifier.weight(1f).padding(horizontal = LocalKuiSpacing.current.sm)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                style = LocalKuiTypography.current.label.copy(
                    color = LocalKuiColors.current.foreground,
                    textAlign = TextAlign.Center,
                ),
            )
            Step(nextLabel, right = !rtl, enabled = current < count - 1) { goTo(state.targetPage + 1) }
        }
    }) { children, constraints ->
        // Reserve the controls before a slide can fill the available height. In a scrolling
        // column the height is unbounded, so the pager must still measure its own content.
        val loose = constraints.copy(minHeight = 0)
        val controls = children.getOrNull(1)?.measure(loose)
        val space = if (controls == null) 0 else controls.height + gap.roundToPx()
        val available = if (loose.hasBoundedHeight) (loose.maxHeight - space).coerceAtLeast(0) else loose.maxHeight
        val slides = children.first().measure(loose.copy(maxHeight = available))
        val height = (slides.height + space).coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(slides.width, height) {
            slides.placeRelative(0, 0)
            controls?.placeRelative(0, height - controls.height)
        }
    }
}

@Composable
private fun Step(label: String, right: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    val visible by interactions.collectIsFocusVisibleAsState()
    val focused by interactions.collectIsFocusedAsState()
    val hovered by interactions.collectIsHoveredAsState()
    val pressed by interactions.collectIsPressedAsState()
    val colors = LocalKuiColors.current
    val radius = LocalKuiRadius.current.md
    val shape = RoundedCornerShape(radius)
    val active = enabled && (hovered || pressed)
    Canvas(
        Modifier.size(maxOf(48.dp, LocalKuiControlSizes.current.large))
            .kuiFocusRing(visible, colors.ring, radius)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(shape)
            .background(if (active) colors.accent else colors.background)
            .border(1.dp, colors.border, shape)
            // Keep focus at an end so the reverse arrow still works.
            .clickable(interactions, indication = null, enabled = enabled || focused, role = Role.Button) {
                if (enabled) onClick()
            }
            .semantics {
                contentDescription = label
                if (!enabled) disabled()
            },
    ) {
        val color = if (active) colors.accentForeground else colors.foreground
        val x = if (right) 2.dp.toPx() else -2.dp.toPx()
        for (y in listOf(-4.dp.toPx(), 4.dp.toPx())) {
            drawLine(color, center + Offset(-x, y), center + Offset(x, 0f), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}
