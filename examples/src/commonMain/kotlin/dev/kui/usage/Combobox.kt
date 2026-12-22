package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.kui.components.combobox.KuiCombobox

@Composable
fun CityCombobox() {
    val cities = listOf("Berlin", "Lisbon", "London", "Madrid")
    var city by remember { mutableStateOf<String?>(null) }

    KuiCombobox(
        value = city,
        onValueChange = { city = it },
        modifier = Modifier.semantics { contentDescription = "City" },
        placeholder = "Pick a city",
    ) { query ->
        cities
            .filter { it.contains(query, ignoreCase = true) }
            .forEach { item(it) }
    }
}
