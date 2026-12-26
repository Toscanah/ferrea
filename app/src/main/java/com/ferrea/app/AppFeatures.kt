package com.ferrea.app

/**
 * Product switches that apply to release builds too, unlike [DevFlags].
 */
object AppFeatures {
    /**
     * Optional tips through Play Billing: the Support screen, the sidebar entry, the support card
     * on Stats and the supporter badge. Off for v1, which launches free; earning money would need
     * an Italian tax setup first. When off, billing never connects. The code and tiers stay ready.
     */
    const val TIPS_ENABLED = false

    /**
     * Personal use: a small floating icon on Stats > Overview opens a sheet with the numbers behind
     * the overall trend. Off since the strength card replaced the trend banner; it explains nothing
     * on screen any more.
     */
    const val SCORE_DETAILS_ENABLED = false
}
