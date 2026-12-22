package dev.kui.usage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.kui.components.inputotp.KuiInputOtp

@Composable
fun CodeField(onVerify: (String) -> Unit) {
    var code by remember { mutableStateOf("") }

    KuiInputOtp(
        value = code,
        onValueChange = { code = it },
        modifier = Modifier.semantics { contentDescription = "Code" },
        onComplete = onVerify,
    )
}
