package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.label.KuiLabel
import dev.kui.components.numberinput.KuiNumberInput
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
fun NumberInputExample() {
    var tickets by remember { mutableStateOf<Int?>(2) }

    Column(Modifier.width(200.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KuiLabel("Tickets")
        KuiNumberInput(
            value = tickets,
            onValueChange = { tickets = it },
            modifier = Modifier.semantics { contentDescription = "Tickets" },
            range = 1..10,
        )
    }
}

@Composable
fun NumberInputDecimals() {
    var weight by remember { mutableStateOf<Double?>(1.5) }

    KuiNumberInput(
        value = weight,
        onValueChange = { weight = it },
        modifier = Modifier.width(200.dp).semantics { contentDescription = "Weight in kilograms" },
        range = 0.0..30.0,
        step = 0.1,
    )
}

/** Writes 1234.5 as "1,234.50". */
private fun writePrice(value: Double): String {
    val cents = (abs(value) * 100).roundToLong()
    val whole = "${cents / 100}".reversed().chunked(3).joinToString(",").reversed()
    return (if (value < 0) "-" else "") + whole + "." + "${cents % 100}".padStart(2, '0')
}

@Composable
fun NumberInputFormat() {
    var budget by remember { mutableStateOf<Double?>(12500.0) }

    KuiNumberInput(
        value = budget,
        onValueChange = { budget = it },
        modifier = Modifier.width(220.dp).semantics { contentDescription = "Budget in dollars" },
        range = 0.0..1_000_000.0,
        step = 500.0,
        format = ::writePrice,
        parse = { it.replace(",", "").toDoubleOrNull() },
        leadingIcon = { KuiText("$", color = LocalKuiColors.current.mutedForeground) },
    )
}

@Composable
fun NumberInputError() {
    var age by remember { mutableStateOf<Int?>(null) }
    val message = "Enter your age."

    Column(Modifier.width(200.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KuiLabel("Age")
        KuiNumberInput(
            value = age,
            onValueChange = { age = it },
            modifier = Modifier.semantics { contentDescription = "Age" },
            range = 0..120,
            isError = age == null,
            errorDescription = message,
        )
        if (age == null) {
            KuiText(message, variant = KuiTextVariant.Caption, color = LocalKuiColors.current.destructive)
        }
    }
}

@Composable
fun NumberInputDisabled() {
    KuiNumberInput(
        value = 3,
        onValueChange = {},
        modifier = Modifier.width(200.dp).semantics { contentDescription = "Seats" },
        enabled = false,
    )
}
