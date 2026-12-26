package com.ferrea.domain

/** Lengths of time in milliseconds, so no file spells out its own `24 * 60 * 60 * 1000`. */
object TimeUnits {
    const val SECOND_MS = 1_000L
    const val MINUTE_MS = 60 * SECOND_MS
    const val HOUR_MS = 60 * MINUTE_MS
    const val DAY_MS = 24 * HOUR_MS
}
