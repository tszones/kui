package dev.kui.screens.settings01

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonSize
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.field.KuiField
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Laptop
import dev.kui.components.icon.Smartphone
import dev.kui.components.input.KuiInput
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemDescription
import dev.kui.components.item.KuiItemGroup
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.item.KuiItemValue
import dev.kui.components.radiogroup.KuiRadioButton
import dev.kui.components.select.KuiSelect
import dev.kui.components.switch.KuiSwitch
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.theme.LocalKuiColors

@Composable
internal fun ProfileSection(state: SettingsState, onEvent: (SettingsEvent) -> Unit) {
    val colors = LocalKuiColors.current
    KuiField("Name", error = state.nameError) { field ->
        KuiInput(
            value = state.name,
            onValueChange = { onEvent(SettingsEvent.NameChange(it)) },
            modifier = field,
            readOnly = state.saving,
            isError = state.nameError != null,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        )
    }
    KuiField("Email", description = "Receipts and sign-in codes go to this address.", error = state.emailError) { field ->
        KuiInput(
            value = state.email,
            onValueChange = { onEvent(SettingsEvent.EmailChange(it)) },
            modifier = field,
            readOnly = state.saving,
            isError = state.emailError != null,
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
            onKeyboardAction = { onEvent(SettingsEvent.SaveProfile) },
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiButton({ onEvent(SettingsEvent.SaveProfile) }, enabled = state.hasChanges || state.saving, loading = state.saving) {
            KuiButtonText("Save changes")
        }
        Box(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
            if (state.saveError != null) {
                KuiText(state.saveError, color = colors.destructive)
            } else if (state.saved) {
                KuiText("Saved", color = colors.mutedForeground)
            }
        }
    }
}

@Composable
internal fun NotificationsSection(account: SettingsAccount, onEvent: (SettingsEvent) -> Unit) {
    for ((byEmail, notifications) in SettingsNotification.entries.groupBy { it.byEmail }) {
        Group(if (byEmail) "By email" else "On this device") {
            KuiItemGroup {
                for (notification in notifications) {
                    val on = notification in account.notifications
                    KuiItem(
                        checked = on,
                        onCheckedChange = { onEvent(SettingsEvent.NotificationChange(notification, it)) },
                        trailing = { KuiSwitch(on, onCheckedChange = null) },
                    ) {
                        KuiItemTitle(notification.title)
                        KuiItemDescription(notification.description)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppearanceSection(account: SettingsAccount, onEvent: (SettingsEvent) -> Unit) {
    Group("Theme") {
        KuiItemGroup(Modifier.selectableGroup()) {
            for (theme in SettingsTheme.entries) {
                KuiItem(
                    selected = theme == account.theme,
                    onClick = { onEvent(SettingsEvent.ThemeChange(theme)) },
                    role = Role.RadioButton,
                    trailing = { KuiRadioButton(theme == account.theme, onClick = null) },
                ) {
                    KuiItemTitle(theme.name)
                }
            }
        }
    }
    KuiField("Language") { field ->
        KuiSelect(account.language, onValueChange = { onEvent(SettingsEvent.LanguageChange(it)) }, modifier = field.fillMaxWidth()) {
            for (language in SettingsLanguages) item(language, language)
        }
    }
}

@Composable
internal fun SecuritySection(account: SettingsAccount, onEvent: (SettingsEvent) -> Unit) {
    KuiItemGroup {
        KuiItem(
            checked = account.twoFactor,
            onCheckedChange = { onEvent(SettingsEvent.TwoFactorChange(it)) },
            trailing = { KuiSwitch(account.twoFactor, onCheckedChange = null) },
        ) {
            KuiItemTitle("Two-step sign-in")
            KuiItemDescription("Asks for a code from your email on a new device")
        }
    }
    Group("Signed in on") {
        KuiItemGroup {
            for (device in account.devices) {
                KuiItem(
                    leading = { KuiIcon(if (device.isPhone) KuiIcons.Smartphone else KuiIcons.Laptop, contentDescription = null) },
                    trailing = {
                        if (device.isThisDevice) {
                            KuiItemValue("This device")
                        } else {
                            KuiButton({ onEvent(SettingsEvent.SignOutDevice(device.id)) }, variant = KuiButtonVariant.Outline, size = KuiButtonSize.Small) {
                                KuiButtonText("Sign out")
                            }
                        }
                    },
                ) {
                    KuiItemTitle(device.name)
                    KuiItemDescription(device.lastUsed)
                }
            }
        }
    }
    Group("Delete account") {
        KuiText("Closes your shop and deletes everything in it.", color = LocalKuiColors.current.mutedForeground)
        KuiButton({ onEvent(SettingsEvent.DeleteAccount) }, variant = KuiButtonVariant.Destructive) {
            KuiButtonText("Delete account")
        }
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KuiText(title, Modifier.semantics { heading() }, KuiTextVariant.Label)
        content()
    }
}

/** The initials of [name]. The name is next to it, so screen readers skip this. */
@Composable
internal fun SettingsAvatar(name: String) {
    Box(
        modifier = Modifier.size(40.dp).background(LocalKuiColors.current.muted, CircleShape).clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        // The circle keeps its size when someone picks a larger font, so the letters do too.
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density)) {
            KuiText(name.split(' ').joinToString("") { it.take(1) }, variant = KuiTextVariant.Label)
        }
    }
}
