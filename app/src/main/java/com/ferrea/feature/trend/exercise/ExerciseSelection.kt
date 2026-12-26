package com.ferrea.feature.trend.exercise

import androidx.compose.ui.draw.clip
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.domain.model.Exercise
import com.ferrea.domain.model.ExerciseSet
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ferrea.core.ui.components.sheets.ExerciseSelectionBottomSheet
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@Composable
fun ExerciseSelection(
    exercises: List<Exercise>,
    allSets: List<ExerciseSet>,
    settings: AppSettings,
    selectedExerciseId: String,
    onExerciseSelected: (String) -> Unit,
) {
    var showExerciseSelection by rememberSaveable { mutableStateOf(false) }

    if (showExerciseSelection) {
        ExerciseSelectionBottomSheet(
            exercises = exercises.filter { !it.isArchived },
            allSets = allSets,
            settings = settings,
            onDismissRequest = { showExerciseSelection = false },
            onExerciseSelected = { exerciseId ->
                onExerciseSelected(exerciseId)
                showExerciseSelection = false
            },
            showSuggested = false
        )
    }

    val exerciseName = exercises.find { it.id == selectedExerciseId }?.name ?: stringResource(R.string.common_no_exercise_selected)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable { showExerciseSelection = true },
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = exerciseName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.width(8.dp))

            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
