package com.jeiziproductions.yipyip.otaku.core.home

import com.jeiziproductions.yipyip.otaku.core.anilist.AniListAiringEntry
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Represents a selectable option in the Home Calendar dropdown.
 */
data class CalendarDayOption(
    val key: String,
    val label: String,
    val isMultiDay: Boolean = false
)

/**
 * Pure, unit-testable helpers for Discovery 2.0 / 2.1:
 * - 3-row horizontal carousel column grouping
 * - Recently Aired 72-hour UTC filtering, deduplication, and relative time labels
 * - Calendar local-day option building, UTC-to-local filtering, and chronological sorting
 * - Conservative Home-only soft cross-section deduplication
 */
object Discovery2Logic {

    const val RECENTLY_AIRED_WINDOW_HOURS = 72L
    const val EXTENDED_AIRED_WINDOW_HOURS = 168L // 7 days for See All
    const val CALENDAR_TODAY_KEY = "today"
    const val CALENDAR_TOMORROW_KEY = "tomorrow"
    const val CALENDAR_NEXT_7_DAYS_KEY = "next_7_days"
    const val FEATURED_CAROUSEL_INTERVAL_MS = 2_000L
    const val FEATURED_CAROUSEL_TRANSITION_MS = 400

    /**
     * Builds deduplicated local day/window options for the Home Calendar dropdown:
     * `Today`, `Tomorrow`, the next 5 upcoming local dates, and `Next 7 Days`.
     */
    fun buildCalendarDayOptions(
        nowMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<CalendarDayOption> {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
        val labelFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).apply { this.timeZone = timeZone }
        val options = ArrayList<CalendarDayOption>(8)
        for (offset in 0..6) {
            val d = cal.time
            val option = when (offset) {
                0 -> CalendarDayOption(key = CALENDAR_TODAY_KEY, label = "Today")
                1 -> CalendarDayOption(key = CALENDAR_TOMORROW_KEY, label = "Tomorrow")
                else -> CalendarDayOption(key = "date:${keyFmt.format(d)}", label = labelFmt.format(d))
            }
            options.add(option)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        options.add(
            CalendarDayOption(
                key = CALENDAR_NEXT_7_DAYS_KEY,
                label = "Next 7 Days",
                isMultiDay = true
            )
        )
        return options
    }

    /**
     * Restores a persisted calendar option if it is still valid for the current window;
     * otherwise safely falls back to `Today` (the first option).
     */
    fun resolveValidCalendarOption(
        savedKey: String?,
        options: List<CalendarDayOption>
    ): CalendarDayOption {
        if (options.isEmpty()) return CalendarDayOption(CALENDAR_TODAY_KEY, "Today")
        if (savedKey.isNullOrBlank()) return options.first()
        return options.firstOrNull { it.key == savedKey } ?: options.first()
    }

    /**
     * Filters AniList UTC airing schedules for the selected local day/window using [timeZone],
     * deduplicates repeated `(media.id, episode)` entries, and sorts earliest airing first.
     */
    fun filterAndSortCalendarEntries(
        entries: List<AniListAiringEntry>,
        selectedOption: CalendarDayOption,
        nowMs: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<AniListAiringEntry> {
        if (entries.isEmpty()) return emptyList()
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val windowKeys: Set<String> = when {
            selectedOption.key == CALENDAR_TODAY_KEY -> setOf(keyFmt.format(cal.time))
            selectedOption.key == CALENDAR_TOMORROW_KEY -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                setOf(keyFmt.format(cal.time))
            }
            selectedOption.key.startsWith("date:") -> setOf(selectedOption.key.removePrefix("date:"))
            else -> buildSet {
                repeat(7) {
                    add(keyFmt.format(cal.time))
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                }
            }
        }
        val seen = HashSet<String>()
        return entries
            .filter { entry ->
                if (entry.airingAtUnixSeconds <= 0L) return@filter false
                val dayKey = keyFmt.format(Date(entry.airingAtUnixSeconds * 1000L))
                dayKey in windowKeys
            }
            .sortedWith(
                compareBy<AniListAiringEntry> { it.airingAtUnixSeconds }
                    .thenBy { it.media.id }
            )
            .filter { entry -> seen.add("${entry.media.id}:${entry.episode}") }
    }

    /**
     * Formats an airing UTC timestamp in the user's local [timeZone].
     */
    fun formatCalendarEntryTime(
        airingAtUnixSeconds: Long,
        includeDate: Boolean,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        if (airingAtUnixSeconds <= 0L) return ""
        val pattern = if (includeDate) "EEE · h:mm a" else "h:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault())
            .apply { this.timeZone = timeZone }
            .format(Date(airingAtUnixSeconds * 1000L))
    }

    /**
     * Groups a flat list into columns of up to [rowsPerColumn] items each,
     * preserving order without mutating [items] and never adding fake placeholders.
     */
    fun <T> groupIntoColumns(
        items: List<T>,
        rowsPerColumn: Int = 3
    ): List<List<T>> {
        if (items.isEmpty()) return emptyList()
        val size = rowsPerColumn.coerceAtLeast(1)
        return items.chunked(size)
    }

    /**
     * Filters AniList airing schedule entries to past broadcasts strictly within
     * `[nowUnixSeconds - windowHours*3600, nowUnixSeconds]`, deduplicates repeated
     * `(media.id, episode)` records, and sorts newest aired first.
     */
    fun filterAndSortRecentlyAired(
        entries: List<AniListAiringEntry>,
        nowUnixSeconds: Long,
        windowHours: Long = RECENTLY_AIRED_WINDOW_HOURS
    ): List<AniListAiringEntry> {
        if (entries.isEmpty() || nowUnixSeconds <= 0L || windowHours <= 0L) return emptyList()
        val minUnix = nowUnixSeconds - (windowHours * 3600L)
        val seen = HashSet<String>()
        return entries
            .filter { entry ->
                entry.airingAtUnixSeconds > 0L &&
                    entry.airingAtUnixSeconds >= minUnix &&
                    entry.airingAtUnixSeconds <= nowUnixSeconds
            }
            .sortedWith(
                compareByDescending<AniListAiringEntry> { it.airingAtUnixSeconds }
                    .thenBy { it.media.id }
            )
            .filter { entry ->
                val key = "${entry.media.id}:${entry.episode}"
                seen.add(key)
            }
    }

    /**
     * Formats a past airing timestamp into a concise local-friendly label:
     * `"Just now"`, `"12m ago"`, `"2h ago"`, `"Yesterday"`, or `"Dec 29"`.
     */
    fun formatRelativeAiredTime(
        airingAtUnixSeconds: Long,
        nowUnixSeconds: Long
    ): String {
        if (airingAtUnixSeconds <= 0L || nowUnixSeconds <= 0L) return ""
        val deltaSec = (nowUnixSeconds - airingAtUnixSeconds).coerceAtLeast(0L)
        return when {
            deltaSec < 60L -> "Just now"
            deltaSec < 3600L -> "${deltaSec / 60L}m ago"
            deltaSec < 24L * 3600L -> "${deltaSec / 3600L}h ago"
            deltaSec < 48L * 3600L -> "Yesterday"
            else -> SimpleDateFormat("MMM d", Locale.getDefault())
                .format(Date(airingAtUnixSeconds * 1000L))
        }
    }

    /**
     * Home-only conservative soft deduplication:
     * Prefers items whose canonical AniList ID is not in [seenAniListIds].
     * Never reduces a non-empty section to empty — falls back to [items] if no unseen items remain.
     */
    fun <T> softDeduplicate(
        items: List<T>,
        seenAniListIds: Set<Int>,
        idSelector: (T) -> Int
    ): List<T> {
        if (items.isEmpty() || seenAniListIds.isEmpty()) return items
        val filtered = items.filter { idSelector(it) !in seenAniListIds }
        return if (filtered.isNotEmpty()) filtered else items
    }

    /**
     * Advances a featured carousel index with wraparound. Returns 0 when empty or single-item.
     */
    fun nextCarouselIndex(currentIndex: Int, itemCount: Int): Int {
        if (itemCount <= 1) return 0
        val safe = currentIndex.coerceIn(0, itemCount - 1)
        return (safe + 1) % itemCount
    }

    /**
     * Returns [items] excluding the element at [activeIndex] so the currently featured slide
     * is never duplicated in the adjacent horizontal poster carousel.
     */
    fun <T> excludeAtIndex(items: List<T>, activeIndex: Int): List<T> {
        if (items.size <= 1 || activeIndex !in items.indices) return items
        return items.filterIndexed { idx, _ -> idx != activeIndex }
    }
}
