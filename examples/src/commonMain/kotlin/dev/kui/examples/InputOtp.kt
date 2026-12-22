package dev.kui.examples

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.kui.components.inputotp.KuiInputOtp
import dev.kui.components.label.KuiLabel
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

@Composable
fun InputOtpExample() {
    var code by remember { mutableStateOf("123") }

    KuiInputOtp(
        value = code,
        onValueChange = { code = it },
        modifier = Modifier.semantics { contentDescription = "Code from the text message" },
        groupSize = 3,
    )
}

@Composable
fun InputOtpError() {
    var pin by remember { mutableStateOf("0000") }
    val message = "This code is not right. The right one is 1234."
    val isWrong = pin.length == 4 && pin != "1234"

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KuiLabel("PIN")
        KuiInputOtp(
            value = pin,
            onValueChange = { pin = it },
            modifier = Modifier.semantics { contentDescription = "PIN" },
            length = 4,
            isError = isWrong,
            errorDescription = message,
        )
        if (isWrong) {
            KuiText(message, variant = KuiTextVariant.Caption, color = LocalKuiColors.current.destructive)
        }
    }
}

@Composable
fun InputOtpLetters() {
    var invitation by remember { mutableStateOf("K7") }

    KuiInputOtp(
        value = invitation,
        onValueChange = { invitation = it.uppercase() },
        modifier = Modifier.semantics { contentDescription = "Invitation code" },
        length = 8,
        groupSize = 4,
        accepts = Char::isLetterOrDigit,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Done,
        ),
    )
}

@Composable
fun InputOtpDisabled() {
    KuiInputOtp(
        value = "482913",
        onValueChange = {},
        modifier = Modifier.semantics { contentDescription = "Code" },
        enabled = false,
    )
}
