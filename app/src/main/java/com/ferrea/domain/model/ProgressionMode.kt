package com.ferrea.domain.model

const val DEFAULT_REPS_CEILING = 20

/** Where a timed exercise's target stops rising, in seconds, unless the exercise sets its own. */
const val DEFAULT_DURATION_CEILING_SECONDS = 120

/** The range a timed exercise's ceiling can be set to, in seconds. */
const val MIN_DURATION_CEILING_SECONDS = 10
const val MAX_DURATION_CEILING_SECONDS = 600

enum class ProgressionMode {
    WEIGHT_REPS,
    REPS_ONLY,

    /** Holds such as a plank: no weight and no reps, the number that counts is the seconds. */
    TIMED
}
