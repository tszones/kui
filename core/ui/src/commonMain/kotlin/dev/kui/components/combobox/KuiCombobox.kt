package dev.kui.components.combobox

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.components.input.KuiTextFieldFrame
import dev.kui.components.input.kuiTextFieldTextStyle
import dev.kui.components.menu.KuiMenu
import dev.kui.components.menu.KuiMenuCheck
import dev.kui.components.menu.KuiMenuItemPadding
import dev.kui.components.menu.KuiMenuPadding
import dev.kui.components.menu.KuiMenuPaddings
import dev.kui.components.menu.LocalKuiMenuPaddings
import dev.kui.components.menu.kuiMenuMouse
import dev.kui.components.overlay.KuiAlign
import dev.kui.components.overlay.KuiAnchored
import dev.kui.components.overlay.KuiFloatingCard
import dev.kui.components.overlay.KuiFloatingLayer
import dev.kui.components.overlay.KuiSide
import dev.kui.components.overlay.kuiAnchor
import dev.kui.components.optionlist.KuiSearchField
import dev.kui.components.optionlist.KuiSearchList
import dev.kui.components.optionlist.KuiSearchRow
import dev.kui.components.optionlist.KuiSearchRows
import dev.kui.components.optionlist.finishedText
import dev.kui.components.optionlist.withoutEmptyGroups
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.collectIsFocusVisibleAsState

/** Rows shown above the chosen one when the list opens, so that one sees that it goes on. */
private const val RowsAbove = 2

private val MinWidth = 200.dp

private val ListMaxHeight = 320.dp

/** Declares the options of a [KuiCombobox] that match what was typed, from top to bottom. */
class KuiComboboxScope<T> internal constructor() {
    internal val rows = mutableListOf<ComboboxRow<T>>()

    /**
     * An option.
     *
     * @param value passed to the callback when the option is chosen. Each option needs a different one.
     * @param text what the option says, if it is not what `text` of the combobox returns for [value].
     * @param enabled when false, the option is dimmed and cannot be chosen.
     * @param leadingIcon content before the text, usually a [KuiIcon][dev.kui.components.icon.KuiIcon].
     */
    fun item(
        value: T,
        text: String? = null,
        enabled: Boolean = true,
        leadingIcon: (@Composable () -> Unit)? = null,
    ) {
        rows += ComboboxRow.Option(value, text, enabled, leadingIcon)
    }

    /** Heading above a group of options. Not shown while the group has none. */
    fun label(text: String) {
        rows += ComboboxRow.Label(text)
    }

    /** Line between groups of options. Not shown while there is nothing above or below it. */
    fun separator() {
        rows += ComboboxRow.Separator
    }
}

internal sealed interface ComboboxRow<out T> {
    class Option<T>(
        val value: T,
        val text: String?,
        val enabled: Boolean,
        val leadingIcon: (@Composable () -> Unit)?,
    ) : ComboboxRow<T>

    class Label(val text: String) : ComboboxRow<Nothing>

    data object Separator : ComboboxRow<Nothing>
}

/** Whether the list of a [KuiCombobox] is open, what was typed, and how far the list is scrolled. */
@Stable
class KuiComboboxState(open: Boolean = false) {
    internal val input = TextFieldState()

    /** Set it to open or close the list from code. A disabled combobox stays closed. */
    var open: Boolean by mutableStateOf(open)

    /**
     * What to search for. Empty again after the list has closed. Text that an input method is still
     * working on, such as pinyin, is not part of it.
     */
    var query: String
        get() = finished
        set(value) = input.setTextAndPlaceCursorAtEnd(value)

    private val finished by derivedStateOf { input.finishedText }

    /** Where the list is scrolled to, for a scroll bar. `null` while the list is not shown. */
    var listState: LazyListState? by mutableStateOf(null)
        internal set
}

