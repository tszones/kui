package dev.kui.examples

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiBadge
import dev.kui.components.badge.KuiBadgeVariant
import dev.kui.components.checkbox.KuiCheckbox
import dev.kui.components.surface.KuiSurface
import dev.kui.components.table.KuiTable
import dev.kui.components.table.KuiTableColumn
import dev.kui.components.table.KuiTableWidth
import dev.kui.components.text.KuiText
import dev.kui.theme.LocalKuiColors

@Composable
fun TableExample() {
    KuiTable(
        columns = listOf(
            KuiTableColumn("Invoice"),
            KuiTableColumn("Status"),
            KuiTableColumn("Method", KuiTableWidth.Share()),
            KuiTableColumn("Amount", align = Alignment.End),
        ),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Recent invoices" },
    ) {
        for (invoice in InvoiceList) {
            row {
                cell(invoice.number)
                cell { KuiBadge(variant = KuiBadgeVariant.Outline) { KuiText(invoice.status) } }
                cell(invoice.method)
                cell(invoice.amount)
            }
        }
        footer {
            cell("Total", span = 3)
            cell("$1,750.00")
        }
    }
}

@Composable
fun TableSelection() {
    val files = listOf("invoice.pdf" to "84 KB", "contract.pdf" to "1.2 MB", "notes.md" to "3 KB", "photo.jpg" to "4.8 MB")
    var selected by remember { mutableStateOf(setOf("contract.pdf")) }

    KuiTable(
        columns = listOf(
            KuiTableColumn("Selected", KuiTableWidth.Fixed(40.dp)) {
                KuiCheckbox(
                    state = when (selected.size) {
                        0 -> ToggleableState.Off
                        files.size -> ToggleableState.On
                        else -> ToggleableState.Indeterminate
                    },
                    onClick = { selected = if (selected.size == files.size) emptySet() else files.map { it.first }.toSet() },
                    modifier = Modifier.semantics { contentDescription = "Select all files" },
                )
            },
            KuiTableColumn("Name", KuiTableWidth.Share()),
            KuiTableColumn("Size", align = Alignment.End),
        ),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Files" },
    ) {
        for ((name, size) in files) {
            val isSelected = name in selected
            row(
                key = name,
                selected = isSelected,
                onClick = { selected = if (isSelected) selected - name else selected + name },
            ) {
                cell { KuiCheckbox(checked = isSelected, onCheckedChange = null) }
                cell(name)
                cell(size)
            }
        }
    }
}

@Composable
fun TableStriped() {
    KuiTable(
        columns = listOf(
            KuiTableColumn("Plan"),
            KuiTableColumn("Projects", align = Alignment.End),
            KuiTableColumn("Storage", align = Alignment.End),
        ),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Plans" },
        striped = true,
    ) {
        row { cell("Free"); cell("3"); cell("1 GB") }
        row { cell("Team"); cell("50"); cell("100 GB") }
        row { cell("Business"); cell("200"); cell("1 TB") }
        row { cell("Enterprise"); cell("No limit"); cell("No limit") }
    }
}

@Composable
fun TableScrolling() {
    KuiSurface(Modifier.fillMaxWidth()) {
        KuiTable(
            columns = listOf(KuiTableColumn("Region")) +
                Months.map { KuiTableColumn(it, align = Alignment.End) },
            modifier = Modifier.height(280.dp).semantics { contentDescription = "Orders by region and month" },
            pinFirstColumn = true,
            color = LocalKuiColors.current.card,
            verticalState = rememberScrollState(),
        ) {
            Regions.forEachIndexed { i, region ->
                row {
                    cell(region)
                    Months.indices.forEach { month -> cell("${(i * 137 + month * 71) % 900 + 100}") }
                }
            }
        }
    }
}

private class Invoice(val number: String, val status: String, val method: String, val amount: String)

private val InvoiceList = listOf(
    Invoice("INV-001", "Paid", "Credit card", "$250.00"),
    Invoice("INV-002", "Pending", "PayPal", "$150.00"),
    Invoice("INV-003", "Unpaid", "Bank transfer", "$350.00"),
    Invoice("INV-004", "Paid", "Credit card", "$450.00"),
    Invoice("INV-005", "Paid", "PayPal", "$550.00"),
)

private val Months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

private val Regions = listOf(
    "Austria", "Brazil", "Canada", "Denmark", "Egypt", "France", "Germany", "Hungary", "India", "Japan", "Kenya", "Mexico",
)
