package dev.kui.components.scaffold

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kui.components.sidebar.KuiSidebar
import dev.kui.components.sidebar.KuiSidebarGroup
import dev.kui.components.sidebar.KuiSidebarItem
import dev.kui.components.sidebar.KuiSidebarSheet
import dev.kui.components.tabbar.KuiTabBar
import dev.kui.components.tabbar.KuiTabBarItem
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion
import kotlin.math.roundToInt

/** How a [KuiScaffold] shows its navigation, depending on its width. */
enum class KuiScaffoldLayout {
    /** A tab bar at the bottom. Phones, and small desktop windows. */
    Narrow,

    /** A sidebar with icons only. Small tablets, phones in landscape, and medium windows. */
    Medium,

    /** A sidebar with labels. Large tablets and desktop windows. */
    Wide,
}

/**
 * The layout of the [KuiScaffold] around this place. Read it to adapt a page, for example to show
 * a list and its details side by side unless the layout is [KuiScaffoldLayout.Narrow].
 */
val LocalKuiScaffoldLayout = compositionLocalOf { KuiScaffoldLayout.Narrow }

/**
 * Widths at which a [KuiScaffold] changes its layout.
 *
 * The defaults give a phone in landscape and a tablet in portrait the narrow sidebar, because a
 * full one would take too much of their width. For one layout at every width, use 0dp and
 * [Dp.Infinity].
 *
 * @property medium from this width on, the tab bar becomes a narrow sidebar.
 * @property wide from this width on, the sidebar shows labels.
 */
@Immutable
data class KuiScaffoldBreakpoints(
    val medium: Dp = 600.dp,
    val wide: Dp = 1024.dp,
) {
    /** The layout for a scaffold of this [width]. */
    fun layoutFor(width: Dp): KuiScaffoldLayout = when {
        width >= wide -> KuiScaffoldLayout.Wide
        width >= medium -> KuiScaffoldLayout.Medium
        else -> KuiScaffoldLayout.Narrow
    }

    companion object {
        val Default: KuiScaffoldBreakpoints = KuiScaffoldBreakpoints()
    }
}

/**
 * Frame of an app. One list of pages becomes a tab bar in a narrow window, a sidebar with icons in
 * a medium one, and a sidebar with labels in a wide one.
 *
 * ```
 * var page by rememberSaveable { mutableStateOf(Page.Inbox) }
 * val list = rememberLazyListState()
 * KuiScaffold(
 *     navigation = Page.entries.map {
 *         KuiNavigationItem(it.title, selected = it == page, onClick = { page = it }) { Icon(it.icon) }
 *     },
 *     topBar = {
 *         KuiTopBar(scrolled = list.canScrollBackward) { KuiTopBarTitle(page.title) }
 *     },
 * ) { padding ->
 *     LazyColumn(state = list, contentPadding = padding) { ... }
 * }
 * ```
 *
 * It does not switch pages itself. [content] stays in place while the layout changes, so that a
 * page keeps its state and scroll position when a window is resized or a phone is rotated.
 *
 * In an app where each page has its own top bar, use one scaffold with the [navigation] around the
 * pages, and one without it in every page. The inner one knows which insets are already handled.
 *
 * [content] is laid out between the bars, not behind them, and above the software keyboard, so that
 * a focused text field in a scrolling page moves into view. What is left are the insets that no
 * bar covers, such as the gesture bar below a page without a tab bar. They are in the
 * [PaddingValues]: pass them as `contentPadding` to let a list scroll behind the gesture bar. With
 * `Modifier.padding`, add `Modifier.consumeWindowInsets` with the same values when something inside
 * keeps clear of the system bars by itself, such as another tab bar.
 *
 * @param modifier applied to the frame, which fills the available size.
 * @param navigation the main pages, three to five if there is a tab bar. Empty draws no navigation.
 * @param topBar usually a [KuiTopBar][dev.kui.components.topbar.KuiTopBar]. It is next to the
 *   sidebar, not above it.
 * @param showTabBar whether the tab bar is shown in a narrow window. Set it to `false` on a detail
 *   page, or to open the navigation with [sidebarOpen] instead.
 * @param sidebarOpen whether the sidebar is slid in over the page. For a button in the top bar of a
 *   narrow or medium window, where the sidebar with labels has no space of its own. A wide window
 *   ignores it.
 * @param onSidebarDismissRequest called when the slid-in sidebar should close: after a click on one
 *   of the [navigation] pages, on the scrim, on Escape or back, and when the window becomes wide.
 *   Set [sidebarOpen] to `false` here.
 * @param sidebarCollapsed whether a wide window shows icons only as well. See
 *   [KuiSidebarToggle][dev.kui.components.sidebar.KuiSidebarToggle].
 * @param sidebarWidth width of the sidebar while it shows labels, without insets.
 * @param onSidebarWidthChange lets people drag the edge of the sidebar in a wide window. Called with
 *   the new width. Set [sidebarWidth] to it.
 * @param sidebarTitle name of the slid-in sidebar for accessibility services, in the language of the
 *   app. It is not visible.
 * @param sidebarHeader shown at the top of the sidebar.
 * @param sidebarFooter shown at the bottom of the sidebar, usually the signed-in user.
 * @param sidebarContent more groups below the [navigation], in the sidebar only. A click on one of
 *   their items does not close a slid-in sidebar by itself.
 * @param breakpoints widths at which the layout changes.
 * @param content the page.
 */
