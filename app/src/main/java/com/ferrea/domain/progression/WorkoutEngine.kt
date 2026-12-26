package com.ferrea.domain.progression

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.DEFAULT_REPS_CEILING
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.model.StepScale
import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.progression.SessionTrend
import com.ferrea.domain.model.progression.TargetOption
import com.ferrea.domain.TimeUnits
import kotlin.math.abs

object WorkoutEngine {
    private fun findRecentBest(
        sessions: List<List<ExerciseSet>>,
        recentMemory: Int,
        targetReps: Int,
        qualityFloor: Int,
        relativeTime: Long
    ): ExerciseSet? {
        val windowStartMillis = relativeTime - (EngineDefaults.RECENT_WINDOW_DAYS * TimeUnits.DAY_MS)

        val heaviestWeightSelector = Comparator<ExerciseSet> { a, b ->
            val wCmp = a.weight.compareTo(b.weight)
            if (wCmp != 0) wCmp else a.reps.compareTo(b.reps)
        }

        return sessions.take(recentMemory)
            .flatten()
            // Each set against the target it was logged with, so raising the target does not drop old working sets.
            .filter {
                it.timestamp >= windowStartMillis && it.reps >= maxOf((it.targetRepsAtLog ?: targetReps) / 2, qualityFloor)
            }
            .maxWithOrNull(heaviestWeightSelector)
    }

    /**
     * Stands in when nothing is recent: the top set of the last session that had a working set, or of the
     * last session at all.
     */
    private fun findEarlierBest(
        sessions: List<List<ExerciseSet>>,
        floorOf: (List<ExerciseSet>) -> Int
    ): ExerciseSet? {
        val session = sessions.firstOrNull { own -> own.any { it.reps >= floorOf(own) } }
            ?: sessions.firstOrNull()
            ?: return null
        return session.filter { it.reps >= floorOf(session) }
            .ifEmpty { session }
            .maxWithOrNull(compareBy<ExerciseSet>({ it.weight }, { it.reps }))
    }

    /** The set with the highest estimated 1RM, the newer one on a tie. Sets without an estimate never count. */
    private fun findAllTimePeak(sets: List<ExerciseSet>, formulaModel: OneRepMaxFormula): ExerciseSet? =
        sets.map { it to WorkoutMathEngine.calculateOneRepMax(it.weight, it.reps, formulaModel) }
            .filter { it.second > 0f }
            .maxWithOrNull(compareBy<Pair<ExerciseSet, Float>> { it.second }.thenBy { it.first.timestamp })
            ?.first

    fun calculateProgressionOfExercise(
        sets: List<ExerciseSet>,
        targetReps: Int,
        weightStep: Float,
        relativeTime: Long = System.currentTimeMillis(),
        settings: AppSettings
    ): ProgressionState = calculateProgressionOfExercise(
        sets = sets,
        targetReps = targetReps,
        stepScale = StepScale.uniform(weightStep),
        relativeTime = relativeTime,
        settings = settings
    )

