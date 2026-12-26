package com.ferrea.domain.mappers

import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.progression.ProgressionState
import com.ferrea.domain.model.progression.ProgressionSuggestion
import com.ferrea.domain.model.progression.MetricReason
import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.domain.units.label
import kotlin.math.abs
import com.ferrea.domain.text.Words
import com.ferrea.domain.text.Phrase

/**
 * Status label and body line for a suggestion, shown on the Log card and the notification.
 *
 * Convention: the label is uppercase, one per meaning. The body is short fragments joined by
 * " · " with no final period; every target carries a unit or "reps", and every count goes through
 * [FerreaGrammarFormatter.formatReps]. A line says what a number counts once, and the "×" in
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
            Words(Phrase.LABEL_FIRST_SESSION) to Words(Phrase.PROG_FIRST_TARGET, targetReps)

        is ProgressionSuggestion.OverloadReady ->
            Words(Phrase.LABEL_NEW_TARGET) to withLighterSessionNote(
                FerreaGrammarFormatter.formatTargetInstruction(targetReps, nextWeight, unitSystem),
                lighterSessionSkipped && includeLighterNote
            )

        is ProgressionSuggestion.GoalReached -> {
            val cleared = FerreaGrammarFormatter.formatMilestoneCleared(weight, targetReps, nextWeight, unitSystem)
            // Once sets at the next weight start, say what the notification's "3/8" counts.
            val remaining = targetReps - repsAtNextWeight
            Words(Phrase.LABEL_GOAL_REACHED) to if (repsAtNextWeight > 0 && remaining > 0) {
                Words(Phrase.PROG_WITH_REMAINING, cleared, "$remaining")
            } else {
                cleared
            }
        }

        is ProgressionSuggestion.BuildVolume -> {
            val title = Words(Phrase.LABEL_SAME_TARGET)

            val message = when (val r = reason) {
                // A heavier set that missed the reps: its weight becomes the new reference.
                is ProgressionSuggestion.VolumeReason.Overshoot ->
                    Words(
                        Phrase.PROG_HEAVIER_KEPT,
                        FerreaGrammarFormatter.formatTargetInstruction(r.targetReps, r.nextWeight, unitSystem)
                    )

                is ProgressionSuggestion.VolumeReason.RepsRemaining ->
                    Words(
                        Phrase.PROG_WITH_REMAINING,
                        Words(
                            Phrase.PROG_BEST_TARGET,
                            FerreaGrammarFormatter.formatSetCompact(r.weight, r.targetReps - r.repsLeft, unitSystem),
                            FerreaGrammarFormatter.formatReps(r.targetReps)
                        ),
                        "${r.repsLeft}"
                    )

                is ProgressionSuggestion.VolumeReason.ShortOnReps ->
                    Words(
                        Phrase.PROG_SHORT_OF_LAST,
                        FerreaGrammarFormatter.formatReps(r.repsShort),
                        FerreaGrammarFormatter.formatTargetInstruction(r.targetReps, r.nextWeight, unitSystem)
                    )

                is ProgressionSuggestion.VolumeReason.StandardTarget ->
                    FerreaGrammarFormatter.formatTargetInstruction(r.targetReps, r.nextWeight, unitSystem)
            }
            title to withLighterSessionNote(message, lighterSessionSkipped && includeLighterNote)
        }

        is ProgressionSuggestion.SingleMetric -> {
            fun value(n: Int) = FerreaGrammarFormatter.formatMetric(n, unit)
            // Reps are a bare count in "(2 remaining)"; a hold needs its unit: "(10s remaining)".
            fun amount(n: Int) = if (unit == MetricUnit.SECONDS) FerreaGrammarFormatter.formatDuration(n) else "$n"

            when (val r = reason) {
                is MetricReason.FirstSession ->
                    Words(Phrase.LABEL_FIRST_SESSION) to
                        Words(if (unit == MetricUnit.SECONDS) Phrase.PROG_AS_LONG else Phrase.PROG_AS_MANY)

                is MetricReason.Target ->
                    Words(if (r.held) Phrase.LABEL_SAME_TARGET else Phrase.LABEL_NEW_TARGET) to
                        Words(Phrase.PROG_BEST_TARGET, value(r.lastBest), value(r.target))

                is MetricReason.Remaining ->
                    Words(Phrase.LABEL_SAME_TARGET) to
                        Words(Phrase.PROG_WITH_REMAINING, Words(Phrase.PROG_TARGET, value(r.target)), amount(r.repsLeft))

                is MetricReason.GoalReached ->
                    Words(Phrase.LABEL_GOAL_REACHED) to
                        Words(Phrase.PROG_CLEARED_NEXT, value(r.cleared), value(r.nextTarget))

                is MetricReason.AtCeiling ->
                    Words(Phrase.LABEL_AT_CEILING) to Words(Phrase.PROG_CEILING, value(r.ceiling))
            }
        }
    }
}

/** The status card under By exercise: a small title, the target as the big value, at most one line. */
data class StatusCardText(val title: String, val value: String, val note: String? = null)

