package dev.kui.components.optionlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.kui.components.input.KuiTextFieldSelectionTheme
import dev.kui.components.input.kuiTextFieldTextStyle
import dev.kui.components.menu.KuiMenuEntry
import dev.kui.components.menu.KuiMenuLabel
import dev.kui.components.menu.KuiMenuList
import dev.kui.components.menu.KuiMenuRow
import dev.kui.components.menu.KuiMenuSeparator
import dev.kui.components.menu.kuiMenuTextStyle
import dev.kui.components.spinner.KuiSpinner
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiControlSizes
import dev.kui.theme.LocalKuiSpacing
import dev.kui.theme.kuiKeepsLongPress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// A search field above a list of rows. Not part of the public API.

/** One row below a search field. */
internal sealed interface KuiSearchRow {
    /**
     * @param key tells the options apart when the list changes.
     * @param trailing content at the end of the row.
     * @param semantics what accessibility services say besides the text.
     */
    class Option(
        val key: Any,
        val text: String,
        val enabled: Boolean,
        val leadingIcon: (@Composable () -> Unit)?,
        val trailing: (@Composable () -> Unit)?,
        val semantics: SemanticsPropertyReceiver.() -> Unit,
        val onSelect: () -> Unit,
    ) : KuiSearchRow

    class Label(val text: String) : KuiSearchRow

    data object Separator : KuiSearchRow
}

/** Without the headings of groups that have no options left, and without the lines around them. */
internal fun List<KuiSearchRow>.withoutEmptyGroups(): List<KuiSearchRow> {
    val kept = mutableListOf<KuiSearchRow>()
    var separator = false
    var label: KuiSearchRow? = null
    for (row in this) when (row) {
        KuiSearchRow.Separator -> {
            separator = kept.isNotEmpty()
            label = null
        }
        is KuiSearchRow.Label -> label = row
        is KuiSearchRow.Option -> {
            if (separator) kept += KuiSearchRow.Separator
            label?.let { kept += it }
            separator = false
            label = null
            kept += row
        }
    }
    return kept
}

/**
 * The rows below a search field, and the one that Enter chooses.
 *
 * The search field keeps the keyboard focus. That is why one can go on typing after the arrow keys,
 * and why the keyboard of a phone stays open. After each change of the text the first row is marked.
 */
internal class KuiSearchList(val field: TextFieldState) : KuiMenuList() {
    override val rowsTakeFocus: Boolean get() = false

    override var entries: List<KuiMenuEntry> by mutableStateOf(emptyList())
        private set

    /** For each row its entry, or `null` for headings and separators. */
    private var byRow: List<KuiMenuEntry?> by mutableStateOf(emptyList())

    /** What the [entries] show. */
    private var options: List<KuiSearchRow.Option> = emptyList()

    /** The text that the rows belong to. `null` before there are any. */
    private var shownQuery: String? = null

    /** Whether nothing was typed yet. The list then starts at the chosen option. */
    private var fresh = true

    /** Whether the user went to a row. It then stays marked when other rows come and go. */
    private var moved = false

    /** Whether Enter came before the rows for what was typed. */
    private var choosesNext = false

    private var pressedKey: Key? = null
    private var listState: LazyListState? = null
    private var scope: CoroutineScope? = null
    private var reveal: Job? = null

    fun entryAt(row: Int): KuiMenuEntry? = byRow.getOrNull(row)

    fun attach(state: LazyListState, scope: CoroutineScope) {
        listState = state
        this.scope = scope
    }

    fun reset() {
        listState = null
        scope = null
        current = null
        shownQuery = null
        fresh = true
        moved = false
        choosesNext = false
        pressedKey = null
    }

    /** @param start the option to start at, as long as nothing was typed. */
    fun update(rows: List<KuiSearchRow>, start: KuiSearchRow.Option?) {
        val old = entries
        val marked = options.getOrNull(old.indexOf(current))?.key
        options = rows.filterIsInstance<KuiSearchRow.Option>()
        var count = 0
        // By position, not by option: an entry is where a row is on the screen.
        val next = rows.map { row ->
            if (row !is KuiSearchRow.Option) return@map null
            val entry = old.getOrNull(count++) ?: KuiMenuEntry(this)
            entry.text = row.text
            entry.enabled = row.enabled
            entry.onSelect = {
                if (row.enabled) {
                    current = entry
                    moved = true
                    row.onSelect()
                }
            }
            entry
        }
        if (next != byRow) {
            byRow = next
            entries = next.filterNotNull()
        }
        mark(marked, start)
        if (choosesNext) {
            choosesNext = false
            chooseCurrent()
        }
    }

