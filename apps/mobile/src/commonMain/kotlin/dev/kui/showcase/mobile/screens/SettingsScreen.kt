package dev.kui.showcase.mobile.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.input.KuiInput
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemGroup
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.showcase.mobile.Avatar
import dev.kui.showcase.mobile.Destination
import dev.kui.showcase.mobile.Field
import dev.kui.showcase.mobile.ScrollingPage
import dev.kui.showcase.mobile.SectionTitle
import dev.kui.showcase.mobile.ShowcaseState
import dev.kui.showcase.mobile.SwitchItem
import dev.kui.showcase.mobile.named
import dev.kui.theme.KuiAppearance
import dev.kui.theme.LocalKuiColors

@Composable
internal fun SettingsScreen(page: Destination, state: ShowcaseState) {
    var savedName by rememberSaveable { mutableStateOf("Maya Chen") }
    var name by rememberSaveable { mutableStateOf(savedName) }
    var savedEmail by rememberSaveable { mutableStateOf("maya@example.com") }
    var email by rememberSaveable { mutableStateOf(savedEmail) }
    var push by rememberSaveable { mutableStateOf(true) }
    var mentions by rememberSaveable { mutableStateOf(true) }
    var digest by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val changed = name != savedName || email != savedEmail
    fun save() {
        savedName = name
        savedEmail = email
        focusManager.clearFocus()
    }

    ScrollingPage(page.name, state, onBack = state::back) {
        Row(
            modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(savedName, size = 56.dp)
            Column {
                KuiText(savedName, variant = KuiTextVariant.Title)
                KuiText(savedEmail, color = LocalKuiColors.current.mutedForeground)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Field("Name") {
                KuiInput(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.named("Name"),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                )
            }
            Field("Email") {
                KuiInput(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.named("Email"),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                )
            }
            if (changed) {
                KuiButton(::save, enabled = name.isNotBlank() && email.isNotBlank()) {
                    KuiButtonText("Save changes")
                }
            }
        }

        SectionTitle("Notifications")
        KuiItemGroup {
            SwitchItem("Push notifications", push) { push = it }
            SwitchItem("Mentions", mentions) { mentions = it }
            SwitchItem("Weekly email summary", digest) { digest = it }
        }

        SectionTitle("Theme")
        KuiItemGroup(Modifier.selectableGroup().named("Theme")) {
            KuiAppearance.entries.forEach { option ->
                KuiItem(
                    selected = state.appearance == option,
                    onClick = { state.changeAppearance(option) },
                    role = Role.RadioButton,
                    trailing = { KuiRadioButton(state.appearance == option, onClick = null) },
                ) {
                    KuiItemTitle(option.name)
                }
            }
        }

        KuiButton(
            onClick = state::back,
            modifier = Modifier.fillMaxWidth().padding(top = 32.dp, bottom = 16.dp),
            variant = KuiButtonVariant.Outline,
        ) { KuiButtonText("Sign out") }
    }
}
