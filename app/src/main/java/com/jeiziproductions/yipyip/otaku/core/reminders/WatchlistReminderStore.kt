package com.jeiziproductions.yipyip.otaku.core.reminders

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local SharedPreferences store for Watchlist Reminder preferences,
 * snoozed deadlines, per-anime suppression, and notification cooldowns.
 * Notifications default strictly to OFF.
 */
class WatchlistReminderStore(context: Context) {

    private val prefs = (context.applicationContext ?: context)
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(loadPrefs())
    val preferences: StateFlow<ReminderPreferences> = _preferences.asStateFlow()

    private val _snoozedUntil = MutableStateFlow(loadSnoozed())
    val snoozedUntil: StateFlow<Map<String, Long>> = _snoozedUntil.asStateFlow()

    private val _suppressedKeys = MutableStateFlow(loadSuppressed())
    val suppressedKeys: StateFlow<Set<String>> = _suppressedKeys.asStateFlow()

    fun setNotificationsEnabled(enabled: Boolean) {
        val next = _preferences.value.copy(notificationsEnabled = enabled)
        _preferences.value = next
        persistPrefs(next)
    }

    fun setWatchingThresholdDays(days: Int) {
        val next = _preferences.value.copy(
            watchingThresholdDays = WatchlistReminderLogic.normalizeWatchingThresholdDays(days)
        )
        _preferences.value = next
        persistPrefs(next)
    }

    fun setPlanToWatchThresholdDays(days: Int) {
        val next = _preferences.value.copy(
            planToWatchThresholdDays = WatchlistReminderLogic.normalizePlanToWatchThresholdDays(days)
        )
        _preferences.value = next
        persistPrefs(next)
    }

    fun setFrequencyDays(days: Int) {
        val next = _preferences.value.copy(
            frequencyDays = WatchlistReminderLogic.normalizeFrequencyDays(days)
        )
        _preferences.value = next
        persistPrefs(next)
    }

    fun recordNotificationSent(nowMs: Long = System.currentTimeMillis()) {
        val next = _preferences.value.copy(lastNotificationAtMs = nowMs)
        _preferences.value = next
        persistPrefs(next)
    }

    fun snooze(animeKey: String, days: Int, nowMs: Long = System.currentTimeMillis()) {
        if (animeKey.isBlank()) return
        val untilMs = nowMs + (days.coerceAtLeast(1) * WatchlistReminderLogic.DAY_MS)
        val next = _snoozedUntil.value + (animeKey to untilMs)
        _snoozedUntil.value = next
        persistSnoozed(next)
    }

    fun clearSnooze(animeKey: String) {
        if (animeKey.isBlank()) return
        val next = _snoozedUntil.value - animeKey
        _snoozedUntil.value = next
        persistSnoozed(next)
    }

    fun suppress(animeKey: String) {
        if (animeKey.isBlank()) return
        val next = _suppressedKeys.value + animeKey
        _suppressedKeys.value = next
        persistSuppressed(next)
    }

    fun clearSuppression(animeKey: String) {
        if (animeKey.isBlank()) return
        val next = _suppressedKeys.value - animeKey
        _suppressedKeys.value = next
        persistSuppressed(next)
    }

    fun clearAllSuppressed() {
        _suppressedKeys.value = emptySet()
        prefs.edit().remove(KEY_SUPPRESSED).apply()
    }

    private fun loadPrefs(): ReminderPreferences = ReminderPreferences(
        notificationsEnabled = prefs.getBoolean(KEY_NOTIF_ENABLED, false),
        watchingThresholdDays = WatchlistReminderLogic.normalizeWatchingThresholdDays(
            prefs.getInt(KEY_WATCHING_DAYS, ReminderPreferences.DEFAULT_WATCHING_THRESHOLD_DAYS)
        ),
        planToWatchThresholdDays = WatchlistReminderLogic.normalizePlanToWatchThresholdDays(
            prefs.getInt(KEY_PTW_DAYS, ReminderPreferences.DEFAULT_PLAN_TO_WATCH_THRESHOLD_DAYS)
        ),
        frequencyDays = WatchlistReminderLogic.normalizeFrequencyDays(
            prefs.getInt(KEY_FREQ_DAYS, ReminderPreferences.DEFAULT_FREQUENCY_DAYS)
        ),
        lastNotificationAtMs = prefs.getLong(KEY_LAST_NOTIF_MS, 0L)
    )

    private fun persistPrefs(p: ReminderPreferences) {
        prefs.edit()
            .putBoolean(KEY_NOTIF_ENABLED, p.notificationsEnabled)
            .putInt(KEY_WATCHING_DAYS, p.watchingThresholdDays)
            .putInt(KEY_PTW_DAYS, p.planToWatchThresholdDays)
            .putInt(KEY_FREQ_DAYS, p.frequencyDays)
            .putLong(KEY_LAST_NOTIF_MS, p.lastNotificationAtMs)
            .apply()
    }

    private fun loadSnoozed(): Map<String, Long> {
        val raw = prefs.getString(KEY_SNOOZED, null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val map = LinkedHashMap<String, Long>()
            val keys = o.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = o.optLong(k, 0L)
                if (k.isNotBlank() && v > 0L) map[k] = v
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun persistSnoozed(map: Map<String, Long>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString(KEY_SNOOZED, o.toString()).apply()
    }

    private fun loadSuppressed(): Set<String> {
        val raw = prefs.getString(KEY_SUPPRESSED, null) ?: return emptySet()
        return runCatching {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val k = arr.optString(i).trim()
                    if (k.isNotEmpty()) add(k)
                }
            }
        }.getOrDefault(emptySet())
    }

    private fun persistSuppressed(set: Set<String>) {
        val arr = JSONArray()
        set.forEach { arr.put(it) }
        prefs.edit().putString(KEY_SUPPRESSED, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "yipyip_otaku_reminders_prefs"
        private const val KEY_NOTIF_ENABLED = "notifications_enabled"
        private const val KEY_WATCHING_DAYS = "watching_threshold_days"
        private const val KEY_PTW_DAYS = "plan_to_watch_threshold_days"
        private const val KEY_FREQ_DAYS = "frequency_days"
        private const val KEY_LAST_NOTIF_MS = "last_notification_at_ms"
        private const val KEY_SNOOZED = "snoozed_until_map"
        private const val KEY_SUPPRESSED = "suppressed_keys"
    }
}
