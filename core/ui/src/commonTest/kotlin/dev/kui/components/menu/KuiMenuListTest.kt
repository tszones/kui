package dev.kui.components.menu

import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KuiMenuListTest {

    private val cities = listOf("Paris", "Porto", "Prague", "Rome", "New York", "New Delhi")

    private fun find(typed: String, from: String? = null) = findTyped(cities, cities.indexOf(from), typed) { it }

    @Test
    fun oneLetterGoesToTheNextRowAndAroundTheEnd() {
        assertEquals("Paris", find("p"))
        assertEquals("Porto", find("p", from = "Paris"))
        assertEquals("Paris", find("p", from = "Prague"))
        assertEquals("Rome", find("R", from = "Rome"))
    }

    @Test
    fun theSameLetterGoesThroughAllRowsThatStartWithIt() {
        assertEquals("Porto", find("pp", from = "Paris"))
        assertEquals("Prague", find("ppp", from = "Porto"))
    }

    @Test
    fun moreLettersNarrowTheSearch() {
        assertEquals("Prague", find("pr", from = "Paris"))
        assertEquals("Prague", find("pra", from = "Prague"))
        assertEquals("New Delhi", find("new d", from = "New York"))
        assertNull(find("x"))
        assertNull(findTyped(emptyList<String>(), -1, "p") { it })
    }

    @Test
    fun knowsTheTriangleToASubmenu() {
        val a = Offset(0f, 50f)
        val b = Offset(100f, 0f)
        val c = Offset(100f, 200f)
        assertTrue(isInTriangle(Offset(50f, 60f), a, b, c))
        assertTrue(isInTriangle(Offset(50f, 60f), a, c, b))
        assertFalse(isInTriangle(Offset(20f, 120f), a, b, c))
        assertFalse(isInTriangle(Offset(101f, 60f), a, b, c))
    }
}
