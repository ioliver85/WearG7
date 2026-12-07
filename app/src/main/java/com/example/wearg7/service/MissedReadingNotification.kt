package com.example.wearg7.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.example.wearg7.MainActivity
import com.example.wearg7.R

internal object MissedReadingNotification {
    private const val CHANNEL = "g7_missed_reading"
    private const val ID = 17

    private fun createChannel(context: Context, manager: NotificationManager) {
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.missed_reading_channel),
                NotificationManager.IMPORTANCE_HIGH).apply { enableVibration(true) }
        )
    }

    fun isEnabled(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun post(context: Context) {
        if (!isEnabled(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        createChannel(context, manager)
        val openApp = PendingIntent.getActivity(context, ID,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE)
        val alert = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_notify_error)
            .setContentTitle(context.getString(R.string.missed_reading_title))
            .setContentText(context.getString(R.string.missed_reading_message))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setLocalOnly(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        try {
            manager.notify(ID, alert)
        } catch (_: SecurityException) {
            // El permiso puede retirarse entre la comprobación y la publicación del aviso.
        }
    }

    fun clear(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(ID)
    }

    fun openSettings(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        createChannel(context, manager)
        val intent = if (manager.areNotificationsEnabled()) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL)
        } else Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        try {
            context.startActivity(intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        } catch (_: android.content.ActivityNotFoundException) {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.fromParts("package", context.packageName, null)))
        }
    }
}
