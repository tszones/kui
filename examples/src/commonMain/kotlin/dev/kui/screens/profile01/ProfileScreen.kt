package dev.kui.screens.profile01

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.kui.components.button.KuiButton
import dev.kui.components.button.KuiButtonText
import dev.kui.components.button.KuiButtonVariant
import dev.kui.components.icon.Calendar
import dev.kui.components.icon.CloudOff
import dev.kui.components.icon.KuiIcon
import dev.kui.components.icon.KuiIcons
import dev.kui.components.icon.Link
import dev.kui.components.icon.MapPin
import dev.kui.components.item.KuiItem
import dev.kui.components.item.KuiItemDescription
import dev.kui.components.item.KuiItemGroup
import dev.kui.components.item.KuiItemTitle
import dev.kui.components.scaffold.KuiScaffold
import dev.kui.components.skeleton.KuiSkeleton
import dev.kui.components.text.KuiText
import dev.kui.components.text.KuiTextVariant
import dev.kui.components.topbar.KuiTopBar
import dev.kui.components.topbar.KuiTopBarTitle
import dev.kui.theme.LocalKuiColors
import dev.kui.theme.LocalKuiTypography

/**
 * Who somebody is and what they did, and a sheet to edit it. From 840 dp, the person is next to what they did.
 *
 * The screen keeps nothing itself. Give it the [state] after every [onEvent], see [after].
 *
 * @param photo fills a circle. Without one, it has the initials. Use the library that loads images in your app.
 */
@Composable
fun ProfileScreen(
    state: ProfileState,
    onEvent: (ProfileEvent) -> Unit,
    modifier: Modifier = Modifier,
    photo: (@Composable () -> Unit)? = null,
) {
    val scroll = rememberScrollState()
    val profile = state.profile
    KuiScaffold(modifier, topBar = { KuiTopBar(scrolled = scroll.canScrollBackward) { KuiTopBarTitle("Profile") } }) { padding ->
        when {
            state.loadError != null -> LoadError(state.loadError, onRetry = { onEvent(ProfileEvent.Reload) })
            profile == null -> ProfileSkeleton(Modifier.padding(padding))
            else -> BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide = maxWidth >= 840.dp
                Box(Modifier.fillMaxSize().verticalScroll(scroll).padding(padding), contentAlignment = Alignment.TopCenter) {
                    if (wide) {
                        Row(Modifier.widthIn(max = 1040.dp).padding(horizontal = 32.dp, vertical = 24.dp), horizontalArrangement = Arrangement.spacedBy(56.dp)) {
                            Column(Modifier.width(288.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) { Person(profile, onEvent, photo) }
                            Activity(profile, onEvent, Modifier.weight(1f))
                        }
                    } else {
                        Column(
                            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            Person(profile, onEvent, photo)
                            Activity(profile, onEvent)
                        }
                    }
                }
            }
        }
    }
    ProfileEditSheet(state.edit, onEvent)
}

@Composable
private fun Person(profile: Profile, onEvent: (ProfileEvent) -> Unit, photo: (@Composable () -> Unit)?) {
    val muted = LocalKuiColors.current.mutedForeground
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Photo(profile.name, photo)
        Column(Modifier.weight(1f)) {
            KuiText(profile.name, Modifier.semantics { heading() }, KuiTextVariant.Heading)
            if (profile.title.isNotEmpty()) KuiText(profile.title, color = muted)
        }
    }
    if (profile.about.isNotEmpty()) KuiText(profile.about)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (profile.location.isNotEmpty()) Fact(KuiIcons.MapPin) { KuiText(profile.location, color = muted) }
        if (profile.website.isNotEmpty()) {
            Fact(KuiIcons.Link) { Website(profile.website) { onEvent(ProfileEvent.OpenWebsite) } }
        }
        Fact(KuiIcons.Calendar) { KuiText("Joined in ${profile.joined}", color = muted) }
    }
    KuiButton({ onEvent(ProfileEvent.Edit) }, Modifier.fillMaxWidth(), variant = KuiButtonVariant.Outline) { KuiButtonText("Edit profile") }
}

@Composable
private fun Website(address: String, onClick: () -> Unit) {
    val colors = LocalKuiColors.current
    val styles = TextLinkStyles(SpanStyle(colors.foreground, textDecoration = TextDecoration.Underline), focusedStyle = SpanStyle(background = colors.accent))
    BasicText(
        text = buildAnnotatedString { withLink(LinkAnnotation.Clickable(address, styles) { onClick() }) { append(address) } },
        style = LocalKuiTypography.current.body,
    )
}

@Composable
private fun Fact(icon: ImageVector, content: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KuiIcon(icon, contentDescription = null, size = 16.dp, color = LocalKuiColors.current.mutedForeground)
        content()
    }
}

@Composable
private fun Photo(name: String, photo: (@Composable () -> Unit)?) {
    val colors = LocalKuiColors.current
    Box(
        modifier = Modifier.size(72.dp).background(colors.muted, CircleShape).border(1.dp, colors.border, CircleShape).clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) return@Box photo()
        // The circle keeps its size when someone picks a larger font, so the letters do too.
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density)) {
            KuiText(name.split(' ').take(2).joinToString("") { it.take(1) }, variant = KuiTextVariant.Heading)
        }
    }
}

@Composable
private fun Activity(profile: Profile, onEvent: (ProfileEvent) -> Unit, modifier: Modifier = Modifier) {
    val muted = LocalKuiColors.current.mutedForeground
    Column(modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        if (profile.numbers.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for ((number, label) in profile.numbers) {
                    Column(Modifier.widthIn(min = 88.dp).semantics(mergeDescendants = true) { }) {
                        KuiText(number, variant = KuiTextVariant.Heading)
                        KuiText(label, color = muted)
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KuiText("Activity", Modifier.semantics { heading() }, KuiTextVariant.Label)
            if (profile.activity.isEmpty()) {
                KuiText("Nothing here yet.", color = muted)
            } else {
                KuiItemGroup {
                    for (entry in profile.activity) {
                        KuiItem(
                            onClick = { onEvent(ProfileEvent.OpenActivity(entry.id)) },
                            trailing = { KuiText(entry.time, variant = KuiTextVariant.Caption, color = muted) },
                        ) {
                            KuiItemTitle(entry.title)
                            KuiItemDescription(entry.description)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadError(message: String, onRetry: () -> Unit) {
    val muted = LocalKuiColors.current.mutedForeground
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KuiIcon(KuiIcons.CloudOff, contentDescription = null, size = 24.dp, color = muted)
            KuiText(message, Modifier.widthIn(max = 320.dp), color = muted, textAlign = TextAlign.Center)
            KuiButton(onRetry, variant = KuiButtonVariant.Outline) { KuiButtonText("Try again") }
        }
    }
}

@Composable
private fun ProfileSkeleton(modifier: Modifier) {
    Column(
        modifier = modifier.widthIn(max = 560.dp).fillMaxWidth().padding(16.dp).semantics { contentDescription = "Loading" },
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            KuiSkeleton(Modifier.size(72.dp), CircleShape)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KuiSkeleton(Modifier.width(152.dp).height(24.dp))
                KuiSkeleton(Modifier.width(112.dp).height(14.dp))
            }
        }
        KuiSkeleton(Modifier.fillMaxWidth().height(56.dp))
        KuiSkeleton(Modifier.fillMaxWidth().height(200.dp))
    }
}
