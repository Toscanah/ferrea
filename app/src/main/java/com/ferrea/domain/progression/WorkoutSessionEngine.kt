package com.ferrea.domain.progression

import com.ferrea.domain.model.ExerciseSet

fun List<ExerciseSet>.groupIntoSessions(
    sessionThresholdMs: Long = EngineDefaults.SESSION_THRESHOLD_MS
): List<List<ExerciseSet>> {
    if (isEmpty()) return emptyList()

    val sessions = mutableListOf<List<ExerciseSet>>()
    var currentCluster = mutableListOf(this[0])

    for (i in 1 until size) {
        val timeDiff = this[i - 1].timestamp - this[i].timestamp
        if (timeDiff < sessionThresholdMs) {
            currentCluster.add(this[i])
        } else {
            sessions.add(currentCluster)
            currentCluster = mutableListOf(this[i])
        }
    }
    sessions.add(currentCluster)
    return sessions
}

object WorkoutSessionEngine {
    fun groupSetsIntoSessions(
        sortedSets: List<ExerciseSet>,
        sessionThresholdMs: Long = EngineDefaults.SESSION_THRESHOLD_MS
    ): List<List<ExerciseSet>> = sortedSets.groupIntoSessions(sessionThresholdMs)
}
