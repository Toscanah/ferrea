package com.ferrea.domain.progression

import com.ferrea.domain.TimeUnits
import com.ferrea.domain.model.ExerciseSet
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

/** One finished week of the strength curve. */
data class StrengthWeek(
    val weekStart: LocalDate,
    /** The week's latest counted session: where the point sits in time. */
    val timestamp: Long,
    /** Change from the starting level, as a fraction: 0.12 is +12%. */
    val change: Float,
    /** At least [EngineDefaults.STRENGTH_GAP_WEEKS] after the point before it, so no line is claimed between them. */
    val followsGap: Boolean,
    /** Set when [followsGap] and not a single set was logged in between. */
    val pauseBefore: StrengthPause?
) {
    val nothingLoggedBefore: Boolean get() = pauseBefore != null
}

/** A stretch with nothing logged, from the last set before it to the first set after it. */
data class StrengthPause(val lastSetBefore: Long, val firstSetAfter: Long)

/**
 * A lift the curve is built from. [then] and [now] are its best sets (highest estimated 1RM, weights in kg)
 * in its own first weeks and in the stretch's latest weeks, and [change] is the difference between those two
 * estimates. All three are null when the lift is too new to compare or was not logged in the latest weeks.
 * They are the plain facts beside the fitted curve, not a breakdown of it: each lift runs from its own start.
 */
data class StrengthLift(
    val exerciseId: String,
    val sessions: Int,
    val then: ExerciseSet? = null,
    val now: ExerciseSet? = null,
    val change: Float? = null
)

/** How much of the curve is shown: [weeksBack] finished weeks, or all of it when null. */
enum class StrengthRange(val weeksBack: Long?) {
    ALL(null),
    SIX_MONTHS(EngineDefaults.STRENGTH_SIX_MONTH_WEEKS),
    EIGHT_WEEKS(EngineDefaults.STRENGTH_SHORT_RANGE_WEEKS)
}

data class StrengthCurve(
    /** Oldest first. */
    val weeks: List<StrengthWeek>,
    /**
     * The lifts over all of it: those with a [StrengthLift.change] first, largest rise first; the others
     * after, most sessions first.
     */
    val lifts: List<StrengthLift>,
    /** The Monday of the week the curve was built in, which the shorter ranges count back from. */
    val thisWeek: LocalDate,
    /** The same lifts compared over each shorter range on offer. */
    val liftsByRange: Map<StrengthRange, List<StrengthLift>> = emptyMap()
) {
    /** Where the curve ends, against its starting level. */
    val change: Float get() = weeks.last().change

    /**
     * The ranges worth offering: all of it, and each shorter one that leaves something out and still has
     * [EngineDefaults.STRENGTH_RANGE_MIN_WEEKS] weeks in it.
     */
    val ranges: List<StrengthRange>
        get() = StrengthRange.entries.filter { range ->
            val back = range.weeksBack ?: return@filter true
            val inside = since(back).size
            inside >= EngineDefaults.STRENGTH_RANGE_MIN_WEEKS && inside < weeks.size
        }

    /**
     * The weeks of [range], counted from its first one, which reads 0. This is the same line seen from a
     * later start, not a new fit. All of it, or a range that is not offered, opens with the starting point:
     * see [fromStart].
     */
    fun weeksIn(range: StrengthRange): List<StrengthWeek> {
        val back = range.weeksBack
        if (back == null || range !in ranges) return fromStart
        val inside = since(back)
        val zero = 1f + inside.first().change
        return inside.mapIndexed { index, week ->
            week.copy(
                change = (1f + week.change) / zero - 1f,
                // Nothing is drawn ahead of the first week, so it follows nothing.
                followsGap = index > 0 && week.followsGap,
                pauseBefore = week.pauseBefore.takeIf { index > 0 }
            )
        }
    }

    /**
     * Every week, with the first [EngineDefaults.STRENGTH_BASELINE_WEEKS] as one point at 0. Zero is their
     * average, so drawn one by one the first of them sat well below it (-6% on real history) and the line
     * began under zero. Zero at the first week alone was rejected: it counted the weeks spent finding
     * weights as strength gained (+41% against +33%).
     */
    private val fromStart: List<StrengthWeek>
        get() = listOf(weeks.first().copy(change = 0f, followsGap = false, pauseBefore = null)) +
            weeks.drop(EngineDefaults.STRENGTH_BASELINE_WEEKS)

    /** The lifts of [range], each from its best set in the range's first weeks to its best in the latest. */
    fun liftsIn(range: StrengthRange): List<StrengthLift> = liftsByRange[range] ?: lifts

    /** How many calendar weeks [liftsIn] compares at each end of [range]. */
    fun comparedWeeks(range: StrengthRange): Int {
        val shown = weeksIn(range)
        return comparedWeeksBetween(shown.first().weekStart, shown.last().weekStart)
    }

    private fun since(weeksBack: Long): List<StrengthWeek> {
        val from = thisWeek.minusWeeks(weeksBack)
        return weeks.filter { it.weekStart >= from }
    }
}

