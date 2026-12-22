package dev.kui.screens.dashboard01

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiBadge
import dev.kui.components.badge.KuiBadgeVariant
import dev.kui.components.badge.LocalKuiBadgeContentColor
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.card.KuiCard
import dev.kui.components.card.KuiCardDescription
import dev.kui.components.card.KuiCardTitle
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.TrendingDown
import dev.kui.components.icon.TrendingUp
import dev.kui.components.progress.KuiProgress
import dev.kui.components.skeleton.KuiSkeleton
import dev.kui.components.table.KuiTable
import dev.kui.components.table.KuiTableColumn
import dev.kui.components.table.KuiTableWidth
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

@Composable
internal fun Metrics(metrics: List<DashboardMetric>) = Grid {
    for (metric in metrics) {
        KuiCard {
            Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KuiText(metric.label, color = LocalKuiColors.current.mutedForeground)
                KuiText(metric.value, variant = KuiTextVariant.Heading)
                if (metric.change != null) Change(metric.change)
            }
        }
    }
}

@Composable
private fun Change(change: Double) {
    val muted = LocalKuiColors.current.mutedForeground
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        KuiIcon(if (change < 0) KuiIcons.TrendingDown else KuiIcons.TrendingUp, contentDescription = null, size = 14.dp, color = muted)
        KuiText(percent(change), variant = KuiTextVariant.Caption, color = muted)
    }
}

@Composable
internal fun SalesCard(sales: List<DashboardSales>, range: DashboardRange) = KuiCard {
    CardHeader("Sales", if (range == DashboardRange.Quarter) "By week" else "By day")
    DashboardChart(sales, Modifier.fillMaxWidth().height(240.dp))
}

@Composable
internal fun OrdersCard(orders: List<DashboardOrder>, onEvent: (DashboardEvent) -> Unit) = KuiCard {
    CardHeader("Newest orders") {
        KuiButton({ onEvent(DashboardEvent.OpenPage(DashboardPage.Orders)) }, variant = KuiButtonVariant.Outline, size = KuiButtonSize.Small) {
            KuiButtonText("See all")
        }
    }
    BoxWithConstraints {
        // Fewer columns when there is less room, or when the text is larger.
        val room = maxWidth / LocalDensity.current.fontScale
        val dates = room >= 520.dp
        val status = room >= 400.dp
        KuiTable(
            columns = listOfNotNull(
                KuiTableColumn("Customer", KuiTableWidth.Share(min = 96.dp)),
                KuiTableColumn("Date").takeIf { dates },
                KuiTableColumn("Status").takeIf { status },
                KuiTableColumn("Total", align = Alignment.End),
            ),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Newest orders" },
            color = LocalKuiColors.current.card,
        ) {
            for (order in orders) {
                row(key = order.number, onClick = { onEvent(DashboardEvent.OpenOrder(order.number)) }) {
                    cell {
                        Column {
                            KuiText(order.customer, variant = KuiTextVariant.Label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val details = listOfNotNull(order.number, order.date.takeIf { !dates }, order.status.name.takeIf { !status })
                            KuiText(details.joinToString(" · "), variant = KuiTextVariant.Caption, color = LocalKuiColors.current.mutedForeground)
                        }
                    }
                    if (dates) cell(order.date)
                    if (status) cell { StatusBadge(order.status) }
                    cell(dollars(order.dollars, cents = true))
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: DashboardOrderStatus) {
    val variant = when (status) {
        DashboardOrderStatus.New -> KuiBadgeVariant.Default
        DashboardOrderStatus.Shipped -> KuiBadgeVariant.Secondary
        DashboardOrderStatus.Refunded -> KuiBadgeVariant.Outline
    }
    KuiBadge(variant = variant) { KuiText(status.name, variant = KuiTextVariant.Caption, color = LocalKuiBadgeContentColor.current) }
}

@Composable
internal fun ProductsCard(products: List<DashboardProduct>) = KuiCard {
    val muted = LocalKuiColors.current.mutedForeground
    val most = products.maxOfOrNull { it.dollars } ?: 0.0
    CardHeader("Best products")
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        for (product in products) {
            Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    KuiText(product.name, Modifier.weight(1f), KuiTextVariant.Label)
                    KuiText(dollars(product.dollars))
                }
                KuiProgress(if (most > 0) (product.dollars / most).toFloat() else 0f)
                KuiText("${product.sold} sold", variant = KuiTextVariant.Caption, color = muted)
            }
        }
    }
}

@Composable
private fun CardHeader(title: String, description: String? = null, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            KuiCardTitle(title, Modifier.semantics { heading() })
            if (description != null) KuiCardDescription(description)
        }
        action()
    }
}

/** The shape of the report while its numbers load for the first time. */
@Composable
internal fun ReportSkeleton() {
    Column(Modifier.semantics { contentDescription = "Loading" }, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Grid {
            repeat(4) {
                KuiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        KuiSkeleton(Modifier.width(72.dp).height(16.dp))
                        KuiSkeleton(Modifier.width(104.dp).height(28.dp))
                        KuiSkeleton(Modifier.width(48.dp).height(14.dp))
                    }
                }
            }
        }
        KuiCard {
            KuiSkeleton(Modifier.width(72.dp).height(20.dp))
            KuiSkeleton(Modifier.fillMaxWidth().height(260.dp))
        }
        KuiCard {
            KuiSkeleton(Modifier.width(128.dp).height(20.dp))
            repeat(4) { KuiSkeleton(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(28.dp)) }
        }
    }
}

/** Four in a row, two, or one: as many as have room for a number in the size of the text. Those in a row are equally tall. */
@Composable
private fun Grid(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    Layout(content) { measurables, constraints ->
        val gap = 16.dp.roundToPx()
        val fits = (constraints.maxWidth + gap) / ((148.dp * density.fontScale).roundToPx() + gap)
        val columns = if (fits >= 4) 4 else fits.coerceIn(1, 2)
        val width = (constraints.maxWidth - gap * (columns - 1)) / columns
        val rows = measurables.chunked(columns).map { row ->
            val height = row.maxOf { it.minIntrinsicHeight(width) }
            row.map { it.measure(constraints.copy(minWidth = width, maxWidth = width, minHeight = height, maxHeight = height)) }
        }
        layout(constraints.maxWidth, rows.sumOf { it.first().height + gap } - gap) {
            var y = 0
            for (row in rows) {
                row.forEachIndexed { index, card -> card.placeRelative(index * (width + gap), y) }
                y += row.first().height + gap
            }
        }
    }
}

/** Two cards next to each other, three to two, or below each other. */
@Composable
internal fun SideBySide(together: Boolean, gap: Dp = 16.dp, content: @Composable () -> Unit) {
    Layout(content) { measurables, constraints ->
        val space = gap.roundToPx()
        val widths = if (together) ((constraints.maxWidth - space) * 3 / 5).let { listOf(it, constraints.maxWidth - space - it) } else List(2) { constraints.maxWidth }
        val cards = measurables.mapIndexed { index, card -> card.measure(constraints.copy(minWidth = widths[index], maxWidth = widths[index], minHeight = 0)) }
        val height = if (together) cards.maxOf { it.height } else cards.sumOf { it.height } + space
        layout(constraints.maxWidth, height) {
            cards[0].placeRelative(0, 0)
            cards[1].placeRelative(if (together) widths[0] + space else 0, if (together) 0 else cards[0].height + space)
        }
    }
}
