package dev.kui.showcase.mobile.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.kui.components.badge.KuiBadge
import dev.kui.components.badge.KuiBadgeVariant
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.X
import dev.kui.components.iconbutton.KuiIconButton
import dev.kui.components.iconbutton.KuiIconButtonVariant
import dev.kui.components.input.KuiInput
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.showcase.mobile.Avatar
import dev.kui.showcase.mobile.BadgeText
import dev.kui.showcase.mobile.Destination
import dev.kui.showcase.mobile.Field
import dev.kui.showcase.mobile.RowGroup
import dev.kui.showcase.mobile.ScrollingPage
import dev.kui.showcase.mobile.SectionTitle
import dev.kui.showcase.mobile.ShowcaseState
import dev.kui.showcase.mobile.isEmailAddress
import dev.kui.showcase.mobile.named
import dev.kui.theme.LocalKuiColors

private data class Member(val name: String, val email: String, val role: String)

private val InitialMembers = listOf(
    Member("Maya Chen", "maya@example.com", "Owner"),
    Member("Tomás Rivera", "tomas@example.com", "Admin"),
    Member("Noor Haddad", "noor@example.com", "Member"),
    Member("Ingrid Solberg", "ingrid@example.com", "Member"),
    Member("Kwame Mensah", "kwame@example.com", "Member"),
)

@Composable
internal fun MembersScreen(page: Destination, state: ShowcaseState) {
    val members = remember { mutableStateListOf(*InitialMembers.toTypedArray()) }
    var removed by remember { mutableStateOf<Pair<Int, Member>?>(null) }
    var email by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    fun invite() {
        val address = email.trim()
        error = when {
            !address.isEmailAddress() -> "Enter a valid email address"
            members.any { it.email.equals(address, ignoreCase = true) } -> "Already a member"
            else -> null
        }
        if (error == null) {
            members.add(Member(address.substringBefore('@'), address, "Invited"))
            removed = null
            email = ""
            focusManager.clearFocus()
        }
    }

    ScrollingPage(page.name, state, onBack = state::back) {
        Field("Invite by email", Modifier.padding(top = 8.dp), error = error) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                KuiInput(
                    value = email,
                    onValueChange = {
                        email = it
                        error = null
                    },
                    modifier = Modifier.weight(1f).named("Invite by email"),
                    isError = error != null,
                    errorDescription = error.orEmpty(),
                    placeholder = "name@example.com",
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Send,
                    ),
                    onKeyboardAction = { invite() },
                )
                KuiButton(::invite, enabled = email.isNotBlank()) { KuiButtonText("Invite") }
            }
        }

        SectionTitle(if (members.size == 1) "1 member" else "${members.size} members")
        RowGroup(members.toList()) { member ->
            MemberRow(member) {
                removed = members.indexOf(member) to member
                members.remove(member)
            }
        }

        removed?.let { (index, member) ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KuiText("${member.name} was removed", Modifier.weight(1f), color = LocalKuiColors.current.mutedForeground)
                KuiButton(
                    onClick = {
                        members.add(index.coerceAtMost(members.size), member)
                        removed = null
                    },
                    variant = KuiButtonVariant.Ghost,
                ) { KuiButtonText("Undo") }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun MemberRow(member: Member, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(member.name)
        Column(Modifier.weight(1f)) {
            KuiText(member.name, variant = KuiTextVariant.Label)
            KuiText(
                text = member.email,
                variant = KuiTextVariant.Caption,
                color = LocalKuiColors.current.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        KuiBadge(
            variant = when (member.role) {
                "Owner" -> KuiBadgeVariant.Default
                "Admin" -> KuiBadgeVariant.Secondary
                else -> KuiBadgeVariant.Outline
            },
        ) { BadgeText(member.role) }
        // An owner cannot be removed; the empty box keeps the badges in line.
        Box(Modifier.size(40.dp), Alignment.Center) {
            if (member.role != "Owner") {
                KuiIconButton("Remove ${member.name}", onRemove, variant = KuiIconButtonVariant.Ghost) {
                    KuiIcon(KuiIcons.X, contentDescription = null, color = LocalKuiColors.current.mutedForeground)
                }
            }
        }
    }
}
