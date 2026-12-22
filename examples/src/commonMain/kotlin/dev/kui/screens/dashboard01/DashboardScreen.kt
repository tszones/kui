package dev.kui.screens.dashboard01

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiCountBadge
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.Anchor
import dev.kui.components.icon.CloudOff
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.ShoppingBag
import dev.kui.components.scaffold.KuiNavigationItem
import dev.kui.components.scaffold.KuiScaffold
import dev.kui.components.sidebar.KuiSidebarItem
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.toggle.KuiToggleVariant
import dev.kui.components.togglegroup.KuiToggleGroup
import dev.kui.components.togglegroup.KuiToggleGroupItem
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion
import dev.kui.theme.LocalKuiRadius

/**
 * The frame of a shop's app with its overview: four numbers, sales over time, the newest orders, and the best products.
 * The pages are at the bottom of a phone, and in a sidebar on anything wider.
 *
 * The screen keeps nothing itself. Give it the [state] after every [onEvent], see [after].
 *
 * @param page the other pages. Each one fills the space next to the navigation.
 */
@Composable
fun DashboardScreen(
    state: DashboardState,
    onEvent: (DashboardEvent) -> Unit,
    modifier: Modifier = Modifier,
    page: @Composable (DashboardPage) -> Unit = {},
) {
    KuiScaffold(
        modifier = modifier,
        navigation = DashboardPage.entries.map { entry ->
            KuiNavigationItem(
                label = entry.name,
                selected = entry == state.page,
                onClick = { onEvent(DashboardEvent.OpenPage(entry)) },
                badge = if (entry == DashboardPage.Orders && state.newOrders > 0) {
                    { KuiCountBadge("${state.newOrders}", contentDescription = "${state.newOrders} new") }
                } else {
                    null
                },
            ) {
                KuiIcon(entry.icon, contentDescription = null, size = 20.dp)
            }
        },
        sidebarHeader = { KuiSidebarItem(state.shop) { ShopLogo() } },
        sidebarFooter = {
            KuiSidebarItem(onClick = { onEvent(DashboardEvent.OpenAccount) }, label = state.userName, description = state.userEmail) {
                Avatar(state.userName)
            }
        },
    ) {
        if (state.page == DashboardPage.Overview) Overview(state, onEvent) else page(state.page)
    }
}

@Composable
private fun Overview(state: DashboardState, onEvent: (DashboardEvent) -> Unit) {
    val scroll = rememberScrollState()
    KuiScaffold(topBar = { KuiTopBar(scrolled = scroll.canScrollBackward) { KuiTopBarTitle("Overview") } }) { padding ->
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(scroll).padding(padding).padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 1200.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                KuiToggleGroup(Modifier.semantics { contentDescription = "Time" }, variant = KuiToggleVariant.Outline) {
                    for (range in DashboardRange.entries) {
                        KuiToggleGroupItem(
                            selected = range == state.range,
                            onClick = { onEvent(DashboardEvent.RangeChange(range)) },
                            label = range.label,
                        )
                    }
                }
                val report = state.report
                when {
                    state.error != null -> Notice(KuiIcons.CloudOff, state.error, "Try again") { onEvent(DashboardEvent.Retry) }
                    report == null -> ReportSkeleton()
                    report.orders.isEmpty() -> Notice(
                        icon = KuiIcons.ShoppingBag,
                        text = "No orders in the last ${state.range.label}. Share your shop to get the next one.",
                        action = "Copy link to shop",
                    ) { onEvent(DashboardEvent.ShareShop) }
                    else -> {
                        // The old numbers stay until the new ones are there, so nothing jumps.
                        val alpha by animateFloatAsState(if (state.refreshing) 0.5f else 1f, tween(LocalKuiMotion.current.baseMillis))
                        Report(report, state.range, onEvent, Modifier.alpha(alpha))
                    }
                }
            }
        }
    }
}

@Composable
private fun Report(report: DashboardReport, range: DashboardRange, onEvent: (DashboardEvent) -> Unit, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        val wide = maxWidth >= 840.dp
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Metrics(report.metrics)
            SalesCard(report.sales, range)
            SideBySide(wide) {
                OrdersCard(report.orders, onEvent)
                ProductsCard(report.products)
            }
        }
    }
}

/** Says why there is nothing to see, and what to do about it. */
@Composable
private fun Notice(icon: ImageVector, text: String, action: String, onAction: () -> Unit) {
    val muted = LocalKuiColors.current.mutedForeground
    Column(
        modifier = Modifier.fillMaxWidth().padding(PaddingValues(vertical = 96.dp)).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        KuiIcon(icon, contentDescription = null, size = 24.dp, color = muted)
        KuiText(text, Modifier.widthIn(max = 320.dp), color = muted, textAlign = TextAlign.Center)
        KuiButton(onAction, variant = KuiButtonVariant.Outline) { KuiButtonText(action) }
    }
}

@Composable
private fun ShopLogo() {
    val colors = LocalKuiColors.current
    Box(Modifier.size(28.dp).background(colors.primary, RoundedCornerShape(LocalKuiRadius.current.md)), contentAlignment = Alignment.Center) {
        KuiIcon(KuiIcons.Anchor, contentDescription = null, size = 16.dp, color = colors.primaryForeground)
    }
}

/** The initials of [name]. The name is next to it, so screen readers skip this. */
@Composable
private fun Avatar(name: String) {
    Box(
        modifier = Modifier.size(28.dp).background(LocalKuiColors.current.muted, CircleShape).clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        // The circle keeps its size when someone picks a larger font, so the letters do too.
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density)) {
            KuiText(name.split(' ').joinToString("") { it.take(1) }, variant = KuiTextVariant.Caption)
        }
    }
}
