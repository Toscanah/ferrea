package com.ferrea.domain.stats

import com.ferrea.domain.TimeUnits
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.model.Category
import com.ferrea.domain.model.Equipment
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.progression.MetricReason
import com.ferrea.domain.progression.OneRepMaxFormula
import com.ferrea.domain.progression.PersonalRecords
import com.ferrea.domain.progression.TrendEngine
import com.ferrea.domain.progression.WorkoutEngine
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.domain.progression.groupIntoSessions
import com.ferrea.domain.progression.targetRepsWhenLogged
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.units.fromKg
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/**
 * A set in the display unit. Reps-only sets have weight 0; a timed set has weight 0, reps 0 and
 * its [durationSeconds].
 */
data class SetSummary(val weight: Float, val reps: Int, val durationSeconds: Int? = null)

data class PrEntry(val date: LocalDate, val set: SetSummary)

data class StatsOverview(
    val lifetimeTonnage: Int,
    val totalSessions: Int,
    val daysTrained: Int,
    val firstTrainingDate: LocalDate?,
    val lastTrainingDate: LocalDate?,
    val sessionsPerWeekLast4Weeks: Float,
    val sessionsPerWeekLast12Weeks: Float,
    val exercisesAtNewTarget: Int,
    val exercisesAtSameTarget: Int,
)

data class ExerciseSummary(
    val name: String,
    val category: Category,
    val equipment: Equipment,
    val progressionMode: ProgressionMode,
    val targetReps: Int,
    val archived: Boolean,
    /** NEW_TARGET, SAME_TARGET, TARGET_CLEARED_TODAY or NO_DATA. */
    val status: String,
    /** Weight is null for reps-only exercises; the whole target is null before a baseline exists. */
    val currentTargetWeight: Float?,
    val currentTargetReps: Int?,
    /** The target of a timed exercise, in seconds; null for every other exercise. */
    val currentTargetSeconds: Int? = null,
    val lastSessionDate: LocalDate,
    val lastSessionTopSet: SetSummary,
    val est1RmNow: Float?,
    val est1RmChangePct4Weeks: Float?,
    val est1RmChangePct12Weeks: Float?,
    val sessionsWithoutProgress: Int,
    val isPlateau: Boolean,
    val daysSinceLastPr: Int,
    val allTimeBest: SetSummary,
    val allTimeBestDate: LocalDate,
    val totalSessions: Int,
    val avgWorkingSetsPerSession: Float,
    val sessionsPerWeekLast12Weeks: Float,
    val prHistory: List<PrEntry>,
)

data class WeekTonnage(val weekStart: LocalDate, val tonnage: Int)

data class StatsSummary(
    val unit: UnitSystem,
    val overview: StatsOverview,
    val exercises: List<ExerciseSummary>,
    /** Oldest first, Monday-based weeks; the last entry is the current, partial week. */
    val weeklyTonnage: List<WeekTonnage>,
    /** Average working sets per week over the last 4 weeks, by muscle category. */
    val setsPerCategoryPerWeek: Map<Category, Float>,
    /** Names of active exercises at or over the plateau threshold. */
    val stalledExercises: List<String>,
    /** The settings the numbers were computed with, so a reader can quote them. */
    val plateauThresholdSessions: Int = 0,
    val oneRepMaxFormula: OneRepMaxFormula = OneRepMaxFormula.EPLEY,
)

/**
 * Builds the Stats export from logged sets. Pure: no Android, no clock, no locale.
 *
 * Warm-ups are excluded. Weights come out in [unit]. [progressionOf] returns the engine state in
 * the display unit (the same state the app shows), used for status, target, plateau and PR age.
 */
object StatsSummaryBuilder {

    const val RECENT_WEEKS = 4
    const val TREND_WEEKS = 12

