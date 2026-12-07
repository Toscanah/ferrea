package com.ghisa.domain.mappers

import com.ghisa.domain.formatter.GhisaGrammarFormatter
import com.ghisa.domain.units.UnitSystem
import com.ghisa.domain.model.progression.ProgressionState
import com.ghisa.domain.model.progression.ProgressionSuggestion
import com.ghisa.domain.model.progression.MetricReason
import com.ghisa.domain.model.progression.MetricUnit
import com.ghisa.domain.progression.EngineDefaults
import com.ghisa.domain.progression.WorkoutMathEngine
import com.ghisa.domain.units.label
import kotlin.math.abs

/**
 * Status label and body line for a suggestion, shown on the Log card, the notification and Stats.
 *
 * Convention: the label is uppercase, one per meaning. The body is short fragments joined by
 * " · " with no final period; every target carries a unit or "reps", and every count goes through
 * [GhisaGrammarFormatter.formatReps]. A line says what a number counts once, and the "×" in
 * "80kg × 8" already says reps, so the word never follows it. Explanations that need full sentences belong in the card
 * captions (`captionFor`), not here.
 */
/**
 * [repsAtNextWeight]: reps already logged today at the next weight, after a cleared target.
 * [includeLighterNote]: false for the notification, where the line must stay short; the Log card
 * explains a skipped lighter session in its caption.
 */
fun ProgressionSuggestion.toDisplayMessage(
    unitSystem: UnitSystem = UnitSystem.METRIC,
    repsAtNextWeight: Int = 0,
    includeLighterNote: Boolean = true
): Pair<String, String> {
    return when (this) {
        is ProgressionSuggestion.StartTracking ->
            "FIRST SESSION" to "Target: any weight × $targetReps"

        is ProgressionSuggestion.OverloadReady ->
            "NEW TARGET" to withLighterSessionNote(
                GhisaGrammarFormatter.formatTargetInstruction(targetReps, nextWeight, unitSystem),
                lighterSessionSkipped && includeLighterNote
            )

        is ProgressionSuggestion.GoalReached -> {
            val cleared = GhisaGrammarFormatter.formatMilestoneCleared(weight, targetReps, nextWeight, unitSystem)
            // Once sets at the next weight start, say what the notification's "3/8" counts.
            val remaining = targetReps - repsAtNextWeight
            "GOAL REACHED" to if (repsAtNextWeight > 0 && remaining > 0) "$cleared ($remaining remaining)" else cleared
        }

        is ProgressionSuggestion.BuildVolume -> {
            val title = "SAME TARGET"

            val message = when (val r = reason) {
                // A heavier set that missed the reps: its weight becomes the new reference.
                is ProgressionSuggestion.VolumeReason.Overshoot ->
                    "Heavier weight kept · ${GhisaGrammarFormatter.formatTargetInstruction(r.targetReps, r.nextWeight, unitSystem)}"

                is ProgressionSuggestion.VolumeReason.RepsRemaining ->
                    "Best: ${GhisaGrammarFormatter.formatSetCompact(r.weight, r.targetReps - r.repsLeft, unitSystem)} · " +
                        "Target: ${GhisaGrammarFormatter.formatReps(r.targetReps)} (${r.repsLeft} remaining)"

                is ProgressionSuggestion.VolumeReason.ShortOnReps ->
                    "${GhisaGrammarFormatter.formatReps(r.repsShort)} short of last session · " +
                        GhisaGrammarFormatter.formatTargetInstruction(r.targetReps, r.nextWeight, unitSystem)

                is ProgressionSuggestion.VolumeReason.StandardTarget ->
                    GhisaGrammarFormatter.formatTargetInstruction(r.targetReps, r.nextWeight, unitSystem)
            }
            title to withLighterSessionNote(message, lighterSessionSkipped && includeLighterNote)
        }

        is ProgressionSuggestion.SingleMetric -> {
            fun value(n: Int) = GhisaGrammarFormatter.formatMetric(n, unit)
            // Reps are a bare count in "(2 remaining)"; a hold needs its unit: "(10s remaining)".
            fun amount(n: Int) = if (unit == MetricUnit.SECONDS) GhisaGrammarFormatter.formatDuration(n) else "$n"

            when (val r = reason) {
                is MetricReason.FirstSession ->
                    "FIRST SESSION" to if (unit == MetricUnit.SECONDS) "Target: as long as you can" else "Target: as many as you can"

                is MetricReason.Target ->
                    (if (r.held) "SAME TARGET" else "NEW TARGET") to
                        "Best: ${value(r.lastBest)} · Target: ${value(r.target)}"

                is MetricReason.Remaining ->
                    "SAME TARGET" to "Target: ${value(r.target)} (${amount(r.repsLeft)} remaining)"

                is MetricReason.GoalReached ->
                    "GOAL REACHED" to "Cleared ${value(r.cleared)} · Next ${value(r.nextTarget)}"

                is MetricReason.AtCeiling ->
                    "AT CEILING" to "Target stays at ${value(r.ceiling)}"
            }
        }
    }
}

/**
 * Text for the status-bar chip of the Live Update notification, or null to let the notification
 * show its own default (a "6/8" progress count, or the target reps). Always carries a unit or
 * "reps". [repsAtNextWeight] is the reps already logged at the next weight today.
 */