/**
 * Calendar weeks compared at each end of a stretch from [first] to [last]: the baseline weeks, fewer in a
 * short stretch so that the two ends never overlap.
 */
internal fun comparedWeeksBetween(first: LocalDate, last: LocalDate): Int {
    val span = ChronoUnit.WEEKS.between(first, last) + 1
    return minOf(EngineDefaults.STRENGTH_BASELINE_WEEKS.toLong(), span / 2).toInt().coerceAtLeast(1)
}

/**
 * The strength curve on Stats > Overview. Pure and stateless, like the other engines.
 *
 * Every session of a lift is its best estimated 1RM (the sets [TrendEngine] counts), in logarithms.
 * All lifts are fitted at once as `lift's own level + the week's level`: the week levels are the curve.
 * Because each lift has its own level, adding, dropping or swapping a lift does not move the line,
 * and no kilograms are ever added together. Sessions far from the fit count less (Huber weights), and
 * neighbouring weeks are linked by [EngineDefaults.STRENGTH_SMOOTHING] so one thin week cannot jump.
 *
 * The curve starts at the first counted set, so its zero does not move as time passes. A window of a
 * fixed length was used before: sliding past a break, it took its zero from the comeback and counted the
 * regain as progress. [StrengthCurve.weeksIn] shows the last stretch of the same line.
 *
 * Compounding the overall trend's weekly rate was tried and rejected: it cannot see a drop across a break and
 * then counts the regain as progress. Chaining week-to-week changes drifts.
 */
object StrengthCurveEngine {

    private class Session(val exerciseId: String, val week: LocalDate, val timestamp: Long, val logOneRepMax: Double)

