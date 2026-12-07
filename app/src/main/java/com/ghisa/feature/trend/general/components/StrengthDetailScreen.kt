package com.ghisa.feature.trend.general.components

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ghisa.core.datetime.LocalAppDateFormatter
import com.ghisa.core.designsystem.AppSpacing
import com.ghisa.core.designsystem.ScreenPadding
import com.ghisa.core.designsystem.shapes.SegmentedShapes
import com.ghisa.core.ui.components.EmptyStatePlaceholder
import com.ghisa.core.ui.components.ExerciseListItem
import com.ghisa.core.ui.components.FullscreenScaffold
import com.ghisa.core.ui.components.ListScrollbar
import com.ghisa.core.ui.components.LoadingContent
import com.ghisa.core.ui.components.ScreenIntro
import com.ghisa.core.ui.components.SectionHeader
import com.ghisa.core.ui.utils.AppMotion
import com.ghisa.core.ui.utils.rememberCurrentDay
import com.ghisa.domain.formatter.GhisaGrammarFormatter
import com.ghisa.domain.model.Exercise
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.domain.progression.EngineDefaults
import com.ghisa.domain.progression.StrengthCurve
import com.ghisa.domain.progression.StrengthRange
import com.ghisa.domain.progression.StrengthLift
import com.ghisa.domain.progression.StrengthWeek
import com.ghisa.domain.progression.WorkoutMathEngine
import com.ghisa.domain.units.UnitSystem
import com.ghisa.domain.units.fromKg
import com.ghisa.domain.units.label
import com.ghisa.feature.trend.TrendViewModel
import kotlin.math.roundToInt

/** The weight the example under the headline starts from, in the display unit. */
private const val EXAMPLE_KG = 50f
private const val EXAMPLE_LB = 100f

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
    val listState = rememberLazyListState()
    var smallestFirst by rememberSaveable { mutableStateOf(false) }

    FullscreenScaffold(
        title = "Typical lift",
        onBack = onBackClick,
        scrollState = listState,
        modifier = Modifier.fillMaxSize(),
        // The same sort control as the other lists opened from Stats.
        actions = {
            IconButton(onClick = { smallestFirst = !smallestFirst }) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = "Sort lifts",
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
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = padding,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
                ) {
                    if (curve == null) {
                        item {
                            EmptyStatePlaceholder(
                                title = "Not enough sets yet",
                                subtitle = "The curve needs ${EngineDefaults.STRENGTH_MIN_WEEKS} weeks " +
                                    "and ${EngineDefaults.TREND_MIN_LIFTS} lifts.",
                                icon = Icons.Outlined.Analytics,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = ScreenPadding.PlaceholderVertical)
                            )
                        }
                        return@LazyColumn
                    }

                    item { Intro(curve.weeksIn(range), settings.unitSystem) }

                    item {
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
                    }

                    // The rows follow the range picked above.
                    item { SectionHeader(title = "Lifts") }

                    // One block, so a new range or order can fade in as a whole.
                    item {
                        LiftRows(
                            curve = curve,
                            range = curve.shownRange(range),
                            smallestFirst = smallestFirst,
                            exercisesById = exercisesById,
                            unitSystem = settings.unitSystem,
                            onExerciseClick = onExerciseClick
                        )
                    }

                    item { SectionHeader(title = "How it is estimated") }

                    item { Method(curve) }
                }
                ListScrollbar(state = listState, contentPadding = PaddingValues(bottom = padding.calculateBottomPadding()))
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
        val rows = curve.liftsIn(shown)
        // The engine lists the largest rise first.
        val compared = rows
            .filter { it.change != null && it.exerciseId in exercisesById }
            .let { if (reversed) it.asReversed() else it }
        val others = rows.count { it.change == null }

        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)) {
            if (compared.isNotEmpty()) {
                val up = compared.count { shownPercent(it.change ?: 0f) > 0 }
                val shownWeeks = curve.weeksIn(shown)
                val weeks = curve.comparedWeeks(shown)
                val since = LocalAppDateFormatter.current.dateShort(shownWeeks.first().timestamp)
                MutedText(
                    "$up of ${compared.size} ${if (up == 1) "is" else "are"} up since $since. " +
                        "Each row goes from your best set in the first $weeks weeks to your best in the latest $weeks. " +
                        "The current week joins when it ends.",
                    Modifier.padding(
                        start = AppSpacing.Lg,
                        end = AppSpacing.Lg,
                        bottom = AppSpacing.Sm - AppSpacing.RowGap
                    )
                )

                compared.forEachIndexed { index, lift ->
                    ComparedLift(
                        lift = lift,
                        exercise = exercisesById.getValue(lift.exerciseId),
                        unitSystem = unitSystem,
                        isFirst = index == 0,
                        isLast = index == compared.lastIndex,
                        onClick = { onExerciseClick(lift.exerciseId) }
                    )
                }
            }

            if (others > 0) {
                MutedText(
                    otherLiftsText(others, anyCompared = compared.isNotEmpty()),
                    Modifier.padding(
                        start = AppSpacing.Lg,
                        end = AppSpacing.Lg,
                        top = AppSpacing.Sm - AppSpacing.RowGap
                    )
                )
            }
        }
    }
}

