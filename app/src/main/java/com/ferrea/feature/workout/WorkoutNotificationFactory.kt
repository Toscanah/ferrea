package com.ferrea.feature.workout

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.ferrea.R
import com.ferrea.app.MainActivity
import com.ferrea.core.locale.appString

object WorkoutNotificationFactory {

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            WorkoutForegroundService.CHANNEL_ID,
            // Shown in Android's app notification settings. Name and description can change in any
            // release; the channel id and importance cannot once the channel exists.
            appString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = appString(R.string.notif_channel_desc)
            setSound(null, null)
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    fun build(
        context: Context,
        dismissIntent: PendingIntent,
        exerciseName: String,
        targetText: String,
        progress: Int,
        maxProgress: Int,
        targetReps: Int,
        restTimerStart: Long,
        chipText: String?
    ): Notification {
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            contentIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        if (Build.VERSION.SDK_INT >= 36) {
            try {
                return LiveUpdateNotificationBuilder.build(
                    context = context,
                    channelId = WorkoutForegroundService.CHANNEL_ID,
                    exerciseName = exerciseName,
                    targetText = targetText,
                    progress = progress,
                    maxProgress = maxProgress,
                    targetReps = targetReps,
                    restTimerStart = restTimerStart,
                    chipTextOverride = chipText,
                    pendingIntent = pendingIntent,
                    dismissIntent = dismissIntent
                )
            } catch (e: Throwable) {
                Log.e("WorkoutNotification", "Failed to build API 36 notification, falling back", e)
            }
        }

        val builder = NotificationCompat.Builder(context, WorkoutForegroundService.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_workout)
            .setContentTitle(targetText)
            .setSubText(exerciseName)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .addAction(0, appString(R.string.common_dismiss), dismissIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        if (restTimerStart > 0L) {
            builder.setWhen(restTimerStart)
            builder.setUsesChronometer(true)
            builder.setShowWhen(true)
        } else {
            builder.setUsesChronometer(false)
            builder.setShowWhen(false)
        }

        if (maxProgress > 0) {
            builder.setProgress(maxProgress, progress.coerceIn(0, maxProgress), false)
        }
        return builder.build()
    }
}
