package com.ferrea.feature.trend.general.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.ferrea.core.ui.components.sheets.AppModalSheet
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ferrea.core.datetime.LocalAppDateFormatter
import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.designsystem.ScreenPadding
import com.ferrea.core.designsystem.shapes.SegmentedShapes
import com.ferrea.core.ui.components.EmptyStatePlaceholder
import com.ferrea.core.ui.components.ExerciseListItem
import com.ferrea.core.ui.components.FullscreenScaffold
import com.ferrea.core.ui.components.ListScrollbar
import com.ferrea.core.ui.components.LoadingContent
import com.ferrea.core.ui.components.ScreenIntro
import com.ferrea.core.ui.components.SectionHeader
import com.ferrea.core.ui.utils.AppMotion
import com.ferrea.core.ui.utils.rememberCurrentDay
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import com.ferrea.domain.progression.EngineDefaults
import com.ferrea.domain.progression.StrengthCurve
import com.ferrea.domain.progression.StrengthRange
import com.ferrea.domain.progression.StrengthLift
import com.ferrea.domain.progression.StrengthWeek
import com.ferrea.domain.progression.WorkoutMathEngine
import com.ferrea.domain.units.UnitSystem
import com.ferrea.domain.units.fromKg
import com.ferrea.domain.units.label
import com.ferrea.feature.trend.TrendViewModel
import kotlin.math.roundToInt
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import com.ferrea.R
import com.ferrea.core.ui.utils.rememberCurrentDay
import com.ferrea.core.locale.appPlural
import com.ferrea.domain.text.Count

/** The weight the example under the headline starts from, in the display unit. */
private const val EXAMPLE_KG = 50f
private const val EXAMPLE_LB = 100f

/** Breaks named under "How it is estimated"; a longer history only counts the older ones. */
private const val MAX_LISTED_PAUSES = 2

/** What the "Typical lift" percentage means, each lift's best set then and now, and how it is estimated. */
@Composable
fun StrengthDetailScreen(
    onBackClick: () -> Unit,
    onExerciseClick: (String) -> Unit,
    viewModel: TrendViewModel = hiltViewModel()
) {
    val strength by viewModel.strength.collectAsStateWithLifecycle()
    val exercises by viewModel.allExercises.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val range by viewModel.strengthRange.collectAsStateWithLifecycle()
    val currentDay by rememberCurrentDay()
    LaunchedEffect(currentDay) { viewModel.refreshToday(currentDay) }

    val exercisesById = remember(exercises) { exercises.associateBy { it.id } }
    val scrollState = rememberScrollState()
    var smallestFirst by rememberSaveable { mutableStateOf(false) }

    FullscreenScaffold(
        title = stringResource(R.string.stats_typical_lift),
        onBack = onBackClick,
        scrollState = scrollState,
        modifier = Modifier.fillMaxSize(),
        // The same sort control as the other lists opened from Stats.
        actions = {
            IconButton(onClick = { smallestFirst = !smallestFirst }) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = stringResource(R.string.stats_sort_lifts),
                    modifier = Modifier.rotate(if (smallestFirst) 180f else 0f)
                )
            }
        }
    ) { bottomInset ->
        // The rows need the exercises too, which load on their own.
        LoadingContent(isLoaded = strength != null && exercises.isNotEmpty()) {
            val curve = strength?.curve
            val padding = PaddingValues(
                start = AppSpacing.Lg,
                top = AppSpacing.Lg,
                end = AppSpacing.Lg,
                bottom = ScreenPadding.ListBottom + bottomInset
            )
            Box(modifier = Modifier.fillMaxSize()) {
                // Not a LazyColumn: the lifts are one block, so nothing would be skipped, and with every
                // height known the scrollbar is exact.
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(padding),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
                ) {
                    if (curve == null) {
                        EmptyStatePlaceholder(
                            title = stringResource(R.string.strength_not_enough_title),
                            subtitle = stringResource(
                                R.string.strength_not_enough_body,
                                EngineDefaults.STRENGTH_MIN_WEEKS,
                                EngineDefaults.TREND_MIN_LIFTS
                            ),
                            icon = Icons.Outlined.Analytics,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = ScreenPadding.PlaceholderVertical)
                        )
                    } else {
                        Intro(curve.weeksIn(range), settings.unitSystem)

                        Surface(
                            shape = SegmentedShapes.segmentedShape(allExposed = true),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = AppSpacing.Lg - AppSpacing.RowGap)
                        ) {
                            Box(modifier = Modifier.padding(AppSpacing.Lg)) {
                                StrengthChartWithRanges(curve, range, viewModel::setStrengthRange)
                            }
                        }

                        // The rows follow the range picked above.
                        SectionHeader(title = stringResource(R.string.strength_lifts))

                        // One block, so a new range or order can fade in as a whole.
                        LiftRows(
                            curve = curve,
                            range = curve.shownRange(range),
                            smallestFirst = smallestFirst,
                            exercisesById = exercisesById,
                            unitSystem = settings.unitSystem,
                            onExerciseClick = onExerciseClick
                        )

                        SectionHeader(title = stringResource(R.string.strength_how))

                        Method(curve, curve.shownRange(range))
                    }
                }
                ListScrollbar(state = scrollState, contentPadding = PaddingValues(bottom = padding.calculateBottomPadding()))
            }
        }
    }
}

