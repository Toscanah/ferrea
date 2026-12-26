package com.ferrea.feature.trend.general.components

import com.ferrea.domain.formatter.FerreaGrammarFormatter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.units.fromKg
import com.ferrea.domain.units.label
import com.ferrea.feature.trend.DashboardAction
import com.ferrea.feature.trend.TrendCard
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import com.ferrea.R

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

    val formattedTonnage = FerreaGrammarFormatter.formatTonnage(displayTonnage)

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
