package dev.kui.components.command

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import dev.kui.components.dialog.KuiDialogFrame
import dev.kui.components.menu.KuiMenu
import dev.kui.components.menu.KuiMenuItemPadding
import dev.kui.components.menu.KuiMenuPadding
import dev.kui.components.menu.KuiMenuPaddings
import dev.kui.components.menu.KuiMenuShortcut
import dev.kui.components.menu.LocalKuiMenuPaddings
import dev.kui.components.menu.kuiMenuMouse
import dev.kui.components.overlay.kuiAnchor
import dev.kui.components.optionlist.KuiSearchField
import dev.kui.components.optionlist.KuiSearchList
import dev.kui.components.optionlist.KuiSearchRow
import dev.kui.components.optionlist.KuiSearchRows
import dev.kui.components.optionlist.finishedText
import dev.kui.components.optionlist.withoutEmptyGroups
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiSpacing

/** Declares the commands of a [KuiCommand], from top to bottom. */
class KuiCommandScope internal constructor() {
    internal class Item(
        val text: String,
        val onSelect: () -> Unit,
        val keywords: String,
        val enabled: Boolean,
        val leadingIcon: (@Composable () -> Unit)?,
        val shortcut: String?,
    )

    /** An [Item], a heading, or `null` for a separator. */
    internal val rows = mutableListOf<Any?>()

    /**
     * A command.
     *
     * @param text what the command says.
     * @param onSelect called for Enter, a click, and a tap.
     * @param keywords other words that find the command.
     * @param enabled when false, the command is dimmed and the arrow keys skip it.
     * @param leadingIcon content before the text, usually a [KuiIcon][dev.kui.components.icon.KuiIcon].
     * @param shortcut keys that do the same, shown at the end. The app has to handle them.
     */
    fun item(
        text: String,
        onSelect: () -> Unit,
        keywords: String = "",
        enabled: Boolean = true,
        leadingIcon: (@Composable () -> Unit)? = null,
        shortcut: String? = null,
    ) {
        rows += Item(text, onSelect, keywords, enabled, leadingIcon, shortcut)
    }

    /** Heading above a group of commands. Not shown while the group has none. */
    fun label(text: String) {
        rows += text
    }

    /** Line between groups of commands. Not shown while there is nothing above or below it. */
    fun separator() {
        rows += null
    }
}

/** What was typed into a [KuiCommand], and how far its list is scrolled. */
@Stable
class KuiCommandState {
    internal val input = TextFieldState()

    /**
     * What to search for. Text that an input method is still working on, such as pinyin, is not
     * part of it.
     */
    var query: String
        get() = finished
        set(value) = input.setTextAndPlaceCursorAtEnd(value)

    private val finished by derivedStateOf { input.finishedText }

    /** Where the list is scrolled to, for a scroll bar. */
    val listState: LazyListState = LazyListState()
}

/**
 * Whether [text] has every word of [query], in any order, wherever they are in it, and whether they
 * are written with capital letters or not.
 */
fun kuiCommandMatches(text: String, query: String): Boolean =
    query.split(' ').all { text.contains(it, ignoreCase = true) }

/**
 * A search field above a list of commands. What is typed filters the list, and Enter runs the
 * command that is marked.
 *
 * ```
 * KuiCommand {
 *     label("Go to")
 *     item("Inbox", onSelect = { open("inbox") }, shortcut = "Ctrl+I")
 *     item("Settings", onSelect = { open("settings") }, keywords = "preferences options")
 * }
 * ```
 *
 * It has no border, so that it can fill a [KuiCommandDialog] or a card on a page. The focus stays in
 * the search field, and the arrow keys mark another command.
 *
 * @param modifier applied to the search field and the list together.
 * @param searchPlaceholder shown in the empty search field, and its name for accessibility services.
 * @param emptyText shown when no command matches.
 * @param loading whether commands are being loaded. Shows a spinner, and [loadingText] if there is no command yet.
 * @param loadingText shown instead of [emptyText] while [loading].
 * @param autoFocus moves the focus to the search field when it appears. On in a [KuiCommandDialog].
 * @param matches whether a command is shown. Gets its text with its keywords, and what was typed.
 *   To search on a server, load the commands for [KuiCommandState.query] and return `true`.
 * @param state pass your own to know or change what was typed, or to see how far the list is scrolled.
 * @param maxHeight the commands scroll when they are higher than this.
 * @param listPadding space between the edge and the commands.
 * @param itemPadding space in each command around its icon and text.
 * @param content the commands. Runs again whenever something it reads changes.
 */
