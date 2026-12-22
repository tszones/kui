package dev.kui.examples

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiCountBadge
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.icon.Archive
import dev.kui.components.icon.Inbox
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Settings
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemChevron
import dev.kui.components.item.KuiItemDescription
import dev.kui.components.item.KuiItemGroup
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.item.KuiItemValue
import dev.kui.components.scaffold.KuiNavigationItem
import dev.kui.components.scaffold.KuiScaffold
import dev.kui.components.scaffold.KuiScaffoldBreakpoints
import dev.kui.components.scaffold.KuiScaffoldLayout
import dev.kui.components.sidebar.KuiSidebarItem
import dev.kui.components.switch.KuiSwitch
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.textarea.KuiTextarea
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarBackButton
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius

@Composable
fun ScaffoldExample() {
    Box(Modifier.fillMaxWidth().height(480.dp).windowFrame()) {
        MailApp()
    }
}

/** A list, its details, and settings. In an app, it fills the window. */
@Composable
internal fun MailApp() {
    var page by rememberSaveable { mutableStateOf(MailPage.Inbox) }
    var openMail by rememberSaveable { mutableStateOf<String?>(null) }
    // Keeps the scroll position and the input of a page while another one is open.
    val savedPages = rememberSaveableStateHolder()

    KuiScaffold(
        navigation = MailPage.entries.map {
            KuiNavigationItem(
                label = it.name,
                selected = it == page,
                onClick = {
                    page = it
                    openMail = null
                },
                badge = if (it == MailPage.Inbox) {
                    { KuiCountBadge("3", contentDescription = "3 unread") }
                } else {
                    null
                },
            ) {
                KuiIcon(it.icon, contentDescription = null, size = 20.dp)
            }
        },
        showTabBar = openMail == null,
        sidebarHeader = {
            KuiSidebarItem("Postbox", description = "Team plan") { Avatar("Postbox", size = 28.dp) }
        },
        sidebarFooter = {
            KuiSidebarItem(onClick = {}, label = "Maya Chen", description = "maya@example.com") {
                Avatar("Maya Chen", size = 28.dp)
            }
        },
    ) {
        val sender = openMail
        savedPages.SaveableStateProvider(sender ?: page.name) {
            when {
                sender != null -> MailDetails(sender, onBack = { openMail = null })
                page == MailPage.Settings -> MailSettings()
                else -> MailList(page, onOpen = { openMail = it })
            }
        }
    }
}

private enum class MailPage(val icon: ImageVector) {
    Inbox(KuiIcons.Inbox),
    Archive(KuiIcons.Archive),
    Settings(KuiIcons.Settings),
}

@Composable
private fun MailList(page: MailPage, onOpen: (sender: String) -> Unit) {
    val senders = when (page) {
        MailPage.Archive -> listOf("Noor Haddad", "Sam Reyes")
        else -> listOf(
            "Jonas Olsen", "Ana Lima", "Priya Nair", "Tom Baker", "Lea Martin", "Omar Aziz",
            "Eva Novak", "Kenji Mori", "Ruth Cohen", "Ivan Petrov", "Zoe Clark", "Ben Fischer",
        )
    }
    val list = rememberLazyListState()

    KuiScaffold(topBar = { KuiTopBar(scrolled = list.canScrollBackward) { KuiTopBarTitle(page.name) } }) { padding ->
        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = padding) {
            items(senders) { sender ->
                KuiItem(
                    onClick = { onOpen(sender) },
                    leading = { Avatar(sender, size = 36.dp) },
                    trailing = { KuiItemChevron() },
                ) {
                    KuiItemTitle(sender, maxLines = 1)
                    KuiItemDescription("Can you take a look at the plan before Thursday?", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MailDetails(sender: String, onBack: () -> Unit) {
    val scroll = rememberScrollState()
    var reply by rememberSaveable { mutableStateOf("") }

    KuiScaffold(
        topBar = {
            KuiTopBar(
                scrolled = scroll.canScrollBackward,
                leading = { KuiTopBarBackButton(onBack) },
            ) {
                KuiTopBarTitle(sender)
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.verticalScroll(scroll).padding(padding).padding(16.dp).widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            KuiText("Can you take a look at the plan before Thursday?", variant = KuiTextVariant.Title)
            repeat(3) {
                KuiText(
                    "The first draft is in the shared folder. The numbers for the second half of the year are still " +
                        "missing, and I would like your opinion on the order of the steps.",
                )
            }
            KuiTextarea(
                value = reply,
                onValueChange = { reply = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "Reply to $sender",
            )
            KuiButton(onClick = onBack, modifier = Modifier.align(Alignment.End), enabled = reply.isNotBlank()) {
                KuiButtonText("Send")
            }
        }
    }
}

@Composable
private fun MailSettings() {
    val scroll = rememberScrollState()
    var notify by rememberSaveable { mutableStateOf(true) }
    var images by rememberSaveable { mutableStateOf(false) }

    KuiScaffold(topBar = { KuiTopBar(scrolled = scroll.canScrollBackward) { KuiTopBarTitle("Settings") } }) { padding ->
        Column(
            modifier = Modifier.verticalScroll(scroll).padding(padding).padding(16.dp).widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            KuiItemGroup {
                KuiItem(
                    checked = notify,
                    onCheckedChange = { notify = it },
                    trailing = { KuiSwitch(notify, onCheckedChange = null) },
                ) {
                    KuiItemTitle("Notifications")
                    KuiItemDescription("For new mail in the inbox")
                }
                KuiItem(
                    checked = images,
                    onCheckedChange = { images = it },
                    trailing = { KuiSwitch(images, onCheckedChange = null) },
                ) {
                    KuiItemTitle("Load images")
                }
            }
            KuiItemGroup {
                KuiItem(
                    onClick = {},
                    trailing = {
                        KuiItemValue("English")
                        KuiItemChevron()
                    },
                ) {
                    KuiItemTitle("Language")
                }
                KuiItem(trailing = { KuiItemValue("2.4.1") }) {
                    KuiItemTitle("Version")
                }
            }
        }
    }
}

@Composable
fun ScaffoldLayouts() {
    var layout by rememberSaveable { mutableStateOf(KuiScaffoldLayout.Medium) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiItemGroup {
            KuiScaffoldLayout.entries.forEach {
                KuiItem(selected = layout == it, onClick = { layout = it }) { KuiItemTitle(it.name) }
            }
        }
        Box(Modifier.fillMaxWidth().height(320.dp).windowFrame()) {
            KuiScaffold(
                navigation = MailPage.entries.map {
                    KuiNavigationItem(it.name, selected = it == MailPage.Inbox, onClick = {}) {
                        KuiIcon(it.icon, contentDescription = null, size = 20.dp)
                    }
                },
                breakpoints = when (layout) {
                    KuiScaffoldLayout.Narrow -> KuiScaffoldBreakpoints(medium = Dp.Infinity, wide = Dp.Infinity)
                    KuiScaffoldLayout.Medium -> KuiScaffoldBreakpoints(medium = 0.dp, wide = Dp.Infinity)
                    KuiScaffoldLayout.Wide -> KuiScaffoldBreakpoints(medium = 0.dp, wide = 0.dp)
                },
                topBar = { KuiTopBar { KuiTopBarTitle("Inbox") } },
            ) {}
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
private fun Avatar(name: String, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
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
