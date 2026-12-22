package dev.kui.examples

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiBadge
import dev.kui.components.badge.KuiBadgeVariant
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.datatable.KuiDataTable
import dev.kui.components.datatable.KuiDataTableColumn
import dev.kui.components.datatable.KuiDataTablePagination
import dev.kui.components.datatable.KuiDataTableSort
import dev.kui.components.datatable.rememberKuiDataTableState
import dev.kui.components.dropdownmenu.KuiDropdownMenu
import dev.kui.components.dropdownmenu.KuiDropdownMenuContent
import dev.kui.components.input.KuiInput
import dev.kui.components.menu.KuiMenuCheckboxItem
import dev.kui.components.overlay.kuiOpens
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.surface.KuiSurface
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor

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

/** Sort, filter, select, and change several members at once. */
@Composable
fun DataTableMembers() {
    var members by remember { mutableStateOf(TeamMembers) }
    var search by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf<KuiDataTableSort?>(KuiDataTableSort("name")) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var hidden by remember { mutableStateOf(emptySet<String>()) }
    var choosing by remember { mutableStateOf(false) }
    var filterHeight by remember { mutableStateOf(0) }

    val columns = remember {
        listOf(
            KuiDataTableColumn<TeamMember>("name", "Name", 160.dp, sortable = true) { it.name },
            KuiDataTableColumn<TeamMember>("email", "Email", 224.dp, sortable = true) { it.email },
            KuiDataTableColumn<TeamMember>("role", "Role", 104.dp, sortable = true) { it.role },
            KuiDataTableColumn<TeamMember>("status", "Status", 120.dp, sortable = true, cell = { StatusBadge(it) }) { it.status },
            KuiDataTableColumn<TeamMember>("projects", "Projects", 112.dp, align = Alignment.End, sortable = true) { "${it.projects}" },
        )
    }
    val rows = remember(members, search, sort) {
        val by: Comparator<TeamMember> = when (sort?.column) {
            "email" -> compareBy { it.email }
            "role" -> compareBy { it.role }
            "status" -> compareBy { it.status }
            "projects" -> compareBy { it.projects }
            else -> compareBy { it.name }
        }
        members
            .filter { search.isBlank() || it.name.contains(search.trim(), ignoreCase = true) || it.email.contains(search.trim(), ignoreCase = true) }
            .sortedWith(if (sort?.descending == true) by.reversed() else by)
    }

    fun change(update: (TeamMember) -> TeamMember?) {
        members = members.mapNotNull { if (it.email in selected) update(it) else it }
    }

    KuiSurface(Modifier.fillMaxWidth()) {
        Column {
            BoxWithConstraints(Modifier.padding(12.dp)) {
                // A phone has no room for the filter and the actions, so there one takes the place of the other.
                val wide = maxWidth >= 600.dp
                val some = selected.isNotEmpty()
                Row(
                    // As high as the filter also without it, so that the table stays where it is.
                    modifier = Modifier.fillMaxWidth().heightIn(min = with(LocalDensity.current) { filterHeight.toDp() }),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (wide || !some) {
                        KuiInput(
                            value = search,
                            onValueChange = { search = it },
                            modifier = (if (wide) Modifier.width(240.dp) else Modifier.weight(1f))
                                .onSizeChanged { filterHeight = it.height }
                                .semantics { contentDescription = "Filter by name or email" },
                            placeholder = "Filter members",
                        )
                    }
                    if (wide || some) {
                        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                            if (some) {
                                KuiButton({ change { it.copy(role = "Admin") } }, variant = KuiButtonVariant.Outline, size = KuiButtonSize.Small) {
                                    KuiButtonText("Make admin")
                                }
                                KuiButton({ change { it.copy(active = false) } }, variant = KuiButtonVariant.Outline, size = KuiButtonSize.Small) {
                                    KuiButtonText("Suspend")
                                }
                                KuiButton(
                                    onClick = {
                                        change { null }
                                        selected = emptySet()
                                    },
                                    variant = KuiButtonVariant.Destructive,
                                    size = KuiButtonSize.Small,
                                ) { KuiButtonText("Remove") }
                            }
                        }
                    }
                    if (wide || !some) {
                        KuiDropdownMenu(open = choosing, onOpenChange = { choosing = it }) {
                            KuiButton(
                                onClick = { choosing = true },
                                modifier = Modifier.kuiOpens(choosing) { choosing = it },
                                variant = KuiButtonVariant.Outline,
                                size = KuiButtonSize.Small,
                            ) { KuiButtonText("Columns") }
                            KuiDropdownMenuContent {
                                for (column in columns.drop(1)) {
                                    KuiMenuCheckboxItem(
                                        text = column.title,
                                        checked = column.key !in hidden,
                                        onCheckedChange = { hidden = if (it) hidden - column.key else hidden + column.key },
                                        closeOnClick = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            KuiSeparator()
            KuiDataTable(
                rows = rows,
                columns = remember(hidden) { columns.filter { it.key !in hidden } },
                rowKey = { it.email },
                modifier = Modifier.height(320.dp).semantics { contentDescription = "Members" },
                sort = sort,
                onSortChange = { sort = it },
                selected = selected,
                onSelectedChange = { selected = it },
                empty = { KuiText(if (search.isBlank()) "No members." else "No member matches \u201c${search.trim()}\u201d.", color = LocalKuiColors.current.mutedForeground) },
                pinFirstColumn = true,
                color = LocalKuiColors.current.card,
            )
            KuiSeparator()
            KuiText(
                text = "${selected.size} of ${members.size} selected",
                modifier = Modifier.padding(12.dp),
                variant = KuiTextVariant.Caption,
                color = LocalKuiColors.current.mutedForeground,
            )
        }
    }
}

@Composable
private fun StatusBadge(member: TeamMember) {
    KuiBadge(variant = if (member.active) KuiBadgeVariant.Outline else KuiBadgeVariant.Destructive) {
        KuiText(member.status, color = LocalKuiContentColor.current)
    }
}

@Composable
fun DataTableStates() {
    var state by remember { mutableStateOf("Loading") }
    val columns = remember {
        listOf(
            KuiDataTableColumn<Country>("name", "Country", 176.dp) { it.name },
            KuiDataTableColumn<Country>("capital", "Capital", 136.dp) { it.capital },
        )
    }

    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (name in listOf("Loading", "Updating", "Empty", "Error")) {
                KuiButton({ state = name }, variant = if (state == name) KuiButtonVariant.Default else KuiButtonVariant.Outline) { KuiButtonText(name) }
            }
        }
        KuiSurface(Modifier.fillMaxWidth()) {
            KuiDataTable(
                rows = if (state == "Updating") Countries else emptyList(),
                columns = columns,
                rowKey = { it.name },
                modifier = Modifier.height(240.dp).semantics { contentDescription = "Countries" },
                loading = state == "Loading" || state == "Updating",
                empty = { KuiText("No countries yet.", color = LocalKuiColors.current.mutedForeground) },
                error = if (state != "Error") null else ({
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        KuiText("The countries could not be loaded.")
                        KuiButton({ state = "Updating" }, variant = KuiButtonVariant.Outline) { KuiButtonText("Try again") }
                    }
                }),
                color = LocalKuiColors.current.card,
            )
        }
    }
}

@Composable
fun DataTablePages() {
    var page by remember { mutableStateOf(0) }
    val state = rememberKuiDataTableState()
    val columns = remember {
        listOf(
            KuiDataTableColumn<Country>("name", "Country", 176.dp) { it.name },
            KuiDataTableColumn<Country>("size", "Area in km²", 136.dp, align = Alignment.End) { grouped(it.area) },
        )
    }

    KuiSurface(Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            KuiDataTable(
                rows = remember(page) { Countries.drop(page * 5).take(5) },
                columns = columns,
                rowKey = { it.name },
                modifier = Modifier.height(240.dp).semantics { contentDescription = "Countries" },
                state = state,
                color = LocalKuiColors.current.card,
            )
            KuiSeparator()
            KuiDataTablePagination(page, pageCount = (Countries.size + 4) / 5, onPageChange = { page = it }, modifier = Modifier.padding(12.dp))
        }
    }
}

/** 9984670 as "9,984,670". */
private fun grouped(number: Int) = number.toString().reversed().chunked(3).joinToString(",").reversed()

private data class TeamMember(val name: String, val role: String, val projects: Int, val active: Boolean) {
    val email = name.lowercase().replace(' ', '.') + "@example.com"
    val status get() = if (active) "Active" else "Suspended"
}

private val TeamMembers = listOf(
    "Alice Moreau", "Amir Haddad", "Ana Ribeiro", "Ben Fischer", "Chloe Park", "Daniel Osei", "Elena Petrova", "Farah Aziz",
    "Hana Sato", "Ivan Novak", "Jonas Berg", "Julia Romano", "Kofi Mensah", "Lars Holm", "Leila Nasser", "Lucas Silva",
    "Maya Cohen", "Mei Tanaka", "Nina Kowalska", "Omar Farouk", "Priya Nair", "Sofia Garcia", "Tom Becker", "Zoe Laurent",
).mapIndexed { i, name -> TeamMember(name, role = listOf("Editor", "Viewer", "Admin", "Viewer")[i % 4], projects = (i * 7 + 3) % 23, active = i % 6 != 4) }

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
