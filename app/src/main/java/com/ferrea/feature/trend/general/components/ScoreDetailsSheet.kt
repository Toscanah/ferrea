package com.ferrea.feature.trend.general.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ferrea.core.designsystem.AppAlpha
import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.ui.components.sheets.AppModalSheet
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.progression.TrendBreakdown
import com.ferrea.domain.progression.TrendEngine
import com.ferrea.domain.progression.TrendLift
import com.ferrea.domain.progression.TrendSkip
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.domain.units.fromKg
import com.ferrea.domain.units.label
import com.ferrea.domain.TimeUnits
import com.ferrea.feature.trend.general.adaptationBannerTitle
import java.util.Locale

/**
 * Personal-use sheet ([com.ferrea.app.AppFeatures.SCORE_DETAILS_ENABLED]): every number behind the
 * overall trend banner on Stats > Overview, from [TrendEngine].
 */
@Composable
fun ScoreDetailsSheet(
    allSets: List<ExerciseSet>,
    allExercises: List<Exercise>,
    settings: AppSettings,
    onDismiss: () -> Unit
) {
    val workingSets = remember(allSets) { allSets.filter { !it.isWarmup } }
    val targetReps = remember(allExercises) { allExercises.associate { it.id to it.preferredTargetReps } }
    val breakdown = remember(workingSets, targetReps, settings.formulaModel) {
        TrendEngine.analyze(workingSets, settings.formulaModel, targetRepsByExercise = targetReps)
    }
    val names = remember(allExercises) { allExercises.associate { it.id to it.name } }
    val unit = settings.unitSystem

    AppModalSheet(onDismissRequest = onDismiss, title = "How the banner is scored") {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Lg)) {
            ResultBlock(breakdown)
            HorizontalDivider()
            MethodBlock(breakdown, settings)
            HorizontalDivider()
            LiftsBlock(breakdown, names, unit.label()) { unit.fromKg(it) }
            HorizontalDivider()
            MedianBlock(breakdown)
            HorizontalDivider()
            LadderBlock(breakdown)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun Body(text: String, muted: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (muted) AppAlpha.Muted else 1f)
    )
}

@Composable
private fun ResultBlock(b: TrendBreakdown) {
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Xs)) {
        SectionTitle("Result")
        Text(
            text = adaptationBannerTitle(b.activeExercises, b.statusStep),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        val median = b.medianWeeklyChange
        when {
            b.activeExercises == 0 ->
                Body("No lift was logged in the last ${EngineDefaults.RESTING_WINDOW_DAYS} days, so the banner says Resting whatever the numbers are.", muted = true)
            median == null ->
                Body("${b.liftsCounted} ${if (b.liftsCounted == 1) "lift qualifies" else "lifts qualify"}; at least ${EngineDefaults.TREND_MIN_LIFTS} are needed before the banner says anything.", muted = true)
            else ->
                Body("Median ${percent(median)} a week across ${b.liftsCounted} lifts, which is step ${signed(b.statusStep ?: 0)} on the ladder below.", muted = true)
        }
    }
}

@Composable
private fun MethodBlock(b: TrendBreakdown, settings: AppSettings) {
    val formula = settings.formulaModel.name.lowercase().replaceFirstChar { it.uppercase() }
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Xs)) {
        SectionTitle("How it works")
        Body("Window: ${b.windowStart} to ${b.today} (${EngineDefaults.TREND_WINDOW_DAYS} days).")
        Body("Sets: working sets with a weight, from half of the exercise's target reps (never fewer than ${EngineDefaults.TREND_MIN_REPS}) up to ${EngineDefaults.TREND_MAX_REPS} reps, the range that gives a trustworthy 1RM estimate. ${b.usedSetCount} qualified.", muted = true)
        Body("Each session counts as its best estimated 1RM ($formula). A trend line through a lift's sessions gives its change in percent per week; the line is the median slope over every pair of sessions, so one odd session cannot tilt it.", muted = true)
        Body("A lift counts with at least ${EngineDefaults.TREND_MIN_SESSIONS} sessions over ${EngineDefaults.TREND_MIN_SPAN_DAYS} days or more, and a session in the last ${EngineDefaults.TREND_RECENT_DAYS} days. Its rate is capped at ±${percentPlain(EngineDefaults.TREND_MAX_WEEKLY_CHANGE)} a week, and it weighs as many sessions as it has, up to ${EngineDefaults.TREND_WEIGHT_CAP}.", muted = true)
    }
}

