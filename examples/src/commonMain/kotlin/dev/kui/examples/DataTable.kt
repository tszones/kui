package dev.kui.examples

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.datatable.KuiDataTable
import dev.kui.components.datatable.KuiDataTableColumn
import dev.kui.components.datatable.KuiDataTableSort
import dev.kui.components.surface.KuiSurface
import dev.kui.theme.LocalKuiColors

@Composable
fun DataTableExample() {
    var sort by remember { mutableStateOf<KuiDataTableSort?>(KuiDataTableSort("size", descending = true)) }
    val columns = remember {
        listOf(
            KuiDataTableColumn<Country>("name", "Country", 176.dp, sortable = true) { it.name },
            KuiDataTableColumn<Country>("capital", "Capital", 136.dp, sortable = true) { it.capital },
            KuiDataTableColumn<Country>("size", "Area in km²", 136.dp, align = Alignment.End, sortable = true) { grouped(it.area) },
        )
    }
    val rows = remember(sort) {
        val by = when (sort?.column) {
            "name" -> compareBy<Country> { it.name }
            "capital" -> compareBy { it.capital }
            "size" -> compareBy { it.area }
            else -> null
        }
        if (by == null) Countries else Countries.sortedWith(if (sort?.descending == true) by.reversed() else by)
    }

    KuiSurface(Modifier.fillMaxWidth()) {
        KuiDataTable(
            rows = rows,
            columns = columns,
            rowKey = { it.name },
            modifier = Modifier.height(320.dp).semantics { contentDescription = "Countries" },
            sort = sort,
            onSortChange = { sort = it },
            color = LocalKuiColors.current.card,
        )
    }
}

@Composable
fun DataTableManyRows() {
    val columns = remember {
        listOf(KuiDataTableColumn<Int>("number", "Row", 96.dp, align = Alignment.End) { grouped(it + 1) }) +
            List(19) { i -> KuiDataTableColumn("$i", "Column ${i + 1}", 120.dp) { row -> "${(row * 31 + i * 17) % 9973}" } }
    }

    KuiSurface(Modifier.fillMaxWidth()) {
        KuiDataTable(
            rows = remember { List(10_000) { it } },
            columns = columns,
            rowKey = { it },
            modifier = Modifier.height(360.dp).semantics { contentDescription = "Ten thousand rows" },
            pinFirstColumn = true,
            striped = true,
            color = LocalKuiColors.current.card,
        )
    }
}

/** 9984670 as "9,984,670". */
private fun grouped(number: Int) = number.toString().reversed().chunked(3).joinToString(",").reversed()

private class Country(val name: String, val capital: String, val area: Int)

private val Countries = listOf(
    Country("Argentina", "Buenos Aires", 2_780_400),
    Country("Australia", "Canberra", 7_741_220),
    Country("Brazil", "Brasília", 8_515_770),
    Country("Canada", "Ottawa", 9_984_670),
    Country("Chile", "Santiago", 756_102),
    Country("Egypt", "Cairo", 1_001_450),
    Country("Finland", "Helsinki", 338_145),
    Country("France", "Paris", 643_801),
    Country("Germany", "Berlin", 357_022),
    Country("India", "New Delhi", 3_287_263),
    Country("Indonesia", "Jakarta", 1_904_569),
    Country("Japan", "Tokyo", 377_915),
    Country("Kenya", "Nairobi", 580_367),
    Country("Mexico", "Mexico City", 1_964_375),
    Country("Mongolia", "Ulaanbaatar", 1_564_116),
    Country("Norway", "Oslo", 323_802),
    Country("Spain", "Madrid", 505_370),
    Country("Vietnam", "Hanoi", 331_210),
)
