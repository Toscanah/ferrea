package com.ferrea.domain.stats

import com.ferrea.domain.model.ExerciseSet
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/** The month with the most tonnage, and how many of it the lifetime total makes. */
data class HeaviestMonth(
    val month: YearMonth,
    val tonnageKg: Float,
    /** Lifetime tonnage divided by [tonnageKg]. */
    val times: Float
)

/**
 * Compares the lifetime tonnage with the user's own heaviest calendar month, for the line under the Tonnage
 * screen's total. Null while there is too little history for it to say anything, so the caller falls back to
 * the object comparison: under [MIN_HISTORY_DAYS] since the first set, or when the total is under [MIN_TIMES]
 * of that month. Warm-ups are excluded; weights stay in kg.
 */
fun heaviestMonthComparison(
    sets: List<ExerciseSet>,
    zone: ZoneId,
    nowMillis: Long
): HeaviestMonth? {
    val working = sets.filter { !it.isWarmup && it.weight > 0f }
    val first = working.minOfOrNull { it.timestamp } ?: return null
    if (nowMillis - first < MIN_HISTORY_DAYS * MILLIS_PER_DAY) return null

    val byMonth = working.groupBy { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) }
        .mapValues { (_, monthSets) -> monthSets.sumOf { (it.weight * it.reps).toDouble() }.toFloat() }
    val best = byMonth.maxByOrNull { it.value } ?: return null
    if (best.value <= 0f) return null

    val times = byMonth.values.sum() / best.value
    if (times < MIN_TIMES) return null
    return HeaviestMonth(best.key, best.value, times)
}

private const val MIN_HISTORY_DAYS = 180L
private const val MIN_TIMES = 2f
private const val MILLIS_PER_DAY = 24L * 60 * 60 * 1000
