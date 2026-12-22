package dev.kui.components.item

/** Visual variants for [KuiItem]. Inside a [KuiItemGroup] the group draws the frame instead. */
enum class KuiItemVariant {
    /** No background or border until the row is hovered, pressed, or selected. */
    Default,

    /** A border around the row. */
    Outline,

    /** A subtle background. */
    Muted,
}