    fun build(
        exercises: List<Exercise>,
        sets: List<ExerciseSet>,
        unit: UnitSystem,
        progressionOf: (Exercise) -> ProgressionState,
        plateauThreshold: Int,
        formula: OneRepMaxFormula,
        now: Long,
        zone: ZoneId,
    ): StatsSummary {
        val working = sets
            .filter { !it.isWarmup }
            .map { it.copy(weight = unit.fromKg(it.weight)) }
        val byExercise = working.groupBy { it.exerciseId }

        fun dateOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        val recentStart = now - RECENT_WEEKS * 7 * TimeUnits.DAY_MS
        val trendStart = now - TREND_WEEKS * 7 * TimeUnits.DAY_MS

        // Each summary with whether the overview counts it, by the same rule as the lists on Stats.
        val summaries = exercises.mapNotNull { exercise ->
            val exSets = byExercise[exercise.id].orEmpty()
            if (exSets.isEmpty()) return@mapNotNull null
            val state = progressionOf(exercise)
            val listed = isListedInProgress(exercise, state, exSets.maxOf { it.timestamp }, now)
            summarizeExercise(exercise, exSets, state, plateauThreshold, formula, now, ::dateOf) to listed
        }.sortedByDescending { it.first.lastSessionDate }
        val exerciseSummaries = summaries.map { it.first }

        // Sessions across all exercises: sets less than 4 hours apart form one session.
        val allSessions = working.sortedByDescending { it.timestamp }
            .groupIntoSessions(EngineDefaults.SESSION_THRESHOLD_MS)
            .filter { it.isNotEmpty() }
        val sessionStarts = allSessions.map { session -> session.minOf { it.timestamp } }

        val active = summaries.filter { it.second }.map { it.first }
        val overview = StatsOverview(
            lifetimeTonnage = working.sumOf { (it.weight * it.reps).toDouble() }.roundToInt(),
            totalSessions = allSessions.size,
            daysTrained = working.map { dateOf(it.timestamp) }.distinct().size,
            firstTrainingDate = working.minOfOrNull { it.timestamp }?.let(::dateOf),
            lastTrainingDate = working.maxOfOrNull { it.timestamp }?.let(::dateOf),
            sessionsPerWeekLast4Weeks = perWeek(sessionStarts.count { it > recentStart }, RECENT_WEEKS),
            sessionsPerWeekLast12Weeks = perWeek(sessionStarts.count { it > trendStart }, TREND_WEEKS),
            exercisesAtNewTarget = active.count { it.status == "NEW_TARGET" },
            exercisesAtSameTarget = active.count { it.status == "SAME_TARGET" },
        )

        // Weekly tonnage, Monday-based, the current week last.
        val thisMonday = dateOf(now).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weeklyTonnage = (TREND_WEEKS - 1 downTo 0).map { weeksBack ->
            val weekStart = thisMonday.minusWeeks(weeksBack.toLong())
            val weekEnd = weekStart.plusWeeks(1)
            val tonnage = working
                .filter { val d = dateOf(it.timestamp); !d.isBefore(weekStart) && d.isBefore(weekEnd) }
                .sumOf { (it.weight * it.reps).toDouble() }
            WeekTonnage(weekStart, tonnage.roundToInt())
        }

        val categoryOf = exercises.associate { it.id to it.category }
        val setsPerCategoryPerWeek = working
            .filter { it.timestamp > recentStart }
            .groupBy { categoryOf[it.exerciseId] ?: Category.OTHER }
            .mapValues { (_, list) -> perWeek(list.size, RECENT_WEEKS) }
            .toSortedMap()

        return StatsSummary(
            unit = unit,
            overview = overview,
            exercises = exerciseSummaries,
            weeklyTonnage = weeklyTonnage,
            setsPerCategoryPerWeek = setsPerCategoryPerWeek,
            stalledExercises = active.filter { it.isPlateau }.map { it.name },
            plateauThresholdSessions = plateauThreshold,
            oneRepMaxFormula = formula,
        )
    }

