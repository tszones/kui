package dev.kui.showcase

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.kui.theme.KuiAppearance

internal const val Site = "https://kui.tszones.com"
internal const val Repository = "https://github.com/tszones/kui"

internal enum class Dialog { About, Shortcuts }

/** What the window shows besides the page itself. */
internal class ShowcaseState(private val settings: SettingsFile) {
    val pages = Navigator()
    val theme: ThemeChoice get() = settings.theme

    var themeOpen by mutableStateOf(false)
    var dialog by mutableStateOf<Dialog?>(null)

    /** Whether there is room for the sidebar next to the page. The window sets it. */
    var wide by mutableStateOf(true)

    /** Whether the theme panel is next to the page. Otherwise it is over it. The window sets it. */
    var panelFits by mutableStateOf(true)

    /** In a wide window. */
    var sidebarHidden by mutableStateOf(false)
        private set

    /** Over the page, in a narrow window. */
    var sidebarOpen by mutableStateOf(false)

    /** Grows with every call of [startSearch]. The search field takes the focus then. */
    var searches by mutableIntStateOf(0)
        private set

    /** Whether the colors are dark now. The window sets it, because only it knows the theme of the system. */
    var dark = false

    fun changeTheme(value: ThemeChoice) = settings.changeTheme(value)

    fun toggleAppearance() = changeTheme(theme.copy(appearance = if (dark) KuiAppearance.Light else KuiAppearance.Dark))

    fun toggleSidebar() {
        if (wide) sidebarHidden = !sidebarHidden else sidebarOpen = !sidebarOpen
    }

    fun startSearch() {
        // They are over the search field.
        dialog = null
        if (!panelFits) themeOpen = false
        if (wide) sidebarHidden = false else sidebarOpen = true
        searches += 1
    }
}