@Composable
private fun LiftsBlock(
    b: TrendBreakdown,
    names: Map<String, String>,
    unitLabel: String,
    display: (Float) -> Float
) {
    val counted = b.lifts.filter { it.skipped == null }.sortedByDescending { it.cappedWeeklyChange }
    val skipped = b.lifts.filter { it.skipped != null }.sortedBy { names[it.exerciseId] ?: it.exerciseId }

    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)) {
        SectionTitle("Lifts that count (${counted.size})")
        if (counted.isEmpty()) Body("None.", muted = true)
        counted.forEach { LiftRow(it, names, unitLabel, display) }

        if (skipped.isNotEmpty()) {
            Spacer(Modifier.height(AppSpacing.Xs))
            SectionTitle("Left out (${skipped.size})")
            skipped.forEach { LiftRow(it, names, unitLabel, display) }
        }
    }
}

@Composable
private fun LiftRow(
    lift: TrendLift,
    names: Map<String, String>,
    unitLabel: String,
    display: (Float) -> Float
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = names[lift.exerciseId] ?: lift.exerciseId,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            lift.cappedWeeklyChange?.let {
                Text(
                    text = "${percent(it)} / wk",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (it >= 0f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
        }
        fun oneRm(kg: Float) = "${WorkoutMathEngine.formatEstimate(display(kg))}$unitLabel"
        val first = lift.points.first()
        val last = lift.points.last()
        val days = ((last.timestamp - first.timestamp) / TimeUnits.DAY_MS).toInt()
        Body(
            "${lift.points.size} ${if (lift.points.size == 1) "session" else "sessions"} over $days days · est. 1RM ${oneRm(first.oneRepMaxKg)} to ${oneRm(last.oneRepMaxKg)}",
            muted = true
        )
        when (lift.skipped) {
            TrendSkip.NO_RECENT_SESSION -> Body("Left out: no session in the last ${EngineDefaults.TREND_RECENT_DAYS} days.", muted = true)
            TrendSkip.TOO_FEW_SESSIONS -> Body("Left out: fewer than ${EngineDefaults.TREND_MIN_SESSIONS} sessions in the window.", muted = true)
            TrendSkip.TOO_SHORT_SPAN -> Body("Left out: sessions span less than ${EngineDefaults.TREND_MIN_SPAN_DAYS} days.", muted = true)
            null -> {
                val raw = lift.weeklyChange
                if (raw != null && raw != lift.cappedWeeklyChange) Body("Capped from ${percent(raw)} a week.", muted = true)
            }
        }
    }
}

@Composable
private fun MedianBlock(b: TrendBreakdown) {
    val counted = b.lifts.filter { it.skipped == null }.sortedBy { it.cappedWeeklyChange }
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Xs)) {
        SectionTitle("Median")
        if (counted.isEmpty() || b.medianWeeklyChange == null) {
            Body("No median yet.", muted = true)
        } else {
            val total = counted.sumOf { it.weight }
            Body("Sorted, with each lift's weight: ${counted.joinToString("  ") { "${percent(it.cappedWeeklyChange!!)} (${it.weight})" }}")
            Body("The median is the first value where the running weight reaches half of $total: ${percent(b.medianWeeklyChange)} a week. A median, not a mean, so one outlier lift cannot swing the banner.", muted = true)
        }
    }
}

@Composable
private fun LadderBlock(b: TrendBreakdown) {
    val step = b.statusStep
    val rows = listOf(
        Triple(-2, "Decreasing", "at or below ${percent(EngineDefaults.TREND_STRONG_DECREASE)}"),
        Triple(-1, "Slight decrease", "at or below ${percent(EngineDefaults.TREND_DECREASE)}"),
        Triple(0, "Stable", "between ${percent(EngineDefaults.TREND_DECREASE)} and ${percent(EngineDefaults.TREND_INCREASE)}"),
        Triple(1, "Increasing", "at or above ${percent(EngineDefaults.TREND_INCREASE)}"),
        Triple(2, "Strong progress", "at or above ${percent(EngineDefaults.TREND_STRONG_INCREASE)}"),
        Triple(3, "Large increase", "at or above ${percent(EngineDefaults.TREND_LARGE_INCREASE)}"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.Xs)) {
        SectionTitle("Ladder (a week)")
        rows.forEach { (rowStep, label, rule) ->
            val current = rowStep == step
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${if (current) "> " else ""}$label",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (current) FontWeight.Bold else null,
                    color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = rule,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = AppAlpha.Muted)
                )
            }
        }
        Body("Resting overrides all of these when nothing was logged in the last ${EngineDefaults.RESTING_WINDOW_DAYS} days.", muted = true)
    }
}

/** A fraction as a signed percentage with one or two decimals: 0.031 is "+3.1%". Fixed locale: it is a readout. */
private fun percent(fraction: Float): String = String.format(Locale.US, "%+.1f%%", fraction * 100f)

private fun percentPlain(fraction: Float): String = String.format(Locale.US, "%.0f%%", fraction * 100f)

private fun signed(step: Int): String = if (step > 0) "+$step" else "$step"
