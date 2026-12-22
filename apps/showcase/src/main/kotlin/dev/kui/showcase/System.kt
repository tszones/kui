package dev.kui.showcase

import androidx.compose.ui.platform.UriHandler
import java.awt.GraphicsEnvironment
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File
import java.io.IOException

private val system: String = System.getProperty("os.name")
internal val isMac = system.startsWith("Mac")
internal val isWindows = system.startsWith("Windows")

/** Written into the app by its build. */
internal val appVersion: String =
    ThemeChoice::class.java.getResource("/version.txt")?.readText()?.trim() ?: "development"

/** What helps in a bug report. */
internal val systemDetails: List<Pair<String, String>> = listOf(
    "Version" to appVersion,
    "System" to "$system ${System.getProperty("os.version")}, ${System.getProperty("os.arch")}",
    "Java" to "${System.getProperty("java.version")} (${System.getProperty("java.vendor")})",
)

/** The screens without task bar and dock, the main one first. */
internal fun screens(): List<WindowBounds> {
    val environment = GraphicsEnvironment.getLocalGraphicsEnvironment()
    val main = environment.defaultScreenDevice
    return environment.screenDevices.sortedBy { it != main }.map { device ->
        val configuration = device.defaultConfiguration
        val bounds = configuration.bounds
        val taken = Toolkit.getDefaultToolkit().getScreenInsets(configuration)
        WindowBounds(
            x = bounds.x + taken.left,
            y = bounds.y + taken.top,
            width = bounds.width - taken.left - taken.right,
            height = bounds.height - taken.top - taken.bottom,
        )
    }
}

/**
 * The app starts from `classes.aot`, which `faster-start.sh` makes, but only if the jars have the date they had then.
 * Unzipping on Windows gives them a new one, so this gives them the old one back, for the next start.
 */
internal fun restoreDates(folder: File) {
    if (!folder.resolve("classes.aot").exists()) return
    val jars = folder.listFiles { file -> file.extension == "jar" } ?: return
    // Does nothing where the user may not write.
    jars.filter { it.lastModified() != JarDate }.forEach { it.setLastModified(JarDate) }
}

/** 2026-01-01, the same as in `faster-start.sh`. */
private const val JarDate = 1_767_225_600_000

internal fun copyToClipboard(text: String) {
    Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
}

/** Opens the browser. Java cannot do that on every Linux desktop, but `xdg-open` can. */
internal fun UriHandler.open(url: String) {
    try {
        openUri(url)
    } catch (_: Exception) {
        try {
            ProcessBuilder("xdg-open", url).start()
        } catch (_: IOException) {
            copyToClipboard(url)
        }
    }
}
