package dev.kui.screens.profile01

import androidx.compose.runtime.Immutable

/** Everything [ProfileScreen] shows. */
@Immutable
data class ProfileState(
    /** Null while it loads. */
    val profile: Profile? = null,
    /** Why it could not be loaded. */
    val loadError: String? = null,
    /** What is in the fields while someone edits, or null. */
    val edit: ProfileEdit? = null,
)

@Immutable
data class Profile(
    val name: String,
    /** What the person does, such as "Potter and shop owner". */
    val title: String,
    val about: String,
    val location: String,
    val website: String,
    /** Such as "March 2024". */
    val joined: String,
    /** Numbers with what they count, such as "214" and "Orders". */
    val numbers: List<Pair<String, String>> = emptyList(),
    /** Newest first. */
    val activity: List<ProfileActivity> = emptyList(),
)

@Immutable
data class ProfileActivity(val id: String, val title: String, val description: String, val time: String)

@Immutable
data class ProfileEdit(
    val name: String,
    val title: String,
    val about: String,
    val location: String,
    val website: String,
    val nameError: String? = null,
    val websiteError: String? = null,
    val message: String? = null,
    val saving: Boolean = false,
)

const val ProfileAboutLength = 160

/** Everything someone can do on [ProfileScreen]. */
sealed interface ProfileEvent {
    data object Reload : ProfileEvent
    data object Edit : ProfileEvent
    data object CancelEdit : ProfileEvent
    data object Save : ProfileEvent
    data class NameChange(val name: String) : ProfileEvent
    data class TitleChange(val title: String) : ProfileEvent
    data class AboutChange(val about: String) : ProfileEvent
    data class LocationChange(val location: String) : ProfileEvent
    data class WebsiteChange(val website: String) : ProfileEvent
    data object OpenWebsite : ProfileEvent
    data class OpenActivity(val id: String) : ProfileEvent
}

/**
 * The state after [event]. After [ProfileEvent.Save], [ProfileEdit.saving] says whether the fields are valid and can be
 * sent. Then use [saved].
 *
 * ```
 * fun onEvent(event: ProfileEvent) {
 *     state = state.after(event)
 *     if (event == ProfileEvent.Save && state.edit?.saving == true) viewModelScope.launch { state = save(state) }
 * }
 * ```
 */
fun ProfileState.after(event: ProfileEvent): ProfileState = when (event) {
    ProfileEvent.Edit -> copy(edit = profile?.run { ProfileEdit(name, title, about, location, website) })
    ProfileEvent.CancelEdit -> copy(edit = null)
    is ProfileEvent.NameChange -> changeEdit { copy(name = event.name, nameError = null) }
    is ProfileEvent.TitleChange -> changeEdit { copy(title = event.title) }
    is ProfileEvent.AboutChange -> changeEdit { copy(about = event.about.take(ProfileAboutLength)) }
    is ProfileEvent.LocationChange -> changeEdit { copy(location = event.location) }
    is ProfileEvent.WebsiteChange -> changeEdit { copy(website = event.website, websiteError = null) }
    ProfileEvent.Save -> changeEdit {
        val nameError = if (name.isBlank()) "Enter a name" else null
        val websiteError = if (website.isBlank() || website.trim().matches(Regex("""(https?://)?\S+\.\S+"""))) null else "This does not look like an address"
        copy(nameError = nameError, websiteError = websiteError, message = null, saving = nameError == null && websiteError == null)
    }
    ProfileEvent.Reload -> copy(loadError = null)
    ProfileEvent.OpenWebsite, is ProfileEvent.OpenActivity -> this
}

/** The state once the fields are saved, with them on the profile. */
fun ProfileState.saved(): ProfileState {
    val fields = edit ?: return this
    val profile = profile?.copy(
        name = fields.name.trim(),
        title = fields.title.trim(),
        about = fields.about.trim(),
        location = fields.location.trim(),
        website = fields.website.trim(),
    )
    return copy(profile = profile, edit = null)
}

private fun ProfileState.changeEdit(change: ProfileEdit.() -> ProfileEdit) = copy(edit = edit?.change())
