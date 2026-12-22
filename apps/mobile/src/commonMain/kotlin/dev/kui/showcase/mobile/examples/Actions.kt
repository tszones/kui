package dev.kui.showcase.mobile.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.button.LocalKuiButtonContentColor
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonSize
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.iconbutton.LocalKuiIconButtonContentColor
import dev.kui.components.label.KuiLabel
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.showcase.mobile.Icon
import dev.kui.showcase.mobile.Icons
import kotlinx.coroutines.delay

@Composable
internal fun ButtonVariants() {
    Column(Modifier.width(240.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        KuiButton(onClick = {}, Modifier.fillMaxWidth()) { KuiButtonText("Continue") }
        KuiButton(onClick = {}, Modifier.fillMaxWidth(), KuiButtonVariant.Secondary) { KuiButtonText("Save draft") }
        KuiButton(onClick = {}, Modifier.fillMaxWidth(), KuiButtonVariant.Outline) { KuiButtonText("Invite people") }
        KuiButton(onClick = {}, Modifier.fillMaxWidth(), KuiButtonVariant.Ghost) { KuiButtonText("Skip for now") }
        KuiButton(onClick = {}, Modifier.fillMaxWidth(), KuiButtonVariant.Destructive) { KuiButtonText("Delete project") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Link) { KuiButtonText("View invoice") }
    }
}

@Composable
internal fun ButtonSizes() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        KuiButton(onClick = {}, size = KuiButtonSize.Small) { KuiButtonText("Small") }
        KuiButton(onClick = {}, size = KuiButtonSize.Medium) { KuiButtonText("Medium") }
        KuiButton(onClick = {}, size = KuiButtonSize.Large) { KuiButtonText("Large") }
    }
}

@Composable
private fun IconAndText(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, color = LocalKuiButtonContentColor.current)
        KuiButtonText(text)
    }
}

@Composable
internal fun ButtonIcons() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        KuiButton(onClick = {}) { IconAndText(Icons.Mail, "Continue with email") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Outline) { IconAndText(Icons.Download, "Download") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Destructive) { IconAndText(Icons.Trash, "Move to trash") }
    }
}

@Composable
internal fun ButtonLoading() {
    var saving by remember { mutableStateOf(false) }
    LaunchedEffect(saving) {
        if (saving) {
            delay(1500)
            saving = false
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        KuiButton(onClick = { saving = true }, loading = saving) { KuiButtonText(if (saving) "Saving" else "Save changes") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Outline, loading = true) { KuiButtonText("Uploading") }
    }
}

@Composable
internal fun ButtonDisabled() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        KuiButton(onClick = {}, enabled = false) { KuiButtonText("Publish") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Secondary, enabled = false) { KuiButtonText("Duplicate") }
        KuiButton(onClick = {}, variant = KuiButtonVariant.Outline, enabled = false) { KuiButtonText("Archive") }
    }
}

@Composable
internal fun IconButtonVariants() {
    var liked by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiIconButton("Add", onClick = {}) { Icon(Icons.Plus, color = LocalKuiIconButtonContentColor.current) }
        KuiIconButton("Download", onClick = {}, variant = KuiIconButtonVariant.Secondary) {
            Icon(Icons.Download, color = LocalKuiIconButtonContentColor.current)
        }
        KuiIconButton("Send email", onClick = {}, variant = KuiIconButtonVariant.Outline) {
            Icon(Icons.Mail, color = LocalKuiIconButtonContentColor.current)
        }
        KuiIconButton(
            contentDescription = if (liked) "Unlike" else "Like",
            onClick = { liked = !liked },
            variant = KuiIconButtonVariant.Ghost,
        ) { Icon(Icons.Heart, color = if (liked) Color(0xFFEF4444) else LocalKuiIconButtonContentColor.current) }
        KuiIconButton("Delete", onClick = {}, variant = KuiIconButtonVariant.Destructive) {
            Icon(Icons.Trash, color = LocalKuiIconButtonContentColor.current)
        }
    }
}

@Composable
internal fun IconButtonSizes() {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        KuiIconButtonSize.entries.forEach { size ->
            KuiIconButton("Search, ${size.name.lowercase()}", {}, variant = KuiIconButtonVariant.Outline, size = size) {
                Icon(Icons.Search, color = LocalKuiIconButtonContentColor.current)
            }
        }
    }
}

@Composable
internal fun IconButtonStepper() {
    var seats by remember { mutableIntStateOf(4) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        KuiLabel("Seats")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            KuiIconButton("Remove seat", { seats-- }, variant = KuiIconButtonVariant.Outline, enabled = seats > 1) {
                Icon(Icons.Minus, color = LocalKuiIconButtonContentColor.current)
            }
            KuiText(
                text = "$seats",
                modifier = Modifier.widthIn(min = 56.dp).semantics { liveRegion = LiveRegionMode.Polite },
                variant = KuiTextVariant.Display,
                textAlign = TextAlign.Center,
            )
            KuiIconButton("Add seat", { seats++ }, variant = KuiIconButtonVariant.Outline, enabled = seats < 20) {
                Icon(Icons.Plus, color = LocalKuiIconButtonContentColor.current)
            }
        }
    }
}

@Composable
internal fun IconButtonStates() {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        KuiIconButton("Uploading", onClick = {}, loading = true) {}
        KuiIconButton("Refreshing", onClick = {}, variant = KuiIconButtonVariant.Outline, loading = true) {}
        KuiIconButton("Delete", onClick = {}, variant = KuiIconButtonVariant.Destructive, enabled = false) {
            Icon(Icons.Trash, color = LocalKuiIconButtonContentColor.current)
        }
    }
}
