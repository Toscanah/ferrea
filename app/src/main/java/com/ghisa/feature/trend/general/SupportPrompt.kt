package com.ghisa.feature.trend.general

import com.ghisa.domain.progression.EngineDefaults
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.domain.progression.WorkoutEngine
import com.ghisa.domain.progression.groupIntoSessions

object SupportPrompt {
    /** Sessions logged before the one-time support card appears. */
    const val MIN_SESSIONS = 20

    fun shouldShow(sets: List<ExerciseSet>, isSupporter: Boolean, isDismissed: Boolean): Boolean {
        if (isSupporter || isDismissed) return false
        val sessions = sets
            .sortedByDescending { it.timestamp }
            .groupIntoSessions(EngineDefaults.SESSION_THRESHOLD_MS)
        return sessions.size >= MIN_SESSIONS
    }
}
