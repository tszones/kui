package dev.kui.examples

import androidx.compose.runtime.Composable

/** One example. [name] is the name of its function. */
class Example(val name: String, val content: @Composable () -> Unit)

/** The examples of one component, in the order of its [file], such as `InputOtp.kt`. */
class ExampleGroup(val title: String, val file: String, val examples: List<Example>)
