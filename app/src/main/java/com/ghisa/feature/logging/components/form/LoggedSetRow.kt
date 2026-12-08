package com.ghisa.feature.logging.components.form

import com.ghisa.ui.theme.warmupColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ghisa.core.designsystem.shapes.SegmentedShapes
import com.ghisa.domain.formatter.GhisaGrammarFormatter
import com.ghisa.domain.units.UnitSystem
import com.ghisa.domain.model.ExerciseSet
import com.ghisa.domain.units.fromKg
import androidx.compose.ui.res.stringResource
import com.ghisa.R

@Composable
fun LoggedSetRow(
    set: ExerciseSet,
    setLabel: String?,
    unitSystem: UnitSystem,
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    displayTextColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val displayWeight = unitSystem.fromKg(set.weight)
    val setDisplayText = GhisaGrammarFormatter.formatSetCompact(displayWeight, set.reps, unitSystem, set.durationSeconds)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = SegmentedShapes.segmentedShape(
            exposedTop = isFirst,
            exposedBottom = isLast,
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!set.isWarmup && setLabel != null) {
                    PillSurface(
                        text = setLabel,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (set.isWarmup) {
                    val warmup = warmupColors()
                    val tagContainer = warmup.container
                    val tagOnContainer = warmup.onContainer

                    PillSurface(
                        text = stringResource(R.string.log_warmup),
                        color = tagContainer,
                        contentColor = tagOnContainer
                    )
                }
            }

            Text(
                text = setDisplayText,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = displayTextColor
            )
        }
    }
}

@Composable
private fun PillSurface(
    text: String,
    color: Color,
    contentColor: Color,
    fontWeight: FontWeight? = null
) {
    Surface(
        color = color,
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = fontWeight,
            color = contentColor,
            modifier = Modifier.padding(
                horizontal = 6.dp,
                vertical = 2.dp
            )
        )
    }
}