package dev.kui.components.appshell

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiCountBadge
import dev.kui.components.scaffold.KuiNavigationItem
import dev.kui.components.scaffold.KuiScaffold
import dev.kui.components.scaffold.KuiScaffoldBreakpoints
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarTitle

/**
 * One page in a [KuiAppShell].
 *
 * ```
 * KuiAppShellItem("inbox", "Inbox", count = "3", onClick = { page = "inbox" }) {
 *     KuiIcon(KuiIcons.Inbox, contentDescription = null, size = 20.dp)
 * }
 * ```
 *
 * @property key identifies the page in [KuiAppShell.selectedKey].
 * @property label name of the page, one or two short words.
 * @property onClick called on click, also when the page is already open.
 * @property count shown as a badge next to the page in the sidebar and at the icon in the tab bar,
 *   such as `"3"` or `"99+"`. Null draws no badge.
 * @property enabled when false, the entry is dimmed and ignores input.
 * @property icon 20dp icon. It follows [LocalKuiContentColor][dev.kui.theme.LocalKuiContentColor].
 */
@Immutable
class KuiAppShellItem(
    val key: String,
    val label: String,
    val onClick: () -> Unit,
    val count: String? = null,
    val enabled: Boolean = true,
    val icon: @Composable () -> Unit,
)

/**
 * Ready-made frame of an app: a list of pages becomes a sidebar in a wide window and a tab bar at
 * the bottom of a phone, with a title bar and its actions above the page.
 *
 * ```
 * var page by rememberSaveable { mutableStateOf("inbox") }
 *
 * KuiAppShell(
 *     items = listOf(
 *         KuiAppShellItem("inbox", "Inbox", count = "3", onClick = { page = "inbox" }) {
 *             KuiIcon(KuiIcons.Inbox, contentDescription = null, size = 20.dp)
 *         },
 *         KuiAppShellItem("settings", "Settings", onClick = { page = "settings" }) {
 *             KuiIcon(KuiIcons.Settings, contentDescription = null, size = 20.dp)
 *         },
 *     ),
 *     selectedKey = page,
 *     title = if (page == "inbox") "Inbox" else "Settings",
 * ) { padding ->
 *     LazyColumn(contentPadding = padding) { ... }
 * }
 * ```
 *
 * From [breakpoint] up, the pages are a [Sidebar][dev.kui.components.sidebar.KuiSidebar] with
 * labels next to the page. Below it, they are a [KuiTabBar][dev.kui.components.tabbar.KuiTabBar]
 * at the bottom of the window and the sidebar is hidden. With the default of 720dp a phone has the
 * tab bar, and a tablet or desktop window has the sidebar. The width is that of the shell, not of
 * the screen.
 *
 * [KuiAppShell] is [KuiScaffold] with one list of pages, a title, and actions. For a sidebar that
 * slides in, a footer with the signed-in user, or a sidebar that collapses to icons, use
 * [KuiScaffold] directly.
 *
 * The page stays in place while the width crosses [breakpoint], so it keeps its state and scroll
 * position. [content] is laid out above the software keyboard, and [padding] is what the bars do
 * not cover, such as the gesture bar on a phone without a tab bar. Pass it as `contentPadding` to
 * a list, or to `Modifier.padding`.
 *
 * @param items the pages, in the order they appear in the navigation.
 * @param selectedKey key of the open page, or null when none is open.
 * @param modifier applied to the shell, which fills the available size.
 * @param title title of the page in the top bar, or null to leave it out. The top bar is drawn
 *   when [title] or [actions] is not null.
 * @param scrolled whether the page has scrolled under the top bar. A line at the bottom of the
 *   bar then separates them, as with [KuiTopBar].
 * @param actions buttons at the end of the top bar, from start to end.
 * @param breakpoint width from which the sidebar is shown with labels. Below it the pages are in a
 *   tab bar. The default is 720dp.
 * @param content the page. Its [PaddingValues] are the insets that no bar covers.
 */
@Composable
fun KuiAppShell(
    items: List<KuiAppShellItem>,
    selectedKey: String?,
    modifier: Modifier = Modifier,
    title: String? = null,
    scrolled: Boolean = false,
    actions: (@Composable RowScope.() -> Unit)? = null,
    breakpoint: Dp = 720.dp,
    content: @Composable (PaddingValues) -> Unit,
) {
    val navigation = items.map { item ->
        val count = item.count
        KuiNavigationItem(
            label = item.label,
            selected = item.key == selectedKey,
            onClick = item.onClick,
            enabled = item.enabled,
            badge = if (count != null) {
                { KuiCountBadge(count) }
            } else {
                null
            },
            icon = item.icon,
        )
    }
    KuiScaffold(
        modifier = modifier,
        navigation = navigation,
        topBar = if (title != null || actions != null) {
            {
                KuiTopBar(scrolled = scrolled, trailing = actions) {
                    if (title != null) KuiTopBarTitle(title)
                }
            }
        } else {
            null
        },
        breakpoints = KuiScaffoldBreakpoints(medium = breakpoint, wide = breakpoint),
        content = content,
    )
}
