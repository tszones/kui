package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.Copy
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Plus
import kotlinx.coroutines.delay

@Composable
fun ButtonExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiButton(onClick = {}) { KuiButtonText("Save changes") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Outline) { KuiButtonText("Cancel") }
    }
}

@Composable
fun ButtonVariants() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        KuiButton(onClick = {}) { KuiButtonText("Default") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Secondary) { KuiButtonText("Secondary") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Outline) { KuiButtonText("Outline") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Ghost) { KuiButtonText("Ghost") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Destructive) { KuiButtonText("Destructive") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Link) { KuiButtonText("Link") }
    }
}

@Composable
fun ButtonSizes() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KuiButton(onClick = {}, size = KuiButtonSize.Small) { KuiButtonText("Small") }
        KuiButton(onClick = {}, size = KuiButtonSize.Medium) { KuiButtonText("Medium") }
        KuiButton(onClick = {}, size = KuiButtonSize.Large) { KuiButtonText("Large") }
        KuiButton(onClick = {}, size = KuiButtonSize.Icon) { KuiIcon(KuiIcons.Plus, contentDescription = "Add") }
    }
}

@Composable
fun ButtonWithIcon() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiButton(onClick = {}) {
            KuiIcon(KuiIcons.Plus, contentDescription = null)
            KuiButtonText("New project")
        }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Outline) {
            KuiIcon(KuiIcons.Copy, contentDescription = null)
            KuiButtonText("Copy link")
        }
    }
}

@Composable
fun ButtonLoading() {
    var saving by remember { mutableStateOf(false) }
    LaunchedEffect(saving) {
        if (saving) {
            delay(2000)
            saving = false
        }
    }
    KuiButton(onClick = { saving = true }, loading = saving) {
        KuiButtonText(if (saving) "Saving" else "Save changes")
    }
}

@Composable
fun ButtonStates() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KuiButton(onClick = {}, enabled = false) { KuiButtonText("Disabled") }
        KuiButton(onClick = {}, loading = true) { KuiButtonText("Saving") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Outline, loading = true) { KuiButtonText("Loading") }
    }
}
