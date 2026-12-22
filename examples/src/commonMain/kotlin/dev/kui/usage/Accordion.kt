package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kui.components.accordion.KuiAccordion
import dev.kui.components.accordion.KuiAccordionItem
import dev.kui.components.text.KuiText

@Composable
fun Questions(answers: Map<String, String>) {
    var open by remember { mutableStateOf<String?>(null) }

    KuiAccordion {
        for ((question, answer) in answers) {
            KuiAccordionItem(
                open = question == open,
                onOpenChange = { open = if (it) question else null },
                title = question,
            ) { KuiText(answer) }
        }
    }
}
