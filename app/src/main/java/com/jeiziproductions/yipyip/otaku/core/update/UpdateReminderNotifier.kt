package com.jeiziproductions.yipyip.otaku.core.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.jeiziproductions.yipyip.otaku.MainActivity
import com.jeiziproductions.yipyip.otaku.R

/**
 * Posts nonintrusive, persistent Android reminders for skipped stable app updates.
 * - Uses a dedicated LOW-importance channel (no sound/vibration).
 * - Uses a stable notification ID so duplicate notifications never accumulate.
 * - Respects Android 13+ POST_NOTIFICATIONS permission and handles SecurityException safely.
 */
object UpdateReminderNotifier {
    const val CHANNEL_ID = "otaku_updates"
    const val NOTIFICATION_ID = 41001
    const val EXTRA_OPEN_UPDATE = "extra_open_update_sheet"
    const val ACTION_DISMISS = "com.jeiziproductions.yipyip.otaku.ACTION_DISMISS_UPDATE_REMINDER"

    private fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "App Updates",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Reminders for skipped Yipyip Otaku stable updates"
            enableVibration(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(channel)
    }

    fun show(context: Context, versionTag: String) {
        val appContext = context.applicationContext ?: context
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = NotificationManagerCompat.from(appContext)
        if (!nm.areNotificationsEnabled()) return
        ensureChannel(appContext)

        val cleanVersion = versionTag.removePrefix("v")
        val viewIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATE, true)
        }
        val viewPending = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID,
            viewIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(appContext, UpdateReminderActionReceiver::class.java).apply {
            action = ACTION_DISMISS
        }
        val dismissPending = PendingIntent.getBroadcast(
            appContext,
            NOTIFICATION_ID + 1,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Yipyip Otaku Update Available")
            .setContentText("Version $cleanVersion is available. Tap to view what's new and update.")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(viewPending)
            .addAction(0, "View Update", viewPending)
            .addAction(0, "Dismiss", dismissPending)

        try {
            nm.notify(NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked between check and notify; keep skipped state safely.
        }
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext ?: context
        runCatching {
            NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID)
        }
    }
}
