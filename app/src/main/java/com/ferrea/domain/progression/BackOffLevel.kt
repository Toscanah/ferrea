package com.ferrea.domain.progression

/**
 * How heavy the suggested back-off is, as the fraction of the weight the latest working set implies at the
 * target reps. STANDARD (90%) is the coaching convention and the default; the other two exist because how
 * much lighter a back-off should be depends on how the lifter trains (a drop-set style wants more, a
 * back-off-volume style wants less). Display only: it never changes targets or progression.
 */
enum class BackOffLevel(val fraction: Float, val minSteps: Int) {
    LIGHTER(0.85f, EngineDefaults.BACK_OFF_MIN_STEPS),
    STANDARD(0.90f, EngineDefaults.BACK_OFF_MIN_STEPS),

    /**
     * One step down is enough. With two, a back-off on coarse steps (cable stacks, 5kg jumps) was already at
     * the minimum, so the choice changed nothing on about half of the lifts of the developer's history. The
     * effort-based ideal still decides how far down it goes after a hard set.
     */
    HEAVIER(0.95f, EngineDefaults.BACK_OFF_MIN_STEPS_HEAVIER);

    companion object {
        fun fromString(value: String?): BackOffLevel =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: STANDARD
    }
}
