package com.jeiziproductions.yipyip.otaku.core.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.jeiziproductions.yipyip.otaku.MainActivity
import com.jeiziproductions.yipyip.otaku.R
import com.jeiziproductions.yipyip.otaku.core.library.OtakuLibraryStore
import java.util.concurrent.TimeUnit

object WatchlistReminderConstants {
    const val CHANNEL_ID = "watchlist_reminders"
    const val UNIQUE_WORK_NAME = "yipyip_otaku_watchlist_reminder_check"
    const val NOTIFICATION_ID = 4101

    const val ACTION_REMIND_LATER = "com.jeiziproductions.yipyip.otaku.ACTION_REMIND_LATER"
    const val EXTRA_ANIME_KEY = "extra_reminder_anime_key"
    const val EXTRA_ANIME_ID = "extra_reminder_anime_id"
    const val EXTRA_ANILIST_ID = "extra_reminder_anilist_id"
}

/**
 * Schedules or cancels the unique periodic local reminder check using WorkManager.
 * Performs zero networking and zero CloudStream plugin execution.
 */
object WatchlistReminderScheduler {
    fun syncSchedule(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(WatchlistReminderConstants.UNIQUE_WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<WatchlistReminderWorker>(1, TimeUnit.DAYS)
            .build()
        workManager.enqueueUniquePeriodicWork(
            WatchlistReminderConstants.UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(WatchlistReminderConstants.CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            WatchlistReminderConstants.CHANNEL_ID,
            "Watchlist Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Optional gentle reminders for saved anime you haven't finished or started."
        }
        manager.createNotificationChannel(channel)
    }
}

class WatchlistReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val reminderStore = WatchlistReminderStore(applicationContext)
        val prefs = reminderStore.preferences.value
        if (!prefs.notificationsEnabled) return Result.success()
        if (!WatchlistReminderScheduler.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        val libraryStore = OtakuLibraryStore(applicationContext)
        val nowMs = System.currentTimeMillis()
        val stats = libraryStore.computeViewingStats()
        val snapshot = WatchlistReminderLogic.evaluate(
            savedAnime = libraryStore.savedAnime.value,
            stats = stats,
            preferences = prefs,
            snoozedUntilByKey = reminderStore.snoozedUntil.value,
            suppressedKeys = reminderStore.suppressedKeys.value,
            nowMs = nowMs
        )

        if (!WatchlistReminderLogic.canSendNotification(prefs, snapshot, nowMs)) {
            return Result.success()
        }
        val candidate = WatchlistReminderLogic.pickNotificationCandidate(snapshot) ?: return Result.success()

        WatchlistReminderScheduler.ensureChannel(applicationContext)

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(WatchlistReminderConstants.EXTRA_ANIME_ID, candidate.entry.id)
            candidate.entry.anilistId?.let { putExtra(WatchlistReminderConstants.EXTRA_ANILIST_ID, it) }
        }
        val openPending = PendingIntent.getActivity(
            applicationContext,
            WatchlistReminderConstants.NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remindLaterIntent = Intent(applicationContext, WatchlistReminderActionReceiver::class.java).apply {
            action = WatchlistReminderConstants.ACTION_REMIND_LATER
            putExtra(WatchlistReminderConstants.EXTRA_ANIME_KEY, candidate.animeKey)
        }
        val remindLaterPending = PendingIntent.getBroadcast(
            applicationContext,
            WatchlistReminderConstants.NOTIFICATION_ID + 1,
            remindLaterIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, WatchlistReminderConstants.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_yipyip_otaku)
            .setContentTitle(candidate.notificationTitle)
            .setContentText(candidate.notificationBody)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "Open / Continue", openPending)
            .addAction(0, "Remind Later", remindLaterPending)
            .build()

        val notificationManager = NotificationManagerCompat.from(applicationContext)
        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        if (!WatchlistReminderLogic.canDeliverNotification(
                notificationsEnabled = prefs.notificationsEnabled,
                hasRuntimePermission = hasPermission,
                systemNotificationsEnabled = notificationManager.areNotificationsEnabled()
            )
        ) {
            return Result.success()
        }

        val delivered = try {
            notificationManager.notify(WatchlistReminderConstants.NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Throwable) {
            false
        }
        if (delivered) {
            reminderStore.recordNotificationSent(nowMs)
        }
        return Result.success()
    }
}

/**
 * Handles "Remind Later" notification actions purely locally without affecting
 * recommendation feedback. Snoozes the item for 7 days and clears the notification.
 */
class WatchlistReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != WatchlistReminderConstants.ACTION_REMIND_LATER) return
        val animeKey = intent.getStringExtra(WatchlistReminderConstants.EXTRA_ANIME_KEY) ?: return
        WatchlistReminderStore(context).snooze(animeKey, days = 7)
        NotificationManagerCompat.from(context).cancel(WatchlistReminderConstants.NOTIFICATION_ID)
    }
}
