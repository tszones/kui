package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiCountBadge
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.card.KuiCard
import dev.kui.components.card.KuiCardContent
import dev.kui.components.card.KuiCardDescription
import dev.kui.components.card.KuiCardFooter
import dev.kui.components.card.KuiCardHeader
import dev.kui.components.card.KuiCardTitle
import dev.kui.components.icon.Archive
import dev.kui.components.icon.Bell
import dev.kui.components.icon.Inbox
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.input.KuiInput
import dev.kui.components.input.KuiPasswordInput
import dev.kui.components.label.KuiLabel
import dev.kui.components.tabs.KuiTab
import dev.kui.components.tabs.KuiTabContent
import dev.kui.components.tabs.KuiTabs
import dev.kui.components.tabs.KuiTabsVariant
import dev.kui.components.text.KuiText
import dev.kui.theme.LocalKuiColors
import kotlinx.coroutines.launch

@Composable
fun TabsExample() {
    var tab by remember { mutableStateOf("Account") }

    Column(Modifier.width(360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KuiTabs {
            KuiTab(tab == "Account", onClick = { tab = "Account" }, label = "Account")
            KuiTab(tab == "Password", onClick = { tab = "Password" }, label = "Password")
        }
        KuiTabContent(tab) { shown ->
            if (shown == "Account") {
                SettingsCard("Account", "What other people see.", "Name") {
                    var name by remember { mutableStateOf("Maya Lindqvist") }
                    KuiInput(name, { name = it }, it)
                }
            } else {
                SettingsCard("Password", "You stay signed in on this device.", "New password") {
                    var password by remember { mutableStateOf("") }
                    KuiPasswordInput(password, { password = it }, it)
                }
            }
        }
    }
}

@Composable
fun TabsLine() {
    var tab by remember { mutableStateOf("Overview") }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KuiTabs(Modifier.fillMaxWidth(), variant = KuiTabsVariant.Line) {
            for (name in listOf("Overview", "Activity", "Members", "Settings")) {
                KuiTab(tab == name, onClick = { tab = name }, label = name, enabled = name != "Members")
            }
        }
        KuiText("$tab of the project")
    }
}

@Composable
fun TabsWithIcons() {
    var tab by remember { mutableStateOf("Inbox") }

    KuiTabs {
        KuiTab(
            selected = tab == "Inbox",
            onClick = { tab = "Inbox" },
            label = "Inbox",
            badge = { KuiCountBadge("3", contentDescription = "3 unread") },
        ) {
            KuiIcon(KuiIcons.Inbox, contentDescription = null)
        }
        KuiTab(tab == "Alerts", onClick = { tab = "Alerts" }, label = "Alerts") {
            KuiIcon(KuiIcons.Bell, contentDescription = null)
        }
        KuiTab(tab == "Archive", onClick = { tab = "Archive" }, label = "Archive") {
            KuiIcon(KuiIcons.Archive, contentDescription = null)
        }
    }
}

@Composable
fun TabsScrolling() {
    var tab by remember { mutableStateOf("June") }

    KuiTabs(Modifier.widthIn(max = 360.dp)) {
        for (month in Months) {
            KuiTab(tab == month, onClick = { tab = month }, label = month)
        }
    }
}

@Composable
fun TabsPager() {
    val pager = rememberPagerState { Pages.size }
    val scope = rememberCoroutineScope()

    Column(Modifier.width(360.dp)) {
        KuiTabs(
            modifier = Modifier.fillMaxWidth(),
            variant = KuiTabsVariant.Line,
            position = { pager.currentPage + pager.currentPageOffsetFraction },
        ) {
            Pages.forEachIndexed { index, page ->
                KuiTab(
                    selected = pager.targetPage == index,
                    onClick = { scope.launch { pager.animateScrollToPage(index) } },
                    label = page.first,
                )
            }
        }
        HorizontalPager(pager) { index ->
            KuiText(
                text = Pages[index].second,
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                color = LocalKuiColors.current.mutedForeground,
            )
        }
    }
}

@Composable
fun TabsKeepState() {
    var tab by remember { mutableStateOf("Title") }

    Column(Modifier.width(360.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KuiTabs(Modifier.fillMaxWidth()) {
            for (name in listOf("Title", "Summary")) {
                KuiTab(tab == name, onClick = { tab = name }, label = name)
            }
        }
        KuiTabContent(tab, keepState = true) { shown ->
            KuiInput(
                state = rememberTextFieldState(),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = shown },
                placeholder = "$shown of the article",
            )
        }
    }
}

@Composable
private fun SettingsCard(title: String, description: String, label: String, field: @Composable (Modifier) -> Unit) {
    KuiCard(Modifier.fillMaxWidth()) {
        KuiCardHeader {
            KuiCardTitle(title)
            KuiCardDescription(description)
        }
        KuiCardContent {
            KuiLabel(label)
            field(Modifier.fillMaxWidth().semantics { contentDescription = label })
        }
        KuiCardFooter {
            KuiButton(onClick = {}) { KuiButtonText("Save") }
        }
    }
}

private val Months = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
)

private val Pages = listOf(
    "Trail" to "Eleven kilometers, mostly along the shore, with one steep climb.",
    "Weather" to "Dry until the afternoon, then wind from the west.",
    "Packing" to "Two liters of water, a warm layer, and a headlamp.",
    "Return" to "The last bus leaves the parking lot at 18:40.",
)
