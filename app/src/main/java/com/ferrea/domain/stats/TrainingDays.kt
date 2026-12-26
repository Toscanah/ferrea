package com.ferrea.domain.stats

import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.progression.WorkoutEngine
import com.ferrea.domain.progression.groupIntoSessions
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One training day: how many exercises were trained, and on how many a target was cleared. */
data class TrainingDay(val exercises: Int, val cleared: Int) {
    /** How the day reads in the consistency grid. */
    val level: TrainingDayLevel
        get() = when {
            cleared == 0 -> TrainingDayLevel.TRAINED
            cleared >= exercises * MOST_CLEARED_SHARE -> TrainingDayLevel.MOST_CLEARED
            else -> TrainingDayLevel.SOME_CLEARED
        }

    companion object {
        /**
         * Share of the day's exercises that must clear a target for the top level. Half, so a
         * typical day (one or two targets out of five or six) reads as "some", and only a day
         * where most lifts moved up stands out.
         */
        const val MOST_CLEARED_SHARE = 0.5f
    }
}

enum class TrainingDayLevel { TRAINED, SOME_CLEARED, MOST_CLEARED }

/**
 * Every training day with its exercise and cleared-target counts.
 *
 * Warm-ups are excluded. Each exercise's sessions are judged as of that session, with the sets
 * logged up to its end ([targetClearedIn] gets those sets and the evaluation time), the same way
 * History judges them. A session belongs to the day it started on. An exercise counts once per
 * day, as cleared if any of its sessions that day cleared a target.
 *
 * [windowed] says, per exercise, that the judgement only needs the sets around the session, not the
 * whole history before it: for a weight exercise, the category depends on the session itself, the
 * completed sessions inside the lighter-session window (14 days) and the first one beyond it, so
 * [contextSets] hands over just those, and the judgement costs the same on a one-year history as on a
 * ten-year one. A reps-only or timed exercise walks its whole history to find its target, so it keeps
 * the full prefix. The result is identical either way (`TrainingDaysTest` checks it).
 */
fun trainingDays(
    sets: List<ExerciseSet>,
    zone: ZoneId,
    targetClearedIn: (exerciseId: String, setsUpToSession: List<ExerciseSet>, evaluationTime: Long) -> Boolean,
): Map<LocalDate, TrainingDay> = trainingDays(sets, zone, windowed = { false }, targetClearedIn = targetClearedIn)

/** The same, with [windowed] choosing which exercises are judged on the sets around each session only. */
fun trainingDays(
    sets: List<ExerciseSet>,
    zone: ZoneId,
    windowed: (exerciseId: String) -> Boolean,
    targetClearedIn: (exerciseId: String, setsUpToSession: List<ExerciseSet>, evaluationTime: Long) -> Boolean,
): Map<LocalDate, TrainingDay> {
    val trained = mutableMapOf<LocalDate, MutableSet<String>>()
    val cleared = mutableMapOf<LocalDate, MutableSet<String>>()
    sets.filter { !it.isWarmup }.groupBy { it.exerciseId }.forEach { (exerciseId, exerciseSets) ->
        val sessions = exerciseSets.sortedByDescending { it.timestamp }
            .groupIntoSessions(EngineDefaults.SESSION_THRESHOLD_MS)
            .filter { it.isNotEmpty() }
        val useWindow = windowed(exerciseId)
        sessions.forEachIndexed { index, session ->
            val start = session.minOf { it.timestamp }
            val end = session.maxOf { it.timestamp }
            val day = Instant.ofEpochMilli(start).atZone(zone).toLocalDate()
            trained.getOrPut(day) { mutableSetOf() } += exerciseId
            val evaluationTime = end + 1_000L
            val context = if (useWindow) contextSets(sessions, index, evaluationTime)
            else exerciseSets.filter { it.timestamp <= end }
            if (targetClearedIn(exerciseId, context, evaluationTime)) {
                cleared.getOrPut(day) { mutableSetOf() } += exerciseId
            }
        }
    }
    return trained.mapValues { (day, ids) -> TrainingDay(exercises = ids.size, cleared = cleared[day]?.size ?: 0) }
}

/** Sessions kept at least, so a judgement always has the session itself and some before it. */
private const val MIN_CONTEXT_SESSIONS = 3

/**
 * The sets a weight exercise's judgement as of [evaluationTime] can depend on: session [from] (newest
 * first, so older ones follow) and every older session up to and including the first one that ended
 * more than the lighter-session window before the evaluation, where the engine stops looking.
 */
internal fun contextSets(
    sessions: List<List<ExerciseSet>>,
    from: Int,
    evaluationTime: Long
): List<ExerciseSet> {
    val out = ArrayList<ExerciseSet>()
    var i = from
    while (i < sessions.size) {
        val session = sessions[i]
        out += session
        val beyondWindow = evaluationTime - session.maxOf { it.timestamp } > EngineDefaults.LIGHTER_SESSION_WINDOW_MS
        if (i - from + 1 >= MIN_CONTEXT_SESSIONS && beyondWindow) break
        i++
    }
    return out
}
