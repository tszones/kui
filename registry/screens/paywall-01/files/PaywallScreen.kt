package dev.kui.screens.paywall01

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiBadge
import dev.kui.components.badge.KuiBadgeVariant
import dev.kui.components.badge.LocalKuiBadgeContentColor
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.Check
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.X
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.skeleton.KuiSkeleton
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.LocalKuiTypography

private const val Title = "Harbor Plus"
private const val Promise = "For shops that sell every day"
private val Benefits = listOf(
    "No fee on your sales" to "Instead of 2% on each order",
    "Your own domain" to "With email addresses to match",
    "Everyone on your team" to "As many people as you like",
    "Answers within an hour" to "Every day, also on weekends",
)

/**
 * What a subscription has, what it costs, and a button that stays in view. From 720 dp, the plans are next to what
 * they have.
 *
 * The screen keeps nothing itself. Give it the [state] after every [onEvent], see [after].
 */
@Composable
fun PaywallScreen(
    state: PaywallState,
    onEvent: (PaywallEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier.fillMaxSize().background(LocalKuiColors.current.background).windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (maxWidth >= 720.dp) {
            Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).height(maxHeight.coerceAtLeast(640.dp)), contentAlignment = Alignment.Center) {
                Row(Modifier.widthIn(max = 920.dp).padding(48.dp), horizontalArrangement = Arrangement.spacedBy(64.dp)) {
                    Offer(Modifier.weight(1f))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Plans(state, onEvent)
                        Purchase(state, onEvent)
                    }
                }
            }
        } else {
            Column(Modifier.widthIn(max = 480.dp).align(Alignment.TopCenter)) {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 56.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(28.dp),
                ) {
                    Offer()
                    Plans(state, onEvent)
                }
                KuiSeparator()
                Purchase(state, onEvent, Modifier.padding(horizontal = 24.dp, vertical = 16.dp))
            }
        }
        KuiIconButton(
            contentDescription = "Close",
            onClick = { onEvent(PaywallEvent.Close) },
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            variant = KuiIconButtonVariant.Ghost,
        ) {
            KuiIcon(KuiIcons.X, contentDescription = null)
        }
    }
}

@Composable
private fun Offer(modifier: Modifier = Modifier) {
    val muted = LocalKuiColors.current.mutedForeground
    Column(modifier, verticalArrangement = Arrangement.spacedBy(28.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            KuiText(Title, Modifier.semantics { heading() }, KuiTextVariant.Display)
            KuiText(Promise, color = muted)
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // The check is in the middle of the first line, whatever the size of the text.
            val line = with(LocalDensity.current) { LocalKuiTypography.current.label.lineHeight.toDp() }
            for ((title, description) in Benefits) {
                Row(Modifier.semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.height(line), contentAlignment = Alignment.Center) { KuiIcon(KuiIcons.Check, contentDescription = null, size = 16.dp) }
                    Column {
                        KuiText(title, variant = KuiTextVariant.Label)
                        KuiText(description, color = muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun Plans(state: PaywallState, onEvent: (PaywallEvent) -> Unit) {
    val colors = LocalKuiColors.current
    when {
        state.loadError != null -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KuiText(state.loadError, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = colors.mutedForeground)
            KuiButton({ onEvent(PaywallEvent.Reload) }, variant = KuiButtonVariant.Outline) { KuiButtonText("Try again") }
        }
        state.plans == null -> Column(Modifier.semantics { contentDescription = "Loading prices" }, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) { KuiSkeleton(Modifier.fillMaxWidth().height(76.dp)) }
        }
        else -> Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (plan in state.plans) Plan(plan, plan == state.selected, enabled = state.loading == null) { onEvent(PaywallEvent.Select(plan.id)) }
        }
    }
}

@Composable
private fun Plan(plan: PaywallPlan, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = LocalKuiColors.current
    val shape = RoundedCornerShape(LocalKuiRadius.current.lg)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.foreground else colors.border, shape)
            .selectable(selected, enabled, Role.RadioButton, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KuiRadioButton(selected, onClick = null)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                KuiText(plan.name, variant = KuiTextVariant.Label)
                if (plan.badge != null) {
                    KuiBadge(variant = KuiBadgeVariant.Secondary) {
                        KuiText(plan.badge, variant = KuiTextVariant.Caption, color = LocalKuiBadgeContentColor.current)
                    }
                }
            }
            if (plan.detail != null) KuiText(plan.detail, color = colors.mutedForeground)
        }
        KuiText(plan.price, variant = KuiTextVariant.Label, textAlign = TextAlign.End)
    }
}

/** The button with what it costs and when, and what stores ask for: restore, terms, and privacy. */
@Composable
private fun Purchase(state: PaywallState, onEvent: (PaywallEvent) -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalKuiColors.current
    val plan = state.selected
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.message != null) {
            KuiText(state.message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = colors.destructive, textAlign = TextAlign.Center)
        }
        KuiButton(
            onClick = { onEvent(PaywallEvent.Subscribe) },
            modifier = Modifier.fillMaxWidth(),
            size = KuiButtonSize.Large,
            enabled = plan != null && state.loading != PaywallEvent.Restore,
            loading = state.loading == PaywallEvent.Subscribe,
        ) {
            KuiButtonText(if (plan != null && plan.freeDays > 0) "Try ${plan.freeDays} days for free" else "Subscribe")
        }
        if (plan != null) {
            KuiText(
                text = if (plan.freeDays > 0) "Then ${plan.price}. Cancel at any time." else "${plan.price}. Cancel at any time.",
                variant = KuiTextVariant.Caption,
                color = colors.mutedForeground,
                textAlign = TextAlign.Center,
            )
        }
        FlowRow(horizontalArrangement = Arrangement.Center) {
            for ((label, event) in listOf("Restore purchase" to PaywallEvent.Restore, "Terms" to PaywallEvent.OpenTerms, "Privacy" to PaywallEvent.OpenPrivacy)) {
                KuiButton(
                    onClick = { onEvent(event) },
                    variant = KuiButtonVariant.Ghost,
                    size = KuiButtonSize.Small,
                    enabled = state.loading == null || state.loading == event,
                    loading = state.loading == event,
                ) {
                    KuiButtonText(label)
                }
            }
        }
    }
}
