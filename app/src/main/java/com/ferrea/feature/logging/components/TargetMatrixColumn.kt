package com.ferrea.feature.logging.components

import com.ferrea.core.designsystem.AppTextSizes
import com.ferrea.core.designsystem.AppAlpha
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.units.UnitSystem

private val MIN_FONT_SIZE = AppTextSizes.AutoSizeMin

@Composable
fun TargetMatrixColumn(
    label: String?,
    weight: Float,
    reps: Int,
    color: Color,
    unitSystem: UnitSystem = UnitSystem.METRIC,
    isPrimary: Boolean = false,
    modifier: Modifier = Modifier
) {
    val displayString = FerreaGrammarFormatter.formatSetCompact(weight, reps, unitSystem)

    val valueStyle = if (isPrimary) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (!label.isNullOrEmpty()) {
            if (isPrimary) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = label,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(
                            minFontSize = MIN_FONT_SIZE,
                            maxFontSize = MaterialTheme.typography.labelSmall.fontSize
                        )
                    )
                }
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = color.copy(alpha = AppAlpha.Muted),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = MIN_FONT_SIZE,
                        maxFontSize = MaterialTheme.typography.labelSmall.fontSize
                    )
                )
            }
        }

        Text(
            text = displayString,
            style = valueStyle,
            color = color,
            fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = MIN_FONT_SIZE,
                maxFontSize = valueStyle.fontSize
            )
        )
    }
}
