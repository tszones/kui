package dev.kui.screens.settings01

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kui.components.alertdialog.KuiAlertDialog
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.Bell
import dev.kui.components.icon.CloudOff
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.LogOut
import dev.kui.components.icon.Palette
import dev.kui.components.icon.Shield
import dev.kui.components.icon.User
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemChevron
import dev.kui.components.item.KuiItemDescription
import dev.kui.components.item.KuiItemGroup
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.item.KuiItemValue
import dev.kui.components.scaffold.KuiScaffold
import dev.kui.components.skeleton.KuiSkeleton
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarBackButton
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiMotion

/**
 * The settings of an account. On a phone, a list that opens one page at a time. From 720 dp, the list is next to the page.
 *
 * The screen keeps nothing itself. Give it the [state] after every [onEvent], see [after]. On Android, handle the back
 * gesture while [SettingsState.section] is not null: `BackHandler(state.section != null) { onEvent(SettingsEvent.Back) }`.
 */
@Composable
fun SettingsScreen(
    state: SettingsState,
    onEvent: (SettingsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Outside of the pages, so that the list is where it was after going back.
    val listScroll = rememberScrollState()
    val motion = LocalKuiMotion.current
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (maxWidth >= 720.dp) {
            WideSettings(state, onEvent)
        } else {
            AnimatedContent(
                targetState = state.section,
                transitionSpec = { fadeIn(tween(motion.baseMillis)) togetherWith fadeOut(tween(motion.fastMillis)) },
                label = "settings",
            ) { section ->
                if (section == null) {
                    SettingsPage("Settings", listScroll) { SettingsList(state, onEvent) }
                } else {
                    SettingsPage(section.name, rememberScrollState(), onBack = { onEvent(SettingsEvent.Back) }) {
                        SectionOrStatus(section, state, onEvent)
                    }
                }
            }
        }
    }
    KuiAlertDialog(
        open = state.confirmingDelete,
        title = "Delete your account?",
        description = "Your shop closes, and its products, orders, and customers are gone. Nobody can undo this.",
        confirmLabel = "Delete account",
        onConfirm = { onEvent(SettingsEvent.ConfirmDelete) },
        onCancel = { onEvent(SettingsEvent.CancelDelete) },
        destructive = true,
        loading = state.deleting,
    )
}

/** One page of a phone. */
@Composable
private fun SettingsPage(title: String, scroll: ScrollState, onBack: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    KuiScaffold(
        topBar = {
            KuiTopBar(scrolled = scroll.canScrollBackward, leading = onBack?.let { { KuiTopBarBackButton(it) } }) {
                KuiTopBarTitle(title)
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.verticalScroll(scroll).padding(padding).padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            content = content,
        )
    }
}

@Composable
private fun WideSettings(state: SettingsState, onEvent: (SettingsEvent) -> Unit) {
    val section = state.section ?: SettingsSection.entries.first()
    val motion = LocalKuiMotion.current
    KuiScaffold { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Row(Modifier.widthIn(max = 1040.dp).padding(horizontal = 32.dp), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                Column(
                    modifier = Modifier.width(216.dp).verticalScroll(rememberScrollState()).padding(vertical = 40.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    KuiText("Settings", Modifier.padding(start = 12.dp, bottom = 16.dp).semantics { heading() }, KuiTextVariant.Heading)
                    for (entry in SettingsSection.entries) {
                        KuiItem(
                            selected = entry == section,
                            onClick = { onEvent(SettingsEvent.Open(entry)) },
                            leading = { KuiIcon(entry.icon, contentDescription = null) },
                        ) {
                            KuiItemTitle(entry.name)
                        }
                    }
                    KuiItem(onClick = { onEvent(SettingsEvent.SignOut) }, leading = { KuiIcon(KuiIcons.LogOut, contentDescription = null) }) {
                        KuiItemTitle("Sign out")
                    }
                }
                AnimatedContent(
                    targetState = section,
                    modifier = Modifier.weight(1f),
                    transitionSpec = { fadeIn(tween(motion.baseMillis)) togetherWith fadeOut(tween(motion.fastMillis)) },
                    label = "settings",
                ) { shown ->
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 40.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        KuiText(shown.name, Modifier.semantics { heading() }, KuiTextVariant.Heading)
                        SectionOrStatus(shown, state, onEvent)
                    }
                }
            }
        }
    }
}

/** The list of a phone. It works before the account is there. */
@Composable
private fun SettingsList(state: SettingsState, onEvent: (SettingsEvent) -> Unit) {
    val account = state.account
    KuiItemGroup {
        KuiItem(
            onClick = { onEvent(SettingsEvent.Open(SettingsSection.Profile)) },
            leading = { SettingsAvatar(account?.name.orEmpty()) },
            trailing = { KuiItemChevron() },
        ) {
            if (account == null && state.loadError == null) {
                KuiSkeleton(Modifier.width(120.dp).height(16.dp))
                KuiSkeleton(Modifier.padding(top = 6.dp).width(168.dp).height(14.dp))
            } else {
                KuiItemTitle(account?.name ?: "Profile")
                KuiItemDescription(account?.email ?: "Could not be loaded", maxLines = 1)
            }
        }
    }
    KuiItemGroup {
        for (section in SettingsSection.entries.drop(1)) {
            KuiItem(
                onClick = { onEvent(SettingsEvent.Open(section)) },
                leading = { KuiIcon(section.icon, contentDescription = null) },
                trailing = {
                    if (section == SettingsSection.Appearance && account != null) KuiItemValue(account.theme.name)
                    KuiItemChevron()
                },
            ) {
                KuiItemTitle(section.name)
            }
        }
    }
    KuiItemGroup {
        KuiItem(onClick = { onEvent(SettingsEvent.SignOut) }, leading = { KuiIcon(KuiIcons.LogOut, contentDescription = null) }) {
            KuiItemTitle("Sign out")
        }
    }
}

@Composable
private fun SectionOrStatus(section: SettingsSection, state: SettingsState, onEvent: (SettingsEvent) -> Unit) {
    val account = state.account
    when {
        account != null -> when (section) {
            SettingsSection.Profile -> ProfileSection(state, onEvent)
            SettingsSection.Notifications -> NotificationsSection(account, onEvent)
            SettingsSection.Appearance -> AppearanceSection(account, onEvent)
            SettingsSection.Security -> SecuritySection(account, onEvent)
        }
        state.loadError != null -> LoadError(state.loadError, onRetry = { onEvent(SettingsEvent.Retry) })
        else -> repeat(3) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KuiSkeleton(Modifier.width(96.dp).height(16.dp))
                KuiSkeleton(Modifier.fillMaxWidth().height(44.dp))
            }
        }
    }
}

@Composable
private fun LoadError(message: String, onRetry: () -> Unit) {
    val muted = LocalKuiColors.current.mutedForeground
    Column(
        modifier = Modifier.fillMaxWidth().padding(PaddingValues(vertical = 48.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        KuiIcon(KuiIcons.CloudOff, contentDescription = null, size = 24.dp, color = muted)
        KuiText(message, Modifier.widthIn(max = 320.dp), color = muted, textAlign = TextAlign.Center)
        KuiButton(onRetry, variant = KuiButtonVariant.Outline) { KuiButtonText("Try again") }
    }
}

private val SettingsSection.icon: ImageVector
    get() = when (this) {
        SettingsSection.Profile -> KuiIcons.User
        SettingsSection.Notifications -> KuiIcons.Bell
        SettingsSection.Appearance -> KuiIcons.Palette
        SettingsSection.Security -> KuiIcons.Shield
    }
