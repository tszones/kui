package dev.kui.showcase

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.application
import dev.kui.components.toast.KuiToaster
import dev.kui.components.window.KuiWindow
import dev.kui.theme.KuiTheme
import java.awt.Desktop
import java.awt.Dimension
import java.io.File
import kotlin.system.exitProcess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.withContext

fun main() {
    val settings = SettingsFile.ofUser()
    val first = placeWindow(settings.window?.bounds, screens(), WindowBounds(0, 0, 1200, 820))
    application {
        val app = remember { ShowcaseState(settings) }
        val windowState = remember {
            WindowState(
                placement = if (settings.window?.maximized == true) WindowPlacement.Maximized else WindowPlacement.Floating,
                position = WindowPosition(first.x.dp, first.y.dp),
                width = first.width.dp,
                height = first.height.dp,
            )
        }
        var bounds by remember { mutableStateOf(first) }
        fun saveWindow() = settings.saveWindow(SavedWindow(bounds, windowState.placement == WindowPlacement.Maximized))
        // Not `exitApplication`, which closes the window first. On Linux, Java may then still ask for a
        // property of that window, and handling the error can keep the process from ending.
        fun exit() {
            saveWindow()
            if (System.getProperty("old") != null) exitApplication() else exitProcess(0)
        }

        val theme = settings.theme
        KuiTheme(appearance = theme.appearance, highContrast = theme.highContrast, radius = theme.corners.radius) {
            KuiWindow(
                onCloseRequest = ::exit,
                state = windowState,
                title = "Kui Showcase",
                icon = painterResource("icon.png"),
                onPreviewKeyEvent = { event -> shortcutFor(event)?.let { app.run(it, windowState, ::exit) } ?: typedByShortcut(event) },
            ) {
                LaunchedEffect(Unit) {
                    window.minimumSize = Dimension(420, 360)
                    if (isWindows) withContext(Dispatchers.IO) { appFolder?.let(::restoreDates) }
                    reportStart()
                }
                LaunchedEffect(Unit) { keepBounds(windowState, { bounds = it }, ::saveWindow) }
                if (isMac) {
                    LaunchedEffect(Unit) { connectAppMenu(app, ::exit) }
                    MacMenuBar(app, windowState, ::exit)
                }
                // A window starts from the settings of the system, so these belong inside of it.
                CompositionLocalProvider(
                    LocalDensity provides Density(LocalDensity.current.density, theme.textSize / 100f),
                    LocalLayoutDirection provides if (theme.rightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    KuiToaster { Showcase(app) }
                }
            }
        }
    }
}

/** Where the jars of the packaged app are. */
private val appFolder: File? = System.getProperty("jpackage.app-path")?.let { File(it).resolveSibling("app") }

/** A maximized window has the bounds of the screen. What to go back to are the ones from before. */
@OptIn(FlowPreview::class)
private suspend fun keepBounds(state: WindowState, onChange: (WindowBounds) -> Unit, save: () -> Unit) {
    snapshotFlow { Triple(state.placement, state.position, state.size) }.drop(1).debounce(400).collect { (placement, position, size) ->
        if (placement == WindowPlacement.Floating && !state.isMinimized && position.isSpecified) {
            onChange(
                WindowBounds(position.x.value.toInt(), position.y.value.toInt(), size.width.value.toInt(), size.height.value.toInt()),
            )
        }
        save()
    }
}

/** "About", "Settings", and "Quit" in the menu that macOS gives every app. */
private fun connectAppMenu(app: ShowcaseState, exit: () -> Unit) {
    val desktop = Desktop.getDesktop()
    if (desktop.isSupported(Desktop.Action.APP_ABOUT)) desktop.setAboutHandler { app.dialog = Dialog.About }
    if (desktop.isSupported(Desktop.Action.APP_PREFERENCES)) desktop.setPreferencesHandler { app.themeOpen = true }
    if (desktop.isSupported(Desktop.Action.APP_QUIT_HANDLER)) {
        desktop.setQuitHandler { _, _ ->
            exit()
        }
    }
}

/** With `-Dkui.showcase.start=true`, says when the window has its content, and leaves with `exit`. For measurements. */
private suspend fun reportStart() {
    val mode = System.getProperty("kui.showcase.start") ?: return
    repeat(2) { withFrameNanos { } }
    println("Started")
    System.out.flush()
    if (mode == "exit") Runtime.getRuntime().exit(0)
}
