package dev.kui.usage

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.tabs.KuiTab
import dev.kui.components.tabs.KuiTabContent
import dev.kui.components.tabs.KuiTabs
import dev.kui.components.text.KuiText

@Composable
fun AccountTabs() {
    var tab by remember { mutableStateOf("Account") }

    Column {
        KuiTabs {
            for (name in listOf("Account", "Password")) {
                KuiTab(
                    selected = name == tab,
                    onClick = { tab = name },
                    label = name,
                )
            }
        }
        KuiTabContent(tab) { shown ->
            KuiText("Your content for $shown goes here.")
        }
    }
}
