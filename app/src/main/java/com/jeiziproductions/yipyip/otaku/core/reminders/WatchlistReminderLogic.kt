package com.jeiziproductions.yipyip.otaku.core.reminders

import com.jeiziproductions.yipyip.otaku.core.library.EpisodeCompletionLogic
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.SavedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.ViewingStats

enum class ReminderCategory(val label: String) {
    INACTIVE_WATCHING("Inactive Watching"),
    PLAN_TO_WATCH("Plan to Watch")
}

data class ReminderPreferences(
    val notificationsEnabled: Boolean = false,
    val watchingThresholdDays: Int = DEFAULT_WATCHING_THRESHOLD_DAYS,
    val planToWatchThresholdDays: Int = DEFAULT_PLAN_TO_WATCH_THRESHOLD_DAYS,
    val frequencyDays: Int = DEFAULT_FREQUENCY_DAYS,
    val lastNotificationAtMs: Long = 0L
) {
    companion object {
        const val DEFAULT_WATCHING_THRESHOLD_DAYS = 30
        const val DEFAULT_PLAN_TO_WATCH_THRESHOLD_DAYS = 60
        const val DEFAULT_FREQUENCY_DAYS = 7
        val WATCHING_THRESHOLD_OPTIONS: List<Int> = listOf(14, 30, 60)
        val PLAN_TO_WATCH_THRESHOLD_OPTIONS: List<Int> = listOf(30, 60, 90)
        val FREQUENCY_OPTIONS: List<Int> = listOf(7, 14)
        val SNOOZE_DAY_OPTIONS: List<Int> = listOf(7, 30, 60)
    }
}

data class WatchlistReminderItem(
    val animeKey: String,
    val entry: SavedAnimeEntry,
    val category: ReminderCategory,
    val daysInactive: Int,
    val episodesWatched: Int,
    val knownTotalEpisodes: Int?,
    val lastActivityMs: Long,
    val snoozedUntilMs: Long? = null
) {
    val isSnoozed: Boolean get() = snoozedUntilMs != null && snoozedUntilMs > 0L

    val notificationTitle: String
        get() = when (category) {
            ReminderCategory.INACTIVE_WATCHING -> "Still watching ${entry.title}?"
            ReminderCategory.PLAN_TO_WATCH -> "Ready to start ${entry.title}?"
        }

    val notificationBody: String
        get() = when (category) {
            ReminderCategory.INACTIVE_WATCHING -> "Your progress is saved whenever you're ready."
            ReminderCategory.PLAN_TO_WATCH -> "Saved in your Plan to Watch list for $daysInactive days."
        }
}

data class WatchlistReminderSnapshot(
    val inactiveWatching: List<WatchlistReminderItem> = emptyList(),
    val planToWatch: List<WatchlistReminderItem> = emptyList(),
    val snoozed: List<WatchlistReminderItem> = emptyList()
) {
    val activeItems: List<WatchlistReminderItem>
        get() = (inactiveWatching + planToWatch).sortedByDescending { it.daysInactive }
}

/**
 * Pure, deterministic eligibility and anti-spam logic for Smart Watchlist Reminders.
 * - Never reminds for Completed, Dropped, or On Hold anime.
 * - Never invents unfinished episode counts when total episodes are unknown.
 * - Excludes unreleased content when unavailability is known.
 * - Enforces at most one notification per week overall.
 */
object WatchlistReminderLogic {
    const val DAY_MS: Long = 24L * 60L * 60L * 1000L
    const val MIN_NOTIFICATION_COOLDOWN_MS: Long = 7L * DAY_MS

    fun normalizeWatchingThresholdDays(days: Int): Int = when {
        days <= 14 -> 14
        days >= 60 -> 60
        else -> 30
    }

    fun normalizePlanToWatchThresholdDays(days: Int): Int = when {
        days <= 30 -> 30
        days >= 90 -> 90
        else -> 60
    }

    fun normalizeFrequencyDays(days: Int): Int = if (days >= 14) 14 else 7

