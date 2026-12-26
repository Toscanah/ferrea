package com.ferrea.feature.workout

import androidx.core.content.ContextCompat
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import dagger.hilt.android.AndroidEntryPoint
import com.ferrea.R
import com.ferrea.core.locale.appString

/*
 * Using specialUse type for the Foreground Service because this app does not read
 * any active sensors. It simply keeps an ongoing workout session visible via notification.
 */
@AndroidEntryPoint
class WorkoutForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "active_workout_channel_v4"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.ferrea.ACTION_START_WORKOUT"
        const val ACTION_UPDATE = "com.ferrea.ACTION_UPDATE_WORKOUT"
        const val ACTION_STOP = "com.ferrea.ACTION_STOP_WORKOUT"

        const val EXTRA_EXERCISE_NAME = "extra_exercise_name"
        const val EXTRA_TARGET_TEXT = "extra_target_text"
        const val EXTRA_PROGRESS = "extra_progress"
        const val EXTRA_MAX_PROGRESS = "extra_max_progress"
        const val EXTRA_TARGET_REPS = "extra_target_reps"
        const val EXTRA_REST_TIMER_START = "extra_rest_timer_start"
        const val EXTRA_CHIP_TEXT = "extra_chip_text"

        fun startService(
            context: Context,
            exerciseName: String,
            targetText: String,
            progress: Int = 0,
            maxProgress: Int = 0,
            targetReps: Int = 0,
            restTimerStart: Long = 0L,
            chipText: String? = null
        ) {
            val intent = Intent(context, WorkoutForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_EXERCISE_NAME, exerciseName)
                putExtra(EXTRA_TARGET_TEXT, targetText)
                putExtra(EXTRA_PROGRESS, progress)
                putExtra(EXTRA_MAX_PROGRESS, maxProgress)
                putExtra(EXTRA_TARGET_REPS, targetReps)
                putExtra(EXTRA_REST_TIMER_START, restTimerStart)
                putExtra(EXTRA_CHIP_TEXT, chipText)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: IllegalStateException) {
                // Android refuses this while the app is in the background.
                Log.w("WorkoutService", "Foreground service start not allowed", e)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, WorkoutForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                // Sent as a command so it stays ordered after a pending start.
                context.startService(intent)
            } catch (e: IllegalStateException) {
                // Not allowed from the background, where no foreground service is running.
                context.stopService(intent)
            }
        }

        fun getDismissIntent(context: Context): PendingIntent {
            val intent = Intent(context, WorkoutForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            return PendingIntent.getService(
                context,
                1002,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        stopWorkoutForeground()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == ACTION_STOP) {
            stopWorkoutForeground()
            return START_NOT_STICKY
        }

        when (intent.action) {
            ACTION_START, ACTION_UPDATE -> {
                val exerciseName = intent.getStringExtra(EXTRA_EXERCISE_NAME) ?: appString(R.string.notif_active_workout)
                val targetText = intent.getStringExtra(EXTRA_TARGET_TEXT) ?: appString(R.string.notif_in_progress)
                val progress = intent.getIntExtra(EXTRA_PROGRESS, 0)
                val maxProgress = intent.getIntExtra(EXTRA_MAX_PROGRESS, 0)
                val targetReps = intent.getIntExtra(EXTRA_TARGET_REPS, 0)
                val restTimerStart = intent.getLongExtra(EXTRA_REST_TIMER_START, 0L)
                val chipText = intent.getStringExtra(EXTRA_CHIP_TEXT)

                startWorkoutForeground(
                    exerciseName,
                    targetText,
                    progress,
                    maxProgress,
                    targetReps,
                    restTimerStart,
                    chipText
                )
            }
        }
        return START_STICKY
    }

    private fun startWorkoutForeground(
        exerciseName: String,
        targetText: String,
        progress: Int,
        maxProgress: Int,
        targetReps: Int,
        restTimerStart: Long,
        chipText: String?
    ) {
        WorkoutNotificationFactory.createChannel(this)

        val notification = WorkoutNotificationFactory.build(
            this,
            getDismissIntent(this),
            exerciseName,
            targetText,
            progress,
            maxProgress,
            targetReps,
            restTimerStart,
            chipText
        )

        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    foregroundType
                )
            } else {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    0
                )
            }
        } catch (e: Exception) {
            Log.e("WorkoutService", "Failed to start foreground", e)
            stopWorkoutForeground()
        }
    }

    private fun stopWorkoutForeground() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            val manager = getSystemService(NotificationManager::class.java)
            manager?.cancel(NOTIFICATION_ID)
        } catch (e: Exception) {
            Log.e("WorkoutService", "Error stopping foreground service", e)
        } finally {
            stopSelf()
        }
    }
}