/**
 * The caption, the rows and the note on the lifts without a comparison. They cross-fade when the range or the
 * order changes; each side of the fade shows its own range, not the new one.
 */
@Composable
private fun LiftRows(
    curve: StrengthCurve,
    range: StrengthRange,
    smallestFirst: Boolean,
    exercisesById: Map<String, Exercise>,
    unitSystem: UnitSystem,
    onExerciseClick: (String) -> Unit
) {
    AnimatedContent(
        targetState = range to smallestFirst,
        transitionSpec = {
            (AppMotion.FadeInMedium togetherWith AppMotion.FadeOutMedium) using SizeTransform(clip = false)
        },
        label = "LiftRows"
    ) { (shown, reversed) ->
        val today by rememberCurrentDay()
        val rows = curve.liftsIn(shown)
        // The engine lists the largest rise first.
        val compared = rows
            .filter { it.change != null && it.exerciseId in exercisesById }
            .let { if (reversed) it.asReversed() else it }
        val others = rows.count { it.change == null }

        // One card: the fact line, the rows (on the card's own color) and what is left out.
        Surface(
            shape = SegmentedShapes.segmentedShape(allExposed = true),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = AppSpacing.Sm)) {
                if (compared.isNotEmpty()) {
                    val up = compared.count { shownPercent(it.change ?: 0f) > 0 }
                    MutedText(
                        pluralStringResource(R.plurals.lifts_up, up, up, compared.size),
                        Modifier.padding(horizontal = AppSpacing.Lg, vertical = AppSpacing.Sm)
                    )

                    compared.forEach { lift ->
                        ComparedLift(
                            lift = lift,
                            exercise = exercisesById.getValue(lift.exerciseId),
                            unitSystem = unitSystem,
                            onClick = { onExerciseClick(lift.exerciseId) }
                        )
                    }
                }

                if (others > 0) {
                    MutedText(
                        otherLiftsText(others, anyCompared = compared.isNotEmpty()),
                        Modifier.padding(horizontal = AppSpacing.Lg, vertical = AppSpacing.Sm)
                    )
                }
            }
        }
    }
}

/**
 * The lifts that count toward the curve but have no row, each with the end of the range it lacks.
 * Built but not reachable for now: the line under the rows is plain text again (one more level was too much).
 */
