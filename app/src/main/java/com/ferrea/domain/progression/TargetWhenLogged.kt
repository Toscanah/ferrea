package com.ferrea.domain.progression

import com.ferrea.domain.model.ExerciseSet

/**
 * The rep target in force when the newest of these sets was logged, or [current] when it did not record one.
 * Anything that looks back at a past session uses this, so changing a target never rewrites what was achieved;
 * what to lift next always uses the current target.
 */
fun List<ExerciseSet>.targetRepsWhenLogged(current: Int): Int =
    maxByOrNull { it.timestamp }?.targetRepsAtLog ?: current