fun ProgressionSuggestion.toChipText(unitSystem: UnitSystem, repsAtNextWeight: Int = 0): String? {
    fun weightChip(weight: Float, reps: Int): String =
        if (weight <= 0f) GhisaGrammarFormatter.formatReps(reps)
        else "${WorkoutMathEngine.formatWeight(weight)}${unitSystem.label()}"

    return when (this) {
        is ProgressionSuggestion.StartTracking -> null
        is ProgressionSuggestion.OverloadReady -> weightChip(nextWeight, targetReps)
        is ProgressionSuggestion.GoalReached ->
            if (repsAtNextWeight > 0) null else weightChip(nextWeight, targetReps)
        is ProgressionSuggestion.BuildVolume -> when (val r = reason) {
            is ProgressionSuggestion.VolumeReason.Overshoot -> weightChip(r.nextWeight, r.targetReps)
            is ProgressionSuggestion.VolumeReason.StandardTarget -> weightChip(r.nextWeight, r.targetReps)
            is ProgressionSuggestion.VolumeReason.ShortOnReps -> weightChip(r.nextWeight, r.targetReps)
            is ProgressionSuggestion.VolumeReason.RepsRemaining -> null
        }
        is ProgressionSuggestion.SingleMetric -> when (val r = reason) {
            is MetricReason.Remaining -> null
            is MetricReason.GoalReached -> GhisaGrammarFormatter.formatMetric(r.nextTarget, unit)
            is MetricReason.Target -> GhisaGrammarFormatter.formatMetric(r.target, unit)
            is MetricReason.AtCeiling -> GhisaGrammarFormatter.formatMetric(r.ceiling, unit)
            is MetricReason.FirstSession -> if (unit == MetricUnit.SECONDS) "Max time" else "Max reps"
        }
    }
}

/**
 * Reps a weight exercise still needs to reach [targetReps] at its next weight: counted from what was logged
 * at that weight today, or last session when it was the same weight; the whole target when nothing was.
 */
fun ProgressionState.repsToTarget(targetReps: Int): Int {
    val done = when {
        setsToday > 0 && repsAtNextWeight > 0 -> repsAtNextWeight
        abs(previousWeight - nextWeight) <= EngineDefaults.WEIGHT_EPSILON -> previousReps
        else -> 0
    }
    return (targetReps - done).coerceAtLeast(0)
}

/** List text for a weight exercise with a new target: small line, then highlighted line. */
fun ProgressionState.toWeightReadyListText(targetReps: Int, unit: UnitSystem): Pair<String, String> {
    // Logged without weight: there is no jump to show, only the target.
    if (nextWeight <= 0f) return "Target" to GhisaGrammarFormatter.formatReps(targetReps)
    fun written(weight: Float) = "${WorkoutMathEngine.formatWeight(weight)}${unit.label()}"
    // A target cleared today starts from the weight cleared today, not from last session's reference.
    val clearedToday = (progressionSuggestion as? ProgressionSuggestion.GoalReached)?.weight
    val from = clearedToday?.takeIf { it > 0f } ?: previousWeight.takeIf { it > 0f } ?: latestWeight
    return "${written(from)} to" to written(nextWeight)
}

/** List text for a weight exercise on the same target: highlighted line, then small line. */
fun ProgressionState.toWeightBuildListText(targetReps: Int, unit: UnitSystem): Pair<String, String> {
    val detail = if (nextWeight <= 0f) {
        "to ${GhisaGrammarFormatter.formatReps(targetReps)}"
    } else {
        "at ${WorkoutMathEngine.formatWeight(nextWeight)}${unit.label()}"
    }
    return "${repsToTarget(targetReps)} left" to detail
}

/** Appended when the last session was much lighter and is skipped as the reference. */
const val LIGHTER_SESSION_NOTE = "Last session was lighter, target kept"

private fun withLighterSessionNote(message: String, skipped: Boolean): String =
    if (skipped) "$message · $LIGHTER_SESSION_NOTE" else message

private fun repsText(value: Int, unit: MetricUnit = MetricUnit.REPS): String =
    GhisaGrammarFormatter.formatMetric(value, unit)

/** Reps still needed to reach the current target, or null when no target is pending. */
fun MetricReason.repsLeft(): Int? = when (this) {
    is MetricReason.Target -> (target - lastBest).coerceAtLeast(0)
    is MetricReason.Remaining -> repsLeft
    else -> null
}

/** List text for a single-number exercise that is ready to progress: small line, then highlighted line. */
fun MetricReason.toReadyListText(unit: MetricUnit = MetricUnit.REPS): Pair<String, String> = when (this) {
    is MetricReason.Target -> "${repsText(lastBest, unit)} to" to repsText(target, unit)
    is MetricReason.Remaining -> "${repsText(target - repsLeft, unit)} to" to repsText(target, unit)
    is MetricReason.GoalReached -> "${repsText(cleared, unit)} to" to repsText(nextTarget, unit)
    is MetricReason.AtCeiling -> "At ceiling" to repsText(ceiling, unit)
    is MetricReason.FirstSession -> "First session" to ""
}

/** List text for a single-number exercise that is building volume: highlighted line, then small line. */
fun MetricReason.toBuildListText(unit: MetricUnit = MetricUnit.REPS): Pair<String, String> = when (this) {
    is MetricReason.Target -> "${amountLeft(repsLeft() ?: 0, unit)} left" to "to ${repsText(target, unit)}"
    is MetricReason.Remaining -> "${amountLeft(repsLeft, unit)} left" to "to ${repsText(target, unit)}"
    else -> toReadyListText(unit).let { (small, highlighted) -> highlighted to small }
}

private fun amountLeft(value: Int, unit: MetricUnit): String =
    if (unit == MetricUnit.SECONDS) GhisaGrammarFormatter.formatDuration(value) else "$value"
