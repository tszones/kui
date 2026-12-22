package dev.kui.components.sidebar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import dev.kui.components.modal.LocalKuiModalLabels
import dev.kui.components.sheet.KuiSheetFrame
import dev.kui.components.sheet.KuiSheetSide
import dev.kui.theme.LocalKuiColors

/**
 * Slides a [KuiSidebar] in from the start of the window, over a scrim. For windows that have no
 * space for it next to the page.
 *
 * ```
 * var open by remember { mutableStateOf(false) }
 * KuiTopBar(leading = { KuiSidebarToggle(collapsed = !open, onCollapsedChange = { open = !it }) }) {
 *     KuiTopBarTitle("Inbox")
 * }
 * KuiSidebarSheet(open = open, onDismissRequest = { open = false }) {
 *     KuiSidebar {
 *         KuiSidebarGroup {
 *             KuiSidebarItem(
 *                 selected = page == Inbox,
 *                 onClick = {
 *                     page = Inbox
 *                     open = false
 *                 },
 *                 label = "Inbox",
 *                 icon = { Icon(InboxIcon) },
 *             )
 *         }
 *     }
 * }
 * ```
 *
 * The caller owns [open]. Escape, the system back action, and a click on the scrim only call
 * [onDismissRequest]. Opening a page does not close the sheet, so set [open] to `false` there too.
 * Keep calling it with `open = false` instead of leaving it out, otherwise it disappears without
 * its animation.
 *
 * It is as wide as the sidebar and leaves at least 56dp of the page visible. A
 * [dev.kui.components.scaffold.KuiScaffold] does all of this with its `sidebarOpen`.
 *
 * @param open whether the sidebar is shown.
 * @param onDismissRequest called when the user asks to close it.
 * @param modifier applied to the panel.
 * @param title name for accessibility services, in the language of the app. It is not visible.
 * @param content a [KuiSidebar].
 */
@Composable
fun KuiSidebarSheet(
    open: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Navigation",
    content: @Composable () -> Unit,
) = KuiSheetFrame(
    open = open,
    onDismissRequest = onDismissRequest,
    modifier = modifier,
    side = KuiSheetSide.Start,
    fill = LocalKuiColors.current.sidebar,
    fillWidth = false,
) {
    val labels = LocalKuiModalLabels.current
    DisposableEffect(labels, title) {
        labels?.title = title
        onDispose { labels?.title = null }
    }
    content()
}