    /**
     * [sets] are working sets (warm-ups are filtered before the engines). The curve runs from the first
     * of them to the last finished week before [today]. Null when there is too little to say: fewer than
     * [EngineDefaults.STRENGTH_MIN_WEEKS] weeks or [EngineDefaults.TREND_MIN_LIFTS] lifts.
     */
    fun build(
        sets: List<ExerciseSet>,
        formulaModel: OneRepMaxFormula,
        targetRepsByExercise: Map<String, Int>,
        today: LocalDate,
        zone: ZoneId
    ): StrengthCurve? {
        fun startOf(day: LocalDate): Long = day.atStartOfDay(zone).toInstant().toEpochMilli()
        fun weekOf(timestamp: Long): LocalDate =
            Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate().monday()

        // The running week waits: a week with one workout in it swings the end of the curve.
        val until = startOf(today.monday())
        val usable = sets
            .filter { it.timestamp < until && TrendEngine.isUsable(it, targetRepsByExercise[it.exerciseId]) }
            .groupBy { it.exerciseId }

        val sessions = usable
            .flatMap { (exerciseId, exerciseSets) ->
                val points = TrendEngine.sessionPoints(exerciseSets, formulaModel)
                if (!saysSomething(points)) emptyList() else points.map {
                    Session(exerciseId, weekOf(it.timestamp), it.timestamp, ln(it.oneRepMaxKg.toDouble()))
                }
            }
            .sortedWith(compareBy<Session> { it.timestamp }.thenBy { it.exerciseId })

        val counted = connectedToToday(sessions)
        val weeks = counted.map { it.week }.distinct().sorted()
        val lifts = counted.groupBy { it.exerciseId }
        if (weeks.size < EngineDefaults.STRENGTH_MIN_WEEKS || lifts.size < EngineDefaults.TREND_MIN_LIFTS) return null

        val levels = weekLevels(counted, weeks)
        val baseline = levels.take(EngineDefaults.STRENGTH_BASELINE_WEEKS).average()
        val latestInWeek = counted.groupBy { it.week }.mapValues { (_, inWeek) -> inWeek.maxOf { it.timestamp } }

        fun oneRepMax(set: ExerciseSet) = WorkoutMathEngine.calculateOneRepMax(set.weight, set.reps, formulaModel)
        fun bestIn(exerciseId: String, span: ClosedRange<LocalDate>): ExerciseSet? =
            usable[exerciseId].orEmpty().filter { weekOf(it.timestamp) in span }.maxByOrNull(::oneRepMax)

        /**
         * The lifts logged from [firstWeek] on, each from its best set in its own first weeks (from the week it
         * first appears in the stretch) to its best in the stretch's latest. The same number of calendar weeks at
         * both ends, so right after a break "now" holds nothing from before it. A lift whose first weeks would
         * reach into the latest ones is too new to compare and has no change; neither has one that was not
         * logged in the latest weeks. Comparing every lift with the stretch's first weeks left out the ones
         * started a little later, such as a bench first logged on day 20.
         */
        fun liftsFrom(firstWeek: LocalDate, lastWeek: LocalDate): List<StrengthLift> {
            val edge = comparedWeeksBetween(firstWeek, lastWeek) - 1L
            val nowWeeks = lastWeek.minusWeeks(edge)..lastWeek
            return lifts
                .mapNotNull { (exerciseId, own) ->
                    val inside = own.filter { it.week >= firstWeek }
                    val sessionsInside = inside.size
                    if (sessionsInside == 0) return@mapNotNull null
                    val ownFirst = inside.minOf { it.week }
                    val thenWeeks = ownFirst..ownFirst.plusWeeks(edge)
                    val separate = thenWeeks.endInclusive < nowWeeks.start
                    val then = if (separate) bestIn(exerciseId, thenWeeks) else null
                    val now = bestIn(exerciseId, nowWeeks)
                    if (then == null || now == null) {
                        StrengthLift(exerciseId, sessionsInside)
                    } else {
                        StrengthLift(exerciseId, sessionsInside, then, now, oneRepMax(now) / oneRepMax(then) - 1f)
                    }
                }
                .sortedWith(
                    compareByDescending<StrengthLift> { it.change != null }
                        .thenByDescending { it.change ?: 0f }
                        .thenByDescending { it.sessions }
                        .thenBy { it.exerciseId }
                )
        }

        return StrengthCurve(
            weeks = weeks.mapIndexed { index, week ->
                val previous = weeks.getOrNull(index - 1)
                val followsGap = previous != null && isGap(previous, week)
                val nothingBetween = followsGap &&
                    sets.none { it.timestamp >= startOf(previous.plusWeeks(1)) && it.timestamp < startOf(week) }
                StrengthWeek(
                    weekStart = week,
                    timestamp = latestInWeek.getValue(week),
                    change = (exp(levels[index] - baseline) - 1.0).toFloat(),
                    followsGap = followsGap,
                    pauseBefore = if (!nothingBetween) null else StrengthPause(
                        lastSetBefore = sets.filter { it.timestamp < startOf(week) }.maxOf { it.timestamp },
                        firstSetAfter = sets.filter { it.timestamp >= startOf(week) }.minOf { it.timestamp }
                    )
                )
            },
            lifts = liftsFrom(weeks.first(), weeks.last()),
            thisWeek = today.monday()
        ).let { curve ->
            // A row per lift for every shorter range on offer, built once here.
            val shown = curve.ranges.filter { it != StrengthRange.ALL }.associateWith { range ->
                val inside = curve.weeksIn(range)
                liftsFrom(inside.first().weekStart, inside.last().weekStart)
            }
            curve.copy(liftsByRange = shown)
        }
    }