@Composable
fun KuiCommand(
    modifier: Modifier = Modifier,
    searchPlaceholder: String = "Search",
    emptyText: String = "No results",
    loading: Boolean = false,
    loadingText: String = "Loading",
    autoFocus: Boolean = LocalIsInCommandDialog.current,
    matches: (text: String, query: String) -> Boolean = ::kuiCommandMatches,
    state: KuiCommandState = remember { KuiCommandState() },
    maxHeight: Dp = 320.dp,
    listPadding: PaddingValues = KuiMenuPadding,
    itemPadding: PaddingValues = KuiMenuItemPadding,
    content: KuiCommandScope.() -> Unit,
) {
    val list = remember(state) { KuiSearchList(state.input) }
    val menu = remember(list) { KuiMenu(list) {} }
    val scope = rememberCoroutineScope()
    DisposableEffect(menu) {
        menu.attach(scope)
        onDispose { menu.reset() }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { if (autoFocus) focus.requestFocus() }

    val query = state.query.trim()
    val rows = KuiCommandScope().apply(content).rows.mapNotNull { row ->
        when (row) {
            null -> KuiSearchRow.Separator
            is KuiCommandScope.Item -> {
                val searched = if (row.keywords.isEmpty()) row.text else "${row.text} ${row.keywords}"
                if (query.isEmpty() || matches(searched, query)) row.toOption() else null
            }
            else -> KuiSearchRow.Label(row as String)
        }
    }.withoutEmptyGroups()

    CompositionLocalProvider(LocalKuiMenuPaddings provides KuiMenuPaddings(listPadding, itemPadding)) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .kuiMenuMouse(menu)
                .kuiAnchor(list.card)
                .semantics { collectionInfo = CollectionInfo(list.entries.size, 1) },
        ) {
            KuiSearchField(list, searchPlaceholder, loading, Modifier.focusRequester(focus))
            Box(Modifier.fillMaxWidth().height(1.dp).background(LocalKuiColors.current.border))
            KuiSearchRows(
                list = list,
                rows = rows,
                start = null,
                state = state.listState,
                status = if (loading) loadingText else emptyText,
                padding = listPadding,
                modifier = Modifier.heightIn(max = maxHeight),
            )
        }
    }
}

private fun KuiCommandScope.Item.toOption() = KuiSearchRow.Option(
    key = text,
    text = text,
    enabled = enabled,
    leadingIcon = leadingIcon,
    trailing = shortcut?.let { { KuiMenuShortcut(it) } },
    semantics = { role = Role.Button },
    onSelect = onSelect,
)

/**
 * Dialog that a [KuiCommand] fills from edge to edge. The app opens it, usually with a shortcut:
 *
 * ```
 * var open by remember { mutableStateOf(false) }
 * KuiCommandDialog(open = open, onDismissRequest = { open = false }) {
 *     KuiCommand {
 *         item("New file", onSelect = { open = false; createFile() })
 *     }
 * }
 * ```
 *
 * Each time it opens, the search field is empty and has the focus. A command does not close it by
 * itself, so that it can also show other commands.
 *
 * @param open whether the dialog is shown.
 * @param onDismissRequest called for Escape, the system back action, and a click outside.
 * @param modifier applied to the dialog box. `Modifier.width` replaces the default width of 512dp.
 * @param title name of the dialog for accessibility services. It is not drawn; pass a localized text.
 * @param content a [KuiCommand].
 */
@Composable
fun KuiCommandDialog(
    open: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Commands",
    content: @Composable () -> Unit,
) {
    val padding = LocalKuiSpacing.current.xl
    KuiDialogFrame(
        open = open,
        onBack = onDismissRequest,
        onClickOutside = onDismissRequest,
        modifier = modifier,
        prefix = title,
    ) {
        CompositionLocalProvider(LocalIsInCommandDialog provides true) {
            Box(Modifier.intoPadding(padding)) { content() }
        }
    }
}

private val LocalIsInCommandDialog = staticCompositionLocalOf { false }

/** Fills the [padding] that a dialog leaves around its content. */
private fun Modifier.intoPadding(padding: Dp): Modifier = layout { measurable, constraints ->
    val space = padding.roundToPx()
    val content = measurable.measure(constraints.offset(space * 2, space * 2).copy(minWidth = constraints.maxWidth + space * 2))
    layout(constraints.maxWidth, (content.height - space * 2).coerceAtLeast(0)) { content.place(-space, -space) }
}