/** The headline number of the picked range, and what it means for a weight you can picture. */
@Composable
private fun Intro(weeks: List<StrengthWeek>, unitSystem: UnitSystem) {
    val since = LocalAppDateFormatter.current.dateShort(weeks.first().timestamp)
    val change = weeks.last().change
    val then = if (unitSystem == UnitSystem.METRIC) EXAMPLE_KG else EXAMPLE_LB
    // To the nearest half, which is as fine as an estimate like this can claim.
    val now = (then * (1f + change) * 2f).roundToInt() / 2f

    fun written(weight: Float) = WorkoutMathEngine.formatWeight(weight) + unitSystem.label()

    ScreenIntro(
        title = "${formatStrengthChange(change)} since $since",
        description = if (shownPercent(change) == 0) {
            "For the same reps, the weight is about the same as then."
        } else {
            "For the same reps, ${written(then)} then is about ${written(now)} now."
        }
    )
}

/** A lift's change, with "60kg × 9 → 70kg × 9" under its name. */
@Composable
private fun ComparedLift(
    lift: StrengthLift,
    exercise: Exercise,
    unitSystem: UnitSystem,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val then = lift.then ?: return
    val now = lift.now ?: return
    val change = lift.change ?: return

    fun written(set: ExerciseSet) =
        GhisaGrammarFormatter.formatSetCompact(unitSystem.fromKg(set.weight), set.reps, unitSystem)

    fun spoken(set: ExerciseSet): String {
        val unit = if (unitSystem == UnitSystem.METRIC) "kilograms" else "pounds"
        val weight = WorkoutMathEngine.formatWeight(unitSystem.fromKg(set.weight))
        return "$weight $unit, ${GhisaGrammarFormatter.formatReps(set.reps)}"
    }

    val spokenSets = "from ${spoken(then)} to ${spoken(now)}"
    val spokenPercent = spokenChange(change)

    ExerciseListItem(
        exercise = exercise,
        unitSystem = unitSystem,
        onClick = onClick,
        isFirst = isFirst,
        isLast = isLast,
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
private fun Method(curve: StrengthCurve) {
    val dateFormatter = LocalAppDateFormatter.current

    Column(
        modifier = Modifier.padding(horizontal = AppSpacing.Lg),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.Sm)
    ) {
        MutedText(
            "Each session counts as its best set, as an estimated 1RM. Each lift is compared only with " +
                "itself, and unusual sessions count less."
        )
        MutedText(
            "One point for each finished week since your first sets. After a change of nearly every " +
                "exercise, the line starts again from there."
        )
        if (curve.ranges.size > 1) {
            MutedText("A shorter range is the same line, counted from its first week.")
        }
        curve.weeks.mapNotNull { it.pauseBefore }.forEach { pause ->
            MutedText(
                "No sets were logged between ${dateFormatter.dateShort(pause.lastSetBefore)} " +
                    "and ${dateFormatter.dateShort(pause.firstSetAfter)}."
            )
        }
    }
}

/** The lifts behind the curve that have no row, because they lack a set at one end. */
private fun otherLiftsText(count: Int, anyCompared: Boolean): String = when {
    !anyCompared -> "${GhisaGrammarFormatter.formatCount(count, "lift")} ${if (count == 1) "counts" else "count"} " +
        "toward the curve. None were logged in both periods."
    count == 1 -> "1 more counts toward the curve but was not logged in both periods."
    else -> "$count more count toward the curve but were not logged in both periods."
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
