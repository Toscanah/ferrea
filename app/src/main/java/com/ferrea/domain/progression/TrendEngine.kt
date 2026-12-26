package com.ferrea.domain.progression

import com.ferrea.domain.TimeUnits
import com.ferrea.domain.model.ExerciseSet
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.exp
import kotlin.math.ln

/** Why a lift took no part in the overall trend. */
enum class TrendSkip { NO_RECENT_SESSION, TOO_FEW_SESSIONS, TOO_SHORT_SPAN }

/** One session of a lift: when it started and its best estimated 1RM, in kg as stored. */
data class TrendPoint(val timestamp: Long, val oneRepMaxKg: Float)

/** One lift's trend line over the window. Rates are fractions per week: 0.01 is +1% a week. */
data class TrendLift(
    val exerciseId: String,
    val points: List<TrendPoint>,
    /** The fitted rate before the cap; null when the lift was left out. */
    val weeklyChange: Float?,
    /** [weeklyChange] limited to the cap, which is what counts; null when the lift was left out. */
    val cappedWeeklyChange: Float?,
    /** How much the lift counts in the weighted median: its sessions, up to a cap. */
    val weight: Int,
    val skipped: TrendSkip?
)

data class TrendBreakdown(
    val windowStart: LocalDate,
    val today: LocalDate,
    /** Sets that passed the filters (inside the window, weighted, a reliable rep count). */
    val usedSetCount: Int,
    val lifts: List<TrendLift>,
    /** The weighted median of the counted lifts' rates; null when too few lifts count. */
    val medianWeeklyChange: Float?,
    /** The ladder step for [medianWeeklyChange]; null when there is nothing to say yet. */
    val statusStep: Int?,
    val liftsCounted: Int,
    /** Lifts logged in the last week; zero means the trend reads "Resting". */
    val activeExercises: Int
)

/**
 * The overall trend. Pure and stateless, like the progression engine. Stats no longer shows it, but its
 * counted sets and session points feed the strength curve, and its trend line the Stats export.
 *
 * For each lift: the best estimated 1RM of each session over the last [EngineDefaults.TREND_WINDOW_DAYS]
 * days, a trend line through them (Theil-Sen: the median slope over every pair of sessions, so one odd
 * session cannot tilt it) and the line's rate as percent per week. The overall trend is the median of the lifts'
 * rates, weighted by how many sessions each has. A long break needs no special case: sessions older
 * than the window simply drop out, and the return reads as the rise it is.
 *
 * Callers pass working sets only; warm-ups are filtered before the engines.
 */
object TrendEngine {

    /**
     * [targetRepsByExercise]: each exercise's target reps. A set counts when it has at least as many
     * reps as a working set of that exercise (half the target, never fewer than
     * [EngineDefaults.TREND_MIN_REPS]), the same floor progression uses; an exercise missing from the
     * map falls back to the global floor.
     */
    fun analyze(
        sets: List<ExerciseSet>,
        formulaModel: OneRepMaxFormula,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        targetRepsByExercise: Map<String, Int> = emptyMap()
    ): TrendBreakdown {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val windowStartDate = today.minusDays(EngineDefaults.TREND_WINDOW_DAYS)
        val windowStart = windowStartDate.atStartOfDay(zone).toInstant().toEpochMilli()

        val used = sets.filter {
            it.timestamp in windowStart..nowMillis && isUsable(it, targetRepsByExercise[it.exerciseId])
        }

        val lifts = used.groupBy { it.exerciseId }.map { (exerciseId, exerciseSets) ->
            liftOf(exerciseId, exerciseSets, formulaModel, nowMillis)
        }

        val counted = lifts.filter { it.skipped == null }
        val median = if (counted.size >= EngineDefaults.TREND_MIN_LIFTS) {
            weightedMedian(counted.map { it.cappedWeeklyChange!! to it.weight })
        } else {
            null
        }

        return TrendBreakdown(
            windowStart = windowStartDate,
            today = today,
            usedSetCount = used.size,
            lifts = lifts,
            medianWeeklyChange = median,
            statusStep = median?.let(::statusStepFor),
            liftsCounted = counted.size,
            activeExercises = activeExercisesCount(sets, nowMillis, zone)
        )
    }

