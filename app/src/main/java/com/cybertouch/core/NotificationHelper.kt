package com.cybertouch.core

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import com.cybertouch.ui.MainActivity
import com.cybertouch.R

object NotificationHelper {

    const val CHANNEL_OVERLAY = "cyber_overlay"
    const val CHANNEL_CAPTURE = "cyber_capture"
    const val OVERLAY_NOTIFICATION_ID = 4201
    const val CAPTURE_NOTIFICATION_ID = 4202

    const val ACTION_STOP_OVERLAY = "com.cybertouch.action.STOP_OVERLAY"
    const val ACTION_HIDE_AVATAR = "com.cybertouch.action.HIDE_AVATAR"
    const val ACTION_STOP_RECORDING = "com.cybertouch.action.STOP_RECORDING"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val overlay = NotificationChannel(
            CHANNEL_OVERLAY,
            context.getString(R.string.overlay_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.overlay_channel_description)
            setShowBadge(false)
        }
        val capture = NotificationChannel(
            CHANNEL_CAPTURE,
            context.getString(R.string.capture_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.capture_channel_description)
            setShowBadge(false)
        }
        nm.createNotificationChannel(overlay)
        nm.createNotificationChannel(capture)
    }

    fun buildOverlayNotification(context: Context, accent: Long): Notification {
        val contentIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hideIntent = PendingIntent.getService(
            context,
            2,
            Intent(context, com.cybertouch.service.FloatingAvatarService::class.java)
                .setAction(ACTION_HIDE_AVATAR),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_OVERLAY)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(accent.toInt())
            .setContentTitle(context.getString(R.string.overlay_notification_title))
            .setContentText(context.getString(R.string.overlay_notification_text))
            .setContentIntent(contentIntent)
            .addAction(0, context.getString(R.string.notification_action_hide), hideIntent)
            .setOngoing(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    fun buildCaptureNotification(
        context: Context,
        title: String,
        text: String,
        accent: Long = Color.CYAN.toLong() and 0xFFFFFFFFL,
        stopActionLabel: String? = null,
        stopIntent: PendingIntent? = null
    ): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_CAPTURE)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(accent.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        if (stopActionLabel != null && stopIntent != null) {
            builder.addAction(0, stopActionLabel, stopIntent)
        }
        return builder.build()
    }

    fun isNotificationPermissionGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
}
