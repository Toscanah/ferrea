package com.ghisa.domain.progression

import com.ghisa.data.local.datastore.AppSettings
import com.ghisa.domain.model.Exercise
import com.ghisa.domain.model.ExerciseSet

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

    private fun calculateActiveSessionSuggestions(sessions: List<List<ExerciseSet>>): List<String> {
        val currentSession = sessions.firstOrNull() ?: return emptyList()
        val alreadyLoggedIds = currentSession.map { it.exerciseId }.toSet()

        val currentSequence = currentSession.sortedBy { it.timestamp }
            .map { it.exerciseId }
            .distinct()

        val candidateScores = mutableMapOf<String, Float>()
        val pastSessions = sessions.drop(1).take(RECENT_SESSIONS_LIMIT)

        for ((pastIndex, session) in pastSessions.withIndex()) {
            val weight = recencyWeight(pastIndex)
            val pastSequence = session.sortedBy { it.timestamp }
                .map { it.exerciseId }
                .distinct()

            for ((index, candidateId) in pastSequence.withIndex()) {
                if (candidateId in alreadyLoggedIds) continue

                val matchLength = calculateMatchLength(currentSequence, pastSequence, index)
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

    private fun calculateMatchLength(
        currentSequence: List<String>,
        pastSequence: List<String>,
        candidateIndex: Int
    ): Int {
        var matchLength = 0
        while (matchLength < currentSequence.size && matchLength < candidateIndex) {
            val pastPrecedingId = pastSequence[candidateIndex - 1 - matchLength]
            val currentPrecedingId = currentSequence[currentSequence.size - 1 - matchLength]

            if (pastPrecedingId == currentPrecedingId) {
                matchLength++
            } else {
                break
            }
        }
        return matchLength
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
