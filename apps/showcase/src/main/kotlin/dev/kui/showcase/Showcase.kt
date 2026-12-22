package dev.kui.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isBackPressed
import androidx.compose.ui.input.pointer.isForwardPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.icon.ArrowLeft
import dev.kui.components.icon.ArrowRight
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Moon
import dev.kui.components.icon.PanelLeft
import dev.kui.components.icon.SlidersHorizontal
import dev.kui.components.icon.Sun
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.overlay.KuiSide
import dev.kui.components.scrollarea.KuiScrollArea
import dev.kui.components.separator.KuiSeparator
import dev.kui.components.separator.KuiSeparatorOrientation
import dev.kui.components.sheet.KuiSheet
import dev.kui.components.sheet.KuiSheetSide
import dev.kui.components.tooltip.KuiTooltip
import dev.kui.components.window.KuiTitleBar
import dev.kui.components.window.KuiTitleBarText
import dev.kui.theme.LocalKuiColors

private val SidebarWidth = 240.dp
private val PanelWidth = 288.dp

/** The window: a sidebar that reaches its top edge, the page, and the theme panel. */
@Composable
internal fun Showcase(app: ShowcaseState) {
    val colors = LocalKuiColors.current
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.background).backAndForwardButtons(app.pages)) {
        // Larger text needs more room for the same words.
        val scale = (app.theme.textSize / 100f).coerceIn(1f, 1.4f)
        val sidebarWidth = SidebarWidth * scale
        val panelWidth = PanelWidth * scale
        val wide = maxWidth >= sidebarWidth + 520.dp
        val sidebar = wide && !app.sidebarHidden
        val panelFits = maxWidth - (if (sidebar) sidebarWidth else 0.dp) >= panelWidth + 520.dp
        SideEffect {
            app.wide = wide
            app.panelFits = panelFits
            app.dark = colors.background.luminance() < 0.5f
            if (wide) app.sidebarOpen = false
        }

        Row(Modifier.fillMaxSize()) {
            if (sidebar) {
                Sidebar(app, Modifier.width(sidebarWidth).fillMaxHeight(), titleBar = true)
                KuiSeparator(orientation = KuiSeparatorOrientation.Vertical)
            }
            Column(Modifier.weight(1f)) {
                TitleBar(app)
                Row(Modifier.weight(1f)) {
                    PageContent(app, Modifier.weight(1f))
                    if (app.themeOpen && panelFits) {
                        KuiSeparator(orientation = KuiSeparatorOrientation.Vertical)
                        ThemePanel(app, Modifier.width(panelWidth).fillMaxHeight(), inSheet = false)
                    }
                }
            }
        }
        // On a Mac, the buttons of the window are in front of the sheet that is on the left.
        val belowButtons = if (isMac) Modifier.padding(top = 16.dp) else Modifier
        val leftToRight = LocalLayoutDirection.current == LayoutDirection.Ltr
        KuiSheet(open = app.sidebarOpen && !wide, onDismissRequest = { app.sidebarOpen = false }, side = KuiSheetSide.Start) {
            Sidebar(app, (if (leftToRight) belowButtons else Modifier).fillMaxSize(), titleBar = false)
        }
        KuiSheet(open = app.themeOpen && !panelFits, onDismissRequest = { app.themeOpen = false }, side = KuiSheetSide.End) {
            ThemePanel(app, (if (leftToRight) Modifier else belowButtons).fillMaxSize(), inSheet = true)
        }
        Dialogs(app)
    }
}

@Composable
private fun TitleBar(app: ShowcaseState) {
    val pages = app.pages
    KuiTitleBar(
        leading = {
            BarButton(KuiIcons.PanelLeft, "Sidebar", Shortcut.Sidebar, onClick = app::toggleSidebar)
            BarButton(KuiIcons.ArrowLeft, "Back", Shortcut.Back, pages.canGoBack, pages::back)
            BarButton(KuiIcons.ArrowRight, "Forward", Shortcut.Forward, pages.canGoForward, pages::forward)
        },
        trailing = {
            val dark = LocalKuiColors.current.background.luminance() < 0.5f
            BarButton(
                icon = if (dark) KuiIcons.Sun else KuiIcons.Moon,
                name = if (dark) "Switch to light" else "Switch to dark",
                shortcut = Shortcut.Appearance,
                onClick = app::toggleAppearance,
            )
            BarButton(KuiIcons.SlidersHorizontal, "Theme", Shortcut.Theme) { app.themeOpen = !app.themeOpen }
        },
    ) {
        KuiTitleBarText(pages.current.title, Modifier.padding(horizontal = 4.dp))
    }
}

@Composable
private fun BarButton(icon: ImageVector, name: String, shortcut: Shortcut, enabled: Boolean = true, onClick: () -> Unit) {
    KuiTooltip("$name (${shortcut.keys})", side = KuiSide.Bottom) {
        KuiIconButton(name, onClick, variant = KuiIconButtonVariant.Ghost, enabled = enabled) {
            KuiIcon(icon, contentDescription = null)
        }
    }
}

@Composable
private fun PageContent(app: ShowcaseState, modifier: Modifier) {
    // Going back shows a page as it was left.
    val saved = rememberSaveableStateHolder()
    val page = app.pages.current
    Box(modifier.fillMaxHeight()) {
        saved.SaveableStateProvider(page.slug) {
            when (page) {
                Home -> HomePage(app)
                is ComponentPage -> ComponentContent(page)
                is ScreenPage -> ScreenContent(page)
            }
        }
    }
}

/** A column in the middle of the window, which scrolls anywhere the pointer is. */
@Composable
internal fun ScrollingPage(maxWidth: Dp, content: @Composable () -> Unit) {
    val scroll = rememberScrollState()
    KuiScrollArea(Modifier.fillMaxSize(), scroll) {
        BoxWithConstraints(Modifier.fillMaxWidth(), Alignment.TopCenter) {
            val side = if (this.maxWidth < 640.dp) 20.dp else 40.dp
            Column(
                modifier = Modifier.widthIn(max = maxWidth + side * 2).fillMaxWidth().padding(horizontal = side, vertical = 36.dp),
                verticalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                content()
            }
        }
    }
}

/** The two extra buttons of many mice. */
private fun Modifier.backAndForwardButtons(pages: Navigator) = pointerInput(pages) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type != PointerEventType.Press) continue
            if (event.buttons.isBackPressed) pages.back()
            if (event.buttons.isForwardPressed) pages.forward()
        }
    }
}
