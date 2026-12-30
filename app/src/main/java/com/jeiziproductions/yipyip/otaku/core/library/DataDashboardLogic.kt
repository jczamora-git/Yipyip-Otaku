package com.jeiziproductions.yipyip.otaku.core.library

import java.util.Calendar
import java.util.TimeZone

data class DailyActivityBucket(
    val dayKey: String,
    val dayLabel: String,
    val watchTimeMs: Long,
    val hasActivity: Boolean
)

data class DailyStreakDay(
    val dayKey: String,
    val dayLabel: String,
    val watchTimeMs: Long,
    val isQualifying: Boolean,
    val isToday: Boolean
)

data class WatchingStreakSummary(
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val lastSevenDays: List<DailyStreakDay>,
    val qualifyingDaysCount: Int,
    val isActiveToday: Boolean,
    val isInYesterdayGrace: Boolean
)

data class WatchlistBreakdown(
    val counts: Map<LibraryStatus, Int>,
    val totalListed: Int,
    val favoritesCount: Int
)

/**
 * Pure, testable statistics helpers for the Data Dashboard.
 * Never fabricates daily watch history or multiplies episode counts by durations.
 */
object DataDashboardLogic {

    const val QUALIFYING_WATCH_TIME_MS: Long = 5L * 60L * 1000L

