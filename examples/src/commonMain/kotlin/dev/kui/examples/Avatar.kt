package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import dev.kui.components.avatar.KuiAvatar
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.User

@Composable
fun AvatarExample() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiAvatar("MC", "Maya Chen", painter = Hills)
        KuiAvatar("AL", "Ana Lima")
        KuiAvatar(contentDescription = "Guest") {
            KuiIcon(KuiIcons.User, contentDescription = null)
        }
    }
}

@Composable
fun AvatarFallback() {
    var available by remember { mutableStateOf(false) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiAvatar("MC", "Maya Chen", painter = if (available) Hills else null, size = 64.dp)
        KuiButton(onClick = { available = !available }, variant = KuiButtonVariant.Outline) {
            KuiButtonText(if (available) "Remove picture" else "Show picture")
        }
    }
}

// A small landscape drawn locally so the example works offline.
private object Hills : Painter() {
    override val intrinsicSize = Size(120f, 80f)

    override fun DrawScope.onDraw() {
        drawRect(Color(0xFFF6DEC1))
        drawCircle(Color(0xFFE67743), size.height * 0.14f, Offset(size.width * 0.56f, size.height * 0.32f))
        drawCircle(Color(0xFF559180), size.height * 0.8f, Offset(size.width * 0.75f, size.height * 1.22f))
        drawCircle(Color(0xFF214846), size.height * 0.9f, Offset(size.width * 0.24f, size.height * 1.45f))
    }
}
