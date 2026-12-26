package com.ferrea.domain.progression

import java.util.*
import kotlin.math.roundToInt
import com.ferrea.domain.text.Words

object WorkoutMathEngine {
    fun calculateOneRepMax(weight: Float, reps: Int, formulaModel: OneRepMaxFormula = OneRepMaxFormula.EPLEY): Float {
        if (weight <= 0f || reps <= 0 || reps > EngineDefaults.MAX_ESTIMATE_REPS) return 0f
        if (reps == 1) return weight
        return when (formulaModel) {
            OneRepMaxFormula.BRZYCKI -> weight * 36f / (37f - reps)
            OneRepMaxFormula.LANDER -> weight * 100f / (101.3f - 2.67123f * reps)
            OneRepMaxFormula.EPLEY -> weight * (1f + reps / 30f)
        }
    }

    fun calculateIntensityMatch(
        target1RM: Float,
        weight: Float,
        targetReps: Int = 10
    ): Int {
        if (weight <= 0f || target1RM <= 0f) return 0
        
        // Use Brzycki inverted for realistic rep estimation
        val rawReps = (37f - (weight * 36f / target1RM)).roundToInt()
        
        // Keep lighter / heavier matrix options within pragmatic strength training rep ranges
        val minReps = (targetReps - 4).coerceAtLeast(3)
        val maxReps = targetReps + 5
        
        return rawReps.coerceIn(minReps, maxReps)
    }

    fun formatWeight(w: Float, locale: Locale = Words.numberLocale()): String =
        if (w % 1f == 0f) w.toInt().toString()
        else String.format(locale, "%.3f", w).trimEnd('0').trimEnd('.', ',')

    /** For editable fields: always a dot, so the text parses in every locale. */
    fun formatWeightInput(w: Float): String = formatWeight(w, Locale.ROOT)

    fun formatEstimate(value: Float, locale: Locale = Words.numberLocale()): String {
        val rounded = (value * 10f).roundToInt() / 10f
        return if (rounded % 1f == 0f) rounded.toInt().toString()
        else String.format(locale, "%.1f", rounded).trimEnd('0').trimEnd('.', ',')
    }
}
