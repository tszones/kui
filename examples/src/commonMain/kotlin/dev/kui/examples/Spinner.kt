package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.kui.components.spinner.KuiSpinner
import dev.kui.components.text.KuiText
import dev.kui.theme.LocalKuiColors

@Composable
fun SpinnerExample() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiSpinner(contentDescription = null)
        KuiText("Loading invoices")
    }
}

@Composable
fun SpinnerSizes() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiSpinner()
        KuiSpinner(size = 24.dp)
        KuiSpinner(size = 32.dp)
    }
}

@Composable
fun SpinnerColors() {
    val colors = LocalKuiColors.current

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiSpinner(size = 24.dp)
        KuiSpinner(size = 24.dp, color = colors.mutedForeground)
        KuiSpinner(size = 24.dp, color = colors.destructive)
    }
}