/**
 * Picks one of many options from a list with a search field. Looks like a
 * [dev.kui.components.select.KuiSelect], and like that it fills the available width.
 *
 * [content] declares the options that match the query, so the app decides what matches:
 *
 * ```
 * var country by remember { mutableStateOf<Country?>(null) }
 * KuiCombobox(
 *     value = country,
 *     onValueChange = { country = it },
 *     modifier = Modifier.semantics { contentDescription = "Country" },
 *     text = { it.name },
 *     placeholder = "Choose a country",
 * ) { query ->
 *     countries.filter { it.name.contains(query, ignoreCase = true) }.forEach { item(it) }
 * }
 * ```
 *
 * To search on a server, pass a [state], load the options in a `LaunchedEffect(state.query)`, and
 * set [loading] until they are there.
 *
 * The focus stays in the search field. The arrow keys move through the options, and Enter chooses.
 *
 * A separate label is not linked to the combobox for accessibility services, so name it:
 * `Modifier.semantics { contentDescription = "Country" }`.
 *
 * @param value the chosen option, or `null` for none. Compared with `==`. It does not have to be
 *   among the options.
 * @param onValueChange called with another option when the user chooses one.
 * @param modifier applied to the control.
 * @param text what the control and the options say.
 * @param enabled when false, the combobox is dimmed and cannot be focused or opened.
 * @param isError draws the border in [dev.kui.theme.KuiColors.destructive] and marks the combobox as
 *   invalid for accessibility services.
 * @param errorDescription what accessibility services announce while [isError] is true. It is not
 *   drawn; pass the same localized message you show below the combobox.
 * @param placeholder shown while no option is chosen.
 * @param searchPlaceholder shown in the empty search field, and its name for accessibility services.
 * @param emptyText shown when no option matches.
 * @param loading whether options are being loaded. Shows a spinner, and [loadingText] if there is no option yet.
 * @param loadingText shown instead of [emptyText] while [loading].
 * @param interactionSource pass your own to observe focus and hover.
 * @param state pass your own to know what was typed, to open and close the list from code, or to see
 *   how far it is scrolled.
 * @param listModifier applied to the card with the search field and the options. `Modifier.width`
 *   sets the width. Without it, the card is as wide as the combobox, and at least 200dp.
 * @param listMaxHeight the options scroll when they are higher than this.
 * @param listPadding space between the border of the list and the options.
 * @param optionPadding space in each option around its icon and text.
 * @param content the options for a query. Runs again whenever the query or something else it reads
 *   changes. Only the options that can be seen are composed, so there can be thousands.
 */
@Composable
fun <T : Any> KuiCombobox(
    value: T?,
    onValueChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    text: (T) -> String = { it.toString() },
    enabled: Boolean = true,
    isError: Boolean = false,
    errorDescription: String = "Invalid selection",
    placeholder: String? = null,
    searchPlaceholder: String = "Search",
    emptyText: String = "No results",
    loading: Boolean = false,
    loadingText: String = "Loading",
    interactionSource: MutableInteractionSource? = null,
    state: KuiComboboxState = remember { KuiComboboxState() },
    listModifier: Modifier = Modifier,
    listMaxHeight: Dp = ListMaxHeight,
    listPadding: PaddingValues = KuiMenuPadding,
    optionPadding: PaddingValues = KuiMenuItemPadding,
    content: KuiComboboxScope<T>.(query: String) -> Unit,
) = Combobox(
    chosenText = value?.let(text),
    isChosen = { it == value },
    single = true,
    onChoose = {
        state.open = false
        if (it != value) onValueChange(it)
    },
    modifier, text, enabled, isError, errorDescription, placeholder, searchPlaceholder, emptyText, loading,
    loadingText, interactionSource, state, listModifier, listMaxHeight, listPadding, optionPadding, content,
)

/**
 * Picks any number of options from a list with a search field. The list stays open while options are
 * chosen, and the control shows them all in one line, in the order in which they were chosen.
 *
 * ```
 * var tags by remember { mutableStateOf(emptySet<String>()) }
 * KuiCombobox(values = tags, onValuesChange = { tags = it }) { query ->
 *     allTags.filter { query in it }.forEach { item(it) }
 * }
 * ```
 *
 * All other parameters are the same as for one option.
 *
 * @param values the chosen options. They do not have to be among the options that are shown.
 * @param onValuesChange called with all chosen options when the user adds or removes one.
 */