    private fun summarizeExercise(
        exercise: Exercise,
        exSets: List<ExerciseSet>,
        state: ProgressionState,
        plateauThreshold: Int,
        formula: OneRepMaxFormula,
        now: Long,
        dateOf: (Long) -> LocalDate,
    ): ExerciseSummary {
        val isTimed = exercise.progressionMode == ProgressionMode.TIMED
        // Reps-only and timed exercises have no weight: no 1RM, and the best is the biggest single number.
        val isRepsOnly = exercise.progressionMode == ProgressionMode.REPS_ONLY || isTimed
        val metric: (ExerciseSet) -> Int = if (isTimed) { set -> set.durationSeconds ?: 0 } else { set -> set.reps }
        fun summaryOf(set: ExerciseSet) =
            SetSummary(set.weight, set.reps, if (isTimed) (set.durationSeconds ?: 0) else null)
        // Heaviest, then most reps; for reps-only and timed, the biggest number.
        val bestOrder: Comparator<ExerciseSet> =
            if (isRepsOnly) compareBy { metric(it) } else compareBy<ExerciseSet>({ it.weight }, { it.reps })

        val sessions = exSets.sortedByDescending { it.timestamp }
            .groupIntoSessions(EngineDefaults.SESSION_THRESHOLD_MS)
            .filter { it.isNotEmpty() }
        // Only sessions with a working set count as sessions of this exercise (see countWorkingSessions).
        val counted = countWorkingSessions(exSets, exercise.preferredTargetReps, isRepsOnly).sessions
        val lastSession = sessions.first()
        // The session's top set is the heaviest working set, as in the engine: a heavy single is not one.
        val workingSetReps = maxOf(lastSession.targetRepsWhenLogged(exercise.preferredTargetReps) / 2, EngineDefaults.QUALITY_FLOOR)
        val topCandidates = if (isRepsOnly) lastSession else lastSession.filter { it.reps >= workingSetReps }.ifEmpty { lastSession }
        val lastTop = topCandidates.maxWith(bestOrder)
        // The latest record, dated the first time it was set, so it always matches pr_history.
        val prs = prHistory(exSets, isRepsOnly, formula, dateOf, metric, ::summaryOf)
        val best = prs.last()

        fun sessionE1rm(session: List<ExerciseSet>): Float =
            session.maxOf { WorkoutMathEngine.calculateOneRepMax(it.weight, it.reps, formula) }

        // Change over the last N weeks along the lift's trend line, the same line the overall trend uses,
        // so one odd session cannot move it. Null without enough sessions in the window.
        val trendPoints = if (isRepsOnly) emptyList() else TrendEngine.sessionPoints(
            exSets.filter { TrendEngine.isUsable(it, exercise.preferredTargetReps) }, formula
        )
        fun e1rmChange(weeks: Int): Float? =
            TrendEngine.fittedChange(trendPoints, weeks, now)?.let { round1(it * 100f) }

        val (targetWeight, targetReps) = currentTarget(exercise, state, isRepsOnly)

        return ExerciseSummary(
            name = exercise.name,
            category = exercise.category,
            equipment = exercise.equipment,
            progressionMode = exercise.progressionMode,
            targetReps = exercise.preferredTargetReps,
            archived = exercise.isArchived,
            status = statusOf(state.category),
            currentTargetWeight = targetWeight,
            currentTargetReps = if (isTimed) null else targetReps,
            currentTargetSeconds = if (isTimed) targetReps else null,
            lastSessionDate = dateOf(lastSession.minOf { it.timestamp }),
            lastSessionTopSet = summaryOf(lastTop),
            est1RmNow = if (isRepsOnly) null else round1(sessionE1rm(lastSession)),
            est1RmChangePct4Weeks = e1rmChange(RECENT_WEEKS),
            est1RmChangePct12Weeks = e1rmChange(TREND_WEEKS),
            sessionsWithoutProgress = state.staleSessionsCount,
            isPlateau = state.staleSessionsCount >= plateauThreshold,
            daysSinceLastPr = java.time.temporal.ChronoUnit.DAYS.between(best.date, dateOf(now)).toInt().coerceAtLeast(0),
            allTimeBest = best.set,
            allTimeBestDate = best.date,
            totalSessions = counted.size,
            avgWorkingSetsPerSession = if (counted.isEmpty()) 0f else round1(counted.sumOf { it.size }.toFloat() / counted.size),
            sessionsPerWeekLast12Weeks = perWeek(
                counted.count { s -> s.minOf { it.timestamp } > now - TREND_WEEKS * 7 * TimeUnits.DAY_MS },
                TREND_WEEKS
            ),
            prHistory = prs,
        )
    }

    /** Personal records, as defined by [PersonalRecords]. */
    private fun prHistory(
        exSets: List<ExerciseSet>,
        isRepsOnly: Boolean,
        formula: OneRepMaxFormula,
        dateOf: (Long) -> LocalDate,
        metric: (ExerciseSet) -> Int,
        summaryOf: (ExerciseSet) -> SetSummary,
    ): List<PrEntry> =
        PersonalRecords.history(exSets, isRepsOnly, formula, metric)
            .map { PrEntry(dateOf(it.timestamp), summaryOf(it)) }

    private fun currentTarget(exercise: Exercise, state: ProgressionState, isRepsOnly: Boolean): Pair<Float?, Int?> {
        if (!isRepsOnly) {
            return if (state.category == ProgressionCategory.OTHER) null to null
            else state.nextWeight to exercise.preferredTargetReps
        }
        val reason = (state.progressionSuggestion as? ProgressionSuggestion.SingleMetric)?.reason
        val reps = when (reason) {
            is MetricReason.Target -> reason.target
            is MetricReason.Remaining -> reason.target
            is MetricReason.GoalReached -> reason.nextTarget
            is MetricReason.AtCeiling -> reason.ceiling
            is MetricReason.FirstSession, null -> null
        }
        return null to reps
    }

    private fun statusOf(category: ProgressionCategory): String = when (category) {
        ProgressionCategory.READY_TO_OVERLOAD -> "NEW_TARGET"
        ProgressionCategory.BUILD_VOLUME -> "SAME_TARGET"
        ProgressionCategory.GOAL_REACHED -> "TARGET_CLEARED_TODAY"
        else -> "NO_DATA"
    }

    private fun perWeek(count: Int, weeks: Int): Float = round1(count.toFloat() / weeks)
    private fun round1(value: Float): Float = (value * 10f).roundToInt() / 10f
}