    /** How many different lifts were logged in the last [EngineDefaults.RESTING_WINDOW_DAYS] days. */
    fun activeExercisesCount(
        sets: List<ExerciseSet>,
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Int {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val recentStart = today.minusDays(EngineDefaults.RESTING_WINDOW_DAYS).atStartOfDay(zone).toInstant().toEpochMilli()
        return sets.filter { it.timestamp >= recentStart }.map { it.exerciseId }.distinct().size
    }

    fun statusStepFor(weeklyChange: Float): Int = when {
        weeklyChange <= EngineDefaults.TREND_STRONG_DECREASE -> -2
        weeklyChange <= EngineDefaults.TREND_DECREASE -> -1
        weeklyChange >= EngineDefaults.TREND_LARGE_INCREASE -> 3
        weeklyChange >= EngineDefaults.TREND_STRONG_INCREASE -> 2
        weeklyChange >= EngineDefaults.TREND_INCREASE -> 1
        else -> 0
    }

    /**
     * Whether a set can say something about strength: it has a weight and its reps run from a working
     * set of the exercise (half of its target, at least [EngineDefaults.TREND_MIN_REPS]) up to
     * [EngineDefaults.TREND_MAX_REPS], or up to the floor itself when that is higher. The target is the one the
     * set was logged with; [targetReps] (today's) stands in for a set that did not record one.
     */
    fun isUsable(set: ExerciseSet, targetReps: Int?): Boolean {
        val floor = maxOf((set.targetRepsAtLog ?: targetReps ?: 0) / 2, EngineDefaults.TREND_MIN_REPS)
        return set.weight > 0f && set.reps in floor..maxOf(floor, EngineDefaults.TREND_MAX_REPS)
    }

    /** One point per session: when it started and its best estimated 1RM. Pass only usable sets. */
    fun sessionPoints(usableSets: List<ExerciseSet>, formulaModel: OneRepMaxFormula): List<TrendPoint> {
        if (usableSets.isEmpty()) return emptyList()
        return usableSets.sortedByDescending { it.timestamp }
            .groupIntoSessions(EngineDefaults.SESSION_THRESHOLD_MS)
            .map { session ->
                TrendPoint(
                    timestamp = session.minOf { it.timestamp },
                    oneRepMaxKg = session.maxOf { WorkoutMathEngine.calculateOneRepMax(it.weight, it.reps, formulaModel) }
                )
            }
            .sortedBy { it.timestamp }
    }

    /**
     * How much a lift's estimated 1RM changed over the last [weeks] weeks along its trend line, as a
     * fraction (0.04 is +4%); null when the window holds fewer than [EngineDefaults.TREND_MIN_SESSIONS]
     * sessions or they span less than [EngineDefaults.TREND_MIN_SPAN_DAYS] days. The same line the
     * overall trend uses, so a single odd session cannot move it.
     */
    fun fittedChange(points: List<TrendPoint>, weeks: Int, nowMillis: Long): Float? {
        val from = nowMillis - weeks * 7L * TimeUnits.DAY_MS
        val inWindow = points.filter { it.timestamp in from..nowMillis }
        if (inWindow.size < EngineDefaults.TREND_MIN_SESSIONS) return null
        val spanDays = (inWindow.last().timestamp - inWindow.first().timestamp).toDouble() / TimeUnits.DAY_MS
        if (spanDays < EngineDefaults.TREND_MIN_SPAN_DAYS) return null
        val weekly = weeklyRate(inWindow) ?: return null
        return Math.pow(1.0 + weekly, weeks.toDouble()).toFloat() - 1f
    }

    private fun liftOf(
        exerciseId: String,
        exerciseSets: List<ExerciseSet>,
        formulaModel: OneRepMaxFormula,
        nowMillis: Long
    ): TrendLift {
        val points = sessionPoints(exerciseSets, formulaModel)

        val weight = points.size.coerceAtMost(EngineDefaults.TREND_WEIGHT_CAP)
        val spanDays = (points.last().timestamp - points.first().timestamp).toDouble() / TimeUnits.DAY_MS
        val sinceLastMs = nowMillis - points.last().timestamp

        val skip = when {
            sinceLastMs > EngineDefaults.TREND_RECENT_DAYS * TimeUnits.DAY_MS -> TrendSkip.NO_RECENT_SESSION
            points.size < EngineDefaults.TREND_MIN_SESSIONS -> TrendSkip.TOO_FEW_SESSIONS
            spanDays < EngineDefaults.TREND_MIN_SPAN_DAYS -> TrendSkip.TOO_SHORT_SPAN
            else -> null
        }
        val rate = if (skip == null) weeklyRate(points) else null
        val capped = rate?.coerceIn(-EngineDefaults.TREND_MAX_WEEKLY_CHANGE, EngineDefaults.TREND_MAX_WEEKLY_CHANGE)

        return TrendLift(
            exerciseId = exerciseId,
            points = points,
            weeklyChange = rate,
            cappedWeeklyChange = capped,
            weight = weight,
            skipped = if (skip == null && rate == null) TrendSkip.TOO_SHORT_SPAN else skip
        )
    }

    /** Theil-Sen on the log of the estimate, as a fraction per week; null when no two sessions are a day apart. */
    internal fun weeklyRate(points: List<TrendPoint>): Float? {
        val slopes = ArrayList<Double>()
        for (i in points.indices) {
            for (j in i + 1 until points.size) {
                val days = (points[j].timestamp - points[i].timestamp).toDouble() / TimeUnits.DAY_MS
                if (days < 1.0) continue
                slopes += (ln(points[j].oneRepMaxKg.toDouble()) - ln(points[i].oneRepMaxKg.toDouble())) / days
            }
        }
        if (slopes.isEmpty()) return null
        slopes.sort()
        val perDay = if (slopes.size % 2 == 1) slopes[slopes.size / 2]
        else (slopes[slopes.size / 2 - 1] + slopes[slopes.size / 2]) / 2.0
        return (exp(perDay * 7.0) - 1.0).toFloat()
    }

    /** The first value at which the running weight reaches half of the total. */
    internal fun weightedMedian(valuesWithWeights: List<Pair<Float, Int>>): Float {
        val sorted = valuesWithWeights.sortedBy { it.first }
        val total = sorted.sumOf { it.second }
        var running = 0
        for ((value, weight) in sorted) {
            running += weight
            if (running * 2 >= total) return value
        }
        return sorted.last().first
    }
}
