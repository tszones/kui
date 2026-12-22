package dev.kui.showcase.mobile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import dev.kui.components.toast.KuiToaster
import dev.kui.showcase.mobile.screens.HomeScreen
import dev.kui.theme.KuiControlSizes
import dev.kui.theme.KuiTheme
import dev.kui.theme.LocalKuiColors

/** The phone showcase. The host connects its back gesture to [ShowcaseState.back]. */
@Composable
fun ShowcaseApp(state: ShowcaseState, highContrast: Boolean = false) {
    KuiTheme(appearance = state.appearance, controlSizes = KuiControlSizes.Touch, highContrast = highContrast) {
        val saved = rememberSaveableStateHolder()
        KuiToaster {
            Box(Modifier.fillMaxSize().background(LocalKuiColors.current.background)) {
                AnimatedContent(
                    targetState = state.current,
                    transitionSpec = {
                        // Pages come in from the right and leave to the right.
                        val direction = if (targetState != null) 1 else -1
                        val enter = fadeIn(tween(200)) + slideInHorizontally(tween(200)) { direction * it / 10 }
                        val exit = fadeOut(tween(120)) + slideOutHorizontally(tween(200)) { -direction * it / 10 }
                        enter togetherWith exit
                    },
                    label = "navigation",
                ) { destination ->
                    saved.SaveableStateProvider(destination?.slug ?: "home") {
                        if (destination == null) {
                            HomeScreen(state)
                        } else {
                            destination.Content(state)
                        }
                    }
                }
            }
        }
    }
}
