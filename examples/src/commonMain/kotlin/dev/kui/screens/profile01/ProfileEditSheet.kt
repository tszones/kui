package dev.kui.screens.profile01

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.field.KuiField
import dev.kui.components.input.KuiInput
import dev.kui.components.sheet.KuiSheet
import dev.kui.components.sheet.KuiSheetContent
import dev.kui.components.sheet.KuiSheetFooter
import dev.kui.components.sheet.KuiSheetHeader
import dev.kui.components.sheet.KuiSheetTitle
import dev.kui.components.text.KuiText
import dev.kui.components.textarea.KuiTextarea
import dev.kui.theme.LocalKuiColors

/** At the bottom of a phone and at the side of a wide window. Open while there is an [edit]. */
@Composable
internal fun ProfileEditSheet(edit: ProfileEdit?, onEvent: (ProfileEvent) -> Unit) {
    // The fields stay while the sheet moves out.
    var last by remember { mutableStateOf(edit) }
    if (edit != null) last = edit
    val fields = last ?: return
    val words = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next)
    val name = remember { FocusRequester() }
    val website = remember { FocusRequester() }
    // After a try, the first field with a mistake is where to go on. Not while someone types, which takes mistakes away.
    var tries by remember { mutableIntStateOf(0) }
    LaunchedEffect(tries, fields.saving) {
        if (fields.nameError != null) name.requestFocus() else if (fields.websiteError != null) website.requestFocus()
    }

    fun save() {
        tries++
        onEvent(ProfileEvent.Save)
    }

    KuiSheet(open = edit != null, onDismissRequest = { if (!fields.saving) onEvent(ProfileEvent.CancelEdit) }) {
        KuiSheetHeader { KuiSheetTitle("Edit profile") }
        KuiSheetContent {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                KuiField("Name", error = fields.nameError) { field ->
                    KuiInput(fields.name, { onEvent(ProfileEvent.NameChange(it)) }, field.focusRequester(name), isError = fields.nameError != null, keyboardOptions = words)
                }
                KuiField("What you do") { field -> KuiInput(fields.title, { onEvent(ProfileEvent.TitleChange(it)) }, field, keyboardOptions = words) }
                KuiField("About", description = "${ProfileAboutLength - fields.about.length} characters left") { field ->
                    KuiTextarea(
                        value = fields.about,
                        onValueChange = { onEvent(ProfileEvent.AboutChange(it)) },
                        modifier = field,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        maxLines = 5,
                    )
                }
                KuiField("Location") { field -> KuiInput(fields.location, { onEvent(ProfileEvent.LocationChange(it)) }, field, keyboardOptions = words) }
                KuiField("Website", error = fields.websiteError) { field ->
                    KuiInput(
                        value = fields.website,
                        onValueChange = { onEvent(ProfileEvent.WebsiteChange(it)) },
                        modifier = field.focusRequester(website),
                        isError = fields.websiteError != null,
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                        onKeyboardAction = { save() },
                    )
                }
                if (fields.message != null) {
                    KuiText(fields.message, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = LocalKuiColors.current.destructive)
                }
            }
        }
        KuiSheetFooter {
            KuiButton({ onEvent(ProfileEvent.CancelEdit) }, variant = KuiButtonVariant.Outline, enabled = !fields.saving) { KuiButtonText("Cancel") }
            KuiButton(::save, loading = fields.saving) { KuiButtonText("Save") }
        }
    }
}