    private val DAY_LABELS = arrayOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    /**
     * Formats an epoch timestamp into a zero-padded local calendar key ("YYYY-MM-DD").
     */
    fun formatLocalDayKey(
        epochMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMs }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(y, m, d)
    }

    /**
     * Safely accumulates actual playback duration into the matching local calendar day.
     */
    fun mergeDailyWatchTime(
        existing: Map<String, Long>,
        dayKey: String,
        deltaMs: Long
    ): Map<String, Long> {
        if (deltaMs <= 0L || dayKey.isBlank()) return existing
        val next = existing.toMutableMap()
        next[dayKey] = (next[dayKey] ?: 0L) + deltaMs
        return next
    }

    /**
     * Computes current streak, longest streak, and 7-day strip from persisted per-day
     * actual playback durations.
     * - A day qualifies only when actual playback time >= [qualifyingThresholdMs] (5 minutes default).
     * - Yesterday grace: if today has not yet qualified but yesterday did, the streak remains active.
     * - Missing one full calendar day resets current streak to 0 while preserving longest streak.
     * - Never fabricates streaks from manual episode checkmarks or legacy timestamp-only entries.
     */
    fun computeWatchingStreak(
        dailyWatchTimeMs: Map<String, Long>,
        nowMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        qualifyingThresholdMs: Long = QUALIFYING_WATCH_TIME_MS
    ): WatchingStreakSummary {
        val todayCal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayKey = dayKeyFromCalendar(todayCal)
        val qualifyingKeys = dailyWatchTimeMs.entries
            .filter { (_, ms) -> ms >= qualifyingThresholdMs }
            .map { it.key }
            .toSet()

        // Build 7-day strip (6 days ago -> today)
        val lastSevenDays = buildList {
            for (daysAgo in 6 downTo 0) {
                val c = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
                val key = dayKeyFromCalendar(c)
                val label = DAY_LABELS[(c.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
                val ms = dailyWatchTimeMs[key] ?: 0L
                add(
                    DailyStreakDay(
                        dayKey = key,
                        dayLabel = label,
                        watchTimeMs = ms,
                        isQualifying = key in qualifyingKeys,
                        isToday = key == todayKey
                    )
                )
            }
        }

        // Current streak (with yesterday grace)
        val activeToday = todayKey in qualifyingKeys
        val yesterdayCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayKey = dayKeyFromCalendar(yesterdayCal)
        val inGrace = !activeToday && yesterdayKey in qualifyingKeys

        val currentStreak = when {
            activeToday -> countBackwardConsecutive(todayCal, qualifyingKeys)
            inGrace -> countBackwardConsecutive(yesterdayCal, qualifyingKeys)
            else -> 0
        }

        // Longest streak across all recorded qualifying dates
        val longestStreak = computeLongestConsecutive(qualifyingKeys, timeZone)

        return WatchingStreakSummary(
            currentStreakDays = currentStreak,
            longestStreakDays = maxOf(longestStreak, currentStreak),
            lastSevenDays = lastSevenDays,
            qualifyingDaysCount = qualifyingKeys.size,
            isActiveToday = activeToday,
            isInYesterdayGrace = inGrace
        )
    }

    private fun countBackwardConsecutive(startCal: Calendar, qualifyingKeys: Set<String>): Int {
        var count = 0
        val cursor = startCal.clone() as Calendar
        while (dayKeyFromCalendar(cursor) in qualifyingKeys) {
            count++
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        return count
    }

    private fun computeLongestConsecutive(
        qualifyingKeys: Set<String>,
        timeZone: TimeZone
    ): Int {
        if (qualifyingKeys.isEmpty()) return 0
        val sorted = qualifyingKeys.sorted()
        val cal = Calendar.getInstance(timeZone)
        var best = 0
        var run = 0
        var prevKey: String? = null
        for (key in sorted) {
            val parsed = parseDayKey(key, cal) ?: continue
            if (prevKey != null) {
                val expectedNext = (parsed.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
                run = if (dayKeyFromCalendar(expectedNext) == prevKey) run + 1 else 1
            } else {
                run = 1
            }
            if (run > best) best = run
            prevKey = key
        }
        return best
    }

    private fun dayKeyFromCalendar(cal: Calendar): String =
        "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )

    private fun parseDayKey(key: String, cal: Calendar): Calendar? {
        val parts = key.split('-')
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return (cal.clone() as Calendar).apply {
            clear()
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun computeLast7DaysActivity(
        episodeProgress: Map<String, EpisodeProgressEntry>,
        nowMs: Long = System.currentTimeMillis()
    ): List<DailyActivityBucket> {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val bucketKeys = mutableListOf<Pair<String, String>>()
        for (daysAgo in 6 downTo 0) {
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, -daysAgo)
            val key = "${c.get(Calendar.YEAR)}-${c.get(Calendar.MONTH) + 1}-${c.get(Calendar.DAY_OF_MONTH)}"
            val label = DAY_LABELS[(c.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            bucketKeys += key to label
        }

        val timeByDay = HashMap<String, Long>()
        val activeDays = HashSet<String>()
        val tempCal = Calendar.getInstance()
        episodeProgress.values.forEach { ep ->
            if (ep.updatedAtMs <= 0L) return@forEach
            tempCal.timeInMillis = ep.updatedAtMs
            val key = "${tempCal.get(Calendar.YEAR)}-${tempCal.get(Calendar.MONTH) + 1}-${tempCal.get(Calendar.DAY_OF_MONTH)}"
            activeDays += key
            if (ep.actualWatchTimeMs > 0L) {
                timeByDay[key] = (timeByDay[key] ?: 0L) + ep.actualWatchTimeMs
            }
        }

        return bucketKeys.map { (key, label) ->
            DailyActivityBucket(
                dayKey = key,
                dayLabel = label,
                watchTimeMs = timeByDay[key] ?: 0L,
                hasActivity = key in activeDays
            )
        }
    }

    fun computeWatchlistBreakdown(savedAnime: List<SavedAnimeEntry>): WatchlistBreakdown {
        val deduped = EpisodeCompletionLogic.deduplicateSavedAnime(savedAnime) { animeId ->
            savedAnime.firstOrNull { it.id == animeId }?.anilistId
        }
        val counts = LinkedHashMap<LibraryStatus, Int>()
        LibraryStatus.entries.forEach { st ->
            counts[st] = deduped.count { it.status == st }
        }
        val total = counts.values.sum()
        val favorites = deduped.count { it.isFavorite }
        return WatchlistBreakdown(
            counts = counts,
            totalListed = total,
            favoritesCount = favorites
        )
    }

    fun computeActiveDaysCount(episodeProgress: Map<String, EpisodeProgressEntry>): Int {
        val tempCal = Calendar.getInstance()
        return episodeProgress.values
            .filter { it.updatedAtMs > 0L }
            .map { ep ->
                tempCal.timeInMillis = ep.updatedAtMs
                "${tempCal.get(Calendar.YEAR)}-${tempCal.get(Calendar.MONTH) + 1}-${tempCal.get(Calendar.DAY_OF_MONTH)}"
            }
            .toSet()
            .size
    }

    fun deduplicateRecentActivity(
        history: List<WatchHistoryEntry>,
        limit: Int = 6
    ): List<WatchHistoryEntry> {
        return history
            .sortedByDescending { it.updatedAtMs }
            .distinctBy { "${it.animeId}|${it.episodeId}" }
            .take(limit.coerceAtLeast(1))
    }
}
