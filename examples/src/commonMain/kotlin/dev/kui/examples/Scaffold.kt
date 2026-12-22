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
import dev.kui.components.sidebar.KuiSidebarToggle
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
    var openSender by rememberSaveable { mutableStateOf<String?>(null) }
    val openMail = (InboxMails + ArchivedMails).find { it.sender == openSender }
    // Keeps the scroll position and the input of a page while another one is open.
    val savedPages = rememberSaveableStateHolder()

    KuiScaffold(
        navigation = MailPage.entries.map {
            KuiNavigationItem(
                label = it.name,
                selected = it == page,
                onClick = {
                    page = it
                    openSender = null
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
        savedPages.SaveableStateProvider(openSender ?: page.name) {
            when {
                openMail != null -> MailDetails(openMail, onBack = { openSender = null })
                page == MailPage.Settings -> MailSettings()
                else -> MailList(page, onOpen = { openSender = it.sender })
            }
        }
    }
}

private enum class MailPage(val icon: ImageVector) {
    Inbox(KuiIcons.Inbox),
    Archive(KuiIcons.Archive),
    Settings(KuiIcons.Settings),
}

private class InboxMail(val sender: String, val subject: String, val text: String)

private val InboxMails = listOf(
    InboxMail(
        sender = "Jonas Olsen",
        subject = "Plan for the spring release",
        text = "The first draft is in the shared folder. The numbers for the second half of the year are still missing.\n\n" +
            "Could you look at the order of the steps before Thursday? I am not sure that the import should come first.",
    ),
    InboxMail(
        sender = "Ana Lima",
        subject = "Photos from Saturday",
        text = "I sorted them by place, about 80 in all. The ones from the lighthouse turned out best.\n\n" +
            "Tell me which ones you want printed. I am going to the shop on Friday.",
    ),
    InboxMail(
        sender = "Priya Nair",
        subject = "Interview moved to 14:30",
        text = "The candidate's train is late, so we start half an hour later. The room stays the same.\n\n" +
            "I will take the first part. Can you prepare the two questions about testing?",
    ),
    InboxMail(
        sender = "Tom Baker",
        subject = "Your order is ready",
        text = "Two sourdough loaves and the walnut cake are waiting for you at the counter.\n\n" +
            "We are open until 18:00 today and from 7:00 tomorrow.",
    ),
    InboxMail(
        sender = "Lea Martin",
        subject = "Notes from the design review",
        text = "Everyone liked the shorter form. Two people missed the hint below the date field at first.\n\n" +
            "I moved it above the field and uploaded a new version.",
    ),
    InboxMail(
        sender = "Omar Aziz",
        subject = "Can I borrow the projector?",
        text = "We are showing a film in the courtyard on Sunday, and ours has stopped working.\n\n" +
            "I would pick it up on Saturday and bring it back on Monday morning.",
    ),
    InboxMail(
        sender = "Eva Novak",
        subject = "Bill for November",
        text = "The bill for November is attached. The hours for the workshop are listed separately.\n\n" +
            "Payment is due in 30 days. Thank you for the good work together.",
    ),
    InboxMail(
        sender = "Kenji Mori",
        subject = "Slides for Tuesday",
        text = "I cut the part about prices, so we are down to twelve slides.\n\n" +
            "Slide 7 still needs a chart. Do you have the numbers from last quarter?",
    ),
    InboxMail(
        sender = "Ruth Cohen",
        subject = "Book club: next title",
        text = "Most of you voted for the short stories, so that is what we read in January.\n\n" +
            "We meet at my place on the 15th. Bring something to drink, I will cook.",
    ),
    InboxMail(
        sender = "Ivan Petrov",
        subject = "Heating check on Wednesday",
        text = "A technician visits all flats between 9:00 and 12:00. It takes about ten minutes.\n\n" +
            "If you are not at home, please leave a key with me.",
    ),
    InboxMail(
        sender = "Zoe Clark",
        subject = "Train tickets",
        text = "I booked the 8:12, two seats by the window. We arrive just before noon.\n\n" +
            "The tickets are in the app. I also have them on paper, just in case.",
    ),
    InboxMail(
        sender = "Ben Fischer",
        subject = "The bike is fixed",
        text = "It was only the chain. I changed the brake pads as well, they were almost gone.\n\n" +
            "You can pick it up any evening this week.",
    ),
)

private val ArchivedMails = listOf(
    InboxMail(
        sender = "Noor Haddad",
        subject = "Welcome to the team",
        text = "Your account is ready, and your laptop is on the second desk by the window.\n\n" +
            "We have lunch together at 12:30. I will come and get you.",
    ),
    InboxMail(
        sender = "Sam Reyes",
        subject = "Keys for the office",
        text = "The new keys work for the front door and the bicycle cellar.\n\n" +
            "Please return the old one to me by the end of the month.",
    ),
)

@Composable
private fun MailList(page: MailPage, onOpen: (InboxMail) -> Unit) {
    val mails = if (page == MailPage.Archive) ArchivedMails else InboxMails
    val list = rememberLazyListState()

    KuiScaffold(topBar = { KuiTopBar(scrolled = list.canScrollBackward) { KuiTopBarTitle(page.name) } }) { padding ->
        LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = padding) {
            items(mails) { mail ->
                KuiItem(
                    onClick = { onOpen(mail) },
                    leading = { Avatar(mail.sender, size = 36.dp) },
                    trailing = { KuiItemChevron() },
                ) {
                    KuiItemTitle(mail.sender, maxLines = 1)
                    KuiItemDescription(mail.subject, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun MailDetails(mail: InboxMail, onBack: () -> Unit) {
    val scroll = rememberScrollState()
    var reply by rememberSaveable { mutableStateOf("") }

    KuiScaffold(
        topBar = {
            KuiTopBar(
                scrolled = scroll.canScrollBackward,
                leading = { KuiTopBarBackButton(onBack) },
            ) {
                KuiTopBarTitle(mail.sender)
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.verticalScroll(scroll).padding(padding).padding(16.dp).widthIn(max = 640.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            KuiText(mail.subject, variant = KuiTextVariant.Title)
            KuiText(mail.text)
            KuiTextarea(
                value = reply,
                onValueChange = { reply = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "Reply to ${mail.sender}",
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

@Composable
fun ScaffoldSidebarButton() {
    var page by rememberSaveable { mutableStateOf(MailPage.Inbox) }
    var open by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxWidth().height(320.dp).windowFrame()) {
        KuiScaffold(
            navigation = MailPage.entries.map {
                KuiNavigationItem(it.name, selected = it == page, onClick = { page = it }) {
                    KuiIcon(it.icon, contentDescription = null, size = 20.dp)
                }
            },
            topBar = {
                KuiTopBar(leading = { KuiSidebarToggle(collapsed = !open, onCollapsedChange = { open = !it }) }) {
                    KuiTopBarTitle(page.name)
                }
            },
            showTabBar = false,
            sidebarOpen = open,
            onSidebarDismissRequest = { open = false },
            // Narrow at every width, to show it here on a large screen too.
            breakpoints = KuiScaffoldBreakpoints(medium = Dp.Infinity, wide = Dp.Infinity),
        ) {}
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
