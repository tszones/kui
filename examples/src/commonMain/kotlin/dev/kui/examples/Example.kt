package dev.kui.examples

import androidx.compose.runtime.Composable

/**
 * One example. [name] is the name of its function, and [title] the heading above it on the site. The main example of a
 * component has no heading, so its title is empty.
 */
class Example(val name: String, val title: String = "", val content: @Composable () -> Unit)

/**
 * The examples of one component, in the order of its file.
 *
 * @property slug the last part of the address of its page, and what `kui add` calls it.
 * @property description what its page says below the title.
 */
class ExampleGroup(val title: String, val slug: String, val description: String, val examples: List<Example>)
