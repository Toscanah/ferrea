package com.ferrea.feature.logging.components

import com.ferrea.domain.model.ExerciseSet

/**
 * The number each working set shows, by set id. Warm-ups take no number, so "Set 1" is the first of
 * the planned sets, as on the plan bar.
 */
internal fun workingSetNumbers(oldestFirst: List<ExerciseSet>): Map<Long, Int> =
    oldestFirst.filterNot { it.isWarmup }
        .mapIndexed { index, set -> set.id to index + 1 }
        .toMap()
