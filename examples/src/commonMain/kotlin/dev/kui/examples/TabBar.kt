package dev.kui.examples

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiCountBadge
import dev.kui.components.icon.Archive
import dev.kui.components.icon.Bell
import dev.kui.components.icon.House
import dev.kui.components.icon.Inbox
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Search
import dev.kui.components.icon.Settings
import dev.kui.components.tabbar.KuiTabBar
import dev.kui.components.tabbar.KuiTabBarItem
import dev.kui.components.text.KuiText
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius

@Composable
fun TabBarExample() {
    var page by remember { mutableStateOf("Home") }

    Column(Modifier.width(360.dp).height(240.dp).windowFrame()) {
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            KuiText(page, color = LocalKuiColors.current.mutedForeground)
        }
        KuiTabBar {
            KuiTabBarItem(page == "Home", onClick = { page = "Home" }, label = "Home") {
                KuiIcon(KuiIcons.House, contentDescription = null, size = 20.dp)
            }
            KuiTabBarItem(
                selected = page == "Inbox",
                onClick = { page = "Inbox" },
                label = "Inbox",
                badge = { KuiCountBadge("3", contentDescription = "3 unread") },
            ) {
                KuiIcon(KuiIcons.Inbox, contentDescription = null, size = 20.dp)
            }
            KuiTabBarItem(page == "Search", onClick = { page = "Search" }, label = "Search") {
                KuiIcon(KuiIcons.Search, contentDescription = null, size = 20.dp)
            }
            KuiTabBarItem(page == "Settings", onClick = { page = "Settings" }, label = "Settings") {
                KuiIcon(KuiIcons.Settings, contentDescription = null, size = 20.dp)
            }
        }
    }
}

@Composable
fun TabBarBadges() {
    KuiTabBar(Modifier.width(360.dp)) {
        KuiTabBarItem(
            selected = true,
            onClick = {},
            label = "Inbox",
            badge = { KuiCountBadge("99+", contentDescription = "more than 99 unread") },
        ) {
            KuiIcon(KuiIcons.Inbox, contentDescription = null, size = 20.dp)
        }
        KuiTabBarItem(
            selected = false,
            onClick = {},
            label = "Activity",
            badge = { KuiCountBadge(null, contentDescription = "new activity") },
        ) {
            KuiIcon(KuiIcons.Bell, contentDescription = null, size = 20.dp)
        }
        KuiTabBarItem(selected = false, onClick = {}, label = "Archive", enabled = false) {
            KuiIcon(KuiIcons.Archive, contentDescription = null, size = 20.dp)
        }
    }
}

/** Shows something that belongs to a window inside a box. */
@Composable
private fun Modifier.windowFrame(): Modifier {
    val shape = RoundedCornerShape(LocalKuiRadius.current.lg)
    return border(1.dp, LocalKuiColors.current.border, shape).padding(1.dp).clip(shape)
}
