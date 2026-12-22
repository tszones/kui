package dev.kui.showcase.mobile

import androidx.compose.runtime.Composable
import dev.kui.examples.Example
import dev.kui.examples.ExampleGroups
import dev.kui.examples.ScreenPreviews
import dev.kui.showcase.mobile.screens.ComponentScreen
import dev.kui.showcase.mobile.screens.MembersScreen
import dev.kui.showcase.mobile.screens.SettingsScreen
import dev.kui.showcase.mobile.screens.SignInScreen

/** A page that the home screen links to. */
internal sealed class Destination(val name: String) {
    val slug: String = name.lowercase().replace(' ', '-')

    @Composable
    abstract fun Content(state: ShowcaseState)
}

/** A component and its examples, which the page shows one at a time. */
internal class ComponentPage(
    name: String,
    val examples: List<Example>,
) : Destination(name) {
    @Composable
    override fun Content(state: ShowcaseState) = ComponentScreen(this, state)
}

/** A complete screen built from several components. */
internal class ScreenPage(
    name: String,
    val screen: @Composable (Destination, ShowcaseState) -> Unit,
) : Destination(name) {
    @Composable
    override fun Content(state: ShowcaseState) = screen(this, state)
}

/** One page per file in the `examples` module. */
internal val Components: List<ComponentPage> = ExampleGroups.map { ComponentPage(it.title, it.examples) }

internal val Screens: List<ScreenPage> = listOf(
    ScreenPage("Sign in") { page, state -> SignInScreen(page, state) },
    ScreenPage("Settings") { page, state -> SettingsScreen(page, state) },
    ScreenPage("Members") { page, state -> MembersScreen(page, state) },
)

/** The screens of the registry, as somebody gets them. They fill the window, so the back gesture is the way home. */
internal val RegistryScreens: List<ScreenPage> = ScreenPreviews.map { screen -> ScreenPage(screen.name) { _, _ -> screen.content() } }

internal val Destinations: List<Destination> = Components + Screens + RegistryScreens
