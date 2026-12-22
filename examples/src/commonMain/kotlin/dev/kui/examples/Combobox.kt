package dev.kui.examples

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.combobox.KuiCombobox
import dev.kui.components.combobox.KuiComboboxState
import kotlinx.coroutines.delay

@Composable
fun ComboboxExample() {
    val frameworks = listOf("Next.js", "SvelteKit", "Nuxt", "Remix", "Astro", "Ktor", "Spring Boot", "Django")
    var framework by remember { mutableStateOf<String?>(null) }

    KuiCombobox(
        value = framework,
        onValueChange = { framework = it },
        modifier = Modifier.width(240.dp).semantics { contentDescription = "Framework" },
        placeholder = "Select a framework",
        searchPlaceholder = "Search frameworks",
    ) { query ->
        frameworks.filter { it.contains(query, ignoreCase = true) }.forEach { item(it) }
    }
}

@Composable
fun ComboboxMultiple() {
    val labels = listOf("Bug", "Design", "Documentation", "Feature", "Help wanted", "Performance", "Question")
    var chosenLabels by remember { mutableStateOf(setOf("Bug", "Design")) }

    KuiCombobox(
        values = chosenLabels,
        onValuesChange = { chosenLabels = it },
        modifier = Modifier.width(280.dp).semantics { contentDescription = "Labels" },
        placeholder = "Add labels",
        searchPlaceholder = "Search labels",
    ) { query ->
        labels.filter { it.contains(query, ignoreCase = true) }.forEach { item(it) }
    }
}

@Composable
fun ComboboxGroups() {
    val airports = mapOf(
        "Europe" to listOf("Amsterdam (AMS)", "Frankfurt (FRA)", "Lisbon (LIS)", "Paris (CDG)"),
        "Asia" to listOf("Dubai (DXB)", "Seoul (ICN)", "Singapore (SIN)", "Tokyo (HND)"),
    )
    var airport by remember { mutableStateOf<String?>("Lisbon (LIS)") }

    KuiCombobox(
        value = airport,
        onValueChange = { airport = it },
        modifier = Modifier.width(260.dp).semantics { contentDescription = "Airport" },
        placeholder = "Choose an airport",
        searchPlaceholder = "City or code",
    ) { query ->
        for ((continent, names) in airports) {
            label(continent)
            names.filter { it.contains(query, ignoreCase = true) }.forEach { item(it) }
            separator()
        }
    }
}

@Composable
fun ComboboxServer() {
    val search = remember { KuiComboboxState() }
    var people by remember { mutableStateOf(emptyList<String>()) }
    var searching by remember { mutableStateOf(true) }
    var assignee by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(search.query) {
        searching = true
        // Waits until nothing was typed for a moment, and then for the server.
        delay(600)
        people = listOf("Ada Lovelace", "Alan Turing", "Grace Hopper", "Linus Torvalds", "Margaret Hamilton")
            .filter { it.contains(search.query, ignoreCase = true) }
        searching = false
    }
    KuiCombobox(
        value = assignee,
        onValueChange = { assignee = it },
        modifier = Modifier.width(260.dp).semantics { contentDescription = "Assignee" },
        placeholder = "Assign to",
        searchPlaceholder = "Search people",
        emptyText = "Nobody has this name",
        loading = searching,
        state = search,
    ) {
        people.forEach { item(it) }
    }
}

@Composable
fun ComboboxDisabled() {
    KuiCombobox(
        value = "Berlin",
        onValueChange = {},
        modifier = Modifier.width(240.dp).semantics { contentDescription = "Office" },
        enabled = false,
    ) {
        item("Berlin")
    }
}