/**
 * Shorter than [toDisplayMessage] on purpose: the card names the target and nothing else, plus a line
 * only when the number would puzzle without it. Why a set fell short belongs to the Log card and the
 * notification.
 */
fun ProgressionSuggestion.toStatusCard(unitSystem: UnitSystem): StatusCardText {
    fun set(weight: Float, reps: Int) = FerreaGrammarFormatter.formatSetCompact(weight, reps, unitSystem)
    fun lighter(skipped: Boolean) = if (skipped) Words(Phrase.STATUS_LIGHTER) else null

    return when (this) {
        is ProgressionSuggestion.StartTracking -> StatusCardText(
            Words(Phrase.PROG_FIRST_SESSION),
            FerreaGrammarFormatter.formatReps(targetReps),
            Words(Phrase.STATUS_ANY_WEIGHT)
        )

        is ProgressionSuggestion.OverloadReady -> StatusCardText(
            Words(Phrase.STATUS_NEW_TARGET), set(nextWeight, targetReps), lighter(lighterSessionSkipped)
        )

        is ProgressionSuggestion.GoalReached -> StatusCardText(
            Words(Phrase.STATUS_NEXT_TARGET), set(nextWeight, targetReps), Words(Phrase.STATUS_CLEARED_TODAY)
        )

        is ProgressionSuggestion.BuildVolume -> {
            val title = Words(Phrase.STATUS_SAME_TARGET)
            val note = lighter(lighterSessionSkipped)
            when (val r = reason) {
                is ProgressionSuggestion.VolumeReason.Overshoot ->
                    StatusCardText(title, set(r.nextWeight, r.targetReps), note)

                is ProgressionSuggestion.VolumeReason.ShortOnReps ->
                    StatusCardText(title, set(r.nextWeight, r.targetReps), note)

                is ProgressionSuggestion.VolumeReason.StandardTarget ->
                    StatusCardText(title, set(r.nextWeight, r.targetReps), note)

                is ProgressionSuggestion.VolumeReason.RepsRemaining -> StatusCardText(
                    title,
                    set(r.weight, r.targetReps),
                    Words(Phrase.CARD_TO_GO, FerreaGrammarFormatter.formatReps(r.repsLeft))
                )
            }
        }

        is ProgressionSuggestion.SingleMetric -> {
            fun value(n: Int) = FerreaGrammarFormatter.formatMetric(n, unit)
            when (val r = reason) {
                is MetricReason.FirstSession -> StatusCardText(
                    Words(Phrase.PROG_FIRST_SESSION),
                    Words(if (unit == MetricUnit.SECONDS) Phrase.PROG_MAX_TIME else Phrase.PROG_MAX_REPS)
                )

                is MetricReason.Target -> StatusCardText(
                    Words(if (r.held) Phrase.STATUS_SAME_TARGET else Phrase.STATUS_NEW_TARGET),
                    value(r.target)
                )

                is MetricReason.Remaining -> StatusCardText(
                    Words(Phrase.STATUS_SAME_TARGET), value(r.target), Words(Phrase.CARD_TO_GO, value(r.repsLeft))
                )

                is MetricReason.GoalReached -> StatusCardText(
                    Words(Phrase.STATUS_NEXT_TARGET), value(r.nextTarget), Words(Phrase.STATUS_CLEARED_TODAY)
                )

                is MetricReason.AtCeiling ->
                    StatusCardText(Words(Phrase.PROG_LIST_AT_CEILING), value(r.ceiling))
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
        if (weight <= 0f) FerreaGrammarFormatter.formatReps(reps)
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
            is MetricReason.GoalReached -> FerreaGrammarFormatter.formatMetric(r.nextTarget, unit)
            is MetricReason.Target -> FerreaGrammarFormatter.formatMetric(r.target, unit)
            is MetricReason.AtCeiling -> FerreaGrammarFormatter.formatMetric(r.ceiling, unit)
            is MetricReason.FirstSession ->
                Words(if (unit == MetricUnit.SECONDS) Phrase.PROG_MAX_TIME else Phrase.PROG_MAX_REPS)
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
    if (nextWeight <= 0f) return Words(Phrase.PROG_LIST_TARGET) to FerreaGrammarFormatter.formatReps(targetReps)
    fun written(weight: Float) = "${WorkoutMathEngine.formatWeight(weight)}${unit.label()}"
    // A target cleared today starts from the weight cleared today, not from last session's reference.
    val clearedToday = (progressionSuggestion as? ProgressionSuggestion.GoalReached)?.weight
    val from = clearedToday?.takeIf { it > 0f } ?: previousWeight.takeIf { it > 0f } ?: latestWeight
    return Words(Phrase.PROG_LIST_FROM, written(from)) to written(nextWeight)
}

/** List text for a weight exercise on the same target: highlighted line, then small line. */
fun ProgressionState.toWeightBuildListText(targetReps: Int, unit: UnitSystem): Pair<String, String> {
    val detail = if (nextWeight <= 0f) {
        Words(Phrase.PROG_LIST_TO, FerreaGrammarFormatter.formatReps(targetReps))
    } else {
        Words(Phrase.PROG_LIST_AT, "${WorkoutMathEngine.formatWeight(nextWeight)}${unit.label()}")
    }
    return Words(Phrase.PROG_LIST_LEFT, "${repsToTarget(targetReps)}") to detail
}

/** Appended when the last session was much lighter and is skipped as the reference. */
val LIGHTER_SESSION_NOTE: String get() = Words(Phrase.PROG_LIGHTER_NOTE)

private fun withLighterSessionNote(message: String, skipped: Boolean): String =
    if (skipped) "$message · $LIGHTER_SESSION_NOTE" else message

private fun repsText(value: Int, unit: MetricUnit = MetricUnit.REPS): String =
    FerreaGrammarFormatter.formatMetric(value, unit)

/** Reps still needed to reach the current target, or null when no target is pending. */
fun MetricReason.repsLeft(): Int? = when (this) {
    is MetricReason.Target -> (target - lastBest).coerceAtLeast(0)
    is MetricReason.Remaining -> repsLeft
    else -> null
}

/** List text for a single-number exercise that is ready to progress: small line, then highlighted line. */
fun MetricReason.toReadyListText(unit: MetricUnit = MetricUnit.REPS): Pair<String, String> = when (this) {
    is MetricReason.Target -> Words(Phrase.PROG_LIST_FROM, repsText(lastBest, unit)) to repsText(target, unit)
    is MetricReason.Remaining ->
        Words(Phrase.PROG_LIST_FROM, repsText(target - repsLeft, unit)) to repsText(target, unit)
    is MetricReason.GoalReached -> Words(Phrase.PROG_LIST_FROM, repsText(cleared, unit)) to repsText(nextTarget, unit)
    is MetricReason.AtCeiling -> Words(Phrase.PROG_LIST_AT_CEILING) to repsText(ceiling, unit)
    is MetricReason.FirstSession -> Words(Phrase.PROG_FIRST_SESSION) to ""
}

/** List text for a single-number exercise that is building volume: highlighted line, then small line. */
fun MetricReason.toBuildListText(unit: MetricUnit = MetricUnit.REPS): Pair<String, String> = when (this) {
    is MetricReason.Target -> Words(Phrase.PROG_LIST_LEFT, amountLeft(repsLeft() ?: 0, unit)) to
        Words(Phrase.PROG_LIST_TO, repsText(target, unit))
    is MetricReason.Remaining -> Words(Phrase.PROG_LIST_LEFT, amountLeft(repsLeft, unit)) to
        Words(Phrase.PROG_LIST_TO, repsText(target, unit))
    else -> toReadyListText(unit).let { (small, highlighted) -> highlighted to small }
}

private fun amountLeft(value: Int, unit: MetricUnit): String =
    if (unit == MetricUnit.SECONDS) FerreaGrammarFormatter.formatDuration(value) else "$value"