    fun calculateProgressionOfExercise(
        sets: List<ExerciseSet>,
        targetReps: Int,
        stepScale: StepScale,
        relativeTime: Long = System.currentTimeMillis(),
        settings: AppSettings,
        categoryEvaluator: ((evaluationSets: List<ExerciseSet>, evaluationTime: Long) -> ProgressionCategory)? = null
    ): ProgressionState {
        val sessionThresholdMs = EngineDefaults.SESSION_THRESHOLD_MS
        val qualityFloor = EngineDefaults.QUALITY_FLOOR
        val bestSetSelector = Comparator<ExerciseSet> { a, b ->
            val wCmp = a.weight.compareTo(b.weight)
            if (wCmp != 0) wCmp else a.reps.compareTo(b.reps)
        }

        // 1. Group sets into sessions
        val sortedSets = sets.sortedByDescending { it.timestamp }
        val sessions = sortedSets.groupIntoSessions(sessionThresholdMs)

        // 2. Determine Session Activity
        val newestSet = sortedSets.firstOrNull()
        val isSessionActive =
            newestSet != null && (relativeTime - newestSet.timestamp) < sessionThresholdMs


        val todaySets = if (isSessionActive) sessions.getOrNull(0) ?: emptyList() else emptyList()
        val completedSessions = if (isSessionActive) sessions.drop(1) else sessions

        // The reps a set needs to be a working set, for a past session: judged with the target it was logged
        // with, so raising the target later does not turn old working sets into low-rep ones. What to lift next
        // is still decided against the current target.
        fun floorOf(session: List<ExerciseSet>) = maxOf(session.targetRepsWhenLogged(targetReps) / 2, qualityFloor)

        fun topSetOf(session: List<ExerciseSet>): ExerciseSet? = session
            .filter { it.reps >= floorOf(session) }
            .ifEmpty { session }
            .maxWithOrNull(bestSetSelector)

        // A session with no working set whose heaviest set is above the last session that had one (a max
        // test of heavy singles) says nothing about the working weight, so it is not used as the reference.
        // A bad day at or below that weight still counts: it keeps the target where it is.
        var lastWorkingWeight: Float? = null
        val usableSessions = completedSessions.asReversed().filter { session ->
            val working = session.filter { it.reps >= floorOf(session) }
            if (working.isNotEmpty()) {
                lastWorkingWeight = working.maxOf { it.weight }
                true
            } else {
                val cap = lastWorkingWeight
                cap == null || session.maxOf { it.weight } <= cap + EngineDefaults.WEIGHT_EPSILON
            }
        }.asReversed()

        val lighterSkips = countLighterSessions(usableSessions, relativeTime, ::topSetOf)
        // A first lower weight that missed the target is held one session: one bad day is not a new level.
        val skippedSessions = lighterSkips +
            countHeldDrop(usableSessions.drop(lighterSkips), targetReps, ::topSetOf)
        val referenceSets = usableSessions.getOrNull(skippedSessions) ?: emptyList()
        val lighterSession = if (skippedSessions > 0) {
            topSetOf(usableSessions.first())?.let { TargetOption(it.weight, it.reps) }
        } else {
            null
        }

        // 3. Extract Best Performances
        val refBestSet = topSetOf(referenceSets)

        val refWeight = refBestSet?.weight ?: 0f
        val refReps = refBestSet?.reps ?: 0
        val ref1RM = WorkoutMathEngine.calculateOneRepMax(refWeight, refReps, settings.formulaModel)

        val todayBestSet = todaySets.maxWithOrNull(bestSetSelector)
        val todayWeight = todayBestSet?.weight ?: 0f
        val todayMaxReps = todayBestSet?.reps ?: 0
        val today1RM = todayBestSet?.let {
            WorkoutMathEngine.calculateOneRepMax(it.weight, it.reps, settings.formulaModel)
        } ?: 0f

        // 4. Progression Logic (Strict Volume Rule)
        val lastSessionCleared = refBestSet != null && refReps >= targetReps

        val baseNextWeight: Float = when {
            refWeight > 0f -> if (lastSessionCleared) stepScale.next(refWeight) else refWeight
            todayWeight > 0f -> todayWeight
            else -> sets.maxOfOrNull { it.weight } ?: 0f
        }

        val thresholdWeightForCheck = if (refWeight == 0f) todayWeight else baseNextWeight

        val todayGoalClearedSet = todaySets
            .filter { it.reps >= targetReps && it.weight >= thresholdWeightForCheck - EngineDefaults.WEIGHT_EPSILON }
            .maxWithOrNull(bestSetSelector)

        val hitGoalToday = isSessionActive && todayGoalClearedSet != null && todayGoalClearedSet.weight > 0f

        val activeGoalWeight = todayGoalClearedSet?.weight ?: 0f

        // Ratchet, applied today: a heavier set with enough reps to count (the same test that picks
        // next session's reference) becomes the target now, so today and next session agree.
        val todayTopSet = topSetOf(todaySets)
        val heavierSetCounts = isSessionActive && !hitGoalToday && refWeight > 0f &&
            todayTopSet != null &&
            todayTopSet.weight > thresholdWeightForCheck + EngineDefaults.WEIGHT_EPSILON &&
            todayTopSet.reps >= (targetReps / 2).coerceAtLeast(qualityFloor)

        val effectiveNextWeight: Float = when {
            hitGoalToday && activeGoalWeight > 0f -> stepScale.next(activeGoalWeight)
            heavierSetCounts -> todayTopSet.weight
            else -> thresholdWeightForCheck
        }

        val category = when {
            sessions.isEmpty() -> ProgressionCategory.OTHER
            hitGoalToday -> ProgressionCategory.GOAL_REACHED
            isSessionActive -> ProgressionCategory.BUILD_VOLUME
            lastSessionCleared -> ProgressionCategory.READY_TO_OVERLOAD
            else -> ProgressionCategory.BUILD_VOLUME
        }

        val repsAtNextWeight = if (isSessionActive) {
            todaySets.filter { it.weight >= effectiveNextWeight - EngineDefaults.WEIGHT_EPSILON }.maxOfOrNull { it.reps } ?: 0
        } else {
            0
        }

        // Each past session against the target it was logged with: raising the target is not a plateau.
        var staleSessionsCount = 0
        for (session in usableSessions.drop(skippedSessions)) {
            val targetThen = session.targetRepsWhenLogged(targetReps)
            val bestInSession = session
                .filter { it.reps >= (targetThen / 2).coerceAtLeast(qualityFloor) }
                .ifEmpty { session }
                .maxWithOrNull(bestSetSelector)

            if (bestInSession != null && bestInSession.reps < targetThen) {
                staleSessionsCount++
            } else {
                break
            }
        }

        // 5. Mathematical Projections & Formatting
        // "Heavier weight kept": the heavier set moved the target but with fewer reps than last
        // time. With as many reps or more, "Best … (N remaining)" says more and is used instead.
        val isOvershoot = heavierSetCounts && category == ProgressionCategory.BUILD_VOLUME && todayMaxReps < refReps

        val progressionSuggestion = generateSuggestion(
            category = category,
            isOvershoot = isOvershoot,
            targetReps = targetReps,
            nextWeight = effectiveNextWeight,
            todayWeight = if (hitGoalToday) activeGoalWeight else todayWeight,
            refWeight = refWeight,
            todayMaxReps = todayMaxReps,
            refReps = refReps,
            lighterSessionSkipped = skippedSessions > 0 && !isSessionActive
        )

        // 6. Historical Data
        // The same floor progression uses: a heavy single is real, but it is not a working set.
        // Only the latest graphDepth sessions are kept, so only those are built (newest first, then reversed).
        val sessionTrends = sessions.filter { it.isNotEmpty() }.take(settings.graphDepth).map { session ->
            val max1RMSet = session.maxByOrNull {
                WorkoutMathEngine.calculateOneRepMax(it.weight, it.reps, settings.formulaModel)
            }
            val max1RMValue = max1RMSet?.let {
                WorkoutMathEngine.calculateOneRepMax(it.weight, it.reps, settings.formulaModel)
            } ?: 0f
            // Max weight follows working sets, so a 90 x 1 does not turn a following 80 x 8 into a drop.
            // The 1RM line keeps every set; the single stays visible there and in the records.
            val workingSetReps = floorOf(session)
            val workingSets = session.filter { it.reps >= workingSetReps }
            // Heaviest weight, ties by reps, like the top set everywhere else: 80 x 8 and 80 x 6 read as 80 x 8.
            val heaviestFirst = compareBy<ExerciseSet>({ it.weight }, { it.reps })
            val maxWeightSet = workingSets.ifEmpty { session }.maxWithOrNull(heaviestFirst)
            val maxWeightValue = maxWeightSet?.weight ?: 0f
            val heaviestOverall = session.maxWithOrNull(heaviestFirst)
            val heaviestLowRepSet = heaviestOverall?.takeIf {
                it.reps < workingSetReps && it.weight > maxWeightValue + EngineDefaults.WEIGHT_EPSILON
            }
            val totalVolume = session.sumOf { (it.weight * it.reps).toDouble() }.toFloat()
            val bestReps = session.maxOfOrNull { it.reps } ?: 0
            val totalReps = session.sumOf { it.reps }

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
                max1RMSet = max1RMSet,
                max1RMValue = max1RMValue,
                maxWeightSet = maxWeightSet,
                maxWeightValue = maxWeightValue,
                totalVolume = totalVolume,
                bestReps = bestReps,
                totalReps = totalReps,
                setCount = session.size,
                category = sessionCategory,
                max1RMLowRep = max1RMSet != null && max1RMSet.reps < workingSetReps,
                maxWeightLowRep = workingSets.isEmpty(),
                heaviestLowRepSet = heaviestLowRepSet
            )
        }.reversed()

