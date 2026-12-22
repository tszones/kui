package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.separator.KuiSeparatorOrientation
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant

@Composable
fun SeparatorExample() {
    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KuiText("Kui", variant = KuiTextVariant.Label)
        KuiSeparator()
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KuiText("Docs")
            KuiSeparator(orientation = KuiSeparatorOrientation.Vertical)
            KuiText("Source")
            KuiSeparator(orientation = KuiSeparatorOrientation.Vertical)
            KuiText("Releases")
        }
    }
}

@Composable
fun SeparatorHorizontal() {
    Column(
        modifier = Modifier.width(320.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KuiText("Profile")
        KuiSeparator()
        KuiText("Billing")
        KuiSeparator()
        KuiText("Members")
    }
}

@Composable
fun SeparatorVertical() {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KuiText("Edit")
        KuiSeparator(orientation = KuiSeparatorOrientation.Vertical)
        KuiText("Duplicate")
        KuiSeparator(orientation = KuiSeparatorOrientation.Vertical)
        KuiText("Archive")
    }
}
