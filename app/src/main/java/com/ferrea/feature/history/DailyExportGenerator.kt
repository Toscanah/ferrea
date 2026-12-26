package com.ferrea.feature.history

import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.ProgressionMode
import com.ferrea.domain.units.fromKg
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DailyExportGenerator {
    fun generateDailyReport(
        dateMillis: Long,
        sessions: List<WorkoutSession>,
        unitSystem: UnitSystem
    ): String {
        val root = JSONObject()

        val localDate = Instant.ofEpochMilli(dateMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val formattedDate = localDate.format(DateTimeFormatter.ISO_LOCAL_DATE)

        root.put("report_date", formattedDate)
        root.put("unit_system", if (unitSystem == UnitSystem.METRIC) "METRIC (kg)" else "IMPERIAL (lbs)")

        val sessionsArray = JSONArray()

        sessions.forEach { session ->
            val sessionObj = JSONObject()

            val startTime = formatTime(session.startMillis)
            val endTime = formatTime(session.endMillis)
            sessionObj.put("time_range", "$startTime - $endTime")

            val exercisesArray = JSONArray()
            session.exercises.forEach { ex ->
                val exObj = JSONObject()
                exObj.put("exercise_name", ex.name)
                exObj.put("equipment", ex.equipment.name)
                exObj.put("progression_mode", ex.progressionMode.name)
                exObj.put("target_reps_per_set", ex.targetReps)

                // Add the step increment (weight jump)
                val isTimed = ex.progressionMode == ProgressionMode.TIMED
                val stepScaleBase = if (ex.progressionMode != ProgressionMode.WEIGHT_REPS) {
                    0f
                } else {
                    // Steps are equipment values, so each unit has its own and none is converted.
                    if (unitSystem == UnitSystem.METRIC) ex.weightStep else ex.weightStepLb
                }
                exObj.put("weight_step", stepScaleBase)

                // Rename progression_status
                exObj.put("progression_status", ex.status.name)

                // Already in the display unit, so it must not be converted again.
                val pState = ex.progressionState
                val perfObj = JSONObject()

                // Reps-only and timed exercises have no weight.
                val isRepsOnly = ex.progressionMode != ProgressionMode.WEIGHT_REPS
                val pWeight = if (isRepsOnly) 0f else pState.previousWeight
                val tWeight = if (isRepsOnly) 0f else pState.latestWeight
                val nWeight = if (isRepsOnly) 0f else pState.nextWeight

                // For a timed exercise the engine's "reps" are seconds, and they are exported as such.
                val prevSessionBest = JSONObject()
                val todayBest = JSONObject()
                if (isTimed) {
                    prevSessionBest.put("duration_seconds", pState.previousReps)
                    todayBest.put("duration_seconds", pState.latestReps)
                } else {
                    prevSessionBest.put("weight", pWeight)
                    prevSessionBest.put("reps", pState.previousReps)
                    todayBest.put("weight", tWeight)
                    todayBest.put("reps", pState.latestReps)
                }

                perfObj.put("previous_session_best_set", prevSessionBest)
                perfObj.put("today_best_set", todayBest)

                if (!isRepsOnly) {
                    perfObj.put("next_session_suggested_weight", nWeight)
                }

                exObj.put("performance_summary", perfObj)

                val setsArray = JSONArray()
                ex.sets.forEach { set ->
                    val setObj = JSONObject()
                    setObj.put("is_warmup", set.isWarmup)
                    if (isTimed) {
                        setObj.put("duration_seconds", set.durationSeconds ?: 0)
                    } else {
                        val w = if (isRepsOnly) 0f else unitSystem.fromKg(set.weight)
                        setObj.put("weight", w)
                        setObj.put("reps", set.reps)
                    }
                    setsArray.put(setObj)
                }
                exObj.put("all_sets_logged_today", setsArray)

                exercisesArray.put(exObj)
            }

            sessionObj.put("exercises", exercisesArray)
            sessionsArray.put(sessionObj)
        }

        root.put("sessions", sessionsArray)

        return root.toString(2)
    }

    private fun formatTime(millis: Long): String {
        return Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
            .format(DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT))
    }
}
