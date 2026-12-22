package dev.kui.examples

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.Bell
import dev.kui.components.icon.Ellipsis
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Search
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.input.KuiInput
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemDescription
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarBackButton
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius

@Composable
fun TopBarExample() {
    val list = rememberLazyListState()

    Column(Modifier.width(360.dp).height(280.dp).windowFrame()) {
        KuiTopBar(
            scrolled = list.canScrollBackward,
            leading = { KuiTopBarBackButton(onClick = {}) },
            trailing = {
                KuiIconButton("Search", onClick = {}, variant = KuiIconButtonVariant.Ghost) {
                    KuiIcon(KuiIcons.Search, contentDescription = null)
                }
                KuiIconButton("More", onClick = {}, variant = KuiIconButtonVariant.Ghost) {
                    KuiIcon(KuiIcons.Ellipsis, contentDescription = null)
                }
            },
        ) {
            KuiTopBarTitle("Releases")
        }
        LazyColumn(state = list) {
            items(12) {
                KuiItem {
                    KuiItemTitle("Version 2.${12 - it}")
                    KuiItemDescription("Bug fixes and faster startup")
                }
            }
        }
    }
}

@Composable
fun TopBarTitles() {
    Column(Modifier.width(360.dp), Arrangement.spacedBy(16.dp)) {
        KuiTopBar(Modifier.windowFrame()) {
            KuiTopBarTitle("Projects")
        }
        KuiTopBar(
            modifier = Modifier.windowFrame(),
            leading = { KuiTopBarBackButton(onClick = {}) },
        ) {
            KuiTopBarTitle("Plans for the new office on the third floor")
            KuiText(
                text = "Edited 5 minutes ago",
                variant = KuiTextVariant.Caption,
                color = LocalKuiColors.current.mutedForeground,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun TopBarForm() {
    KuiTopBar(
        modifier = Modifier.width(360.dp).windowFrame(),
        leading = { KuiTopBarBackButton(onClick = {}) },
        trailing = {
            KuiButton(onClick = {}, variant = KuiButtonVariant.Ghost, size = KuiButtonSize.Small) {
                KuiButtonText("Discard")
            }
            KuiButton(onClick = {}, size = KuiButtonSize.Small) {
                KuiButtonText("Save")
            }
        },
    ) {
        KuiTopBarTitle("Edit profile")
    }
}

@Composable
fun TopBarSearch() {
    var query by remember { mutableStateOf("") }

    KuiTopBar(
        modifier = Modifier.widthIn(max = 640.dp).windowFrame(),
        trailing = {
            KuiIconButton("Notifications", onClick = {}, variant = KuiIconButtonVariant.Ghost) {
                KuiIcon(KuiIcons.Bell, contentDescription = null)
            }
        },
    ) {
        KuiInput(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.widthIn(max = 320.dp),
            placeholder = "Search projects",
            leadingIcon = { KuiIcon(KuiIcons.Search, contentDescription = null) },
        )
    }
}

/** Shows something that belongs to a window inside a box. */
@Composable
private fun Modifier.windowFrame(): Modifier {
    val shape = RoundedCornerShape(LocalKuiRadius.current.lg)
    return border(1.dp, LocalKuiColors.current.border, shape).padding(1.dp).clip(shape)
}
