package dev.kui.showcase.mobile.screens

import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Search
import dev.kui.components.icon.X
import dev.kui.components.input.KuiInput
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemChevron
import dev.kui.components.item.KuiItemGroup
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.text.KuiText
import dev.kui.showcase.mobile.Components
import dev.kui.showcase.mobile.Destination
import dev.kui.showcase.mobile.FieldAction
import dev.kui.showcase.mobile.RegistryScreens
import dev.kui.showcase.mobile.Screens
import dev.kui.showcase.mobile.ScrollingPage
import dev.kui.showcase.mobile.SectionTitle
import dev.kui.showcase.mobile.ShowcaseState
import dev.kui.showcase.mobile.named
import dev.kui.theme.LocalKuiColors

@Composable
internal fun HomeScreen(state: ShowcaseState) {
    var query by rememberSaveable { mutableStateOf("") }
    val scroll = rememberScrollState()
    val focusManager = LocalFocusManager.current

    // Dragging the list puts the keyboard away.
    val dragged by scroll.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(dragged) { if (dragged) focusManager.clearFocus() }

    fun <T : Destination> List<T>.matching() = filter { query.trim().lowercase() in it.name.lowercase() }
    val components = Components.matching()
    val screens = Screens.matching()
    val registryScreens = RegistryScreens.matching()

    ScrollingPage("Kui", state, onBack = null, scroll = scroll) {
        KuiInput(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.named("Search"),
            placeholder = "Search",
            leadingIcon = { KuiIcon(KuiIcons.Search, contentDescription = null) },
            trailingIcon = if (query.isEmpty()) null else {
                { FieldAction("Clear search", KuiIcons.X) { query = "" } }
            },
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
            onKeyboardAction = { focusManager.clearFocus() },
        )
        Spacer(Modifier.height(16.dp))
        if (components.isNotEmpty()) {
            KuiItemGroup { components.forEach { LinkItem(it) { state.open(it) } } }
        }
        if (screens.isNotEmpty()) {
            SectionTitle("Screens")
            KuiItemGroup { screens.forEach { LinkItem(it) { state.open(it) } } }
        }
        if (registryScreens.isNotEmpty()) {
            SectionTitle("Screens to add to your app")
            KuiItemGroup { registryScreens.forEach { LinkItem(it) { state.open(it) } } }
        }
        if (components.isEmpty() && screens.isEmpty() && registryScreens.isEmpty()) {
            KuiText(
                text = "No results for “${query.trim()}”",
                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                color = LocalKuiColors.current.mutedForeground,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LinkItem(destination: Destination, onClick: () -> Unit) {
    KuiItem(onClick, trailing = { KuiItemChevron() }) { KuiItemTitle(destination.name) }
}
