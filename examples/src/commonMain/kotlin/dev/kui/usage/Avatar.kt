package dev.kui.usage

import androidx.compose.runtime.Composable
import dev.kui.components.avatar.KuiAvatar

@Composable
fun ProfilePicture() {
    KuiAvatar(initials = "MC", contentDescription = "Maya Chen")
}
