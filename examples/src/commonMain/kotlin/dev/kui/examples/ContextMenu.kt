package dev.kui.examples

import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.kui.components.contextmenu.KuiContextMenu
import dev.kui.components.menu.KuiMenuCheckboxItem
import dev.kui.components.menu.KuiMenuItem
import dev.kui.components.menu.KuiMenuSeparator
import dev.kui.components.menu.KuiMenuSub
import dev.kui.components.text.KuiText
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius
import dev.kui.theme.collectIsFocusVisibleAsState
import dev.kui.theme.kuiFocusRing

@Composable
fun ContextMenuExample() {
    var grid by remember { mutableStateOf(true) }
    val interactionSource = remember { MutableInteractionSource() }
    val radius = LocalKuiRadius.current.md

    KuiContextMenu(
        items = {
            KuiMenuItem("Copy", onClick = {}, shortcut = "Ctrl+C")
            KuiMenuItem("Paste", onClick = {}, shortcut = "Ctrl+V")
            KuiMenuSub("Arrange") {
                KuiMenuItem("Bring to front", onClick = {})
                KuiMenuItem("Send to back", onClick = {})
            }
            KuiMenuSeparator()
            KuiMenuCheckboxItem("Show grid", grid, { grid = it })
            KuiMenuSeparator()
            KuiMenuItem("Delete", onClick = {}, destructive = true)
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .kuiFocusRing(interactionSource.collectIsFocusVisibleAsState().value, LocalKuiColors.current.ring, radius)
                .border(1.dp, LocalKuiColors.current.border, RoundedCornerShape(radius))
                // The menu key and Shift+F10 open the menu of what has the focus.
                .focusable(interactionSource = interactionSource),
            contentAlignment = Alignment.Center,
        ) {
            KuiText("Right-click or hold", color = LocalKuiColors.current.mutedForeground)
        }
    }
}
