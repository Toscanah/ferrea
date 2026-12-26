package com.ferrea.feature.workout

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
open class WorkoutNotificationManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    open fun showActiveExerciseNotification(
        exerciseName: String,
        targetText: String,
        progress: Int = 0,
        maxProgress: Int = 0,
        targetReps: Int = 0,
        restTimerStart: Long = 0L,
        chipText: String? = null
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        WorkoutForegroundService.startService(
            context = context,
            exerciseName = exerciseName,
            targetText = targetText,
            progress = progress,
            maxProgress = maxProgress,
            targetReps = targetReps,
            restTimerStart = restTimerStart,
            chipText = chipText
        )
    }

    fun cancelNotification() {
        WorkoutForegroundService.stopService(context)
    }
}
