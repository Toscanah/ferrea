package com.ferrea.core.designsystem

/** The app's opacity levels, so that "muted" means the same thing on every screen. */
object AppAlpha {
    /** Soft tint on a surface, such as an icon bubble or the warm-up toggle. */
    const val Tint = 0.12f

    /** Dividers and hairlines. */
    const val Divider = 0.2f

    /** Disabled content and inactive decoration. */
    const val Disabled = 0.38f

    /** Tinted containers and large placeholder icons. */
    const val Half = 0.5f

    /** Secondary text that must stay readable. */
    const val Muted = 0.7f

    /** Slightly softened content and translucent controls. */
    const val Strong = 0.85f
}
