package com.ferrea.feature.trend

import com.ferrea.domain.stats.ExerciseSummary
import com.ferrea.domain.stats.SetSummary
import com.ferrea.domain.stats.StatsExportGuide
import com.ferrea.domain.stats.StatsSummary
import com.ferrea.domain.units.UnitSystem
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Writes a [StatsSummary] as JSON for personal use or an AI assistant. Machine-readable:
 * ISO dates, plain numbers, no locale formatting. Weights are in [StatsSummary.unit].
 */
object StatsExport {

    const val FORMAT_VERSION = 1

    fun toJson(summary: StatsSummary, generatedAt: LocalDateTime): String {
        val unit = if (summary.unit == UnitSystem.METRIC) "kg" else "lb"
        val root = JSONObject()
        root.put("report_type", "FERREA_STATS_SUMMARY")
        root.put("format_version", FORMAT_VERSION)
        root.put("generated_at", generatedAt.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
        root.put("weight_unit", unit)
        // Read first by an AI, so it applies Ferrea's rules instead of guessing them.
        root.put("how_ferrea_works", JSONArray(StatsExportGuide.howFerreaWorks))
        root.put("rules", JSONObject(StatsExportGuide.rules()))
        root.put("settings", JSONObject().apply {
            put("one_rep_max_formula", summary.oneRepMaxFormula.displayName)
            put("plateau_threshold_sessions", summary.plateauThresholdSessions)
        })
        root.put("field_guide", JSONObject(StatsExportGuide.fieldGuide))

        val o = summary.overview
        root.put("overview", JSONObject().apply {
            put("lifetime_tonnage", o.lifetimeTonnage)
            put("total_sessions", o.totalSessions)
            put("days_trained", o.daysTrained)
            put("first_training_date", o.firstTrainingDate?.toString() ?: JSONObject.NULL)
            put("last_training_date", o.lastTrainingDate?.toString() ?: JSONObject.NULL)
            put("sessions_per_week_last_4_weeks", num(o.sessionsPerWeekLast4Weeks))
            put("sessions_per_week_last_12_weeks", num(o.sessionsPerWeekLast12Weeks))
            put("exercises_at_new_target", o.exercisesAtNewTarget)
            put("exercises_at_same_target", o.exercisesAtSameTarget)
        })

        root.put("exercises", JSONArray().apply { summary.exercises.forEach { put(exerciseJson(it)) } })

        root.put("weekly_tonnage_last_12_weeks", JSONArray().apply {
            summary.weeklyTonnage.forEach { week ->
                put(JSONObject().put("week_start", week.weekStart.toString()).put("tonnage", week.tonnage))
            }
        })
        root.put("working_sets_per_week_by_muscle_group_last_4_weeks", JSONObject().apply {
            summary.setsPerCategoryPerWeek.forEach { (category, perWeek) -> put(category.name, num(perWeek)) }
        })
        root.put("stalled_exercises", JSONArray(summary.stalledExercises))

        return root.toString(2)
    }

    private fun exerciseJson(e: ExerciseSummary) = JSONObject().apply {
        put("name", e.name)
        put("muscle_group", e.category.name)
        put("equipment", e.equipment.name)
        put("progression_mode", e.progressionMode.name)
        put("target_reps", e.targetReps)
        put("archived", e.archived)
        put("status", e.status)
        put("current_target", when {
            e.currentTargetSeconds != null -> JSONObject().put("duration_seconds", e.currentTargetSeconds)
            e.currentTargetReps == null -> JSONObject.NULL
            else -> JSONObject().apply {
                put("weight", e.currentTargetWeight?.let(::num) ?: JSONObject.NULL)
                put("reps", e.currentTargetReps)
            }
        })
        put("last_session", JSONObject().put("date", e.lastSessionDate.toString()).put("top_set", setJson(e.lastSessionTopSet)))
        put("est_1rm_now", e.est1RmNow?.let(::num) ?: JSONObject.NULL)
        put("est_1rm_change_pct_4_weeks", e.est1RmChangePct4Weeks?.let(::num) ?: JSONObject.NULL)
        put("est_1rm_change_pct_12_weeks", e.est1RmChangePct12Weeks?.let(::num) ?: JSONObject.NULL)
        put("sessions_without_progress", e.sessionsWithoutProgress)
        put("is_plateau", e.isPlateau)
        put("days_since_last_pr", e.daysSinceLastPr)
        put("all_time_best", setJson(e.allTimeBest).put("date", e.allTimeBestDate.toString()))
        put("total_sessions", e.totalSessions)
        put("avg_working_sets_per_session", num(e.avgWorkingSetsPerSession))
        put("sessions_per_week_last_12_weeks", num(e.sessionsPerWeekLast12Weeks))
        put("pr_history", JSONArray().apply {
            e.prHistory.forEach { pr -> put(setJson(pr.set).put("date", pr.date.toString())) }
        })
    }

    /** A timed set has no weight or reps, only the seconds it lasted. */
    private fun setJson(s: SetSummary) =
        if (s.durationSeconds != null) JSONObject().put("duration_seconds", s.durationSeconds)
        else JSONObject().put("weight", num(s.weight)).put("reps", s.reps)

    /** Two decimals as a plain number, so 82.5 stays 82.5 and float noise never shows. */
    private fun num(value: Float): Double = (value * 100f).roundToInt() / 100.0
}
