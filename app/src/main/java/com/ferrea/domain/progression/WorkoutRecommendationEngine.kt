package com.ferrea.domain.progression

import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet

object WorkoutRecommendationEngine {
    private const val RECENT_SESSIONS_LIMIT = 50

    fun getSuggestedExercises(
        sets: List<ExerciseSet>,
        allExercises: List<Exercise>,
        relativeTime: Long = System.currentTimeMillis(),
        settings: AppSettings = AppSettings()
    ): List<Exercise> {
        val sortedSets = sets.sortedByDescending { it.timestamp }
        if (sortedSets.isEmpty()) return emptyList()

        val sessionThresholdMs = EngineDefaults.SESSION_THRESHOLD_MS
        val sessions = sortedSets.groupIntoSessions(sessionThresholdMs)
        val isSessionActive = (relativeTime - sortedSets.first().timestamp) < sessionThresholdMs

        val ranked = if (isSessionActive) {
            calculateActiveSessionSuggestions(sessions)
        } else {
            calculateNewSessionSuggestions(sessions)
        }

        // Archived and unknown exercises are dropped before the limit, so they never take a slot.
        val usable = allExercises.filter { !it.isArchived }.associateBy { it.id }
        return ranked.mapNotNull { usable[it] }.take(settings.suggestedLimit)
    }

    /** Past sessions count less the further back they are, so a changed routine takes over within weeks. */
    private fun recencyWeight(pastIndex: Int): Float =
        Math.pow(EngineDefaults.SUGGESTION_RECENCY_DECAY.toDouble(), pastIndex.toDouble()).toFloat()

    /**
     * What followed the exercises of this session in past ones. An exercise with no past session would match
     * nothing and leave plain frequency, so it counts as one step of unknown content: it matches whatever was
     * at its place, and what came after that is suggested (shrugs, a new one, then the pushdowns that followed
     * shrugs and the usual skull crusher). Only the order is used, never the kind of exercise. Right after
     * such a step the usual exercise for that place is offered second, in case the new one was an addition.
     */
    private fun calculateActiveSessionSuggestions(sessions: List<List<ExerciseSet>>): List<String> {
        val currentSession = sessions.firstOrNull() ?: return emptyList()
        val loggedIds = currentSession.map { it.exerciseId }.toSet()

        val currentSequence = currentSession.sortedBy { it.timestamp }
            .map { it.exerciseId }
            .distinct()

        val pastSessions = sessions.drop(1).take(RECENT_SESSIONS_LIMIT)
        val knownIds = pastSessions.flatten().mapTo(mutableSetOf()) { it.exerciseId }
        // Null stands for an exercise with no past session.
        val steps = currentSequence.map { id -> id.takeIf { it in knownIds } }

        val ranked = rankFollowers(steps, pastSessions, loggedIds)
        if (steps.lastOrNull() != null) return ranked

        val before = steps.dropLast(1)
        val usualHere = if (before.isEmpty()) {
            calculateNewSessionSuggestions(pastSessions).firstOrNull { it !in loggedIds }
        } else {
            rankFollowers(before, pastSessions, loggedIds).firstOrNull()
        } ?: return ranked
        val others = ranked.filter { it != usualHere }
        return others.take(1) + usualHere + others.drop(1)
    }

    private fun rankFollowers(
        steps: List<String?>,
        pastSessions: List<List<ExerciseSet>>,
        excludedIds: Set<String>
    ): List<String> {
        val candidateScores = mutableMapOf<String, Float>()

        for ((pastIndex, session) in pastSessions.withIndex()) {
            val weight = recencyWeight(pastIndex)
            val pastSequence = session.sortedBy { it.timestamp }
                .map { it.exerciseId }
                .distinct()

            for ((index, candidateId) in pastSequence.withIndex()) {
                if (candidateId in excludedIds) continue

                val matchLength = calculateMatchLength(steps, pastSequence, index)
                val score = when (matchLength) {
                    0 -> 1f
                    1 -> 5f
                    2 -> 15f
                    else -> 30f
                }

                candidateScores[candidateId] = candidateScores.getOrDefault(candidateId, 0f) + score * weight
            }
        }

        return candidateScores.entries
            .sortedByDescending { it.value }
            .map { it.key }
    }

    /**
     * How many of the session's exercises, newest first, precede the candidate in the same order. An unknown
     * step fills its place without counting. A session made only of unknown steps matches a candidate at the
     * same distance from the start.
     */
    private fun calculateMatchLength(
        steps: List<String?>,
        pastSequence: List<String>,
        candidateIndex: Int
    ): Int {
        var position = 0
        var matched = 0
        while (position < steps.size && position < candidateIndex) {
            val step = steps[steps.size - 1 - position]
            if (step != null) {
                if (pastSequence[candidateIndex - 1 - position] != step) break
                matched++
            }
            position++
        }
        val sameDistanceFromStart = position == steps.size && candidateIndex == steps.size
        return if (matched == 0 && sameDistanceFromStart && steps.all { it == null }) 1 else matched
    }

    /**
     * What you start with, weighed by recency. A past session also counts extra when the session before it
     * started like your last one, so a rotation (push, pull, legs) suggests the next day of the cycle, not
     * the overall favourite.
     */
    private fun calculateNewSessionSuggestions(sessions: List<List<ExerciseSet>>): List<String> {
        val recent = sessions.take(RECENT_SESSIONS_LIMIT)
        val starters = recent.map { session -> session.minByOrNull { it.timestamp }?.exerciseId }
        val lastStarter = starters.firstOrNull()

        val scores = linkedMapOf<String, Float>()
        for ((index, starter) in starters.withIndex()) {
            if (starter == null) continue
            val precedingStarter = starters.getOrNull(index + 1)
            val followedSameStart = lastStarter != null && precedingStarter == lastStarter
            val weight = recencyWeight(index) * if (followedSameStart) 1f + EngineDefaults.SUGGESTION_ROTATION_BONUS else 1f
            scores[starter] = (scores[starter] ?: 0f) + weight
        }
        return scores.entries.sortedByDescending { it.value }.map { it.key }
    }
}
