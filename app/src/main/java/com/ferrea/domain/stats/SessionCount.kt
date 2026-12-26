package com.ferrea.domain.stats

import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.progression.groupIntoSessions
import com.ferrea.domain.progression.targetRepsWhenLogged

/** How many sessions of one exercise count, and when the first of them started. */
data class SessionCount(val count: Int, val firstStartedAt: Long?, val sessions: List<List<ExerciseSet>>)

/**
 * The sessions of one exercise that count: those with at least one working set, as progression sees it (reps at
 * or above half the target, never under [EngineDefaults.QUALITY_FLOOR]). A day of heavy singles or one stray
 * rep is a logged session, but not a session of this exercise. The target is the one the sets were logged with,
 * so raising it later does not drop old sessions. A reps-only or timed exercise has no such floor: every
 * session with a set counts. [sets] may be in any order and must exclude warm-ups. [sessions] is newest first.
 */
fun countWorkingSessions(sets: List<ExerciseSet>, currentTargetReps: Int, repsOnly: Boolean): SessionCount {
    val sessions = sets.sortedByDescending { it.timestamp }
        .groupIntoSessions(EngineDefaults.SESSION_THRESHOLD_MS)
        .filter { it.isNotEmpty() }
        .filter { session ->
            repsOnly || run {
                val floor = maxOf(session.targetRepsWhenLogged(currentTargetReps) / 2, EngineDefaults.QUALITY_FLOOR)
                session.any { it.reps >= floor }
            }
        }
    return SessionCount(
        count = sessions.size,
        firstStartedAt = sessions.minOfOrNull { session -> session.minOf { it.timestamp } },
        sessions = sessions
    )
}