    private fun mark(marked: Any?, start: KuiSearchRow.Option?) {
        val query = field.finishedText
        val isFirst = shownQuery == null
        val typed = !isFirst && query != shownQuery
        shownQuery = query
        if (typed) {
            fresh = false
            moved = false
        }
        val stays = if (moved) options.indexOfFirst { it.key == marked && it.enabled } else -1
        val starts = if (fresh && !moved && start?.enabled == true) options.indexOf(start) else -1
        val index = when {
            stays >= 0 -> stays
            starts >= 0 -> starts
            else -> options.indexOfFirst { it.enabled }
        }
        current = entries.getOrNull(index)
        if (isFirst || stays >= 0) return
        if (typed) byKeyboard = false
        when {
            // Options that came later than the list.
            starts >= 0 -> if (options[starts].key != marked) reveal(entries[starts])
            typed || options.getOrNull(index)?.key != marked -> {
                reveal?.cancel()
                listState?.requestScrollToItem(0)
            }
        }
    }

    override fun moveTo(entry: KuiMenuEntry, keyboard: Boolean) {
        current = entry
        byKeyboard = keyboard
        moved = true
        if (keyboard) reveal(entry)
    }

    /** Enter chooses the marked row, wherever the mouse is. */
    override fun moveToNone() = Unit

    /** Keys of the search field that belong to the list. */
    fun onSearchKey(event: KeyEvent): Boolean {
        val down = event.type == KeyEventType.KeyDown
        val isEnter = event.key == Key.Enter || event.key == Key.NumPadEnter || event.key == Key.DirectionCenter
        val isMove = event.key == Key.DirectionDown || event.key == Key.DirectionUp ||
            event.key == Key.PageDown || event.key == Key.PageUp
        return when {
            // They choose a word in the window of the input method. That is not a choice in the list.
            field.unfinished != null -> isEnter || isMove || event.key == Key.Escape
            event.isCtrlPressed || event.isMetaPressed || event.isAltPressed -> false
            isMove -> onKey(event)
            isEnter -> {
                // When the key comes up, for the reason that menus have. Only if it was pressed here.
                if (down && BrowserKeepsKeyUp) {
                    chooseCurrent()
                } else if (down) {
                    pressedKey = event.key
                } else if (pressedKey == event.key) {
                    pressedKey = null
                    chooseCurrent()
                }
                true
            }
            else -> false
        }
    }

    fun chooseCurrent() {
        if (field.finishedText == shownQuery) current?.onSelect?.invoke() else choosesNext = true
    }

    private fun reveal(entry: KuiMenuEntry) {
        reveal?.cancel()
        val state = listState ?: return
        reveal = scope?.launch {
            // Empty when the list has just opened.
            snapshotFlow { state.layoutInfo.visibleItemsInfo }.first { it.isNotEmpty() }
            var row = byRow.indexOf(entry)
            // With the heading above the first option.
            if (entry == entries.firstOrNull { it.enabled } && byRow.take(row).all { it == null }) row = 0
            repeat(2) {
                val info = state.layoutInfo
                val end = info.viewportEndOffset - info.afterContentPadding
                val visible = info.visibleItemsInfo
                val item = visible.firstOrNull { it.index == row }
                if (item != null) {
                    val below = item.offset + item.size - end
                    state.scrollBy(if (item.offset < 0) item.offset.toFloat() else below.coerceAtLeast(0).toFloat())
                    return@launch
                }
                val fromBelow = row > visible.last().index
                state.scrollToItem(row, if (fromBelow) visible.maxOf { it.size } - end else 0)
            }
        }
    }
}

/**
 * Android keyboards compose every word, also in English, and report nothing that tells it from
 * pinyin. On all other systems only input methods compose. A key has another code on Android.
 */
private val KeyboardsComposeEveryWord: Boolean = Key.A.keyCode == 29L shl 32

/** In a browser, a text field gets no event when a key comes up. The key Enter has another code there. */
private val BrowserKeepsKeyUp: Boolean = Key.Enter.keyCode.let { it.toInt() == 13 || (it shr 32).toInt() == 13 }