@Suppress("unused")
@Composable
private fun UncomparedLiftsSheet(
    lifts: List<StrengthLift>,
    exercisesById: Map<String, Exercise>,
    unitSystem: UnitSystem,
    onExerciseClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AppModalSheet(onDismissRequest = onDismiss, title = stringResource(R.string.strength_no_row_title)) {
        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)) {
            lifts.forEachIndexed { index, lift ->
                ExerciseListItem(
                    exercise = exercisesById.getValue(lift.exerciseId),
                    unitSystem = unitSystem,
                    onClick = { onExerciseClick(lift.exerciseId) },
                    isFirst = index == 0,
                    isLast = index == lifts.lastIndex,
                    showChevron = true,
                    supportingContent = {
                        Text(
                            text = stringResource(
                                R.string.strength_no_row_neither
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }
        }
    }
}

/** The headline number of the picked range, and what it means for a weight you can picture. */
@Composable
private fun Intro(weeks: List<StrengthWeek>, unitSystem: UnitSystem) {
    val today by rememberCurrentDay()
    val since = LocalAppDateFormatter.current.dateShortOrLong(weeks.first().timestamp, today)
    val change = weeks.last().change
    val then = if (unitSystem == UnitSystem.METRIC) EXAMPLE_KG else EXAMPLE_LB
    // To the nearest half, which is as fine as an estimate like this can claim.
    val now = (then * (1f + change) * 2f).roundToInt() / 2f

    fun written(weight: Float) = WorkoutMathEngine.formatWeight(weight) + unitSystem.label()

    ScreenIntro(
        title = stringResource(R.string.strength_since, formatStrengthChange(change), since),
        description = if (shownPercent(change) == 0) {
            stringResource(R.string.strength_same_weight)
        } else {
            stringResource(R.string.strength_example, written(then), written(now))
        }
    )
}

/** A lift's change, with "60kg × 9 → 70kg × 9" under its name. */
@Composable
private fun ComparedLift(
    lift: StrengthLift,
    exercise: Exercise,
    unitSystem: UnitSystem,
    onClick: () -> Unit
) {
    val then = lift.then ?: return
    val now = lift.now ?: return
    val change = lift.change ?: return

    fun written(set: ExerciseSet) =
        FerreaGrammarFormatter.formatSetCompact(unitSystem.fromKg(set.weight), set.reps, unitSystem)

    fun spoken(set: ExerciseSet): String {
        val unit = FerreaGrammarFormatter.spokenUnit(unitSystem)
        val weight = WorkoutMathEngine.formatWeight(unitSystem.fromKg(set.weight))
        return "$weight $unit, ${FerreaGrammarFormatter.formatCount(set.reps, Count.REPS_SPOKEN)}"
    }

    val spokenSets = stringResource(R.string.strength_from_to, spoken(then), spoken(now))
    val spokenPercent = spokenChange(change)

    ExerciseListItem(
        exercise = exercise,
        unitSystem = unitSystem,
        onClick = onClick,
        // The rows sit on the card around them.
        containerColor = Color.Transparent,
        supportingContent = {
            ThenToNow(
                then = written(then),
                now = written(now),
                modifier = Modifier.clearAndSetSemantics { contentDescription = spokenSets }
            )
        },
        trailingContent = {
            Text(
                text = formatStrengthChange(change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clearAndSetSemantics { contentDescription = spokenPercent }
            )
        }
    )
}

/** "60kg × 9 → 70kg × 9". The arrow is an icon centered on the line: the font's own arrow sits low. */
@Composable
private fun ThenToNow(then: String, now: String, modifier: Modifier = Modifier) {
    val arrow = "arrow"
    Text(
        text = buildAnnotatedString {
            append("$then ")
            appendInlineContent(arrow, "→")
            append(" $now")
        },
        inlineContent = mapOf(
            arrow to InlineTextContent(
                Placeholder(width = 1.em, height = 1.em, placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
            }
        ),
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier
    )
}

@Composable
private fun Method(curve: StrengthCurve, range: StrengthRange) {
    val dateFormatter = LocalAppDateFormatter.current
    val today by rememberCurrentDay()

    Surface(
        shape = SegmentedShapes.segmentedShape(allExposed = true),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(AppSpacing.Lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
        ) {
            MutedText(stringResource(R.string.strength_method_sessions))
            MutedText(stringResource(R.string.strength_method_points))
            MutedText(stringResource(R.string.strength_method_start, EngineDefaults.STRENGTH_BASELINE_WEEKS))
            if (curve.ranges.size > 1) {
                MutedText(stringResource(R.string.strength_method_range))
            }
            if (curve.comparedWeeks(range) > 0) {
                MutedText(stringResource(R.string.strength_rows_help, curve.comparedWeeks(range)))
                MutedText(stringResource(R.string.strength_rows_vs_headline))
            }
            val pauses = curve.weeks.mapNotNull { it.pauseBefore }
            // The latest two are listed; the older ones are only counted.
            if (pauses.size > MAX_LISTED_PAUSES) {
                val earlier = pauses.size - MAX_LISTED_PAUSES
                MutedText(pluralStringResource(R.plurals.strength_pauses_earlier, earlier, earlier))
            }
            pauses.takeLast(MAX_LISTED_PAUSES).forEach { pause ->
                MutedText(
                    stringResource(
                        R.string.strength_method_pause,
                        dateFormatter.dateShortOrLong(pause.lastSetBefore, today),
                        dateFormatter.dateShortOrLong(pause.firstSetAfter, today)
                    )
                )
            }
        }
    }
}

/** The lifts behind the curve that have no row, because they lack a set at one end. */
private fun otherLiftsText(count: Int, anyCompared: Boolean): String = when {
    !anyCompared -> appPlural(R.plurals.other_lifts_none, count, count)
    else -> appPlural(R.plurals.other_lifts_more, count, count)
}

@Composable
private fun MutedText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}
