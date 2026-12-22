package dev.kui.showcase

import java.nio.file.Files
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class SystemTest {
    @Test
    fun onlyTheJarsGetTheirDateBackAndOnlyWithTheFileThatNeedsIt() {
        val folder = Files.createTempDirectory("showcase").toFile()
        val jar = folder.resolve("ui.jar").apply { writeText("") }
        val other = folder.resolve("Kui Showcase.cfg").apply { writeText("") }
        val before = listOf(jar.lastModified(), other.lastModified())

        restoreDates(folder)
        assertEquals(before, listOf(jar.lastModified(), other.lastModified()))

        folder.resolve("classes.aot").writeText("")
        restoreDates(folder)
        assertEquals(Instant.parse("2026-01-01T00:00:00Z").toEpochMilli(), jar.lastModified())
        assertEquals(before[1], other.lastModified())
        folder.deleteRecursively()
    }
}
