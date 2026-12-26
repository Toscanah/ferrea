package com.ferrea.domain.progression

import com.ferrea.domain.TimeUnits
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.DEFAULT_REPS_CEILING
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.progression.MetricReason
import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.progression.SessionTrend

/**
 * Progression for an exercise with one number to beat and no weight: reps for a reps-only exercise,
 * seconds for a timed one. It follows the same rule as weight: reaching the target raises it to the
 * session's best plus one step (up to a ceiling), and missing it leaves it where it was. The target is
 * worked out from the whole history, session by session, so nothing is stored.
 *
 * The state it returns keeps its field names, but every "reps" value in it counts [MetricUnit]:
 * seconds when the exercise is timed. The sets themselves are never changed; a timed set keeps its
 * seconds in its own column.
 */
object SingleMetricEngine {
    fun calculateProgression(
        sets: List<ExerciseSet>,
        ceiling: Int = DEFAULT_REPS_CEILING,
        unit: MetricUnit = MetricUnit.REPS,
        relativeTime: Long = System.currentTimeMillis(),
        settings: AppSettings = AppSettings(),
        categoryEvaluator: ((evaluationSets: List<ExerciseSet>, evaluationTime: Long) -> ProgressionCategory)? = null
    ): ProgressionState {
        val sessionThresholdMs = EngineDefaults.SESSION_THRESHOLD_MS
        val step = stepOf(unit)
        val metric = metricOf(unit)

        val sortedSets = sets.sortedByDescending { it.timestamp }
        val sessions = sortedSets.groupIntoSessions(sessionThresholdMs)

        val newestSet = sortedSets.firstOrNull()
        val isSessionActive =
            newestSet != null && (relativeTime - newestSet.timestamp) < sessionThresholdMs

        val todaySets = if (isSessionActive) sessions.getOrNull(0) ?: emptyList() else emptyList()
        val referenceSessionIndex = if (isSessionActive) 1 else 0
        val referenceSets = sessions.getOrNull(referenceSessionIndex) ?: emptyList()
        val hasReference = referenceSessionIndex < sessions.size

        val refBest = referenceSets.maxOfOrNull(metric) ?: 0
        val todayBest = todaySets.maxOfOrNull(metric) ?: 0

        // Walk the finished sessions oldest first. The target starts from the first session's best, rises to
        // a session's best plus one step when that session reaches it, and otherwise stays.
        val finishedSessions = (if (isSessionActive) sessions.drop(1) else sessions).reversed()
        var runningTarget: Int? = null
        var targetBeforeLast: Int? = null
        // The bests of the sessions in a row that missed the target. Enough of them rebase it.
        val missedBests = mutableListOf<Int>()
        // Finished sessions in a row that did not reach the target of their time. Unlike missedBests it
        // is not cleared by a rebase, so a lasting stall keeps counting; only reaching a target ends it.
        var missStreak = 0
        finishedSessions.forEachIndexed { index, session ->
            val best = session.maxOfOrNull(metric) ?: 0
            if (index == finishedSessions.lastIndex) targetBeforeLast = runningTarget
            val current = runningTarget
            if (current == null || best >= current) {
                runningTarget = minOf(best + step, ceiling)
                missedBests.clear()
                missStreak = 0
            } else {
                missStreak++
                missedBests += best
                if (missedBests.size >= EngineDefaults.REBASE_AFTER_MISSED_SESSIONS) {
                    // A lasting drop is the new baseline, as a lower weight is.
                    runningTarget = minOf(missedBests.max() + step, ceiling)
                    missedBests.clear()
                }
            }
        }
        val refTarget = runningTarget ?: minOf(refBest + step, ceiling)

        val (category, reason) = when {
            sessions.isEmpty() -> {
                ProgressionCategory.OTHER to MetricReason.FirstSession
            }

            !hasReference -> {
                val target = minOf(todayBest + step, ceiling)
                ProgressionCategory.BUILD_VOLUME to MetricReason.Target(target = target, lastBest = todayBest)
            }

            !isSessionActive -> {
                if (refBest >= ceiling) {
                    ProgressionCategory.READY_TO_OVERLOAD to MetricReason.AtCeiling(ceiling)
                } else {
                    // The target moved (cleared last time, or rebased after several misses): a new target.
                    // Missed it once or twice: the same target as before.
                    val previous = targetBeforeLast
                    val moved = previous == null || refTarget != previous
                    val category = if (moved) ProgressionCategory.READY_TO_OVERLOAD else ProgressionCategory.BUILD_VOLUME
                    category to MetricReason.Target(target = refTarget, lastBest = refBest, held = !moved)
                }
            }

            else -> {
                when {
                    todayBest >= ceiling -> {
                        ProgressionCategory.GOAL_REACHED to MetricReason.AtCeiling(ceiling)
                    }
                    todayBest >= refTarget -> {
                        val nextTarget = minOf(todayBest + step, ceiling)
                        ProgressionCategory.GOAL_REACHED to MetricReason.GoalReached(cleared = todayBest, nextTarget = nextTarget)
                    }
                    todayBest > 0 -> {
                        val repsLeft = refTarget - todayBest
                        ProgressionCategory.BUILD_VOLUME to MetricReason.Remaining(target = refTarget, repsLeft = repsLeft)
                    }
                    else -> {
                        ProgressionCategory.BUILD_VOLUME to MetricReason.Target(
                            target = refTarget,
                            lastBest = refBest,
                            held = refTarget > minOf(refBest + step, ceiling)
                        )
                    }
                }
            }
        }

        // Recent means what it means for weights; with nothing recent, the last session stands in.
        val windowStart = relativeTime - EngineDefaults.RECENT_WINDOW_DAYS * TimeUnits.DAY_MS
        val recentBest = sessions.take(EngineDefaults.RECENT_MEMORY)
            .flatten()
            .filter { it.timestamp >= windowStart }
            .maxOfOrNull(metric)
        val earlierBest = if (recentBest != null) null else sessions.firstOrNull()?.maxByOrNull(metric)

        val allTimeBestSet = sortedSets.maxWithOrNull(
            compareBy<ExerciseSet> { metric(it) }.thenBy { it.timestamp }
        )

        val lastPrSet = PersonalRecords.latest(sortedSets, repsOnly = true, formula = settings.formulaModel, metric = metric)
        val daysSinceLastPR = lastPrSet?.let {
            val diffMs = relativeTime - it.timestamp
            (diffMs / TimeUnits.DAY_MS).toInt().coerceAtLeast(0)
        } ?: 0

        // Only the latest graphDepth sessions are kept, so only those are built (newest first, then reversed).
        val sessionTrends = sessions.filter { it.isNotEmpty() }.take(settings.graphDepth).map { session ->
            // A session is newest first: it ends with its first set here and starts with its last.
            val sessionEndMillis = session.first().timestamp
            val evaluationTime = sessionEndMillis + 1000L
            // The sets up to that session are copied only when someone judges the session.
            val sessionCategory = categoryEvaluator?.invoke(
                sets.filter { it.timestamp <= sessionEndMillis }, evaluationTime
            ) ?: ProgressionCategory.OTHER

            SessionTrend(
                // Dated by its start, like the day it belongs to in History.
                timestamp = session.last().timestamp,
                max1RMSet = null,
                max1RMValue = 0f,
                maxWeightSet = null,
                maxWeightValue = 0f,
                totalVolume = 0f,
                bestReps = session.maxOfOrNull(metric) ?: 0,
                totalReps = session.sumOf(metric),
                setCount = session.size,
                category = sessionCategory
            )
        }.reversed()

        return ProgressionState(
            category = category,
            latestWeight = 0f,
            latestReps = if (isSessionActive && todayBest > 0) todayBest else refBest,
            latest1RM = 0f,
            previousWeight = 0f,
            previousReps = refBest,
            previous1RM = 0f,
            previousSessionSets = referenceSets.sortedBy { it.timestamp },
            nextWeight = 0f,
            progressionSuggestion = ProgressionSuggestion.SingleMetric(reason, unit),
            repsAtNextWeight = 0,
            daysCount = sessions.size,
            sessionTrends = sessionTrends,
            bestWeight = 0f,
            bestReps = recentBest ?: earlierBest?.let(metric) ?: 0,
            olderBestAt = earlierBest?.timestamp,
            allTimeBestSet = allTimeBestSet,
            lastPrSet = lastPrSet,
            allTimeBest1RM = 0f,
            daysSinceLastPR = daysSinceLastPR,
            targetMatrix = emptyList(),
            staleSessionsCount = missStreak,
            setsToday = todaySets.size,
            sessionLastReps = todaySets.firstOrNull()?.let(metric) ?: 0
        )
    }

    /** How much the target rises per cleared session: one rep, or [EngineDefaults.TIMED_STEP_SECONDS] seconds. */
    fun stepOf(unit: MetricUnit): Int = when (unit) {
        MetricUnit.REPS -> 1
        MetricUnit.SECONDS -> EngineDefaults.TIMED_STEP_SECONDS
    }

    /** The number of a set that counts for [unit]. */
    fun metricOf(unit: MetricUnit): (ExerciseSet) -> Int = when (unit) {
        MetricUnit.REPS -> { set -> set.reps }
        MetricUnit.SECONDS -> { set -> set.durationSeconds ?: 0 }
    }
}
