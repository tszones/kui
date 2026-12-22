package dev.kui.showcase.mobile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import dev.kui.theme.KuiAppearance

/**
 * Theme choice and navigation. The app has two levels, so the back stack is the home screen plus
 * at most one [Destination].
 */
@Stable
class ShowcaseState internal constructor(
    initialAppearance: KuiAppearance,
    private val onAppearanceChange: (KuiAppearance) -> Unit,
    private val openSlug: MutableState<String?>,
) {
    var appearance by mutableStateOf(initialAppearance)
        private set

    /** The open page, or null on the home screen. */
    internal val current: Destination?
        get() = openSlug.value?.let { slug -> Destinations.find { it.slug == slug } }

    val canGoBack: Boolean
        get() = openSlug.value != null

    fun back() {
        openSlug.value = null
    }

    fun changeAppearance(value: KuiAppearance) {
        appearance = value
        onAppearanceChange(value)
    }

    internal fun open(destination: Destination) {
        openSlug.value = destination.slug
    }
}

/**
 * @param onAppearanceChange called when the user picks a theme, so that the host can store it.
 */
@Composable
fun rememberShowcaseState(
    initialAppearance: KuiAppearance = KuiAppearance.System,
    onAppearanceChange: (KuiAppearance) -> Unit = {},
): ShowcaseState {
    val openSlug = rememberSaveable { mutableStateOf<String?>(null) }
    return remember { ShowcaseState(initialAppearance, onAppearanceChange, openSlug) }
}
