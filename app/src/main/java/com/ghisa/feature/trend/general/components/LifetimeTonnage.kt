package com.ghisa.feature.trend.general.components

import com.ghisa.domain.formatter.GhisaGrammarFormatter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.ghisa.domain.units.UnitSystem
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.domain.units.fromKg
import com.ghisa.domain.units.label
import com.ghisa.feature.trend.DashboardAction
import com.ghisa.feature.trend.TrendCard
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import com.ghisa.R

@Composable
fun LifetimeTonnage(
    allSets: List<ExerciseSet>,
    unitSystem: UnitSystem = UnitSystem.METRIC,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape,
    onAction: (DashboardAction.OpenTonnageDetail) -> Unit
) {
    val filteredSets = remember(allSets) { allSets.filter { !it.isWarmup } }

    val lifetimeTonnageKg = remember(filteredSets) {
        filteredSets.sumOf { (it.weight * it.reps).toDouble() }.toFloat()
    }
    val displayTonnage = unitSystem.fromKg(lifetimeTonnageKg).roundToInt()

    val formattedTonnage = GhisaGrammarFormatter.formatTonnage(displayTonnage)

    TrendCard(
        title = stringResource(R.string.stats_tonnage),
        value = "$formattedTonnage${unitSystem.label()}",
        modifier = modifier,
        shape = shape,
        onClick = {
            onAction(DashboardAction.OpenTonnageDetail)
        }
    )
}
