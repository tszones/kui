package dev.kui.showcase

import dev.kui.theme.KuiAppearance
import java.nio.file.Path
import kotlin.io.path.createTempDirectory
import kotlin.io.path.deleteRecursively
import kotlin.io.path.readText
import kotlin.io.path.writeBytes
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(kotlin.io.path.ExperimentalPathApi::class)
class SettingsTest {
    private val directory: Path = createTempDirectory("kui-showcase")
    private val file = directory.resolve("new folder/settings.properties")

    @AfterTest
    fun clean() = directory.deleteRecursively()

    @Test
    fun `a first start has the defaults`() {
        val settings = SettingsFile(file)
        assertEquals(ThemeChoice(), settings.theme)
        assertNull(settings.window)
    }

    @Test
    fun `everything is there after a restart`() {
        val theme = ThemeChoice(KuiAppearance.Dark, highContrast = true, Corners.Large, textSize = 150, rightToLeft = true)
        val window = SavedWindow(WindowBounds(-1200, 40, 900, 700), maximized = true)
        SettingsFile(file).apply {
            changeTheme(theme)
            saveWindow(window)
        }
        val again = SettingsFile(file)
        assertEquals(theme, again.theme)
        assertEquals(window, again.window)
    }

    @Test
    fun `a line that makes no sense counts as missing`() {
        SettingsFile(file).changeTheme(ThemeChoice(corners = Corners.Small))
        file.writeText(file.readText().replace("textSize=100", "textSize=7000") + "\nappearance=Purple\nwindow=1 2 three 4\n")
        val settings = SettingsFile(file)
        assertEquals(ThemeChoice(corners = Corners.Small), settings.theme)
        assertNull(settings.window)
    }

    @Test
    fun `a damaged file does not stop the app`() {
        SettingsFile(file).changeTheme(ThemeChoice(textSize = 125))
        file.writeBytes("corners=\\u12".encodeToByteArray())
        assertEquals(ThemeChoice(), SettingsFile(file).theme)
    }

    @Test
    fun `text size goes through the steps and stops at the ends`() {
        assertEquals(110, 100.nextTextSize(up = true))
        assertEquals(90, 100.nextTextSize(up = false))
        assertEquals(200, 200.nextTextSize(up = true))
        assertEquals(80, 80.nextTextSize(up = false))
    }

    private val preferred = WindowBounds(0, 0, 1200, 820)
    private val main = WindowBounds(0, 32, 1920, 1048)

    @Test
    fun `the first window is in the middle and fits`() {
        assertEquals(WindowBounds(360, 146, 1200, 820), placeWindow(null, listOf(main), preferred))
        assertEquals(WindowBounds(24, 24, 976, 720), placeWindow(null, listOf(WindowBounds(0, 0, 1024, 768)), preferred))
    }

    @Test
    fun `a window stays on the second screen while there is one`() {
        val saved = WindowBounds(2100, 100, 900, 700)
        assertEquals(saved, placeWindow(saved, listOf(main, WindowBounds(1920, 0, 1920, 1080)), preferred))
        assertEquals(WindowBounds(510, 206, 900, 700), placeWindow(saved, listOf(main), preferred))
    }

    @Test
    fun `a window whose title bar is out of reach comes back`() {
        for (saved in listOf(WindowBounds(100, -300, 900, 700), WindowBounds(1850, 100, 900, 700), WindowBounds(100, 1060, 900, 700))) {
            assertEquals(WindowBounds(510, 206, 900, 700), placeWindow(saved, listOf(main), preferred))
        }
    }
}
