package dev.kui.components.avatar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiContentColor
import dev.kui.theme.LocalKuiTypography

/**
 * A circular picture with one or two [initials] in its place while the picture is missing.
 * Pass a ready [painter] from the app, or null while loading and on failure.
 * Use the full name for [contentDescription], or null beside a name that is already read aloud.
 */
@Composable
fun KuiAvatar(
    initials: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    painter: Painter? = null,
    size: Dp = 36.dp,
) {
    KuiAvatar(contentDescription, modifier, painter, size) {
        // Like the picture, the monogram scales with the circle.
        val letterSize = with(LocalDensity.current) { (size * 0.36f).toSp() }
        BasicText(
            initials,
            style = LocalKuiTypography.current.label.copy(
                color = LocalKuiContentColor.current,
                fontSize = letterSize,
                lineHeight = letterSize * 1.25f,
            ),
            maxLines = 1,
        )
    }
}

/** As above, with a custom [fallback] such as an icon. Only the avatar itself is announced. */
@Composable
fun KuiAvatar(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    painter: Painter? = null,
    size: Dp = 36.dp,
    fallback: @Composable () -> Unit,
) {
    val colors = LocalKuiColors.current
    Box(
        modifier.size(size).clip(CircleShape).background(colors.secondary).clearAndSetSemantics {
            if (contentDescription != null) {
                this.contentDescription = contentDescription
                role = Role.Image
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        if (painter == null) {
            CompositionLocalProvider(LocalKuiContentColor provides colors.secondaryForeground, content = fallback)
        } else {
            Image(painter, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}
