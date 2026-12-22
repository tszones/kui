package dev.kui.components.breadcrumb

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.dropdownmenu.KuiDropdownMenu
import dev.kui.components.dropdownmenu.KuiDropdownMenuContent
import dev.kui.components.menu.KuiMenuItem
import dev.kui.components.overlay.kuiOpens
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.LocalKuiTypography
import dev.kui.theme.collectIsFocusVisibleAsState
import dev.kui.theme.kuiFocusRing

/** Declares the pages of a [KuiBreadcrumb], from the top of the app down to where one is. */
class KuiBreadcrumbScope internal constructor() {
    internal val pages = mutableListOf<BreadcrumbPage>()

    /**
     * A page on the way. The last one is the page that is open.
     *
     * @param label name of the page.
     * @param onClick opens the page. Without it, the page is only text.
     * @param icon shown before the label, also in the menu of pages that do not fit.
     */
    fun page(label: String, onClick: (() -> Unit)? = null, icon: (@Composable () -> Unit)? = null) {
        pages += BreadcrumbPage(label, onClick, icon)
    }
}

internal class BreadcrumbPage(val label: String, val onClick: (() -> Unit)?, val icon: (@Composable () -> Unit)?)

/**
 * The way from the top of the app to the page that is open.
 *
 * ```
 * KuiBreadcrumb {
 *     page("Projects", onClick = ::openProjects)
 *     page("Website", onClick = ::openProject)
 *     page("Settings")
 * }
 * ```
 *
 * It takes one line. When the pages do not fit, those after the first one move into a menu behind an
 * ellipsis, then the first one as well. The page that is open always stays, and is cut off with an
 * ellipsis when it is still too long.
 *
 * Every page is a stop for the Tab key, like a row of links. Accessibility services read a page as
 * a button, and the last one with [currentDescription].
 *
 * @param modifier applied to the row.
 * @param moreDescription what accessibility services say for the ellipsis.
 * @param currentDescription what they add to the name of the page that is open.
 * @param separator drawn between two pages.
 * @param content declares the pages.
 */
@Composable
fun KuiBreadcrumb(
    modifier: Modifier = Modifier,
    moreDescription: String = "Hidden pages",
    currentDescription: String = "Current page",
    separator: @Composable () -> Unit = { KuiBreadcrumbSeparator() },
    content: KuiBreadcrumbScope.() -> Unit,
) {
    val pages = KuiBreadcrumbScope().apply(content).pages
    val gap = LocalKuiSpacing.current.sm
    // Decided while measuring. Only the open menu reads it.
    var hidden by remember { mutableStateOf(0 until 0) }

    Layout(
        contents = listOf(
            {
                pages.forEachIndexed { index, page ->
                    val current = index == pages.lastIndex
                    PageLink(page, Modifier.then(if (current) Modifier.semantics { stateDescription = currentDescription } else Modifier), current)
                }
            },
            { repeat(pages.size) { Box { separator() } } },
            { if (pages.size > 1) MorePages(moreDescription) { pages.slice(hidden.first..minOf(hidden.last, pages.lastIndex)) } },
        ),
        modifier = modifier.semantics { isTraversalGroup = true },
    ) { (links, separators, more), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val space = gap.roundToPx()
        val marks = separators.map { it.measure(loose) }
        val between = (marks.firstOrNull()?.width ?: 0) + space * 2
        val natural = links.map { it.maxIntrinsicWidth(Constraints.Infinity) }
        val ellipsis = more.firstOrNull()?.measure(loose)

        /** Width of all pages except [left], with the ellipsis when something is left out. */
        fun widthWithout(left: IntRange): Int {
            val kept = natural.indices.filter { it !in left }
            val parts = kept.size + if (left.isEmpty()) 0 else 1
            return kept.sumOf { natural[it] } + (if (left.isEmpty()) 0 else ellipsis!!.width) + between * maxOf(0, parts - 1)
        }

        val last = links.lastIndex
        val choices = sequence {
            yield(0 until 0)
            for (end in 1 until last) yield(1..end)
            if (last > 0) yield(0 until last)
        }
        val left = choices.firstOrNull { widthWithout(it) <= constraints.maxWidth } ?: if (last > 0) 0 until last else 0 until 0
        hidden = left

        val shown = links.indices.filter { it !in left }
        // Only the page that is open can be too wide now.
        val tooWide = maxOf(0, widthWithout(left) - constraints.maxWidth)
        val parts = buildList<Placeable> {
            for (index in shown) {
                if (ellipsis != null && !left.isEmpty() && index > left.last && none { it === ellipsis }) add(ellipsis)
                val width = if (index == last) maxOf(0, natural[index] - tooWide) else natural[index]
                add(links[index].measure(loose.copy(maxWidth = width)))
            }
        }
        val used = parts.take(maxOf(0, parts.size - 1)).let { before -> marks.take(before.size) }
        val width = (parts.sumOf { it.width } + used.sumOf { it.width + space * 2 }).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = maxOf(parts.maxOfOrNull { it.height } ?: 0, used.maxOfOrNull { it.height } ?: 0)
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) {
            var x = 0
            parts.forEachIndexed { at, part ->
                part.placeRelative(x, (height - part.height) / 2)
                x += part.width
                used.getOrNull(at)?.let { mark ->
                    mark.placeRelative(x + space, (height - mark.height) / 2)
                    x += mark.width + space * 2
                }
            }
        }
    }
}