    private fun LocalDate.monday(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private fun isGap(previous: LocalDate, next: LocalDate): Boolean =
        ChronoUnit.WEEKS.between(previous, next) >= EngineDefaults.STRENGTH_GAP_WEEKS

    /** The overall trend's rule for a lift: enough sessions, spread over enough days. */
    private fun saysSomething(points: List<TrendPoint>): Boolean =
        points.size >= EngineDefaults.TREND_MIN_SESSIONS &&
            points.last().timestamp - points.first().timestamp >=
            EngineDefaults.TREND_MIN_SPAN_DAYS * TimeUnits.DAY_MS

    /**
     * Two stretches can only be compared through lifts logged on both sides. Walking back from the latest
     * week, the curve stops where fewer than [EngineDefaults.TREND_MIN_LIFTS] lifts cross over while at
     * least that many carry on after it for two weeks or more: a change of program. A thin week or two,
     * with few familiar lifts, cuts nothing. Lifts left with a single week after a cut link nothing and
     * are dropped.
     */
    private fun connectedToToday(sessions: List<Session>): List<Session> {
        val weeks = sessions.map { it.week }.distinct().sorted()
        val spans = sessions.groupBy { it.exerciseId }.values.map { own -> own.minOf { it.week } to own.maxOf { it.week } }

        /** The sessions from [week] on, of the lifts logged in at least two different weeks since then. */
        fun linkingSince(week: LocalDate): List<Session> {
            val kept = sessions.filter { it.week >= week }
            val linking = kept.groupBy { it.exerciseId }
                .filterValues { own -> own.any { it.week != own.first().week } }
                .keys
            return kept.filter { it.exerciseId in linking }
        }

        var start = 0
        for (index in weeks.lastIndex downTo 1) {
            val crossing = spans.count { (first, last) -> first <= weeks[index - 1] && last >= weeks[index] }
            if (crossing >= EngineDefaults.TREND_MIN_LIFTS) continue
            // Rare, so the cost of looking ahead is paid only here.
            val carryingOn = linkingSince(weeks[index]).distinctBy { it.exerciseId }.size
            if (carryingOn >= EngineDefaults.TREND_MIN_LIFTS) {
                start = index
                break
            }
        }
        return weeks.getOrNull(start)?.let { linkingSince(it) }.orEmpty()
    }

    /**
     * Fits `log 1RM = lift level + week level` by alternating between the two until they settle. The
     * first week's level is held at 0, since only differences between weeks mean anything.
     */
    private fun weekLevels(sessions: List<Session>, weeks: List<LocalDate>): List<Double> {
        val liftIds = sessions.map { it.exerciseId }.distinct()
        val lift = IntArray(sessions.size) { liftIds.indexOf(sessions[it].exerciseId) }
        val weekIndex = weeks.withIndex().associate { it.value to it.index }
        val week = IntArray(sessions.size) { weekIndex.getValue(sessions[it].week) }
        val value = DoubleArray(sessions.size) { sessions[it].logOneRepMax }
        val ofLift = liftIds.indices.map { l -> sessions.indices.filter { lift[it] == l } }
        val ofWeek = weeks.indices.map { w -> sessions.indices.filter { week[it] == w } }

        val liftLevel = DoubleArray(liftIds.size)
        val weekLevel = DoubleArray(weeks.size)
        val trust = DoubleArray(sessions.size) { 1.0 }

        repeat(EngineDefaults.STRENGTH_ITERATIONS) { iteration ->
            ofLift.forEachIndexed { l, own ->
                liftLevel[l] = own.sumOf { trust[it] * (value[it] - weekLevel[week[it]]) } / own.sumOf { trust[it] }
            }
            weeks.indices.forEach { w ->
                var sum = ofWeek[w].sumOf { trust[it] * (value[it] - liftLevel[lift[it]]) }
                var total = ofWeek[w].sumOf { trust[it] }
                for (neighbour in intArrayOf(w - 1, w + 1)) {
                    if (neighbour !in weeks.indices) continue
                    // The link weakens with the calendar distance, so a break is free to show a step.
                    val apart = abs(ChronoUnit.DAYS.between(weeks[w], weeks[neighbour])) / 7.0
                    val pull = EngineDefaults.STRENGTH_SMOOTHING / apart
                    sum += pull * weekLevel[neighbour]
                    total += pull
                }
                weekLevel[w] = sum / total
            }
            val shift = weekLevel[0]
            for (w in weekLevel.indices) weekLevel[w] -= shift
            for (l in liftLevel.indices) liftLevel[l] += shift

            // The first rounds fit plainly; after that, sessions far from the fit are trusted less.
            if (iteration >= EngineDefaults.STRENGTH_PLAIN_ITERATIONS) {
                val miss = DoubleArray(sessions.size) { abs(value[it] - liftLevel[lift[it]] - weekLevel[week[it]]) }
                val spread = max(MAD_TO_SIGMA * miss.sortedArray()[miss.size / 2], EngineDefaults.STRENGTH_MIN_SPREAD)
                for (i in trust.indices) {
                    trust[i] = min(1.0, EngineDefaults.STRENGTH_OUTLIER_CUTOFF * spread / max(miss[i], 1e-9))
                }
            }
        }
        return weekLevel.toList()
    }

    /** Turns a median absolute deviation into a standard deviation for normally spread data. */
    private const val MAD_TO_SIGMA = 1.4826
}