@Composable
fun <T : Any> KuiCombobox(
    values: Set<T>,
    onValuesChange: (Set<T>) -> Unit,
    modifier: Modifier = Modifier,
    text: (T) -> String = { it.toString() },
    enabled: Boolean = true,
    isError: Boolean = false,
    errorDescription: String = "Invalid selection",
    placeholder: String? = null,
    searchPlaceholder: String = "Search",
    emptyText: String = "No results",
    loading: Boolean = false,
    loadingText: String = "Loading",
    interactionSource: MutableInteractionSource? = null,
    state: KuiComboboxState = remember { KuiComboboxState() },
    listModifier: Modifier = Modifier,
    listMaxHeight: Dp = ListMaxHeight,
    listPadding: PaddingValues = KuiMenuPadding,
    optionPadding: PaddingValues = KuiMenuItemPadding,
    content: KuiComboboxScope<T>.(query: String) -> Unit,
) = Combobox(
    chosenText = values.takeIf { it.isNotEmpty() }?.joinToString(transform = text),
    isChosen = { it in values },
    single = false,
    onChoose = { onValuesChange(if (it in values) values - it else values + it) },
    modifier, text, enabled, isError, errorDescription, placeholder, searchPlaceholder, emptyText, loading,
    loadingText, interactionSource, state, listModifier, listMaxHeight, listPadding, optionPadding, content,
)

