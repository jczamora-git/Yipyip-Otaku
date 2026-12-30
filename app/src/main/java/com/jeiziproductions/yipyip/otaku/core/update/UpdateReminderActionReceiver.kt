package com.jeiziproductions.yipyip.otaku.core.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Dismisses the skipped-update reminder notification WITHOUT deleting the skipped version
 * preference, so the reminder returns on the next fresh app launch until updated.
 */
class UpdateReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == UpdateReminderNotifier.ACTION_DISMISS) {
            UpdateReminderNotifier.cancel(context)
        }
    }
}
