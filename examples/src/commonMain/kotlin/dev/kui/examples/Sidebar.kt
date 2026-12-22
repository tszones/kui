package dev.kui.examples

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiCountBadge
import dev.kui.components.icon.Archive
import dev.kui.components.icon.Inbox
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Pencil
import dev.kui.components.icon.Settings
import dev.kui.components.sidebar.KuiSidebar
import dev.kui.components.sidebar.KuiSidebarGroup
import dev.kui.components.sidebar.KuiSidebarItem
import dev.kui.components.sidebar.KuiSidebarSheet
import dev.kui.components.sidebar.KuiSidebarToggle
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius

@Composable
fun SidebarExample() {
    var page by remember { mutableStateOf("Inbox") }
    var collapsed by remember { mutableStateOf(false) }
    var width by remember { mutableStateOf(224.dp) }

    Row(Modifier.fillMaxWidth().height(440.dp).windowFrame()) {
        KuiSidebar(
            collapsed = collapsed,
            width = width,
            onWidthChange = { width = it },
            header = {
                KuiSidebarItem("Postbox", description = "Team plan") { Avatar("Postbox") }
            },
            footer = {
                KuiSidebarItem(onClick = {}, label = "Maya Chen", description = "maya@example.com") {
                    Avatar("Maya Chen")
                }
            },
        ) {
            KuiSidebarGroup("Mail") {
                KuiSidebarItem(
                    selected = page == "Inbox",
                    onClick = { page = "Inbox" },
                    label = "Inbox",
                    badge = { KuiCountBadge("3", contentDescription = "3 unread") },
                ) {
                    KuiIcon(KuiIcons.Inbox, contentDescription = null)
                }
                KuiSidebarItem(page == "Drafts", onClick = { page = "Drafts" }, label = "Drafts") {
                    KuiIcon(KuiIcons.Pencil, contentDescription = null)
                }
                KuiSidebarItem(page == "Archive", onClick = { page = "Archive" }, label = "Archive") {
                    KuiIcon(KuiIcons.Archive, contentDescription = null)
                }
            }
            KuiSidebarGroup("Account") {
                KuiSidebarItem(page == "Settings", onClick = { page = "Settings" }, label = "Settings") {
                    KuiIcon(KuiIcons.Settings, contentDescription = null)
                }
            }
        }
        Column(Modifier.weight(1f)) {
            KuiTopBar(leading = { KuiSidebarToggle(collapsed, onCollapsedChange = { collapsed = it }) }) {
                KuiTopBarTitle(page)
            }
        }
    }
}

@Composable
fun SidebarCollapsed() {
    Row(Modifier.width(360.dp).height(240.dp).windowFrame()) {
        KuiSidebar(
            collapsed = true,
            footer = { KuiSidebarItem(onClick = {}, label = "Maya Chen") { Avatar("Maya Chen") } },
        ) {
            KuiSidebarGroup {
                KuiSidebarItem(
                    selected = true,
                    onClick = {},
                    label = "Inbox",
                    badge = { KuiCountBadge("3", contentDescription = "3 unread") },
                ) {
                    KuiIcon(KuiIcons.Inbox, contentDescription = null)
                }
                KuiSidebarItem(selected = false, onClick = {}, label = "Archive") {
                    KuiIcon(KuiIcons.Archive, contentDescription = null)
                }
                KuiSidebarItem(selected = false, onClick = {}, label = "Settings", enabled = false) {
                    KuiIcon(KuiIcons.Settings, contentDescription = null)
                }
            }
        }
    }
}

@Composable
fun SidebarInSheet() {
    var open by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf("Inbox") }

    Box(Modifier.fillMaxWidth().height(320.dp).windowFrame()) {
        KuiTopBar(leading = { KuiSidebarToggle(collapsed = !open, onCollapsedChange = { open = !it }) }) {
            KuiTopBarTitle(page)
        }
        KuiSidebarSheet(open = open, onDismissRequest = { open = false }) {
            KuiSidebar(header = { KuiSidebarItem("Postbox", description = "Team plan") { Avatar("Postbox") } }) {
                KuiSidebarGroup {
                    listOf(
                        "Inbox" to KuiIcons.Inbox,
                        "Drafts" to KuiIcons.Pencil,
                        "Archive" to KuiIcons.Archive,
                    ).forEach { (name, icon) ->
                        KuiSidebarItem(
                            selected = page == name,
                            onClick = {
                                page = name
                                open = false
                            },
                            label = name,
                        ) {
                            KuiIcon(icon, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}

/** Shows something that belongs to a window inside a box. */
@Composable
private fun Modifier.windowFrame(): Modifier {
    val shape = RoundedCornerShape(LocalKuiRadius.current.lg)
    return border(1.dp, LocalKuiColors.current.border, shape).padding(1.dp).clip(shape)
}

/** The initials of [name]. The full name is next to it, so screen readers skip this. */
@Composable
private fun Avatar(name: String) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .background(LocalKuiColors.current.background, CircleShape)
            .border(1.dp, LocalKuiColors.current.border, CircleShape)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        // The circle keeps its size when someone picks a larger font, so the letters do too.
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density)) {
            KuiText(name.split(' ').joinToString("") { it.take(1) }, variant = KuiTextVariant.Caption)
        }
    }
}
