package dev.kui.showcase.mobile.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonSize
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.showcase.mobile.ComponentPage
import dev.kui.showcase.mobile.Icon
import dev.kui.showcase.mobile.Icons
import dev.kui.showcase.mobile.MaxContentWidth
import dev.kui.showcase.mobile.Page
import dev.kui.showcase.mobile.ScrollFieldsClearOfKeyboard
import dev.kui.showcase.mobile.ShowcaseState
import kotlinx.coroutines.launch

/** One example at a time, centered. Swipe or use the arrows to change it. */
@Composable
internal fun ComponentScreen(page: ComponentPage, state: ShowcaseState) {
    val pager = rememberPagerState { page.examples.size }
    val scope = rememberCoroutineScope()
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Page(page.name, state, onBack = state::back, divider = false) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f).semantics {
                    stateDescription = "Example ${pager.currentPage + 1} of ${page.examples.size}"
                },
            ) { index ->
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    ScrollFieldsClearOfKeyboard {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .heightIn(min = maxHeight),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Column(
                                modifier = Modifier.widthIn(max = MaxContentWidth).padding(horizontal = 24.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                page.examples[index]()
                            }
                        }
                    }
                }
            }
            // The keyboard leaves little room, so the field being edited gets all of it.
            if (page.examples.size > 1 && !keyboardOpen) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                ) {
                    fun show(index: Int) = scope.launch { pager.animateScrollToPage(index) }
                    KuiIconButton(
                        contentDescription = "Previous example",
                        onClick = { show(pager.currentPage - 1) },
                        variant = KuiIconButtonVariant.Outline,
                        size = KuiIconButtonSize.Large,
                        enabled = pager.currentPage > 0,
                    ) { Icon(Icons.ChevronLeft) }
                    KuiIconButton(
                        contentDescription = "Next example",
                        onClick = { show(pager.currentPage + 1) },
                        variant = KuiIconButtonVariant.Outline,
                        size = KuiIconButtonSize.Large,
                        enabled = pager.currentPage < page.examples.lastIndex,
                    ) { Icon(Icons.ChevronRight) }
                }
            }
        }
    }
}