/** The arrow between two pages. It points the other way in right-to-left layouts. */
@Composable
fun KuiBreadcrumbSeparator(modifier: Modifier = Modifier) {
    val color = LocalKuiColors.current.mutedForeground
    Canvas(modifier.size(16.dp)) {
        val mirrored = layoutDirection == LayoutDirection.Rtl
        fun x(value: Float) = (if (mirrored) 16f - value else value).dp.toPx()
        val path = Path().apply {
            moveTo(x(6f), 4.dp.toPx())
            lineTo(x(10f), 8.dp.toPx())
            lineTo(x(6f), 12.dp.toPx())
        }
        drawPath(path, color, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun PageLink(page: BreadcrumbPage, modifier: Modifier, current: Boolean) {
    val source = remember { MutableInteractionSource() }
    val color = linkColor(source, current, page.onClick != null)
    val interaction = page.onClick?.let { Modifier.link(source, it) } ?: Modifier.semantics(mergeDescendants = true) { }

    Row(
        modifier = modifier.then(interaction).heightIn(min = LocalKuiControlSizes.current.menuItem),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalKuiContentColor provides color) { page.icon?.invoke() }
        BasicText(
            text = page.label,
            modifier = Modifier.weight(1f, fill = false),
            style = LocalKuiTypography.current.body.copy(color = color),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
        )
    }
}

@Composable
private fun MorePages(description: String, pages: () -> List<BreadcrumbPage>) {
    var open by remember { mutableStateOf(false) }
    val source = remember { MutableInteractionSource() }
    val color = linkColor(source, current = open, clickable = true)
    val size = LocalKuiControlSizes.current.menuItem

    KuiDropdownMenu(open, { open = it }) {
        Box(
            modifier = Modifier
                .link(source) { open = true }
                .kuiOpens(open) { open = it }
                .semantics { contentDescription = description }
                .size(size),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(16.dp)) {
                for (x in listOf(3f, 8f, 13f)) drawCircle(color, 1.25.dp.toPx(), center.copy(x = x.dp.toPx()))
            }
        }
        KuiDropdownMenuContent {
            for (page in pages()) {
                KuiMenuItem(page.label, onClick = { page.onClick?.invoke() }, enabled = page.onClick != null, leadingIcon = page.icon)
            }
        }
    }
}

@Composable
private fun Modifier.link(source: MutableInteractionSource, onClick: () -> Unit): Modifier {
    val focusVisible by source.collectIsFocusVisibleAsState()
    return kuiFocusRing(focusVisible, LocalKuiColors.current.ring, LocalKuiRadius.current.sm)
        .clickable(source, indication = null, role = Role.Button, onClick = onClick)
}

@Composable
private fun linkColor(source: MutableInteractionSource, current: Boolean, clickable: Boolean): Color {
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val colors = LocalKuiColors.current
    val color by animateColorAsState(
        targetValue = if (current || (clickable && (hovered || pressed))) colors.foreground else colors.mutedForeground,
        animationSpec = tween(LocalKuiMotion.current.fastMillis),
        label = "kui-breadcrumb-link",
    )
    return color
}