@Composable
private fun <T : Any> Combobox(
    chosenText: String?,
    isChosen: (T) -> Boolean,
    single: Boolean,
    onChoose: (T) -> Unit,
    modifier: Modifier,
    text: (T) -> String,
    enabled: Boolean,
    isError: Boolean,
    errorDescription: String,
    placeholder: String?,
    searchPlaceholder: String,
    emptyText: String,
    loading: Boolean,
    loadingText: String,
    interactionSource: MutableInteractionSource?,
    state: KuiComboboxState,
    listModifier: Modifier,
    listMaxHeight: Dp,
    listPadding: PaddingValues,
    optionPadding: PaddingValues,
    content: KuiComboboxScope<T>.(query: String) -> Unit,
) {
    val resolvedSource = interactionSource ?: remember { MutableInteractionSource() }
    val focusVisible by resolvedSource.collectIsFocusVisibleAsState()
    val open = state.open && enabled
    val currentEnabled by rememberUpdatedState(enabled)
    val list = remember(state) { KuiSearchList(state.input) }
    val menu = remember(list) { KuiMenu(list) { state.open = it && currentEnabled } }
    SideEffect { if (!enabled) state.open = false }

    // Enter and Space are a click.
    fun onKey(event: KeyEvent): Boolean {
        val isArrow = event.key == Key.DirectionDown || event.key == Key.DirectionUp
        if (!isArrow || event.isCtrlPressed || event.isMetaPressed || event.isShiftPressed) return false
        if (event.type == KeyEventType.KeyDown) menu.open()
        return true
    }

    Box(
        modifier = modifier
            .semantics {
                val shown = chosenText ?: placeholder.orEmpty()
                this.text = AnnotatedString(shown)
                stateDescription = shown
                if (isError) error(errorDescription)
                if (enabled) {
                    if (open) collapse { menu.close(); true } else expand { menu.open(); true }
                }
            }
            .kuiAnchor(menu.anchor)
            .onPreviewKeyEvent { enabled && !open && onKey(it) }
            .clickable(
                interactionSource = resolvedSource,
                indication = null,
                enabled = enabled,
                role = Role.DropdownList,
                onClick = menu::open,
            ),
    ) {
        KuiTextFieldFrame(
            isEmpty = chosenText == null,
            singleLine = true,
            enabled = enabled,
            isError = isError,
            focused = focusVisible,
            placeholder = null,
            leadingIcon = null,
            trailingIcon = { Chevrons() },
        ) {
            BasicText(
                text = chosenText ?: placeholder.orEmpty(),
                // The control itself says it.
                modifier = Modifier.clearAndSetSemantics {},
                style = kuiTextFieldTextStyle().let {
                    if (chosenText == null) it.copy(color = LocalKuiColors.current.mutedForeground) else it
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    KuiFloatingLayer(open = open, onClose = menu::close, modifier = Modifier.kuiMenuMouse(menu)) { progress ->
        val scope = rememberCoroutineScope()
        DisposableEffect(menu) {
            menu.attach(scope)
            onDispose {
                menu.reset()
                state.input.clearText()
            }
        }
        var start: KuiSearchRow.Option? = null
        val rows = KuiComboboxScope<T>().apply { content(state.query) }.rows.map { row ->
            when (row) {
                is ComboboxRow.Label -> KuiSearchRow.Label(row.text)
                ComboboxRow.Separator -> KuiSearchRow.Separator
                is ComboboxRow.Option -> {
                    val checked = isChosen(row.value)
                    val option = KuiSearchRow.Option(
                        key = row.value,
                        text = row.text ?: text(row.value),
                        enabled = row.enabled,
                        leadingIcon = row.leadingIcon,
                        trailing = { Box(Modifier.size(16.dp)) { if (checked) KuiMenuCheck() } },
                        semantics = {
                            if (single) {
                                selected = checked
                            } else {
                                role = Role.Checkbox
                                toggleableState = ToggleableState(checked)
                            }
                        },
                        onSelect = { onChoose(row.value) },
                    )
                    if (single && checked && start == null) start = option
                    option
                }
            }
        }.withoutEmptyGroups()

        CompositionLocalProvider(LocalKuiMenuPaddings provides KuiMenuPaddings(listPadding, optionPadding)) {
            KuiAnchored(menu.anchor, KuiSide.Bottom, KuiAlign.Start, progress) {
                Card(menu, list, state, rows, start, searchPlaceholder, loading, if (loading) loadingText else emptyText, listModifier, listMaxHeight, listPadding)
            }
        }
    }
}

@Composable
private fun Card(
    menu: KuiMenu,
    list: KuiSearchList,
    state: KuiComboboxState,
    rows: List<KuiSearchRow>,
    start: KuiSearchRow.Option?,
    searchPlaceholder: String,
    loading: Boolean,
    status: String,
    modifier: Modifier,
    maxHeight: Dp,
    padding: PaddingValues,
) {
    val focus = remember { FocusRequester() }
    val listState = rememberLazyListState((rows.indexOfFirst { it === start } - RowsAbove).coerceAtLeast(0))
    DisposableEffect(state, listState) {
        state.listState = listState
        onDispose { state.listState = null }
    }
    LaunchedEffect(focus) { focus.requestFocus() }
    val control = with(LocalDensity.current) { (menu.anchor.coordinates?.size?.width ?: 0).toDp() }
    KuiFloatingCard(
        onDismiss = menu::close,
        modifier = modifier
            .width(maxOf(control, MinWidth))
            .kuiAnchor(list.card)
            .semantics { collectionInfo = CollectionInfo(list.entries.size, 1) },
    ) {
        Column {
            KuiSearchField(list, searchPlaceholder, loading, Modifier.focusRequester(focus))
            Box(Modifier.fillMaxWidth().height(1.dp).background(LocalKuiColors.current.border))
            KuiSearchRows(
                list = list,
                rows = rows,
                start = start,
                state = listState,
                status = status,
                padding = padding,
                modifier = Modifier.keepsHeightAbove(menu).heightIn(max = maxHeight),
            )
        }
    }
}

/**
 * When the card is above the control, it does not get lower while someone types. The search field is
 * at its top and would move down with every option that goes.
 */
@Composable
private fun Modifier.keepsHeightAbove(menu: KuiMenu): Modifier {
    val highest = remember { intArrayOf(0) }
    return layout { measurable, constraints ->
        val card = menu.list.card.boundsIn(menu.layer)
        val control = menu.anchor.boundsIn(menu.layer)
        val isAbove = card != null && control != null && card.top < control.top
        val least = if (isAbove) highest[0].coerceIn(constraints.minHeight, constraints.maxHeight) else constraints.minHeight
        val content = measurable.measure(constraints.copy(minHeight = least))
        highest[0] = maxOf(highest[0], content.height)
        layout(content.width, content.height) { content.place(0, 0) }
    }
}

@Composable
private fun Chevrons() {
    val color = LocalKuiColors.current.mutedForeground
    Canvas(Modifier.size(16.dp)) {
        val path = Path().apply {
            moveTo(5.dp.toPx(), 6.dp.toPx())
            lineTo(8.dp.toPx(), 3.dp.toPx())
            lineTo(11.dp.toPx(), 6.dp.toPx())
            moveTo(5.dp.toPx(), 10.dp.toPx())
            lineTo(8.dp.toPx(), 13.dp.toPx())
            lineTo(11.dp.toPx(), 10.dp.toPx())
        }
        drawPath(path, color, style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
