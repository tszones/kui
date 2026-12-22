package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.kui.components.select.KuiSelect

@Composable
fun FruitSelect() {
    var fruit by remember { mutableStateOf<String?>(null) }

    KuiSelect(
        value = fruit,
        onValueChange = { fruit = it },
        modifier = Modifier.semantics { contentDescription = "Fruit" },
        placeholder = "Pick a fruit",
    ) {
        item("apple", "Apple")
        item("banana", "Banana")
    }
}
