package com.tszones.kui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.View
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
import dev.kui.theme.neutralHighContrastDarkColors
import dev.kui.theme.neutralHighContrastLightColors
import dev.kui.theme.neutralLightColors
import androidx.compose.ui.graphics.toArgb

/** Android 7 always draws white navigation icons, so they need something dark behind them. */
private val NavigationBarScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = getSharedPreferences("showcase", Context.MODE_PRIVATE)
        val saved = KuiAppearance.entries.find { it.name == preferences.getString("appearance", null) }

        intent.getStringExtra("page")?.let { page ->
            enableEdgeToEdge()
            setContent { Scratch(page, intent.getStringExtra("what") ?: "popover", intent.getBooleanExtra("dark", false)) }
            return
        }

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
            val highContrast = isSystemInHighContrast()
            // The app theme can differ from the system theme, so the bar icons follow the app.
            LaunchedEffect(dark, highContrast) {
                val bars = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, NavigationBarScrim)
                }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                val colors = when {
                    highContrast -> if (dark) neutralHighContrastDarkColors() else neutralHighContrastLightColors()
                    else -> if (dark) neutralDarkColors() else neutralLightColors()
                }
                window.setBackgroundDrawable(ColorDrawable(colors.background.toArgb()))
            }
            BackHandler(enabled = state.canGoBack) { state.back() }
            ShowcaseApp(state, highContrast)
        }
        // Before Android 9 a new window focuses its first text field, which opens the keyboard.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            findViewById<View>(android.R.id.content).isFocusableInTouchMode = true
        }
    }
}
