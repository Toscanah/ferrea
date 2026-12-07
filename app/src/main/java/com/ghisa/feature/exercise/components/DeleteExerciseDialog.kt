package com.ghisa.feature.exercise.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

/** Permanent deletion cannot be undone, so this is the one destructive action that confirms first. */
@Composable
fun DeleteExerciseDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete exercise and history?") },
        text = { Text("This action cannot be undone. This will permanently delete this exercise and all of its associated workout sets from your history.") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    "Delete permanently",
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
