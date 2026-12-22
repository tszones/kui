package dev.kui.screens.dashboard01

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

// Numbers as they are written in the United States. For other places, use the formatter of your platform here.

/** "$1,284", or "$24.50" with [cents]. */
internal fun dollars(amount: Double, cents: Boolean = false): String {
    val total = (abs(amount) * 100).roundToLong()
    val whole = if (cents) total / 100 else abs(amount).roundToLong()
    val grouped = whole.toString().reversed().chunked(3).joinToString(",").reversed()
    val rest = if (cents) "." + (total % 100).toString().padStart(2, '0') else ""
    return "${if (amount < 0) "-" else ""}$$grouped$rest"
}

/** "+12.4%" */
internal fun percent(change: Double): String {
    val tenths = (abs(change) * 1000).roundToInt()
    return "${if (change < 0) "−" else "+"}${tenths / 10}.${tenths % 10}%"
}