        val recentBestSet = findRecentBest(
            sessions = sessions,
            recentMemory = EngineDefaults.RECENT_MEMORY,
            targetReps = targetReps,
            qualityFloor = EngineDefaults.QUALITY_FLOOR,
            relativeTime = relativeTime
        )
        val earlierBestSet = if (recentBestSet != null) null else findEarlierBest(sessions, ::floorOf)
        val shownBestSet = recentBestSet ?: earlierBestSet

        val matrix = TargetMatrixCalculator.calculateMatrix(
            effectiveNextWeight = effectiveNextWeight,
            todayWeight = todayWeight,
            refWeight = refWeight,
            today1RM = today1RM,
            targetReps = targetReps,
            stepScale = stepScale,
            matrixSpread = settings.matrixSpread
        )

        val allTimePeak = findAllTimePeak(sets, settings.formulaModel)
        val allTimeHeaviestSelector = Comparator<ExerciseSet> { a, b ->
            val wCmp = a.weight.compareTo(b.weight)
            if (wCmp != 0) wCmp else a.reps.compareTo(b.reps)
        }
        val allTimeMaxWeightSet = sets.filter { !it.isWarmup && it.weight > 0f }.maxWithOrNull(allTimeHeaviestSelector)

        val lastPrSet = PersonalRecords.latest(sets, repsOnly = false, formula = settings.formulaModel)
        val daysSinceLastPR = lastPrSet?.let {
            val diffMs = relativeTime - it.timestamp
            (diffMs / TimeUnits.DAY_MS).toInt().coerceAtLeast(0)
        } ?: 0

