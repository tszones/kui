package dev.kui.components.topbar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.iconbutton.LocalKuiIconButtonContentColor
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiSpacing

/**
 * Bar at the top of a page: a back button, the title, and actions.
 *
 * ```
 * val list = rememberLazyListState()
 * Column {
 *     KuiTopBar(
 *         scrolled = list.canScrollBackward,
 *         leading = { KuiTopBarBackButton(onClick = ::back) },
 *         trailing = { KuiButton(onClick = ::share) { KuiButtonText("Share") } },
 *     ) {
 *         KuiTopBarTitle("Project settings")
 *     }
 *     LazyColumn(state = list) { ... }
 * }
 * ```
 *
 * The background reaches behind the status bar, and the content stays clear of it and of a camera
 * cutout. Insets that a parent has already handled are not added again.
 *
 * [leading] and [trailing] get the space they need, and the title takes the rest. The bar grows
 * with the system font size.
 *
 * @param modifier applied to the bar.
 * @param scrolled whether content has moved under the bar. A line at the bottom then separates the
 *   two. `canScrollBackward` of a `LazyListState` or `ScrollState` is the right value.
 * @param leading usually a [KuiTopBarBackButton], or a button that opens a menu.
 * @param trailing actions, from start to end.
 * @param windowInsets space to keep clear at the top and the sides.
 * @param title a [KuiTopBarTitle], and any text below it, stacked.
 */
@Composable
fun KuiTopBar(
    modifier: Modifier = Modifier,
    scrolled: Boolean = false,
    leading: (@Composable RowScope.() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    windowInsets: WindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
    title: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    val spacing = LocalKuiSpacing.current
    val line by animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = tween(LocalKuiMotion.current.fastMillis),
        label = "kui-top-bar-line",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { isTraversalGroup = true }
            .background(colors.background)
            .drawWithContent {
                drawContent()
                // Inside the bar, so that nothing moves when it appears.
                val height = 1.dp.roundToPx().toFloat()
                drawRect(colors.border, Offset(0f, size.height - height), Size(size.width, height), alpha = line)
            }
            .windowInsetsPadding(windowInsets)
            .heightIn(min = LocalKuiControlSizes.current.large + spacing.lg)
            // An icon button at the edge has space around its icon already.
            .padding(
                start = if (leading == null) spacing.lg else spacing.sm,
                end = if (trailing == null) spacing.lg else spacing.sm,
                top = spacing.xs,
                bottom = spacing.xs,
            ),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalKuiContentColor provides colors.foreground) {
            if (leading != null) {
                Row(verticalAlignment = Alignment.CenterVertically, content = leading)
            }
            Column(Modifier.weight(1f)) { title() }
            if (trailing != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    content = trailing,
                )
            }
        }
    }
}

/**
 * Title of a page, using the title typography token. It is a heading for accessibility services.
 * A title that is too long ends in an ellipsis.
 */
@Composable
fun KuiTopBarTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKuiColors.current.foreground,
) {
    KuiText(
        text = text,
        modifier = modifier.semantics { heading() },
        variant = KuiTextVariant.Title,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Back button for the start of a [KuiTopBar]. The arrow points right in right-to-left layouts.
 *
 * @param onClick called on click, Enter, or Space.
 * @param contentDescription name for accessibility services, in the language of the app.
 */
@Composable
fun KuiTopBarBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "Back",
    enabled: Boolean = true,
) {
    KuiIconButton(
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        variant = KuiIconButtonVariant.Ghost,
        enabled = enabled,
    ) {
        val color = LocalKuiIconButtonContentColor.current
        Canvas(Modifier.size(20.dp)) {
            val mirrored = layoutDirection == LayoutDirection.Rtl
            fun point(x: Float, y: Float) = Offset((if (mirrored) 20f - x else x).dp.toPx(), y.dp.toPx())
            val path = Path().apply {
                point(9f, 4.5f).let { moveTo(it.x, it.y) }
                point(3.5f, 10f).let { lineTo(it.x, it.y) }
                point(9f, 15.5f).let { lineTo(it.x, it.y) }
            }
            val stroke = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(path, color, style = stroke)
            drawLine(color, point(3.5f, 10f), point(16.5f, 10f), stroke.width, StrokeCap.Round)
        }
    }
}
