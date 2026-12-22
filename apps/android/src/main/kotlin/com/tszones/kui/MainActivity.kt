package com.tszones.kui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import dev.kui.showcase.mobile.ShowcaseApp
import dev.kui.showcase.mobile.rememberShowcaseState
import dev.kui.theme.KuiAppearance
import dev.kui.theme.neutralDarkColors
import dev.kui.theme.neutralLightColors
import androidx.compose.ui.graphics.toArgb

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("showcase", Context.MODE_PRIVATE)
        val saved = KuiAppearance.entries.find { it.name == preferences.getString("appearance", null) }

        setContent {
            val state = rememberShowcaseState(
                initialAppearance = saved ?: KuiAppearance.System,
                onAppearanceChange = { preferences.edit().putString("appearance", it.name).apply() },
            )
            val dark = when (state.appearance) {
                KuiAppearance.System -> isSystemInDarkTheme()
                KuiAppearance.Light -> false
                KuiAppearance.Dark -> true
            }
            // The app theme can differ from the system theme, so the bar icons follow the app.
            LaunchedEffect(dark) {
                val bars = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                val colors = if (dark) neutralDarkColors() else neutralLightColors()
                window.setBackgroundDrawable(ColorDrawable(colors.background.toArgb()))
            }
            BackHandler(enabled = state.canGoBack) { state.back() }
            ShowcaseApp(state)
        }
    }
}
