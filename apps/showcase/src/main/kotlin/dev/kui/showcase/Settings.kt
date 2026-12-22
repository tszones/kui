package dev.kui.showcase

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import dev.kui.theme.KuiAppearance
import dev.kui.theme.KuiRadius
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.util.Properties
import kotlin.io.path.createDirectories
import kotlin.io.path.inputStream
import kotlin.io.path.outputStream

/** What the theme panel changes. */
internal data class ThemeChoice(
    val appearance: KuiAppearance = KuiAppearance.System,
    val highContrast: Boolean = false,
    val corners: Corners = Corners.Default,
    /** In percent. */
    val textSize: Int = 100,
    val rightToLeft: Boolean = false,
)

internal enum class Corners(val radius: KuiRadius) {
    None(KuiRadius(0.dp, 0.dp, 0.dp)),
    Small(KuiRadius(2.dp, 4.dp, 6.dp)),
    Default(KuiRadius.Default),
    Large(KuiRadius(10.dp, 14.dp, 18.dp)),
}

internal val TextSizes = listOf(80, 90, 100, 110, 125, 150, 175, 200)

/** The next size after this one, or before it. At the ends it stays. */
internal fun Int.nextTextSize(up: Boolean): Int =
    (if (up) TextSizes.firstOrNull { it > this } else TextSizes.lastOrNull { it < this }) ?: this

/** Where the window was. All in the units of AWT, which are dp. */
internal data class WindowBounds(val x: Int, val y: Int, val width: Int, val height: Int)

internal data class SavedWindow(val bounds: WindowBounds, val maximized: Boolean)

/** Keeps the choices of the user in a file. A file that is missing or damaged counts as empty, line by line. */
internal class SettingsFile(private val path: Path) {
    private val stored = Properties()

    init {
        try {
            path.inputStream().use(stored::load)
        } catch (_: IOException) {
        } catch (_: IllegalArgumentException) {
            // Not text that Properties can read.
        }
    }

    var theme by mutableStateOf(readTheme())
        private set

    val window: SavedWindow? = readWindow()

    fun changeTheme(value: ThemeChoice) {
        theme = value
        stored["appearance"] = value.appearance.name
        stored["highContrast"] = value.highContrast.toString()
        stored["corners"] = value.corners.name
        stored["textSize"] = value.textSize.toString()
        stored["rightToLeft"] = value.rightToLeft.toString()
        save()
    }

    fun saveWindow(value: SavedWindow) {
        stored["window"] = with(value.bounds) { "$x $y $width $height" }
        stored["maximized"] = value.maximized.toString()
        save()
    }

    private fun readTheme(): ThemeChoice {
        val default = ThemeChoice()
        return ThemeChoice(
            appearance = KuiAppearance.entries.find { it.name == stored["appearance"] } ?: default.appearance,
            highContrast = stored["highContrast"] == "true",
            corners = Corners.entries.find { it.name == stored["corners"] } ?: default.corners,
            textSize = (stored["textSize"] as? String)?.toIntOrNull()?.takeIf { it in TextSizes } ?: default.textSize,
            rightToLeft = stored["rightToLeft"] == "true",
        )
    }

    private fun readWindow(): SavedWindow? {
        val numbers = (stored["window"] as? String)?.split(' ')?.mapNotNull(String::toIntOrNull)
        if (numbers?.size != 4) return null
        val (x, y, width, height) = numbers
        return SavedWindow(WindowBounds(x, y, width, height), stored["maximized"] == "true")
    }

    /** Writes a new file and then puts it in place, so that a crash does not leave half of one. */
    private fun save() {
        try {
            path.parent.createDirectories()
            val new = path.resolveSibling("${path.fileName}.new")
            new.outputStream().use { stored.store(it, null) }
            Files.move(new, path, REPLACE_EXISTING)
        } catch (_: IOException) {
            // The app works without it, for example with a full disk.
        }
    }

    companion object {
        /** In the place that each system has for the settings of an app, or in the folder `-Dkui.showcase.settings`. */
        fun ofUser(): SettingsFile {
            val home = Path.of(System.getProperty("user.home"))
            fun directory(variable: String) = System.getenv(variable)?.takeIf { it.isNotBlank() }?.let(Path::of)
            val given = System.getProperty("kui.showcase.settings")
            val directory = when {
                given != null -> Path.of(given)
                isMac -> home.resolve("Library/Application Support/Kui Showcase")
                isWindows -> (directory("APPDATA") ?: home.resolve("AppData/Roaming")).resolve("Kui Showcase")
                else -> (directory("XDG_CONFIG_HOME") ?: home.resolve(".config")).resolve("kui-showcase")
            }
            return SettingsFile(directory.resolve("settings.properties"))
        }
    }
}

/**
 * The bounds to open the window with. A screen may be gone or smaller since [saved] was written, so without enough of the
 * title bar on one of the [screens] to grab it, the window opens in the middle of the first one.
 */
internal fun placeWindow(saved: WindowBounds?, screens: List<WindowBounds>, preferred: WindowBounds): WindowBounds {
    val visible = saved != null && screens.any { screen ->
        val shown = minOf(saved.x + saved.width, screen.x + screen.width) - maxOf(saved.x, screen.x)
        shown >= 160 && saved.y >= screen.y - 8 && saved.y + 40 <= screen.y + screen.height
    }
    if (saved != null && visible) return saved
    val screen = screens.firstOrNull() ?: return saved ?: preferred
    val width = minOf(saved?.width ?: preferred.width, screen.width - 48)
    val height = minOf(saved?.height ?: preferred.height, screen.height - 48)
    return WindowBounds(screen.x + (screen.width - width) / 2, screen.y + (screen.height - height) / 2, width, height)
}