    fun evaluate(
        savedAnime: List<SavedAnimeEntry>,
        stats: ViewingStats,
        preferences: ReminderPreferences,
        snoozedUntilByKey: Map<String, Long>,
        suppressedKeys: Set<String>,
        nowMs: Long,
        knownTotalEpisodesByKey: Map<String, Int> = emptyMap(),
        unreleasedAnimeKeys: Set<String> = emptySet()
    ): WatchlistReminderSnapshot {
        val watchingCutoffMs = normalizeWatchingThresholdDays(preferences.watchingThresholdDays) * DAY_MS
        val ptwCutoffMs = normalizePlanToWatchThresholdDays(preferences.planToWatchThresholdDays) * DAY_MS

        val inactiveWatching = mutableListOf<WatchlistReminderItem>()
        val planToWatch = mutableListOf<WatchlistReminderItem>()
        val snoozed = mutableListOf<WatchlistReminderItem>()

        for (entry in savedAnime) {
            val status = entry.status ?: continue
            // Hard exclusions
            if (status == LibraryStatus.COMPLETED || status == LibraryStatus.DROPPED || status == LibraryStatus.ON_HOLD) {
                continue
            }
            val animeKey = EpisodeCompletionLogic.canonicalAnimeKey(
                anilistId = entry.anilistId,
                sourceId = entry.sourceId,
                animeId = entry.id
            )
            if (animeKey in suppressedKeys) continue
            if (animeKey in unreleasedAnimeKeys) continue

            val animeStats = stats.perAnime[animeKey]
            val epsWatched = animeStats?.uniqueEpisodesWatched ?: 0
            val knownTotal = knownTotalEpisodesByKey[animeKey]
            if (animeStats?.isCompleted == true) continue
            if (knownTotal != null && knownTotal > 0 && epsWatched >= knownTotal) continue

            val lastWatchMs = animeStats?.lastWatchedAtMs ?: 0L
            val snoozedUntil = snoozedUntilByKey[animeKey]
            val isCurrentlySnoozed = snoozedUntil != null && snoozedUntil > nowMs

            val item: WatchlistReminderItem? = when (status) {
                LibraryStatus.WATCHING -> {
                    val referenceMs = if (lastWatchMs > 0L) lastWatchMs else entry.addedAtMs
                    if (referenceMs <= 0L || nowMs <= referenceMs) null
                    else {
                        val elapsed = nowMs - referenceMs
                        if (elapsed >= watchingCutoffMs) {
                            WatchlistReminderItem(
                                animeKey = animeKey,
                                entry = entry,
                                category = ReminderCategory.INACTIVE_WATCHING,
                                daysInactive = (elapsed / DAY_MS).toInt(),
                                episodesWatched = epsWatched,
                                knownTotalEpisodes = knownTotal,
                                lastActivityMs = referenceMs,
                                snoozedUntilMs = if (isCurrentlySnoozed) snoozedUntil else null
                            )
                        } else {
                            null
                        }
                    }
                }
                LibraryStatus.PLAN_TO_WATCH -> {
                    // Only remind if playback has never started for this anime
                    if (epsWatched > 0 || lastWatchMs > 0L) null
                    else if (entry.addedAtMs <= 0L || nowMs <= entry.addedAtMs) null
                    else {
                        val elapsed = nowMs - entry.addedAtMs
                        if (elapsed >= ptwCutoffMs) {
                            WatchlistReminderItem(
                                animeKey = animeKey,
                                entry = entry,
                                category = ReminderCategory.PLAN_TO_WATCH,
                                daysInactive = (elapsed / DAY_MS).toInt(),
                                episodesWatched = 0,
                                knownTotalEpisodes = knownTotal,
                                lastActivityMs = entry.addedAtMs,
                                snoozedUntilMs = if (isCurrentlySnoozed) snoozedUntil else null
                            )
                        } else {
                            null
                        }
                    }
                }
                else -> null
            }

            if (item != null) {
                if (isCurrentlySnoozed) {
                    snoozed += item
                } else if (item.category == ReminderCategory.INACTIVE_WATCHING) {
                    inactiveWatching += item
                } else {
                    planToWatch += item
                }
            }
        }

        return WatchlistReminderSnapshot(
            inactiveWatching = inactiveWatching.sortedByDescending { it.daysInactive },
            planToWatch = planToWatch.sortedByDescending { it.daysInactive },
            snoozed = snoozed.sortedBy { it.snoozedUntilMs ?: Long.MAX_VALUE }
        )
    }

    /**
     * Anti-spam gate for Android notifications.
     * Always enforces at least [MIN_NOTIFICATION_COOLDOWN_MS] (7 days) between notifications.
     */
    fun canSendNotification(
        preferences: ReminderPreferences,
        snapshot: WatchlistReminderSnapshot,
        nowMs: Long
    ): Boolean {
        if (!preferences.notificationsEnabled) return false
        if (snapshot.activeItems.isEmpty()) return false
        val cooldownMs = maxOf(
            MIN_NOTIFICATION_COOLDOWN_MS,
            normalizeFrequencyDays(preferences.frequencyDays) * DAY_MS
        )
        if (preferences.lastNotificationAtMs > 0L && (nowMs - preferences.lastNotificationAtMs) < cooldownMs) {
            return false
        }
        return true
    }

    /**
     * Final runtime delivery gate checked immediately before posting an Android notification.
     * Prevents posting when app reminders, runtime permission, or system notifications are off.
     */
    fun canDeliverNotification(
        notificationsEnabled: Boolean,
        hasRuntimePermission: Boolean,
        systemNotificationsEnabled: Boolean
    ): Boolean = notificationsEnabled && hasRuntimePermission && systemNotificationsEnabled

    fun pickNotificationCandidate(snapshot: WatchlistReminderSnapshot): WatchlistReminderItem? =
        snapshot.activeItems.firstOrNull()
}
