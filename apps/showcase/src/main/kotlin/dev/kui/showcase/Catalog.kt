package dev.kui.showcase

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.kui.examples.Example
import dev.kui.examples.ExampleGroup
import dev.kui.examples.ExampleGroups
import dev.kui.examples.ScreenPreviews

/** What the window can show. */
internal sealed class Page(val title: String) {
    /** Also names the saved state of the page. */
    abstract val slug: String

    /** What a search finds besides the title. */
    open val words: String get() = ""
}

internal data object Home : Page("Home") {
    override val slug get() = "home"
}

internal class ComponentPage(val group: ExampleGroup) : Page(group.title) {
    override val slug get() = group.slug

    /** The main example first, as on the site. It has no title. */
    val examples = group.examples.sortedBy { it.title.isNotEmpty() }

    override val words get() = (examples.map { it.title } + group.description).joinToString(" ")
}

/** A whole page of an app, as the registry has it. */
internal class ScreenPage(val screen: Example) : Page(screen.title) {
    override val slug get() = screen.name
}

internal val Components: List<ComponentPage> = ExampleGroups.map(::ComponentPage)
internal val Screens: List<ScreenPage> = ScreenPreviews.map(::ScreenPage)

/** Pages whose name matches come first, then those with a matching example or description. */
internal fun <T : Page> List<T>.search(query: String): List<T> {
    val words = query.lowercase().split(' ', '-').filter(String::isNotEmpty)
    if (words.isEmpty()) return this
    fun rank(page: Page): Int? {
        val name = page.title.lowercase()
        // "iconbutton" and "KuiIconButton" are names as well.
        val joined = "kui" + name.replace(" ", "")
        val rest = page.words.lowercase()
        return when {
            words.first().let(name::startsWith) && words.all { it in name } -> 0
            words.all { it in name || it in joined } -> 1
            words.all { it in name || it in rest } -> 2
            else -> null
        }
    }
    return mapNotNull { page -> rank(page)?.let { it to page } }.sortedBy { it.first }.map { it.second }
}

/** The open page, and the way back, like in a browser. */
internal class Navigator {
    private var pages by mutableStateOf(listOf<Page>(Home))
    private var index by mutableStateOf(0)

    val current: Page get() = pages[index]
    val canGoBack: Boolean get() = index > 0
    val canGoForward: Boolean get() = index < pages.lastIndex

    fun open(page: Page) {
        if (page == current) return
        pages = pages.take(index + 1) + page
        index = pages.lastIndex
    }

    fun back() {
        if (canGoBack) index -= 1
    }

    fun forward() {
        if (canGoForward) index += 1
    }
}
