package com.volumex.controller.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.volumex.controller.audio.VolumeController

object VolumeNotificationHelper {

    const val CHANNEL_ID = "volumex_controls_channel"
    const val NOTIFICATION_ID = 4108

    const val ACTION_VOLUME_UP = "com.volumex.controller.action.VOLUME_UP"
    const val ACTION_VOLUME_DOWN = "com.volumex.controller.action.VOLUME_DOWN"
    const val ACTION_TOGGLE_MUTE = "com.volumex.controller.action.TOGGLE_MUTE"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun buildNotification(
        context: Context,
        showControls: Boolean,
        floatingActive: Boolean = false
    ): Notification {
        ensureChannel(context)
        val controller = VolumeController(context)
        val media = controller.readSnapshot().media
        val statusText = buildString {
            append(
                if (media.isMuted) "Media: Muted"
                else "Media: ${media.percentage}%"
            )
            if (floatingActive) {
                append(" · Floating button active")
            }
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPending = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(if (media.isMuted) R.drawable.ic_volumex_muted else R.drawable.ic_volumex_notification)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(statusText)
            .setContentIntent(openAppPending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor(context.getColor(R.color.volumex_primary))
            .setProgress(100, media.percentage, false)

        if (showControls) {
            builder.addAction(
                R.drawable.ic_volumex_down,
                "Down",
                actionPendingIntent(context, ACTION_VOLUME_DOWN, 101)
            )
            builder.addAction(
                if (media.isMuted) R.drawable.ic_volumex_notification else R.drawable.ic_volumex_muted,
                if (media.isMuted) "Unmute" else "Mute",
                actionPendingIntent(context, ACTION_TOGGLE_MUTE, 102)
            )
            builder.addAction(
                R.drawable.ic_volumex_up,
                "Up",
                actionPendingIntent(context, ACTION_VOLUME_UP, 103)
            )
        }

        return builder.build()
    }

    fun updateNotificationIfPermitted(
        context: Context,
        showControls: Boolean,
        floatingActive: Boolean
    ) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        runCatching {
            manager.notify(
                NOTIFICATION_ID,
                buildNotification(context, showControls = showControls, floatingActive = floatingActive)
            )
        }
    }

    private fun actionPendingIntent(
        context: Context,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, VolumeNotificationReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
