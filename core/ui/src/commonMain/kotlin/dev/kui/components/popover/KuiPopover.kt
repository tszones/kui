package dev.kui.components.popover

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.kui.components.modal.KuiModalLabels
import dev.kui.components.modal.kuiModalPane
import dev.kui.components.overlay.KuiAlign
import dev.kui.components.overlay.KuiAnchor
import dev.kui.components.overlay.KuiAnchored
import dev.kui.components.overlay.KuiFloatingCard
import dev.kui.components.overlay.KuiFloatingLayer
import dev.kui.components.overlay.KuiSide
import dev.kui.components.overlay.kuiAnchor
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiSpacing

private val DefaultWidth = 288.dp

/**
 * A card that opens next to a control, for example with a small form.
 *
 * Put the control and a [KuiPopoverContent] inside. The caller owns [open]: the control sets it to
 * `true`, and Escape, the system back action, or a click outside call [onOpenChange] with `false`.
 *
 * ```
 * var open by remember { mutableStateOf(false) }
 * KuiPopover(open = open, onOpenChange = { open = it }) {
 *     KuiButton(onClick = { open = true }) { KuiButtonText("Size") }
 *     KuiPopoverContent {
 *         KuiPopoverHeader {
 *             KuiPopoverTitle("Size")
 *             KuiPopoverDescription("Applies to every page.")
 *         }
 *         KuiInput(width, { width = it })
 *     }
 * }
 * ```
 *
 * @param open whether the card is shown.
 * @param onOpenChange called with `false` when the user asks to close the card.
 * @param modifier applied to the box around the control. The card lines up with this box.
 * @param content the control and a [KuiPopoverContent].
 */
@Composable
fun KuiPopover(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val currentOpen by rememberUpdatedState(open)
    val currentOnOpenChange by rememberUpdatedState(onOpenChange)
    val state = remember { PopoverState({ currentOpen }, { currentOnOpenChange(it) }) }
    Box(modifier.kuiAnchor(state.anchor), propagateMinConstraints = true) {
        CompositionLocalProvider(LocalPopover provides state, content = content)
    }
}

/**
 * The card of a [KuiPopover].
 *
 * It moves to the opposite [side] when there is no room, never leaves the window, and follows the
 * control when that moves. Focus goes to the card itself, so the keyboard of a phone stays closed
 * and the first Tab goes to the first control. To start in a field, request focus for it in a
 * `LaunchedEffect` inside [content]. Tab stays inside, and closing returns focus to the control
 * that had it.
 *
 * @param modifier applied to the card. `Modifier.width` replaces the default width of 288dp.
 * @param side where the card opens if there is room.
 * @param align how the card lines up with the control.
 * @param scrollState scrolls the content when the window is too low for it. Pass `null` when the
 *   content scrolls on its own, like a `LazyColumn`.
 * @param content stacked with [dev.kui.theme.KuiSpacing.lg] in between.
 */
@Composable
fun KuiPopoverContent(
    modifier: Modifier = Modifier,
    side: KuiSide = KuiSide.Bottom,
    align: KuiAlign = KuiAlign.Center,
    scrollState: ScrollState? = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val state = checkNotNull(LocalPopover.current) { "KuiPopoverContent has to be inside KuiPopover" }
    val spacing = LocalKuiSpacing.current
    val close = { state.onOpenChange(false) }

    KuiFloatingLayer(open = state.open(), onClose = close) { progress ->
        KuiAnchored(state.anchor, side, align, progress) {
            KuiFloatingCard(
                onDismiss = close,
                modifier = modifier
                    .width(DefaultWidth)
                    .kuiModalPane(state.labels),
            ) {
                Column(
                    modifier = Modifier
                        .then(if (scrollState != null) Modifier.verticalScroll(scrollState) else Modifier)
                        .padding(spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(spacing.lg),
                    content = content,
                )
            }
        }
    }
}

/** Stacks the title and description at the top of a [KuiPopoverContent]. */
@Composable
fun KuiPopoverHeader(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(LocalKuiSpacing.current.xs),
    ) {
        content()
    }
}

/** Heading of a [KuiPopoverContent], and the name of the card for screen readers. */
@Composable
fun KuiPopoverTitle(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKuiColors.current.cardForeground,
) {
    val labels = LocalPopover.current?.labels
    DisposableEffect(labels, text) {
        labels?.title = text
        onDispose { labels?.title = null }
    }
    KuiText(text = text, modifier = modifier, variant = KuiTextVariant.Label, color = color)
}

/** Supporting text under a [KuiPopoverTitle]. Screen readers read it together with the title. */
@Composable
fun KuiPopoverDescription(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalKuiColors.current.mutedForeground,
) {
    val labels = LocalPopover.current?.labels
    DisposableEffect(labels, text) {
        labels?.description = text
        onDispose { labels?.description = null }
    }
    KuiText(text = text, modifier = modifier, variant = KuiTextVariant.Body, color = color)
}

private class PopoverState(val open: () -> Boolean, val onOpenChange: (Boolean) -> Unit) {
    val anchor = KuiAnchor()
    val labels = KuiModalLabels()
}

private val LocalPopover = staticCompositionLocalOf<PopoverState?> { null }
