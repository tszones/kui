package dev.kui.usage

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun VideoFrame(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
        content()
    }
}
