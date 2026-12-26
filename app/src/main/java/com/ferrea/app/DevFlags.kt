package com.ferrea.app

import com.ferrea.BuildConfig

/**
 * Manual testing switches. Edit a value, then run the app from Android Studio.
 * Each flag is off in release builds, even if it is left set to true here.
 * The tip flags (supporter, owned tips, tips unavailable, preview tips, disc icons, support card)
 * do nothing while AppFeatures.TIPS_ENABLED is false.
 */
object DevFlags {
    /** Imports the debug ferrea_backup.json at launch, replacing all sets on every start. */
    val AUTO_LOAD_BACKUP = BuildConfig.DEBUG && false

    /** Shows the supporter badge and thank-you text. */
    val FORCE_SUPPORTER = BuildConfig.DEBUG && true

    /** Marks these tip ids as bought: "tip_warmup", "tip_working", "tip_top". */
    val FORCE_OWNED_TIPS: Set<String> = if (BuildConfig.DEBUG) emptySet() else emptySet()

    /** Shows the "Tips aren't available" message on the Support screen. */
    val FORCE_TIPS_UNAVAILABLE = BuildConfig.DEBUG && false

    /** Shows sample tips with made-up prices instead of asking Play. Buttons do nothing. */
    val FORCE_PREVIEW_TIPS = BuildConfig.DEBUG && true

    /** Uses weight plates instead of chevrons for the tip tiers on the Support screen. */
    val USE_DISC_TIP_ICONS = BuildConfig.DEBUG && false

    /**
     * Log screen controls docked on the tab bar: the Log button sits flush with square bottom
     * corners, sides keep their 16dp inset. With no exercise, the selector alone runs edge to
     * edge. Trial layout; decide after gym use.
     */
    val DOCKED_LOG_CONTROLS = BuildConfig.DEBUG && true

    /**
     * A clear button on the left of the Log screen's exercise selector, mirroring the warm-up
     * toggle, that unselects the exercise. For testing the empty Log state without a reinstall.
     */
    val SHOW_CLEAR_EXERCISE = BuildConfig.DEBUG && true

    /** Shows the welcome sheet at every launch. */
    val FORCE_ONBOARDING = BuildConfig.DEBUG && false

    /** Shows the support card on Trend, ignoring session count, supporter status and dismissal. */
    val FORCE_SUPPORT_CARD = BuildConfig.DEBUG && false
}
