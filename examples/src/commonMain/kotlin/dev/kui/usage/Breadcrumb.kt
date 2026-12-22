package dev.kui.usage

import androidx.compose.runtime.Composable
import dev.kui.components.breadcrumb.KuiBreadcrumb

@Composable
fun SettingsBreadcrumb(openProjects: () -> Unit, openWebsite: () -> Unit) {
    KuiBreadcrumb {
        page("Projects", onClick = openProjects)
        page("Website", onClick = openWebsite)
        page("Settings")
    }
}
