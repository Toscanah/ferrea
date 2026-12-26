package com.ferrea.domain.formatter

import java.util.Locale
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.DEFAULT_DURATION_CEILING_SECONDS
import com.ferrea.domain.model.StepScale
import com.ferrea.domain.model.StepTier
import com.ferrea.domain.model.progression.MetricUnit
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.domain.units.label
import kotlin.math.abs
import kotlin.math.roundToInt
import com.ferrea.domain.text.Words
import com.ferrea.domain.text.Phrase
import com.ferrea.domain.text.Count

/**
 * Single source of truth for formatting weight, reps, targets, and exercise performance grammar.
 *
 * Enforces unified typography:
 * - Uses proper Unicode multiplication symbol `×` (\u00D7) instead of ASCII 'x'.
 * - Compact `×` with spaces everywhere: set chips, history, cards and notifications ("80kg × 8").
 * - Every weight carries its unit; a zero weight reads as reps only ("8 reps").
 */
object FerreaGrammarFormatter {

    /** "1 rep" or "8 reps". */
    fun formatReps(reps: Int): String = formatCount(reps, Count.REPS)

    /** A hold's length: "45s", "1m" or "1m 05s". */
    fun formatDuration(seconds: Int): String {
        if (seconds < 60) return "${seconds}s"
        val minutes = seconds / 60
        val rest = seconds % 60
        return if (rest == 0) "${minutes}m" else "${minutes}m %02ds".format(rest)
    }

    /** The same length spelled out for screen readers: "45 seconds", "1 minute 5 seconds". */
    fun describeDuration(seconds: Int): String {
        val minutes = seconds / 60
        val rest = seconds % 60
        return when {
            minutes == 0 -> formatCount(rest, Count.SECONDS)
            rest == 0 -> formatCount(minutes, Count.MINUTES)
            else -> "${formatCount(minutes, Count.MINUTES)} ${formatCount(rest, Count.SECONDS)}"
        }
    }

    /** A single-number value in its own unit: "8 reps" or "45s". */
    fun formatMetric(value: Int, unit: MetricUnit): String = when (unit) {
        MetricUnit.REPS -> formatReps(value)
        MetricUnit.SECONDS -> formatDuration(value)
    }

    /** "1 set" or "3 sets", in the app language. */
    fun formatCount(quantity: Int, count: Count): String = Words.count(count, quantity)

    /**
     * Formats a completed or logged set in compact math notation.
     * e.g., "80kg × 8" or "8 reps" (for bodyweight/reps-only)
     */
    fun formatSetCompact(weight: Float, reps: Int, unit: UnitSystem, durationSeconds: Int? = null): String {
        if (durationSeconds != null) return formatDuration(durationSeconds)
        return if (weight <= 0f) {
            "${formatReps(reps)}"
        } else {
            val formattedWeight = WorkoutMathEngine.formatWeight(weight)
            "$formattedWeight${unit.label()} × $reps"
        }
    }

    /** "kilograms" or "pounds", spelled out for screen readers. */
    fun spokenUnit(unit: UnitSystem): String =
        Words(if (unit == UnitSystem.METRIC) Phrase.UNIT_KILOGRAMS else Phrase.UNIT_POUNDS)

    /**
     * Formats a set description for accessibility screen readers.
     * e.g., "Set 1, warm-up, 80 kilograms, 8 reps"
     */
    fun describeSet(
        weight: Float,
        reps: Int,
        unit: UnitSystem,
        index: Int,
        isWarmup: Boolean = false,
        durationSeconds: Int? = null
    ): String {
        val spokenReps = formatCount(reps, Count.REPS_SPOKEN)
        val value = when {
            durationSeconds != null -> describeDuration(durationSeconds)
            weight <= 0f -> spokenReps
            else -> "${WorkoutMathEngine.formatWeight(weight)} ${spokenUnit(unit)}, $spokenReps"
        }
        return Words(Phrase.SPOKEN_SET, index, if (isWarmup) Words(Phrase.SPOKEN_WARMUP, value) else value)
    }

    /**
     * Formats a target instruction for overload banners and suggestions.
     * e.g., "Target: 80kg × 8", or "Target: 8 reps" when there is no weight yet.
     */
    fun formatTargetInstruction(targetReps: Int, nextWeight: Float, unit: UnitSystem): String =
        Words(Phrase.PROG_TARGET, formatSetCompact(nextWeight, targetReps, unit))

