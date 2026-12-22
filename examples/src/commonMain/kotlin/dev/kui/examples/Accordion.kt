package dev.kui.examples

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.accordion.KuiAccordion
import dev.kui.components.accordion.KuiAccordionItem
import dev.kui.components.text.KuiText

@Composable
fun AccordionExample() {
    var open by rememberSaveable { mutableStateOf<String?>("Shipping") }

    KuiAccordion(Modifier.width(400.dp)) {
        for ((title, text) in Answers) {
            KuiAccordionItem(
                open = open == title,
                onOpenChange = { open = if (it) title else null },
                title = title,
            ) {
                KuiText(text)
            }
        }
    }
}

@Composable
fun AccordionSeveral() {
    KuiAccordion(Modifier.width(400.dp)) {
        for ((title, text) in Answers) {
            // Each item has a state of its own, so any number of them can be open.
            var open by rememberSaveable(title) { mutableStateOf(title != "Warranty") }
            KuiAccordionItem(open, { open = it }, title) { KuiText(text) }
        }
    }
}

@Composable
fun AccordionDisabled() {
    var open by remember { mutableStateOf(false) }

    KuiAccordion(Modifier.width(400.dp)) {
        KuiAccordionItem(open, { open = it }, "Billing address") { KuiText("Storgata 12, Svolvær") }
        KuiAccordionItem(open = false, onOpenChange = {}, title = "Invoices", enabled = false) {}
    }
}

private val Answers = listOf(
    "Shipping" to "Orders leave the warehouse within a day. The ferry to the islands takes two more.",
    "Returns" to "You have 30 days. Put the label from the parcel on it and leave it at any post office.",
    "Warranty" to "Seams and zippers are covered for five years, also when you bought it from somebody else.",
)