@Composable
fun KuiScaffold(
    modifier: Modifier = Modifier,
    navigation: List<KuiNavigationItem> = emptyList(),
    topBar: (@Composable () -> Unit)? = null,
    showTabBar: Boolean = true,
    sidebarOpen: Boolean = false,
    onSidebarDismissRequest: () -> Unit = {},
    sidebarCollapsed: Boolean = false,
    sidebarWidth: Dp = 256.dp,
    onSidebarWidthChange: ((Dp) -> Unit)? = null,
    sidebarTitle: String = "Navigation",
    sidebarHeader: (@Composable () -> Unit)? = null,
    sidebarFooter: (@Composable () -> Unit)? = null,
    sidebarContent: (@Composable () -> Unit)? = null,
    breakpoints: KuiScaffoldBreakpoints = KuiScaffoldBreakpoints.Default,
    content: @Composable (PaddingValues) -> Unit,
) {
    val outerLayout = LocalKuiScaffoldLayout.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(LocalKuiColors.current.background)
            .clipToBounds(),
    ) {
        // A page inside another scaffold follows that one, which knows the width of the window.
        val layout = if (navigation.isEmpty()) outerLayout else breakpoints.layoutFor(maxWidth)
        CompositionLocalProvider(LocalKuiScaffoldLayout provides layout) {
            Frame(
                sidebarShown = navigation.isNotEmpty() && layout != KuiScaffoldLayout.Narrow,
                tabBarShown = navigation.isNotEmpty() && layout == KuiScaffoldLayout.Narrow && showTabBar,
                sidebar = {
                    KuiSidebar(
                        collapsed = layout != KuiScaffoldLayout.Wide || sidebarCollapsed,
                        width = sidebarWidth,
                        onWidthChange = onSidebarWidthChange,
                        header = sidebarHeader,
                        footer = sidebarFooter,
                    ) {
                        SidebarPages(navigation)
                        sidebarContent?.invoke()
                    }
                },
                tabBar = {
                    KuiTabBar {
                        navigation.forEach { item ->
                            KuiTabBarItem(
                                selected = item.selected,
                                onClick = item.onClick,
                                label = item.label,
                                enabled = item.enabled,
                                badge = item.badge,
                                icon = item.icon,
                            )
                        }
                    }
                },
                topBar = topBar,
                content = content,
            )
            if (navigation.isNotEmpty()) {
                val wide = layout == KuiScaffoldLayout.Wide
                val currentOnDismiss by rememberUpdatedState(onSidebarDismissRequest)
                // Otherwise it would slide in again when the window becomes narrow.
                LaunchedEffect(wide, sidebarOpen) { if (wide && sidebarOpen) currentOnDismiss() }
                KuiSidebarSheet(
                    open = sidebarOpen && !wide,
                    onDismissRequest = onSidebarDismissRequest,
                    title = sidebarTitle,
                ) {
                    KuiSidebar(width = sidebarWidth, header = sidebarHeader, footer = sidebarFooter) {
                        SidebarPages(navigation, afterClick = onSidebarDismissRequest)
                        sidebarContent?.invoke()
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarPages(navigation: List<KuiNavigationItem>, afterClick: () -> Unit = {}) {
    KuiSidebarGroup {
        navigation.forEach { item ->
            KuiSidebarItem(
                selected = item.selected,
                onClick = {
                    item.onClick()
                    afterClick()
                },
                label = item.label,
                enabled = item.enabled,
                badge = item.badge,
                icon = item.icon,
            )
        }
    }
}

/**
 * Insets that are known during layout. Bars count as insets for what is next to them: something
 * that ends above a tab bar does not need space for the gesture bar as well.
 */
private class CoveredInsets : WindowInsets {
    var start by mutableIntStateOf(0)
    var top by mutableIntStateOf(0)
    var bottom by mutableIntStateOf(0)

    override fun getLeft(density: Density, layoutDirection: LayoutDirection) =
        if (layoutDirection == LayoutDirection.Ltr) start else 0

    override fun getTop(density: Density) = top

    override fun getRight(density: Density, layoutDirection: LayoutDirection) =
        if (layoutDirection == LayoutDirection.Rtl) start else 0

    override fun getBottom(density: Density) = bottom
}

/** What parents have handled, as reported by [onConsumedWindowInsetsChanged]. */
private class ConsumedInsets {
    var value: WindowInsets by mutableStateOf(WindowInsets(0, 0, 0, 0))
}

/** 0 while hidden, 1 while shown. Starts without an animation. */
@Composable
private fun animateShown(shown: Boolean): State<Float> = animateFloatAsState(
    targetValue = if (shown) 1f else 0f,
    animationSpec = tween(LocalKuiMotion.current.baseMillis),
    label = "kui-scaffold",
)

@Composable
private fun Frame(
    sidebarShown: Boolean,
    tabBarShown: Boolean,
    sidebar: @Composable () -> Unit,
    tabBar: @Composable () -> Unit,
    topBar: (@Composable () -> Unit)?,
    content: @Composable (PaddingValues) -> Unit,
) {
    val sidebarFraction = animateShown(sidebarShown)
    val tabBarFraction = animateShown(tabBarShown)
    // Until a bar is out of the window, it is still drawn.
    val currentSidebarShown by rememberUpdatedState(sidebarShown)
    val currentTabBarShown by rememberUpdatedState(tabBarShown)
    val drawSidebar by remember { derivedStateOf { currentSidebarShown || sidebarFraction.value > 0f } }
    val drawTabBar by remember { derivedStateOf { currentTabBarShown || tabBarFraction.value > 0f } }

    val ime = WindowInsets.ime
    val consumed = remember { ConsumedInsets() }
    val covered = remember { CoveredInsets() }

    Layout(
        contents = listOf(
            { if (drawSidebar) Box { sidebar() } },
            { Page(topBar, Modifier.consumeWindowInsets(covered), content) },
            { if (drawTabBar) Box { tabBar() } },
        ),
        modifier = Modifier.fillMaxSize().onConsumedWindowInsetsChanged { consumed.value = it },
    ) { (sidebarSlot, pageSlot, tabBarSlot), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val loose = Constraints(maxWidth = width, maxHeight = height)

        val side = sidebarSlot.firstOrNull()?.measure(loose)
        val bottom = tabBarSlot.firstOrNull()?.measure(loose)
        val start = ((side?.width ?: 0) * sidebarFraction.value).roundToInt()
        val tabBarHeight = ((bottom?.height ?: 0) * tabBarFraction.value).roundToInt()
        // The keyboard covers the tab bar, so that only the taller one counts.
        val keyboard = ime.getBottom(this) - consumed.value.getBottom(this)
        val end = maxOf(tabBarHeight, keyboard).coerceIn(0, height)

        covered.start = start
        covered.bottom = consumed.value.getBottom(this) + end
        val page = pageSlot.first().measure(
            Constraints.fixed((width - start).coerceAtLeast(0), height - end),
        )
        layout(width, height) {
            side?.placeRelative(start - side.width, 0)
            page.placeRelative(start, 0)
            bottom?.placeRelative(0, height - tabBarHeight)
        }
    }
}

/** The top bar and the content below it. */
@Composable
private fun Page(
    topBar: (@Composable () -> Unit)?,
    modifier: Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    val consumed = remember { ConsumedInsets() }
    val covered = remember { CoveredInsets() }
    val padding = WindowInsets.safeDrawing.exclude(remember { LazyInsets { consumed.value } }).asPaddingValues()

    Layout(
        contents = listOf(
            { if (topBar != null) Box { topBar() } },
            {
                Box(
                    modifier = Modifier
                        .consumeWindowInsets(covered)
                        .onConsumedWindowInsetsChanged { consumed.value = it },
                    propagateMinConstraints = true,
                ) {
                    content(padding)
                }
            },
        ),
        modifier = modifier,
    ) { (topBarSlot, contentSlot), constraints ->
        val bar = topBarSlot.firstOrNull()?.measure(constraints.copy(minHeight = 0))
        val top = bar?.height ?: 0
        covered.top = top
        val body = contentSlot.first().measure(
            Constraints.fixed(constraints.maxWidth, (constraints.maxHeight - top).coerceAtLeast(0)),
        )
        layout(constraints.maxWidth, constraints.maxHeight) {
            // First, because the Tab key follows this order, but above content that draws outside of
            // its bounds.
            bar?.placeRelative(0, 0, zIndex = 1f)
            body.placeRelative(0, top)
        }
    }
}

/** Reads [insets] during layout, so that a change does not compose the page again. */
private class LazyInsets(private val insets: () -> WindowInsets) : WindowInsets {
    override fun getLeft(density: Density, layoutDirection: LayoutDirection) = insets().getLeft(density, layoutDirection)
    override fun getTop(density: Density) = insets().getTop(density)
    override fun getRight(density: Density, layoutDirection: LayoutDirection) = insets().getRight(density, layoutDirection)
    override fun getBottom(density: Density) = insets().getBottom(density)
}
