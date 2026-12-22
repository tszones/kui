package dev.kui.examples

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import dev.kui.examples.preview.ScreenSize
import dev.kui.theme.KuiAppearance
import java.io.File
import org.jetbrains.skia.EncodedImageFormat

/**
 * Writes pictures of the screens into a folder, to look at while working on one:
 * `./gradlew :examples:renderScreens --args="<folder> login-01"` draws every state whose name starts with that.
 */
fun main(args: Array<String>) {
    val folder = args[0]
    val prefix = args.getOrElse(1) { "" }
    for (screen in (ScreenPreviews + ScreenStates).filter { it.name.startsWith(prefix) }) {
        fun draw(name: String, size: ScreenSize, appearance: KuiAppearance = KuiAppearance.Light, fontScale: Float = 1f, direction: LayoutDirection = LayoutDirection.Ltr) {
            val image = renderScreen(screen, size, appearance, Density(1.5f, fontScale), direction)
            val file = File(folder, "${screen.name}/$name.png").apply { parentFile.mkdirs() }
            image.use { file.writeBytes(checkNotNull(it.encodeToData(EncodedImageFormat.PNG)).bytes) }
        }
        for (size in ScreenSize.entries) for (appearance in listOf(KuiAppearance.Light, KuiAppearance.Dark)) {
            draw("${size.name.lowercase()}-${appearance.name.lowercase()}", size, appearance)
        }
        for (size in ScreenSize.entries) draw("${size.name.lowercase()}-large-text", size, fontScale = 2f)
        draw("phone-rtl", ScreenSize.Phone, direction = LayoutDirection.Rtl)
    }
}
