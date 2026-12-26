package com.ferrea.feature.trend.general.components

import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.ui.components.ListScrollbar
import androidx.compose.foundation.layout.Box
import com.ferrea.core.designsystem.ScreenPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.core.ui.components.LoadingContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.ferrea.core.ui.components.EmptyStatePlaceholder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferrea.core.ui.components.ExerciseListItem
import com.ferrea.core.ui.components.ScreenIntro
import com.ferrea.core.ui.utils.rememberFadeSwap
import com.ferrea.core.ui.components.FullscreenScaffold
import com.ferrea.domain.units.fromKg
import com.ferrea.domain.units.label
import com.ferrea.feature.trend.TrendViewModel
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.core.locale.appString
import com.ferrea.domain.stats.heaviestMonthComparison
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TonnageDetailScreen(
    onBackClick: () -> Unit,
    onExerciseClick: (String) -> Unit,
    viewModel: TrendViewModel = hiltViewModel()
) {
    val ranking by viewModel.tonnageRanking.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val unit = settings.unitSystem
    val unitLabel = unit.label()

    var isDescending by remember { mutableStateOf(false) }
    // The rows fade out and in while the order flips; the icon answers at once.
    val fade = rememberFadeSwap(isDescending)

    val isDataLoaded by viewModel.isDataLoaded.collectAsStateWithLifecycle()

    val processedRanking = remember(ranking, fade.shown) {
        val mappedList = ranking.mapIndexed { index, item ->
            Pair(index + 1, item)
        }
        if (fade.shown) mappedList.reversed() else mappedList
    }

    val allSets by viewModel.allSets.collectAsStateWithLifecycle(initialValue = emptyList())
    val filteredSets = remember(allSets) { allSets.filter { !it.isWarmup } }
    val lifetimeTonnageKg = remember(filteredSets) {
        filteredSets.sumOf { (it.weight * it.reps).toDouble() }.toFloat()
    }
    val lifetimeTonnage = unit.fromKg(lifetimeTonnageKg).roundToInt()
    // Compared with the user's own history when there is enough of it; the objects are the fallback.
    val heaviest = remember(filteredSets) {
        heaviestMonthComparison(filteredSets, ZoneId.systemDefault(), System.currentTimeMillis())
    }

    val listState = rememberLazyListState()

    FullscreenScaffold(
        title = stringResource(R.string.tonnage_title),
        onBack = onBackClick,
        scrollState = listState,
        modifier = Modifier.fillMaxSize(),
        actions = {
            IconButton(onClick = { isDescending = !isDescending }) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = stringResource(R.string.stats_sort),
                    modifier = Modifier.rotate(if (isDescending) 180f else 0f)
                )
            }
        }
    ) { bottomInset ->
        LoadingContent(isLoaded = isDataLoaded) {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = ScreenPadding.ListBottom + bottomInset),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
                ) {
                    if (ranking.isEmpty()) {
                        item {
                            EmptyStatePlaceholder(
                                title = stringResource(R.string.tonnage_empty_title),
                                subtitle = stringResource(R.string.tonnage_empty_body),
                                icon = Icons.Outlined.FitnessCenter,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = ScreenPadding.PlaceholderVertical)
                            )
                        }
                    } else {
                        item {
                            ScreenIntro(
                                title = stringResource(R.string.tonnage_lifted, "${FerreaGrammarFormatter.formatTonnage(lifetimeTonnage)}$unitLabel"),
                                // The comparisons are weighed in kilograms, whatever unit is shown.
                                description = heaviest?.let {
                                    stringResource(
                                        R.string.tonnage_heaviest_month,
                                        // Whole numbers from 10 up: "33 times" reads easier than "33.1 times".
                                        FerreaGrammarFormatter.formatTonnageComparison(if (it.times >= 10f) it.times.roundToInt().toFloat() else it.times),
                                        "${FerreaGrammarFormatter.formatTonnage(unit.fromKg(it.tonnageKg).roundToInt())}$unitLabel"
                                    )
                                } ?: stringResource(R.string.tonnage_about, getTonnageComparison(lifetimeTonnageKg.roundToInt()))
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    items(processedRanking) { (trueRank, item) ->
                        val isFirstItem = trueRank == 1
                        val isLastItem = trueRank == ranking.size

                        ExerciseListItem(
                            exercise = item.exercise,
                            unitSystem = unit,
                            onClick = { onExerciseClick(item.exercise.id) },
                            isFirst = if (fade.shown) isLastItem else isFirstItem,
                            isLast = if (fade.shown) isFirstItem else isLastItem,
                            modifier = Modifier.graphicsLayer { alpha = fade.alpha },
                            namePrefix = "$trueRank.",
                            trailingContent = {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = FerreaGrammarFormatter.formatTonnage(item.totalTonnage.toInt()) + "$unitLabel",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        )
                    }
                }
                ListScrollbar(
                    state = listState,
                    contentPadding = PaddingValues(bottom = ScreenPadding.ListBottom + bottomInset)
                )
            }
        }
    }
}

private fun getTonnageComparison(tonnageKg: Int): String {
    return when {
        tonnageKg < 50_000 -> {
            appString(R.string.tonnage_suvs, FerreaGrammarFormatter.formatTonnageComparison(tonnageKg / 2_200f))
        }

        tonnageKg < 200_000 -> {
            appString(R.string.tonnage_buses, FerreaGrammarFormatter.formatTonnageComparison(tonnageKg / 11_000f))
        }

        tonnageKg < 1_000_000 -> {
            appString(R.string.tonnage_trucks, FerreaGrammarFormatter.formatTonnageComparison(tonnageKg / 36_000f))
        }

        tonnageKg < 5_000_000 -> {
            appString(R.string.tonnage_whales, FerreaGrammarFormatter.formatTonnageComparison(tonnageKg / 150_000f))
        }

        else -> {
            appString(R.string.tonnage_towers, FerreaGrammarFormatter.formatTonnageComparison(tonnageKg / 10_100_000f))
        }
    }
}
