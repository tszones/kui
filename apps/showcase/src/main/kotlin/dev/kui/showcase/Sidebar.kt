package dev.kui.showcase

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Search
import dev.kui.components.input.KuiInput
import dev.kui.components.scrollarea.KuiScrollArea
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.window.KuiTitleBar
import dev.kui.components.window.KuiTitleBarText
import dev.kui.theme.LocalKuiColors

/** The search field and the list of pages. With a [titleBar] it is part of the window, otherwise it is in a sheet. */
@Composable
internal fun Sidebar(app: ShowcaseState, modifier: Modifier, titleBar: Boolean) {
    val colors = LocalKuiColors.current
    val focus = LocalFocusManager.current
    val field = remember { FocusRequester() }
    val query = rememberTextFieldState()
    val results = remember(query.text) { (Components + Screens).search(query.text.toString()) }

    fun open(page: Page) {
        app.pages.open(page)
        app.sidebarOpen = false
    }
    // Not for the searches from before the sidebar was there, unless one of them has just opened it.
    val before = remember { if (titleBar) app.searches - 1 else -1 }
    LaunchedEffect(app.searches) {
        if (app.searches > maxOf(before, 0)) {
            field.requestFocus()
            // The next search replaces the one from before.
            query.edit { selectAll() }
        }
    }

    val background = colors.muted.copy(alpha = 0.5f).compositeOver(colors.background)
    // A sheet has its own.
    val side = if (titleBar) 12.dp else 0.dp
    Column(if (titleBar) modifier.background(background) else modifier) {
        if (titleBar) {
            CompositionLocalProvider(LocalKuiColors provides colors.copy(background = background)) {
                KuiTitleBar(windowControls = false, showDivider = false) { KuiTitleBarText("Kui", Modifier.padding(start = 8.dp)) }
            }
        }
        KuiInput(
            state = query,
            modifier = Modifier
                .padding(start = side, end = side, top = if (titleBar) 4.dp else 0.dp, bottom = 8.dp)
                .fillMaxWidth()
                .focusRequester(field)
                .semantics { contentDescription = "Search" }
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionDown -> focus.moveFocus(FocusDirection.Down)
                        Key.Escape -> {
                            if (query.text.isEmpty()) return@onPreviewKeyEvent false
                            query.clearText()
                            true
                        }
                        else -> false
                    }
                },
            placeholder = "Search",
            leadingIcon = { KuiIcon(KuiIcons.Search, contentDescription = null) },
            onKeyboardAction = { results.firstOrNull()?.let(::open) },
        )
        KuiScrollArea(Modifier.weight(1f).focusGroup().onKeyEvent { it.type == KeyEventType.KeyDown && focus.moveInList(it.key) }) {
            // The scrollbar is over the last 12dp.
            Column(Modifier.padding(start = side, end = 12.dp, bottom = 12.dp), Arrangement.spacedBy(16.dp)) {
                if (query.text.isBlank()) Pages { PageRow(Home, app, ::open) }
                if (results.isEmpty()) {
                    KuiText("No results", Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = colors.mutedForeground)
                }
                // The group with the best result comes first, so that it is the one at the top, which Enter opens.
                results.groupBy { it is ScreenPage }.forEach { (screens, pages) ->
                    Pages(if (screens) "Screens" else "Components") { pages.forEach { PageRow(it, app, ::open) } }
                }
            }
        }
    }
}

@Composable
private fun Pages(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(2.dp)) {
        if (title != null) {
            KuiText(
                text = title,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp).semantics { heading() },
                variant = KuiTextVariant.Caption,
                color = LocalKuiColors.current.mutedForeground,
            )
        }
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageRow(page: Page, app: ShowcaseState, onOpen: (Page) -> Unit) {
    val current = page == app.pages.current
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(current) { if (current) view.bringIntoView() }
    KuiButton(
        onClick = { onOpen(page) },
        modifier = Modifier.fillMaxWidth().bringIntoViewRequester(view).semantics { selected = current },
        variant = if (current) KuiButtonVariant.Secondary else KuiButtonVariant.Ghost,
        size = KuiButtonSize.Small,
    ) {
        KuiButtonText(page.title, Modifier.fillMaxWidth())
    }
}

private fun FocusManager.moveInList(key: Key): Boolean = when (key) {
    Key.DirectionDown -> moveFocus(FocusDirection.Down)
    Key.DirectionUp -> moveFocus(FocusDirection.Up)
    else -> false
}