        val recentLoggedSet = if (isSessionActive) todaySets.firstOrNull() else null
        // A first set far below the target is almost surely a warm-up that was not flagged: a
        // back-off after it would be meaningless. Real back-offs follow a heavier set.
        val lightFloor = effectiveNextWeight * EngineDefaults.BACK_OFF_MIN_WEIGHT_FRACTION
        val onlyLightSets = effectiveNextWeight > 0f && todaySets.none { it.weight >= lightFloor }
        val backOff = if (recentLoggedSet != null && recentLoggedSet.weight > 0f && !onlyLightSets) {
            BackOff.calculate(
                topWeight = recentLoggedSet.weight,
                topReps = recentLoggedSet.reps,
                stepScale = stepScale,
                targetReps = targetReps,
                formula = settings.formulaModel,
                level = settings.backOffLevel
            )
        } else {
            null
        }

        return ProgressionState(
            category = category,
            latestWeight = if (isSessionActive && todayBestSet != null) todayWeight else refWeight,
            latestReps = if (isSessionActive && todayBestSet != null) todayMaxReps else refReps,
            latest1RM = maxOf(today1RM, ref1RM),
            previousWeight = refWeight,
            previousReps = refReps,
            previous1RM = ref1RM,
            previousSessionSets = (completedSessions.firstOrNull() ?: emptyList()).sortedBy { it.timestamp },
            nextWeight = effectiveNextWeight,
            backOff = backOff,
            progressionSuggestion = progressionSuggestion,
            repsAtNextWeight = repsAtNextWeight,
            daysCount = sessions.size,
            sessionTrends = sessionTrends,
            bestWeight = shownBestSet?.weight ?: 0f,
            bestReps = shownBestSet?.reps ?: 0,
            olderBestAt = earlierBestSet?.timestamp,
            allTimeBestSet = allTimePeak,
            allTimeMaxWeightSet = allTimeMaxWeightSet,
            lastPrSet = lastPrSet,
            allTimeBest1RM = allTimePeak?.let {
                WorkoutMathEngine.calculateOneRepMax(
                    it.weight,
                    it.reps,
                    settings.formulaModel
                )
            } ?: 0f,
            daysSinceLastPR = daysSinceLastPR,
            targetMatrix = matrix,
            staleSessionsCount = staleSessionsCount,
            setsToday = todaySets.size,
            sessionLastWeight = recentLoggedSet?.weight ?: 0f,
            sessionLastReps = todaySets.firstOrNull()?.reps ?: 0,
            lighterSession = lighterSession
        )
    }

    fun calculateSingleMetricProgression(
        sets: List<ExerciseSet>,
        ceiling: Int = DEFAULT_REPS_CEILING,
        unit: MetricUnit = MetricUnit.REPS,
        relativeTime: Long = System.currentTimeMillis(),
        settings: AppSettings = AppSettings(),
        categoryEvaluator: ((evaluationSets: List<ExerciseSet>, evaluationTime: Long) -> ProgressionCategory)? = null
    ): ProgressionState = SingleMetricEngine.calculateProgression(
        sets = sets,
        ceiling = ceiling,
        unit = unit,
        relativeTime = relativeTime,
        settings = settings,
        categoryEvaluator = categoryEvaluator
    )

    fun getSuggestedExercises(
        sets: List<ExerciseSet>,
        allExercises: List<Exercise>,
        relativeTime: Long = System.currentTimeMillis(),
        settings: AppSettings = AppSettings()
    ): List<Exercise> = WorkoutRecommendationEngine.getSuggestedExercises(
        sets = sets,
        allExercises = allExercises,
        relativeTime = relativeTime,
        settings = settings
    )

    fun calculateOneRepMax(weight: Float, reps: Int, formulaModel: OneRepMaxFormula): Float =
        WorkoutMathEngine.calculateOneRepMax(weight, reps, formulaModel)


    fun calculateTonnage(sets: List<ExerciseSet>): Float =
        sets.sumOf { (it.weight * it.reps).toDouble() }.toFloat()

    /**
     * Counts the newest sessions to skip as reference: all of them must be much lighter than the
     * last normal session, and that session must be recent. Otherwise the drop is treated as real.
     */
    private fun countLighterSessions(
        completedSessions: List<List<ExerciseSet>>,
        relativeTime: Long,
        topSetOf: (List<ExerciseSet>) -> ExerciseSet?
    ): Int {
        for (index in 1 until completedSessions.size) {
            val anchor = completedSessions[index]
            if (relativeTime - anchor.maxOf { it.timestamp } > EngineDefaults.LIGHTER_SESSION_WINDOW_MS) return 0

            val anchorWeight = topSetOf(anchor)?.weight ?: 0f
            val limit = anchorWeight * (1f - EngineDefaults.LIGHTER_SESSION_DROP) + EngineDefaults.WEIGHT_EPSILON
            val allLighter = completedSessions.take(index).all { session ->
                (topSetOf(session)?.weight ?: 0f) <= limit
            }
            if (anchorWeight > 0f && allLighter) return index
        }
        return 0
    }

    /**
     * 1 when the newest session is the first to go to a lower weight and missed the target, so it is not used
     * as the reference yet; a second session at a lower weight makes the drop real. Only when the session
     * before it was within the lighter-session window, like a bad day and not a return from a break.
     */
    private fun countHeldDrop(
        sessions: List<List<ExerciseSet>>,
        targetReps: Int,
        topSetOf: (List<ExerciseSet>) -> ExerciseSet?
    ): Int {
        val newest = sessions.getOrNull(0) ?: return 0
        val previous = sessions.getOrNull(1) ?: return 0
        val newestTop = topSetOf(newest) ?: return 0
        val previousTop = topSetOf(previous) ?: return 0
        val isLower = newestTop.weight < previousTop.weight - EngineDefaults.WEIGHT_EPSILON
        val gap = newest.minOf { it.timestamp } - previous.maxOf { it.timestamp }
        // Missed the target it was logged with, not necessarily today's.
        val missed = newestTop.reps < newest.targetRepsWhenLogged(targetReps)
        return if (isLower && missed && gap <= EngineDefaults.LIGHTER_SESSION_WINDOW_MS) 1 else 0
    }

    private fun sameWeight(a: Float, b: Float): Boolean = abs(a - b) <= EngineDefaults.WEIGHT_EPSILON

    private fun generateSuggestion(
        category: ProgressionCategory,
        isOvershoot: Boolean,
        targetReps: Int,
        nextWeight: Float,
        todayWeight: Float,
        refWeight: Float,
        todayMaxReps: Int,
        refReps: Int,
        lighterSessionSkipped: Boolean
    ): ProgressionSuggestion {
        return when (category) {
            ProgressionCategory.READY_TO_OVERLOAD ->
                ProgressionSuggestion.OverloadReady(
                    targetReps = targetReps,
                    nextWeight = nextWeight,
                    lighterSessionSkipped = lighterSessionSkipped
                )

            ProgressionCategory.GOAL_REACHED -> {
                ProgressionSuggestion.GoalReached(
                    nextWeight = nextWeight,
                    targetReps = targetReps,
                    weight = todayWeight
                )
            }

            ProgressionCategory.BUILD_VOLUME -> {
                val reason = when {
                    isOvershoot -> ProgressionSuggestion.VolumeReason.Overshoot(targetReps, nextWeight)
                    // A heavier set with too few reps to count: the target is unchanged.
                    todayWeight > nextWeight + EngineDefaults.WEIGHT_EPSILON -> ProgressionSuggestion.VolumeReason.StandardTarget(
                        targetReps = targetReps,
                        nextWeight = nextWeight
                    )
                    todayWeight > 0f && todayWeight >= nextWeight - EngineDefaults.WEIGHT_EPSILON && todayMaxReps < targetReps -> {
                        val repsLeft = targetReps - todayMaxReps
                        ProgressionSuggestion.VolumeReason.RepsRemaining(repsLeft, targetReps, todayWeight)
                    }

                    todayWeight == 0f && sameWeight(refWeight, nextWeight) && refReps in 1..<targetReps -> {
                        val repsLeft = targetReps - refReps
                        ProgressionSuggestion.VolumeReason.RepsRemaining(repsLeft, targetReps, refWeight)
                    }

                    todayWeight > 0f && sameWeight(todayWeight, refWeight) && todayMaxReps < refReps ->
                        ProgressionSuggestion.VolumeReason.ShortOnReps(
                            repsShort = refReps - todayMaxReps,
                            targetReps = targetReps,
                            nextWeight = nextWeight
                        )

                    else -> ProgressionSuggestion.VolumeReason.StandardTarget(
                        targetReps = targetReps,
                        nextWeight = nextWeight
                    )
                }
                ProgressionSuggestion.BuildVolume(reason, lighterSessionSkipped)
            }

            else -> ProgressionSuggestion.StartTracking(targetReps)
        }
    }

    /**
     * Identifies sets within a session that met or exceeded the session's target when logged.
     */
    fun findGoalClearedSetIds(
        sets: List<ExerciseSet>,
        targetReps: Int,
        initialTargetWeight: Float,
        stepScale: StepScale = StepScale.uniform(2.5f)
    ): Set<Long> {
        if (sets.isEmpty()) return emptySet()

        val sortedSets = sets.sortedBy { it.timestamp }
        val clearedIds = mutableSetOf<Long>()
        var baselineTargetWeight = initialTargetWeight

        for (set in sortedSets) {
            if (set.isWarmup) continue

            val repsReq = set.targetRepsAtLog ?: targetReps
            val isRepsOnly = set.weight <= 0f

            if (isRepsOnly) {
                if (set.reps >= repsReq) {
                    clearedIds.add(set.id)
                }
            } else {
                if (baselineTargetWeight <= 0f) {
                    if (set.weight > 0f && set.reps >= repsReq) {
                        baselineTargetWeight = set.weight
                        clearedIds.add(set.id)
                    }
                } else {
                    if (set.weight >= baselineTargetWeight && set.reps >= repsReq) {
                        clearedIds.add(set.id)
                    }
                }
            }
        }

        return clearedIds
    }
}