/** What an input method is still working on, for example pinyin before a word was chosen for it. */
internal val TextFieldState.unfinished: TextRange?
    get() = composition?.takeIf { range ->
        // A Korean syllable is composed, too, but it is what the user means to write.
        !KeyboardsComposeEveryWord && !range.collapsed && text.subSequence(range.min, range.max).none(Char::isHangul)
    }

/** The text to search for: without what is [unfinished]. */
internal val TextFieldState.finishedText: String
    get() = unfinished.let { if (it == null) text else text.removeRange(it.min, it.max) }.toString()

private fun Char.isHangul() = this in '\u1100'..'\u11FF' || this in '\u3130'..'\u318F' || this in '\uAC00'..'\uD7A3'

/** The search field on top of the list, from edge to edge and without a border of its own. */
@Composable
internal fun KuiSearchField(
    list: KuiSearchList,
    placeholder: String,
    loading: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKuiColors.current
    val spacing = LocalKuiSpacing.current
    val style = kuiTextFieldTextStyle()
    KuiTextFieldSelectionTheme {
        BasicTextField(
            state = list.field,
            modifier = modifier
                .fillMaxWidth()
                .kuiKeepsLongPress(rightButton = true)
                .onPreviewKeyEvent(list::onSearchKey)
                .semantics { contentDescription = placeholder },
            textStyle = style,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
            onKeyboardAction = { list.chooseCurrent() },
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(colors.foreground),
            decorator = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = LocalKuiControlSizes.current.medium)
                        .padding(horizontal = spacing.md, vertical = spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchIcon()
                    Spacer(Modifier.width(spacing.sm))
                    Box(Modifier.weight(1f)) {
                        if (list.field.text.isEmpty()) {
                            BasicText(
                                text = placeholder,
                                style = style.copy(color = colors.mutedForeground),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                    if (loading) {
                        Spacer(Modifier.width(spacing.sm))
                        KuiSpinner(
                            size = LocalKuiControlSizes.current.icon,
                            color = colors.mutedForeground,
                            contentDescription = null,
                        )
                    }
                }
            },
        )
    }
}

/** The rows, or [status] if there is no option. Only what can be seen is composed. */
@Composable
internal fun KuiSearchRows(
    list: KuiSearchList,
    rows: List<KuiSearchRow>,
    start: KuiSearchRow.Option?,
    state: LazyListState,
    status: String,
    padding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    DisposableEffect(list, state) {
        list.attach(state, scope)
        onDispose { list.reset() }
    }
    // Reading it here updates the list also when the caller shows the same rows for another text.
    list.field.finishedText
    SideEffect { list.update(rows, start) }

    if (rows.none { it is KuiSearchRow.Option }) return SearchStatus(status, modifier)
    LazyColumn(modifier = modifier, state = state, contentPadding = padding) {
        items(
            count = rows.size,
            contentType = { rows[it]::class },
        ) { index ->
            when (val row = rows[index]) {
                is KuiSearchRow.Label -> KuiMenuLabel(row.text)
                KuiSearchRow.Separator -> KuiMenuSeparator()
                is KuiSearchRow.Option -> list.entryAt(index)?.let { OptionRow(list, it, row) }
            }
        }
    }
}

@Composable
private fun OptionRow(list: KuiSearchList, entry: KuiMenuEntry, row: KuiSearchRow.Option) {
    val reached = list.current == entry && list.byKeyboard
    KuiMenuRow(
        entry = entry,
        text = row.text,
        enabled = row.enabled,
        leadingIcon = row.leadingIcon,
        trailing = row.trailing,
        semantics = {
            row.semantics(this)
            // The focus stays in the search field, so screen readers have to be told.
            if (reached) liveRegion = LiveRegionMode.Polite
        },
    )
}

@Composable
private fun SearchStatus(text: String, modifier: Modifier) {
    BasicText(
        text = text,
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = LocalKuiSpacing.current.lg, vertical = 24.dp),
        style = kuiMenuTextStyle().copy(color = LocalKuiColors.current.mutedForeground, textAlign = TextAlign.Center),
    )
}

@Composable
private fun SearchIcon() {
    val color = LocalKuiColors.current.mutedForeground
    Canvas(Modifier.size(LocalKuiControlSizes.current.icon)) {
        val unit = size.width / 24f
        val stroke = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(color, radius = 8f * unit, center = Offset(11f * unit, 11f * unit), style = stroke)
        drawLine(color, Offset(16.7f * unit, 16.7f * unit), Offset(21f * unit, 21f * unit), stroke.width, StrokeCap.Round)
    }
}
