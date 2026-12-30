package com.jeiziproductions.yipyip.otaku.core.update

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists lightweight update check metadata so automatic checks run at most
 * once every 24 hours and dismissed releases are not re-prompted repeatedly.
 */
class UpdatePreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isAutoCheckEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_CHECK_ENABLED, true)

    fun setAutoCheckEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CHECK_ENABLED, enabled).apply()
    }

    fun getLastCheckMs(): Long = prefs.getLong(KEY_LAST_CHECK_MS, 0L)

    fun getLatestKnownTag(): String? = prefs.getString(KEY_LATEST_KNOWN_TAG, null)

    fun shouldAutoCheck(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!isAutoCheckEnabled()) return false
        val retryAfter = prefs.getLong(KEY_RETRY_AFTER_MS, 0L)
        if (nowMs < retryAfter) return false
        val lastCheck = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        return (nowMs - lastCheck) >= AUTO_CHECK_INTERVAL_MS
    }

    fun recordSuccessfulCheck(
        latestTag: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ) {
        prefs.edit()
            .putLong(KEY_LAST_CHECK_MS, nowMs)
            .putLong(KEY_RETRY_AFTER_MS, 0L)
            .apply {
                if (latestTag != null) putString(KEY_LATEST_KNOWN_TAG, latestTag)
            }
            .apply()
    }

    fun recordRateLimitBackoff(retryAfterMs: Long) {
        prefs.edit()
            .putLong(KEY_RETRY_AFTER_MS, retryAfterMs)
            .apply()
    }

    fun isDismissed(tagName: String): Boolean {
        return prefs.getString(KEY_DISMISSED_TAG, null) == tagName
    }

    fun getDismissedTag(): String? = prefs.getString(KEY_DISMISSED_TAG, null)

    fun dismissRelease(tagName: String) {
        prefs.edit()
            .putString(KEY_DISMISSED_TAG, tagName)
            .apply()
    }

    fun clearDismissedRelease() {
        prefs.edit()
            .remove(KEY_DISMISSED_TAG)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "yipyip_otaku_update_prefs"
        private const val KEY_AUTO_CHECK_ENABLED = "auto_check_enabled"
        private const val KEY_LAST_CHECK_MS = "last_check_timestamp_ms"
        private const val KEY_RETRY_AFTER_MS = "retry_after_timestamp_ms"
        private const val KEY_DISMISSED_TAG = "dismissed_tag_name"
        private const val KEY_LATEST_KNOWN_TAG = "latest_known_tag"
        const val AUTO_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
    }
}
