package com.ferrea.feature.workout

import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.ferrea.R
import com.ferrea.domain.formatter.FerreaGrammarFormatter
import com.ferrea.domain.model.progression.ProgressionCategory
import com.ferrea.core.locale.appString

/**
 * Android 16 "Live Update" notification builder.
 *
 * - ProgressStyle (API 36): continuous progress bar styled natively by the system UI when maxProgress > 0.
 * - Promotion request + chip text (API 36.1): applied only when the full SDK version allows it.
 */
@RequiresApi(36)
object LiveUpdateNotificationBuilder {

    fun build(
        context: Context,
        channelId: String,
        exerciseName: String,
        targetText: String,
        progress: Int,
        maxProgress: Int,
        targetReps: Int = 0,
        restTimerStart: Long = 0L,
        chipTextOverride: String? = null,
        pendingIntent: PendingIntent,
        dismissIntent: PendingIntent
    ): Notification {
        val builder = Notification.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_workout)
            .setContentTitle(exerciseName)
            .setContentText(targetText)
            .setCategory(Notification.CATEGORY_WORKOUT)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .addAction(Notification.Action.Builder(null, appString(R.string.common_dismiss), dismissIntent).build())
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)

        if (restTimerStart > 0L) {
            builder.setWhen(restTimerStart)
            builder.setUsesChronometer(true)
            builder.setShowWhen(true)
        } else {
            builder.setUsesChronometer(false)
            builder.setShowWhen(false)
        }

        val chipText: String
        if (maxProgress > 0) {
            val safeProgress = progress.coerceIn(0, maxProgress)
            val progressStyle = Notification.ProgressStyle()
                .setStyledByProgress(true)
                .addProgressSegment(Notification.ProgressStyle.Segment(maxProgress))
                .setProgress(safeProgress)

            builder.setStyle(progressStyle)
            chipText = chipTextOverride ?: "$safeProgress/$maxProgress"
        } else {
            chipText = chipTextOverride ?: if (targetReps > 0) FerreaGrammarFormatter.formatReps(targetReps) else appString(R.string.notif_active)
        }

        applyPromotion(builder, chipText)

        return builder.build()
    }

    @SuppressLint("NewApi")
    private fun applyPromotion(builder: Notification.Builder, chipText: String) {
        if (Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1) {
            builder.setRequestPromotedOngoing(true)
            builder.setShortCriticalText(chipText)
        }
    }
}
