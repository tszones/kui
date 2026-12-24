package dev.kui.examples

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.kui.components.appshell.KuiAppShell
import dev.kui.components.appshell.KuiAppShellItem
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.Calendar
import dev.kui.components.icon.CircleCheck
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
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiRadius

@Composable
fun AppShellExample() {
    Box(Modifier.fillMaxWidth().height(480.dp).appShellWindowFrame()) {
        AppShellDemo()
    }
}

private enum class AppShellPage(val key: String, val title: String, val icon: ImageVector) {
    Inbox("inbox", "Inbox", KuiIcons.Inbox),
    Tasks("tasks", "Tasks", KuiIcons.CircleCheck),
    Calendar("calendar", "Calendar", KuiIcons.Calendar),
    Settings("settings", "Settings", KuiIcons.Settings),
}

private class AppShellTask(val title: String, val detail: String, val due: String)

/** A small app: four pages, counts on two of them, a title bar with an action, and content per page. */
@Composable
private fun AppShellDemo() {
    var page by rememberSaveable { mutableStateOf(AppShellPage.Inbox.key) }
    val tasks = remember {
        mutableStateListOf(
            AppShellTask("Send the invoice", "Harbor Goods · #2048", "Today"),
            AppShellTask("Review the layout", "Canvas tote collection", "Tomorrow"),
            AppShellTask("Book the courier", "Pickup on Friday", "Dec 26"),
        )
    }
    val current = AppShellPage.entries.first { it.key == page }
    val actions: (@Composable RowScope.() -> Unit)? = if (current == AppShellPage.Settings) {
        null
    } else {
        {
            KuiButton(
                onClick = {
                    tasks.add(AppShellTask("New task", "Added just now", "Today"))
                    page = AppShellPage.Tasks.key
                },
                variant = KuiButtonVariant.Outline,
            ) {
                KuiButtonText("New task")
            }
        }
    }

    KuiAppShell(
        items = AppShellPage.entries.map { entry ->
            KuiAppShellItem(
                key = entry.key,
                label = entry.title,
                count = when (entry) {
                    AppShellPage.Inbox -> "3"
                    AppShellPage.Tasks -> tasks.size.toString()
                    else -> null
                },
                onClick = { page = entry.key },
            ) {
                KuiIcon(entry.icon, contentDescription = null, size = 20.dp)
            }
        },
        selectedKey = current.key,
        title = current.title,
        actions = actions,
        // The preview is at most 640dp wide, so this example uses a lower breakpoint to show
        // both layouts on the site. An app keeps the default of 720dp.
        breakpoint = 600.dp,
    ) { padding ->
        when (current) {
            AppShellPage.Inbox -> AppShellInbox(padding)
            AppShellPage.Tasks -> AppShellTasks(tasks, padding)
            AppShellPage.Calendar -> AppShellCalendar(padding)
            AppShellPage.Settings -> AppShellSettings(padding)
        }
    }
}

@Composable
private fun AppShellInbox(padding: PaddingValues) {
    AppShellPageColumn(padding) {
        AppShellCaption("3 unread")
        KuiItemGroup {
            for ((sender, subject, date) in listOf(
                Triple("Jonas Olsen", "Plan for the spring release", "Dec 22"),
                Triple("Priya Nair", "Interview moved to 14:30", "Dec 22"),
                Triple("Lea Martin", "Notes from the design review", "Dec 21"),
                Triple("Tom Baker", "Your order is ready", "Dec 21"),
            )) {
                KuiItem(trailing = { KuiItemValue(date) }) {
                    KuiItemTitle(sender, maxLines = 1)
                    KuiItemDescription(subject, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AppShellTasks(tasks: List<AppShellTask>, padding: PaddingValues) {
    AppShellPageColumn(padding) {
        AppShellCaption("${tasks.size} open")
        KuiItemGroup {
            for (task in tasks) {
                KuiItem(trailing = { KuiItemValue(task.due) }) {
                    KuiItemTitle(task.title, maxLines = 1)
                    KuiItemDescription(task.detail, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AppShellCalendar(padding: PaddingValues) {
    AppShellPageColumn(padding) {
        AppShellCaption("December 2026")
        KuiItemGroup {
            for ((title, place, date) in listOf(
                Triple("Design review", "Studio · with Maya", "Thu 10:00"),
                Triple("Spring release", "Harbor Goods", "Dec 29"),
                Triple("Inventory count", "Warehouse", "Dec 31"),
            )) {
                KuiItem(trailing = { KuiItemValue(date) }) {
                    KuiItemTitle(title, maxLines = 1)
                    KuiItemDescription(place, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AppShellSettings(padding: PaddingValues) {
    AppShellPageColumn(padding) {
        KuiItemGroup {
            for ((title, value) in listOf(
                "Account" to "Maya Chen",
                "Notifications" to "On",
                "Appearance" to "System",
            )) {
                KuiItem(
                    trailing = {
                        KuiItemValue(value)
                        KuiItemChevron()
                    },
                ) {
                    KuiItemTitle(title)
                }
            }
        }
    }
}

@Composable
private fun AppShellCaption(text: String) {
    KuiText(text, variant = KuiTextVariant.Caption, color = LocalKuiColors.current.mutedForeground)
}

@Composable
private fun AppShellPageColumn(padding: PaddingValues, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

/** Shows something that belongs to a window inside a box. */
@Composable
private fun Modifier.appShellWindowFrame(): Modifier {
    val shape = RoundedCornerShape(LocalKuiRadius.current.lg)
    return border(1.dp, LocalKuiColors.current.border, shape).padding(1.dp).clip(shape)
}
