// Lucide icon "palette", ISC License: https://lucide.dev/license
package dev.kui.components.icon

import androidx.compose.ui.graphics.Color

val KuiIcons.Palette by lazy {
    kuiIcon("Palette") {
        path("M12 22a1 1 0 0 1 0-20 10 9 0 0 1 10 9 5 5 0 0 1-5 5h-2.25a1.75 1.75 0 0 0-1.4 2.8l.3.4a1.75 1.75 0 0 1-1.4 2.8z")
        circle(cx = 13.5f, cy = 6.5f, r = 0.5f, fill = Color.Black)
        circle(cx = 17.5f, cy = 10.5f, r = 0.5f, fill = Color.Black)
        circle(cx = 6.5f, cy = 12.5f, r = 0.5f, fill = Color.Black)
        circle(cx = 8.5f, cy = 7.5f, r = 0.5f, fill = Color.Black)
    }
}
