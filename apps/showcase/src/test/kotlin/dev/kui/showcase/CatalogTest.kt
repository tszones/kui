package dev.kui.showcase

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CatalogTest {
    private fun titles(query: String) = Components.search(query).map { it.title }

    @Test
    fun `an empty search shows every component`() {
        assertEquals(Components, Components.search("  "))
    }

    @Test
    fun `names come before what is only on the page`() {
        assertEquals("Table", titles("table").first())
        assertTrue("Data Table" in titles("table"))
        assertEquals("Button", titles("Button").first())
        assertEquals(listOf("Icon Button"), titles("KuiIconButton"))
        assertEquals("Icon Button", titles("icon-button").first())
    }

    @Test
    fun `examples can be found by their title`() {
        assertEquals(listOf("Alert Dialog"), titles("type to confirm"))
        assertEquals(emptyList(), titles("no such thing"))
    }

    @Test
    fun `examples have the words of the site instead of the names of functions`() {
        for (page in Components) {
            assertTrue(page.group.description.isNotBlank(), "${page.title} has no description")
            assertEquals("", page.examples.first().title, "The main example of ${page.title} is not the first one")
            for (example in page.examples.drop(1)) assertTrue(example.title.isNotBlank() && example.title != example.name, example.name)
        }
        assertEquals(listOf("", "Variants", "Sizes", "Loading", "States"), Components.single { it.slug == "button" }.examples.map { it.title })
    }

    @Test
    fun `screens have the titles of the site, and are found by them`() {
        assertEquals(listOf("login-01"), Screens.search("sign in").map { it.slug })
        assertEquals("settings-01", (Components + Screens).search("settings").first().slug)
        for (page in Screens) assertTrue(page.title.isNotBlank() && page.title != page.slug, page.slug)
        val slugs = (Components + Screens).map { it.slug }
        assertEquals(slugs.distinct(), slugs)
    }

    @Test
    fun `back and forward work like in a browser`() {
        val (first, second, third) = Components
        val pages = Navigator()
        assertEquals(Home, pages.current)
        assertFalse(pages.canGoBack)
        pages.open(first)
        pages.open(second)
        pages.open(second)
        pages.back()
        assertEquals(first, pages.current)
        pages.forward()
        assertEquals(second, pages.current)
        pages.back()
        pages.open(third)
        assertFalse(pages.canGoForward)
        pages.back()
        pages.back()
        pages.back()
        assertEquals(Home, pages.current)
    }
}