    /**
     * Formats milestone progression cleared text.
     * e.g., "Cleared 80kg × 8 · Next 82.5kg × 8"
     */
    fun formatMilestoneCleared(
        currentWeight: Float,
        targetReps: Int,
        nextWeight: Float,
        unit: UnitSystem
    ): String {
        val currentFormatted = WorkoutMathEngine.formatWeight(currentWeight)
        val nextFormatted = WorkoutMathEngine.formatWeight(nextWeight)
        val unitLabel = unit.label()
        return Words(
            Phrase.PROG_CLEARED_NEXT,
            "$currentFormatted$unitLabel × $targetReps",
            "$nextFormatted$unitLabel × $targetReps"
        )
    }

    /**
     * Formats the last session performance header.
     * e.g., "Last: 80kg × 8" or "Last: 8 reps" or "First session"
     */
    fun formatLastSessionHeader(
        hasHistory: Boolean,
        weight: Float,
        reps: Int,
        unit: UnitSystem,
        isRepsOnly: Boolean = false,
        metricUnit: MetricUnit = MetricUnit.REPS
    ): String {
        if (!hasHistory) return Words(Phrase.PROG_FIRST_SESSION)
        val value = if (isRepsOnly || weight <= 0f) {
            formatMetric(reps, metricUnit)
        } else {
            "${WorkoutMathEngine.formatWeight(weight)}${unit.label()} × $reps"
        }
        return Words(Phrase.LAST_SESSION_VALUE, value)
    }

    /**
     * Formats a first session placeholder.
     * e.g., "Any weight × 10"
     */
    fun formatFirstSessionPlaceholder(targetReps: Int): String = Words(Phrase.ANY_WEIGHT_TARGET, targetReps)

    /**
     * Formats exercise library item subtitle summary.
     * e.g., "Barbell · 8 reps · 2.5kg step" or "Bodyweight · Reps only"
     */
    fun formatLibrarySummary(
        targetReps: Int,
        stepScale: StepScale,
        unit: UnitSystem,
        isRepsOnly: Boolean = false,
        isTimed: Boolean = false,
        durationCeilingSeconds: Int? = null
    ): String {
        if (isTimed) {
            return Words(Phrase.SUMMARY_TIMED, formatDuration(durationCeilingSeconds ?: DEFAULT_DURATION_CEILING_SECONDS))
        }
        if (isRepsOnly) return Words(Phrase.SUMMARY_REPS_ONLY)
        val label = unit.label()
        fun weight(value: Float) = "${WorkoutMathEngine.formatWeight(value)}$label"

        // The step used from the lightest weight, then only the tiers that actually change it.
        val tiers = stepScale.sortedTiers
        var step = tiers.lastOrNull { it.from <= 0f }?.step ?: stepScale.base
        val firstStep = step
        val changes = mutableListOf<StepTier>()
        for (tier in tiers.filter { it.from > 0f }) {
            if (abs(tier.step - step) > EngineDefaults.WEIGHT_EPSILON) {
                changes += tier
                step = tier.step
            }
        }

        val stepText = when (changes.size) {
            0 -> Words(Phrase.SUMMARY_STEP, weight(firstStep))
            1 -> Words(Phrase.SUMMARY_STEP_THEN, weight(firstStep), weight(changes[0].step), weight(changes[0].from))
            else -> Words(Phrase.SUMMARY_STEP_VARIES)
        }
        return "${formatReps(targetReps)} · $stepText"
    }


    /**
     * Formats a large tonnage number with localized thousands separators.
     * e.g., "15,000" or "15.000" depending on device locale.
     */
    fun formatTonnage(tonnage: Int, locale: Locale = Words.numberLocale()): String {
        return String.format(locale, "%,d", tonnage)
    }

    /**
     * Formats flavor text numbers with max 1 decimal and localized separators.
     * e.g., "68.2" or "68,2" standard SUVs
     */
    fun formatTonnageComparison(value: Float, locale: Locale = Words.numberLocale()): String {
        val rounded = (value * 10f).roundToInt() / 10f
        return if (rounded % 1f == 0f) String.format(locale, "%,d", rounded.toInt())
        else String.format(locale, "%,.1f", rounded)
    }
}
