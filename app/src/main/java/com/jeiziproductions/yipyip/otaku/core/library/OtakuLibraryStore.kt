package com.jeiziproductions.yipyip.otaku.core.library

import android.content.Context
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionId
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionOrdering
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class MatchMethod {
    AUTO,
    MANUAL
}

data class ProviderSourceLink(
    val anilistId: Int,
    val sourceId: String,
    val sourceName: String,
    val providerAnimeId: String,
    val providerUrl: String,
    val displayTitle: String,
    val thumbnailUrl: String? = null,
    val mediaType: String? = null,
    val matchMethod: MatchMethod = MatchMethod.MANUAL,
    val confidence: Int? = null,
    val verifiedAtMs: Long = 0L
) {
    fun toAnimeSummary(): AnimeSummary = AnimeSummary(
        id = providerAnimeId,
        url = providerUrl,
        title = displayTitle,
        thumbnailUrl = thumbnailUrl,
        sourceId = sourceId,
        mediaType = mediaType
    )
}

enum class LibraryStatus(val label: String) {
    WATCHING("Watching"),
    COMPLETED("Completed"),
    PLAN_TO_WATCH("Plan to Watch"),
    ON_HOLD("On Hold"),
    DROPPED("Dropped");

    companion object {
        fun fromNameOrDefault(raw: String?): LibraryStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLAN_TO_WATCH
    }
}

data class SavedAnimeEntry(
    val id: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val sourceId: String,
    val sourceName: String,
    val mediaType: String? = null,
    val addedAtMs: Long,
    val status: LibraryStatus? = LibraryStatus.PLAN_TO_WATCH,
    val statusMode: WatchlistStatusMode = WatchlistStatusMode.MANUAL,
    val isFavorite: Boolean = false,
    val anilistId: Int? = null
) {
    fun toAnimeSummary(): AnimeSummary = AnimeSummary(
        id = id,
        url = url,
        title = title,
        thumbnailUrl = thumbnailUrl,
        sourceId = sourceId,
        mediaType = mediaType
    )
}

data class WatchHistoryEntry(
    val animeId: String,
    val animeUrl: String,
    val animeTitle: String,
    val thumbnailUrl: String? = null,
    val sourceId: String,
    val sourceName: String,
    val episodeId: String,
    val episodeUrl: String,
    val episodeName: String,
    val episodeNumber: Float? = null,
    val dubStatus: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAtMs: Long,
    val anilistId: Int? = null,
    val lastWatchedAtMs: Long = updatedAtMs
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val isCompleted: Boolean
        get() = durationMs > 0L && progressFraction >= 0.92f

    fun toAnimeSummary(): AnimeSummary = AnimeSummary(
        id = animeId,
        url = animeUrl,
        title = animeTitle,
        thumbnailUrl = thumbnailUrl,
        sourceId = sourceId
    )

    fun toAnimeEpisode(): AnimeEpisode = AnimeEpisode(
        id = episodeId,
        url = episodeUrl,
        name = episodeName,
        episodeNumber = episodeNumber,
        dubStatus = dubStatus
    )
}

data class EpisodeProgressEntry(
    val episodeId: String,
    val animeId: String,
    val sourceId: String,
    val season: Int? = null,
    val dubStatus: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAtMs: Long = 0L,
    val isWatched: Boolean = false,
    val manualOverride: Boolean? = null,
    val watchedAtMs: Long? = null,
    val anilistId: Int? = null,
    val episodeNumber: Float? = null,
    val actualWatchTimeMs: Long = 0L
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val isCompleted: Boolean
        get() = manualOverride ?: (isWatched || (durationMs > 0L && progressFraction >= 0.90f))
}

enum class SubtitleBackgroundStyle(val label: String) {
    NONE("None"),
    DARK("Transparent"),
    SEMI_BLACK("Semi-black");

    companion object {
        fun fromNameOrDefault(raw: String?): SubtitleBackgroundStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class SubtitleEdgeStyle(val label: String) {
    NONE("None"),
    OUTLINE("Outline"),
    SHADOW("Shadow");

    companion object {
        fun fromNameOrDefault(raw: String?): SubtitleEdgeStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OUTLINE
    }
}

enum class SubtitleFontFamily(val label: String) {
    DEFAULT("Default"),
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono");

    companion object {
        fun fromNameOrDefault(raw: String?): SubtitleFontFamily =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEFAULT
    }
}

data class SubtitleAppearancePrefs(
    val bottomPaddingFraction: Float = 0.14f,
    val fontScale: Float = 1.0f,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val fontFamily: SubtitleFontFamily = SubtitleFontFamily.DEFAULT,
    val textColorArgb: Int = 0xFFFFFFFF.toInt(),
    val backgroundStyle: SubtitleBackgroundStyle = SubtitleBackgroundStyle.NONE,
    val backgroundOpacity: Float = 0.55f,
    val edgeStyle: SubtitleEdgeStyle = SubtitleEdgeStyle.OUTLINE,
    val overrideEmbeddedStyles: Boolean = true
)

data class PlayerPreferences(
    val defaultSpeed: Float = 1.0f,
    val autoPlayNext: Boolean = true,
    val preferredQuality: String = "Auto",
    val preferredServerHost: String? = null,
    val subtitleAppearance: SubtitleAppearancePrefs = SubtitleAppearancePrefs(),
    val developerModeEnabled: Boolean = false,
    val autoMarkWatched: Boolean = true,
    val watchedThresholdPercent: Int = EpisodeCompletionLogic.DEFAULT_THRESHOLD_PERCENT,
    val preferredAnimeVersion: PreferredAnimeVersion = PreferredAnimeVersion.SUBBED,
    val preferredStreamingSourceId: String = com.jeiziproductions.yipyip.otaku.core.matching.SourcePriorityLogic.AUTO_SOURCE_ID,
    val preferredSubtitleLanguage: String = com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.DEFAULT_SUBTITLE_LANGUAGE,
    val volumeBoostEnabled: Boolean = true,
    val skipButtonPosition: com.jeiziproductions.yipyip.otaku.core.player.PlayerOverlayCorner = com.jeiziproductions.yipyip.otaku.core.player.PlayerOverlayCorner.BOTTOM_RIGHT,
    val upNextPosition: com.jeiziproductions.yipyip.otaku.core.player.PlayerOverlayCorner = com.jeiziproductions.yipyip.otaku.core.player.PlayerOverlayCorner.BOTTOM_RIGHT,
    val swapSideButtons: Boolean = false
)

data class AnimePlaybackPreferences(
    val preferredQuality: String? = null,
    val preferredFormat: String? = null,
    val preferredServerHost: String? = null,
    val preferredSubtitleLang: String? = null,
    val subtitlesEnabled: Boolean? = null
)

/**
 * Minimal local-first SharedPreferences store for Yipyip Otaku's Library,
 * Continue Watching / Watch History, Search History, and Player Preferences.
 *
 * Always preserves `sourceId` so reopening any entry routes to the exact source extension.
 */
/**
 * Pure helper for filtering Home's Continue Watching carousel without deleting
 * watch history, playback progress, Watchlist entries, or viewing statistics.
 */
object ContinueWatchingLogic {
    /**
     * Minimum accumulated genuine playing time (ms) required before a playback
     * session updates an anime's authoritative [WatchHistoryEntry.lastWatchedAtMs].
     * Does NOT affect episode completion thresholds or Watching Streak eligibility.
     */
    const val LAST_WATCHED_ACTIVITY_THRESHOLD_MS = 5_000L

    fun canonicalKey(entry: WatchHistoryEntry): String =
        EpisodeCompletionLogic.canonicalAnimeKey(
            anilistId = entry.anilistId,
            sourceId = entry.sourceId,
            animeId = entry.animeId
        )

    /**
     * Returns [nowMs] only when a playback session reached genuine playback qualification;
     * otherwise preserves [previousLastWatchedAtMs] so opening the player, pausing,
     * seeking, or changing servers never bumps Continue Watching recency.
     */
    fun resolveLastWatchedAtMs(
        previousLastWatchedAtMs: Long,
        sessionQualified: Boolean,
        nowMs: Long
    ): Long {
        return if (sessionQualified && nowMs > 0L) nowMs else previousLastWatchedAtMs
    }

    /**
     * Canonical deterministic comparator for Continue Watching recency:
     * authoritative [WatchHistoryEntry.lastWatchedAtMs] descending, then [WatchHistoryEntry.updatedAtMs]
     * descending, then canonical anime key ascending.
     */
    val recencyComparator: Comparator<WatchHistoryEntry> =
        compareByDescending<WatchHistoryEntry> { it.lastWatchedAtMs }
            .thenByDescending { it.updatedAtMs }
            .thenBy { canonicalKey(it) }

    fun filter(
        history: List<WatchHistoryEntry>,
        dismissedAtMsByKey: Map<String, Long>
    ): List<WatchHistoryEntry> {
        if (history.isEmpty()) return emptyList()
        return history
            .filter { entry ->
                if (entry.isCompleted) return@filter false
                val dismissedAt = dismissedAtMsByKey[canonicalKey(entry)] ?: return@filter true
                entry.lastWatchedAtMs > dismissedAt
            }
            .sortedWith(recencyComparator)
    }

    fun dismiss(
        existing: Map<String, Long>,
        canonicalAnimeKey: String,
        dismissedAtMs: Long
    ): Map<String, Long> {
        if (canonicalAnimeKey.isBlank() || dismissedAtMs <= 0L) return existing
        val next = existing.toMutableMap()
        next[canonicalAnimeKey] = dismissedAtMs
        return next
    }

    fun restore(
        existing: Map<String, Long>,
        canonicalAnimeKey: String
    ): Map<String, Long> {
        if (canonicalAnimeKey !in existing) return existing
        return existing - canonicalAnimeKey
    }

    fun removeHistoryEntry(
        history: List<WatchHistoryEntry>,
        target: WatchHistoryEntry,
        resolveAniListId: (String) -> Int? = { null }
    ): List<WatchHistoryEntry> {
        if (history.isEmpty()) return emptyList()
        val targetAniListId = target.anilistId?.takeIf { it > 0 } ?: resolveAniListId(target.animeId)?.takeIf { it > 0 }
        val targetKey = EpisodeCompletionLogic.canonicalAnimeKey(targetAniListId, target.sourceId, target.animeId)
        return history.filterNot { entry ->
            val aid = entry.anilistId?.takeIf { it > 0 } ?: resolveAniListId(entry.animeId)?.takeIf { it > 0 }
            EpisodeCompletionLogic.canonicalAnimeKey(aid, entry.sourceId, entry.animeId) == targetKey
        }
    }

    fun restoreHistoryEntry(
        history: List<WatchHistoryEntry>,
        entry: WatchHistoryEntry,
        resolveAniListId: (String) -> Int? = { null }
    ): List<WatchHistoryEntry> = EpisodeCompletionLogic
        .deduplicateWatchHistory(listOf(entry) + history, resolveAniListId)
        .sortedWith(ContinueWatchingLogic.recencyComparator)
}

/**
 * Persistent priority anime pinned manually to Home.
 * Completely independent of Favorites, Watchlist, Continue Watching, and downloads.
 */
data class PinnedAnimeEntry(
    val canonicalKey: String,
    val anilistId: Int? = null,
    val animeId: String,
    val animeUrl: String,
    val title: String,
    val thumbnailUrl: String? = null,
    val sourceId: String,
    val sourceName: String,
    val pinnedAtMs: Long = 0L
) {
    fun toAnimeSummary(): AnimeSummary = AnimeSummary(
        id = animeId,
        url = animeUrl,
        title = title,
        thumbnailUrl = thumbnailUrl,
        sourceId = sourceId
    )
}

object PinnedAnimeLogic {
    fun canonicalKey(anilistId: Int?, sourceId: String, animeId: String): String =
        EpisodeCompletionLogic.canonicalAnimeKey(anilistId, sourceId, animeId)

    fun isPinned(list: List<PinnedAnimeEntry>, canonicalKey: String): Boolean =
        canonicalKey.isNotBlank() && list.any { it.canonicalKey == canonicalKey }

    fun pin(list: List<PinnedAnimeEntry>, entry: PinnedAnimeEntry): List<PinnedAnimeEntry> {
        if (entry.canonicalKey.isBlank()) return list
        val withoutDup = list.filterNot { it.canonicalKey == entry.canonicalKey }
        return listOf(entry) + withoutDup
    }

    fun unpin(list: List<PinnedAnimeEntry>, canonicalKey: String): List<PinnedAnimeEntry> {
        if (canonicalKey.isBlank()) return list
        return list.filterNot { it.canonicalKey == canonicalKey }
    }

    fun toggle(list: List<PinnedAnimeEntry>, entry: PinnedAnimeEntry): List<PinnedAnimeEntry> =
        if (isPinned(list, entry.canonicalKey)) unpin(list, entry.canonicalKey) else pin(list, entry)

    fun deduplicate(list: List<PinnedAnimeEntry>): List<PinnedAnimeEntry> =
        list.distinctBy { it.canonicalKey }
}

class OtakuLibraryStore(context: Context) {

    private val prefs = (context.applicationContext ?: context)
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _savedAnime = MutableStateFlow(loadSavedAnime())
    val savedAnime: StateFlow<List<SavedAnimeEntry>> = _savedAnime.asStateFlow()

    private val _watchHistory = MutableStateFlow(loadWatchHistory())
    val watchHistory: StateFlow<List<WatchHistoryEntry>> = _watchHistory.asStateFlow()

    private val _episodeProgress = MutableStateFlow(loadEpisodeProgress())
    val episodeProgress: StateFlow<Map<String, EpisodeProgressEntry>> = _episodeProgress.asStateFlow()

    private val _dailyWatchTime = MutableStateFlow(loadDailyWatchTime())
    val dailyWatchTime: StateFlow<Map<String, Long>> = _dailyWatchTime.asStateFlow()

    private val _dismissedContinueWatching = MutableStateFlow(loadDismissedContinueWatching())
    val dismissedContinueWatching: StateFlow<Map<String, Long>> = _dismissedContinueWatching.asStateFlow()

    private val _pinnedAnime = MutableStateFlow(loadPinnedAnime())
    val pinnedAnime: StateFlow<List<PinnedAnimeEntry>> = _pinnedAnime.asStateFlow()

    private val _homeSelectedGenre = MutableStateFlow(loadHomeSelectedGenre())
    val homeSelectedGenre: StateFlow<String> = _homeSelectedGenre.asStateFlow()

    private val _homeCalendarOptionKey = MutableStateFlow(loadHomeCalendarOptionKey())
    val homeCalendarOptionKey: StateFlow<String> = _homeCalendarOptionKey.asStateFlow()

    private val _searchHistory = MutableStateFlow(loadSearchHistory())
    val searchHistory: StateFlow<List<String>> = _searchHistory.asStateFlow()

    private val _playerPrefs = MutableStateFlow(loadPlayerPrefs())
    val playerPrefs: StateFlow<PlayerPreferences> = _playerPrefs.asStateFlow()

    private val _animePlaybackPrefs = MutableStateFlow(loadAnimePlaybackPrefs())
    val animePlaybackPrefs: StateFlow<Map<String, AnimePlaybackPreferences>> = _animePlaybackPrefs.asStateFlow()

    private val _lastWorkingServers = MutableStateFlow(loadLastWorkingServers())
    val lastWorkingServers: StateFlow<Map<String, com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerRecord>> =
        _lastWorkingServers.asStateFlow()

    // Cached confirmed mappings: providerAnimeId -> anilistId
    private val _anilistMappings = MutableStateFlow(loadAniListMappings())
    val anilistMappings: StateFlow<Map<String, Int>> = _anilistMappings.asStateFlow()

    // Verified provider links: anilistId -> ProviderSourceLink (AUTO or MANUAL)
    private val _anilistProviderLinks = MutableStateFlow(loadAniListProviderLinks())
    val anilistProviderLinks: StateFlow<Map<Int, ProviderSourceLink>> = _anilistProviderLinks.asStateFlow()

    private val _homeSectionOrder = MutableStateFlow(loadHomeSectionOrder())
    val homeSectionOrder: StateFlow<List<HomeSectionId>> = _homeSectionOrder.asStateFlow()

    private val _hiddenHomeSections = MutableStateFlow(loadHiddenHomeSections())
    val hiddenHomeSections: StateFlow<Set<HomeSectionId>> = _hiddenHomeSections.asStateFlow()

    private val _autoOptOutKeys = MutableStateFlow(loadAutoOptOutKeys())

    init {
        reconcileCanonicalAnimeLists()
    }

    private fun resolveCanonicalAniListId(animeId: String): Int? {
        if (animeId.isBlank()) return null
        _anilistMappings.value[animeId]?.takeIf { it > 0 }?.let { return it }
        _anilistProviderLinks.value.entries
            .firstOrNull { it.value.providerAnimeId == animeId }
            ?.key
            ?.takeIf { it > 0 }
            ?.let { return it }
        return _episodeProgress.value.values
            .firstOrNull { it.animeId == animeId && it.anilistId != null && it.anilistId > 0 }
            ?.anilistId
    }

    /**
     * Non-destructively reconciles duplicate source-specific saved anime and watch history
     * rows that share a verified canonical anime identity (AniList ID). Preserves all
     * episode-level progress, watched status, watch time, favorites, and manual overrides.
     */
    private fun reconcileCanonicalAnimeLists() {
        val currentSaved = _savedAnime.value
        val dedupedSaved = EpisodeCompletionLogic.deduplicateSavedAnime(currentSaved, ::resolveCanonicalAniListId)
        if (dedupedSaved != currentSaved) {
            _savedAnime.value = dedupedSaved
            persistSavedAnime(dedupedSaved)
        }

        val currentHistory = _watchHistory.value
        val dedupedHistory = EpisodeCompletionLogic.deduplicateWatchHistory(currentHistory, ::resolveCanonicalAniListId)
        if (dedupedHistory != currentHistory) {
            _watchHistory.value = dedupedHistory
            persistWatchHistory(dedupedHistory)
        }
    }

    fun saveHomeSectionOrder(order: List<HomeSectionId>) {
        val normalized = HomeSectionOrdering.normalize(order.map { it.stableId })
        _homeSectionOrder.value = normalized
        prefs.edit()
            .putString(KEY_HOME_SECTION_ORDER, HomeSectionOrdering.serialize(normalized))
            .putInt(KEY_HOME_ORDER_VERSION, CURRENT_HOME_ORDER_VERSION)
            .apply()
    }

    fun saveHomeLayout(order: List<HomeSectionId>, hidden: Set<HomeSectionId>) {
        val normalizedOrder = HomeSectionOrdering.normalize(order.map { it.stableId })
        val normalizedHidden = HomeSectionOrdering.normalizeHidden(hidden.map { it.stableId })
        _homeSectionOrder.value = normalizedOrder
        _hiddenHomeSections.value = normalizedHidden
        prefs.edit()
            .putString(KEY_HOME_SECTION_ORDER, HomeSectionOrdering.serialize(normalizedOrder))
            .putString(KEY_HIDDEN_HOME_SECTIONS, HomeSectionOrdering.serializeHidden(normalizedHidden))
            .putInt(KEY_HOME_ORDER_VERSION, CURRENT_HOME_ORDER_VERSION)
            .apply()
    }

    fun resetHomeSectionOrder() {
        _homeSectionOrder.value = HomeSectionId.DEFAULT_ORDER
        _hiddenHomeSections.value = emptySet()
        prefs.edit()
            .remove(KEY_HOME_SECTION_ORDER)
            .remove(KEY_HIDDEN_HOME_SECTIONS)
            .putInt(KEY_HOME_ORDER_VERSION, CURRENT_HOME_ORDER_VERSION)
            .apply()
    }

    private fun loadHomeSectionOrder(): List<HomeSectionId> {
        val raw = prefs.getString(KEY_HOME_SECTION_ORDER, null)
        if (raw.isNullOrBlank()) {
            prefs.edit().putInt(KEY_HOME_ORDER_VERSION, CURRENT_HOME_ORDER_VERSION).apply()
            return HomeSectionId.DEFAULT_ORDER
        }
        val savedVersion = prefs.getInt(KEY_HOME_ORDER_VERSION, 1)
        val rawIds = raw.split(",")
        if (savedVersion < CURRENT_HOME_ORDER_VERSION) {
            val rawHiddenIds = prefs.getString(KEY_HIDDEN_HOME_SECTIONS, null)
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: emptyList()
            val (migratedOrder, migratedHidden) = HomeSectionOrdering.migrateExploreToGenresAndCalendar(
                savedIds = rawIds,
                hiddenIds = rawHiddenIds,
                includeRecentlyAiredAfterContinueWatching = savedVersion < 2
            )
            val editor = prefs.edit()
                .putString(KEY_HOME_SECTION_ORDER, HomeSectionOrdering.serialize(migratedOrder))
                .putInt(KEY_HOME_ORDER_VERSION, CURRENT_HOME_ORDER_VERSION)
            if (rawHiddenIds.isNotEmpty() || migratedHidden.isNotEmpty()) {
                editor.putString(KEY_HIDDEN_HOME_SECTIONS, HomeSectionOrdering.serializeHidden(migratedHidden))
            }
            editor.apply()
            return migratedOrder
        }
        return HomeSectionOrdering.normalize(rawIds)
    }

    private fun loadHiddenHomeSections(): Set<HomeSectionId> {
        val raw = prefs.getString(KEY_HIDDEN_HOME_SECTIONS, null)
        return HomeSectionOrdering.deserializeHidden(raw)
    }

    fun saveHomeSelectedGenre(genre: String) {
        val clean = genre.trim().ifBlank { return }
        _homeSelectedGenre.value = clean
        prefs.edit().putString(KEY_HOME_GENRE, clean).apply()
    }

    private fun loadHomeSelectedGenre(): String {
        return prefs.getString(KEY_HOME_GENRE, null)?.trim()?.takeIf { it.isNotBlank() } ?: "Action"
    }

    fun saveHomeCalendarOptionKey(key: String) {
        val clean = key.trim().ifBlank { return }
        _homeCalendarOptionKey.value = clean
        prefs.edit().putString(KEY_HOME_CALENDAR_OPTION, clean).apply()
    }

    private fun loadHomeCalendarOptionKey(): String {
        return prefs.getString(KEY_HOME_CALENDAR_OPTION, null)?.trim()?.takeIf { it.isNotBlank() }
            ?: com.jeiziproductions.yipyip.otaku.core.home.Discovery2Logic.CALENDAR_TODAY_KEY
    }

    fun getCachedAniListId(animeId: String): Int? = _anilistMappings.value[animeId]

    fun saveAniListMapping(animeId: String, anilistId: Int) {
        if (animeId.isBlank() || anilistId <= 0) return
        val next = _anilistMappings.value + (animeId to anilistId)
        _anilistMappings.value = next
        persistAniListMappings(next)
        reconcileCanonicalAnimeLists()
    }

    fun getProviderSourceLink(anilistId: Int): ProviderSourceLink? = _anilistProviderLinks.value[anilistId]

    fun getLinkedProviderAnime(anilistId: Int): AnimeSummary? =
        _anilistProviderLinks.value[anilistId]?.toAnimeSummary()

    fun saveAniListProviderLink(link: ProviderSourceLink) {
        if (link.anilistId <= 0 || link.providerAnimeId.isBlank()) return
        val existing = _anilistProviderLinks.value[link.anilistId]
        // Never let an AUTO match silently overwrite a MANUAL confirmed link
        if (existing != null && existing.matchMethod == MatchMethod.MANUAL && link.matchMethod == MatchMethod.AUTO) {
            return
        }
        val next = _anilistProviderLinks.value + (link.anilistId to link)
        _anilistProviderLinks.value = next
        persistAniListProviderLinks(next)
        saveAniListMapping(link.providerAnimeId, link.anilistId)
    }

    fun saveAniListProviderLink(anilistId: Int, providerAnime: AnimeSummary, sourceName: String = providerAnime.sourceId.substringAfterLast(':')) {
        saveAniListProviderLink(
            ProviderSourceLink(
                anilistId = anilistId,
                sourceId = providerAnime.sourceId,
                sourceName = sourceName,
                providerAnimeId = providerAnime.id,
                providerUrl = providerAnime.url,
                displayTitle = providerAnime.title,
                thumbnailUrl = providerAnime.thumbnailUrl,
                mediaType = providerAnime.mediaType,
                matchMethod = MatchMethod.MANUAL,
                confidence = 100,
                verifiedAtMs = System.currentTimeMillis()
            )
        )
    }

    fun clearAniListProviderLink(anilistId: Int) {
        if (anilistId <= 0) return
        val next = _anilistProviderLinks.value - anilistId
        _anilistProviderLinks.value = next
        persistAniListProviderLinks(next)
    }

    /** Clears list status without touching Favorites, watch history, or Custom Collections.
     * Records an opt-out so Auto mode will not immediately re-add this anime. */
    fun clearLibraryStatus(animeId: String, anilistId: Int? = null) {
        val current = _savedAnime.value
        val existing = current.firstOrNull { it.id == animeId || (anilistId != null && it.anilistId == anilistId) }
        if (existing != null) {
            val key = EpisodeCompletionLogic.canonicalAnimeKey(existing.anilistId ?: anilistId, existing.sourceId, existing.id)
            addAutoOptOutKey(key)
            val updated = if (existing.isFavorite) {
                current.map { if (it.id == existing.id) it.copy(status = null, statusMode = WatchlistStatusMode.MANUAL) else it }
            } else {
                current.filterNot { it.id == existing.id }
            }
            _savedAnime.value = updated
            persistSavedAnime(updated)
        } else if (anilistId != null && anilistId > 0) {
            addAutoOptOutKey("anilist:$anilistId")
        }
    }

    /**
     * Restores a previously removed Watchlist entry for Undo, preserving its original
     * status, statusMode (MANUAL/AUTO), addedAtMs, and current Favorite flag without duplicates.
     */
    fun restoreWatchlistEntry(snapshot: SavedAnimeEntry) {
        val status = snapshot.status ?: return
        val resolvedAniListId = snapshot.anilistId?.takeIf { it > 0 } ?: resolveCanonicalAniListId(snapshot.id)
        val key = EpisodeCompletionLogic.canonicalAnimeKey(resolvedAniListId, snapshot.sourceId, snapshot.id)
        removeAutoOptOutKey(key)
        val current = _savedAnime.value
        val existing = current.firstOrNull { entry ->
            entry.id == snapshot.id ||
                (resolvedAniListId != null && (entry.anilistId == resolvedAniListId || resolveCanonicalAniListId(entry.id) == resolvedAniListId))
        }
        val updated = if (existing != null) {
            current.map {
                if (it.id == existing.id) {
                    existing.copy(
                        status = status,
                        statusMode = snapshot.statusMode,
                        anilistId = resolvedAniListId ?: existing.anilistId
                    )
                } else it
            }
        } else {
            listOf(snapshot.copy(anilistId = resolvedAniListId)) + current
        }
        val deduped = EpisodeCompletionLogic.deduplicateSavedAnime(updated, ::resolveCanonicalAniListId)
        _savedAnime.value = deduped
        persistSavedAnime(deduped)
    }

    /**
     * Switches an anime to Smart Auto Watchlist Status and immediately recalculates
     * its effective status from existing local episode progress.
     */
    fun setAutoLibraryStatus(
        anime: AnimeSummary,
        sourceName: String,
        anilistId: Int? = null,
        knownTotalEpisodes: Int? = null,
        isSeasonFinishedAiring: Boolean = false
    ): LibraryStatus {
        val resolvedAniListId = anilistId?.takeIf { it > 0 } ?: getCachedAniListId(anime.id)
        val animeKey = EpisodeCompletionLogic.canonicalAnimeKey(resolvedAniListId, anime.sourceId, anime.id)
        removeAutoOptOutKey(animeKey)

        val entries = _episodeProgress.value.values
        val watchedCount = AutoStatusLogic.countUniqueWatchedEpisodes(
            animeKey = animeKey,
            progressEntries = entries,
            resolveAniListId = ::getCachedAniListId,
            onlyNumberedEpisodes = knownTotalEpisodes != null && knownTotalEpisodes > 0
        )
        val hasProgress = AutoStatusLogic.hasAnyMeaningfulProgressForAnime(
            animeKey = animeKey,
            progressEntries = entries,
            resolveAniListId = ::getCachedAniListId
        )
        val calculated = AutoStatusLogic.calculateAutoStatus(
            hasMeaningfulProgress = hasProgress,
            uniqueSeasonEpisodesWatched = watchedCount,
            knownTotalEpisodes = knownTotalEpisodes,
            isSeasonFinishedAiring = isSeasonFinishedAiring
        )

        val current = _savedAnime.value
        val existing = current.firstOrNull {
            it.id == anime.id || (resolvedAniListId != null && it.anilistId == resolvedAniListId)
        }
        val updated = if (existing != null) {
            val replacement = existing.copy(
                title = anime.title.ifBlank { existing.title },
                thumbnailUrl = anime.thumbnailUrl ?: existing.thumbnailUrl,
                status = calculated,
                statusMode = WatchlistStatusMode.AUTO,
                anilistId = resolvedAniListId ?: existing.anilistId
            )
            current.map { if (it.id == existing.id) replacement else it }
        } else {
            listOf(
                SavedAnimeEntry(
                    id = anime.id,
                    url = anime.url,
                    title = anime.title,
                    thumbnailUrl = anime.thumbnailUrl,
                    sourceId = anime.sourceId,
                    sourceName = sourceName,
                    mediaType = anime.mediaType,
                    addedAtMs = System.currentTimeMillis(),
                    status = calculated,
                    statusMode = WatchlistStatusMode.AUTO,
                    isFavorite = false,
                    anilistId = resolvedAniListId
                )
            ) + current
        }
        _savedAnime.value = updated
        persistSavedAnime(updated)
        return calculated
    }

    /**
     * Recalculates watchlist status after playback progress or manual episode watched/unwatched.
     * - Respects explicit manual overrides (never changes MANUAL entries).
     * - Respects explicit "Not in List" removals (never re-adds opted-out entries).
     * - Auto-adds newly watched anime in AUTO mode once meaningful progress is saved.
     */
    fun recalculateAutoStatus(
        anime: AnimeSummary,
        sourceName: String,
        anilistId: Int? = null,
        knownTotalEpisodes: Int? = null,
        isSeasonFinishedAiring: Boolean = false
    ) {
        val resolvedAniListId = anilistId?.takeIf { it > 0 } ?: getCachedAniListId(anime.id)
        val animeKey = EpisodeCompletionLogic.canonicalAnimeKey(resolvedAniListId, anime.sourceId, anime.id)
        if (animeKey in _autoOptOutKeys.value) return

        val existing = _savedAnime.value.firstOrNull {
            it.id == anime.id || (resolvedAniListId != null && it.anilistId == resolvedAniListId)
        }
        // Never override an explicitly selected manual status.
        if (existing != null && existing.statusMode == WatchlistStatusMode.MANUAL) return

        val entries = _episodeProgress.value.values
        val hasProgress = AutoStatusLogic.hasAnyMeaningfulProgressForAnime(
            animeKey = animeKey,
            progressEntries = entries,
            resolveAniListId = ::getCachedAniListId
        )
        if (existing == null && !hasProgress) return

        val watchedCount = AutoStatusLogic.countUniqueWatchedEpisodes(
            animeKey = animeKey,
            progressEntries = entries,
            resolveAniListId = ::getCachedAniListId,
            onlyNumberedEpisodes = knownTotalEpisodes != null && knownTotalEpisodes > 0
        )
        val calculated = AutoStatusLogic.calculateAutoStatus(
            hasMeaningfulProgress = hasProgress,
            uniqueSeasonEpisodesWatched = watchedCount,
            knownTotalEpisodes = knownTotalEpisodes,
            isSeasonFinishedAiring = isSeasonFinishedAiring
        )

        val current = _savedAnime.value
        val updated = if (existing != null) {
            if (existing.status == calculated && existing.statusMode == WatchlistStatusMode.AUTO) return
            val replacement = existing.copy(
                title = anime.title.ifBlank { existing.title },
                thumbnailUrl = anime.thumbnailUrl ?: existing.thumbnailUrl,
                status = calculated,
                statusMode = WatchlistStatusMode.AUTO,
                anilistId = resolvedAniListId ?: existing.anilistId
            )
            current.map { if (it.id == existing.id) replacement else it }
        } else {
            listOf(
                SavedAnimeEntry(
                    id = anime.id,
                    url = anime.url,
                    title = anime.title,
                    thumbnailUrl = anime.thumbnailUrl,
                    sourceId = anime.sourceId,
                    sourceName = sourceName,
                    mediaType = anime.mediaType,
                    addedAtMs = System.currentTimeMillis(),
                    status = calculated,
                    statusMode = WatchlistStatusMode.AUTO,
                    isFavorite = false,
                    anilistId = resolvedAniListId
                )
            ) + current
        }
        _savedAnime.value = updated
        persistSavedAnime(updated)
    }

    fun getAnimePlaybackPrefs(animeId: String): AnimePlaybackPreferences =
        _animePlaybackPrefs.value[animeId] ?: AnimePlaybackPreferences()

    fun updateAnimeQualityPref(
        animeId: String,
        preferredQuality: String?,
        preferredFormat: String? = null,
        preferredServerHost: String? = null
    ) {
        if (animeId.isBlank()) return
        val current = getAnimePlaybackPrefs(animeId)
        val updated = current.copy(
            preferredQuality = preferredQuality,
            preferredFormat = preferredFormat,
            preferredServerHost = preferredServerHost
        )
        val nextMap = _animePlaybackPrefs.value + (animeId to updated)
        _animePlaybackPrefs.value = nextMap
        persistAnimePlaybackPrefs(nextMap)
    }

    fun updateAnimeSubtitlePref(
        animeId: String,
        preferredSubtitleLang: String?,
        subtitlesEnabled: Boolean
    ) {
        if (animeId.isBlank()) return
        val current = getAnimePlaybackPrefs(animeId)
        val updated = current.copy(
            preferredSubtitleLang = if (subtitlesEnabled) preferredSubtitleLang else null,
            subtitlesEnabled = subtitlesEnabled
        )
        val nextMap = _animePlaybackPrefs.value + (animeId to updated)
        _animePlaybackPrefs.value = nextMap
        persistAnimePlaybackPrefs(nextMap)
    }

    fun getLastWorkingServer(
        canonicalAnimeKey: String,
        sourceId: String,
        dubStatus: String?
    ): com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerRecord? {
        if (canonicalAnimeKey.isBlank() || sourceId.isBlank()) return null
        val key = com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerLogic.buildKey(
            canonicalAnimeKey = canonicalAnimeKey,
            sourceId = sourceId,
            dubStatus = dubStatus
        )
        return _lastWorkingServers.value[key]
    }

    /**
     * Persists only safe, URL-free server identity metadata after playback reaches STATE_READY.
     * Never modifies the per-anime provider/source link.
     */
    fun saveLastWorkingServer(
        canonicalAnimeKey: String,
        sourceId: String,
        dubStatus: String?,
        stream: com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
    ) {
        if (canonicalAnimeKey.isBlank() || sourceId.isBlank()) return
        val key = com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerLogic.buildKey(
            canonicalAnimeKey = canonicalAnimeKey,
            sourceId = sourceId,
            dubStatus = dubStatus
        )
        val record = com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerLogic.createRecord(
            canonicalAnimeKey = canonicalAnimeKey,
            sourceId = sourceId,
            dubStatus = dubStatus,
            stream = stream,
            nowMs = System.currentTimeMillis()
        )
        val next = _lastWorkingServers.value.toMutableMap()
        next[key] = record
        val trimmed = if (next.size > MAX_LAST_WORKING_SERVERS) {
            next.entries
                .sortedByDescending { it.value.updatedAtMs }
                .take(MAX_LAST_WORKING_SERVERS)
                .associate { it.key to it.value }
        } else {
            next
        }
        _lastWorkingServers.value = trimmed
        persistLastWorkingServers(trimmed)
    }

    fun isSaved(animeId: String, anilistId: Int? = null): Boolean {
        val resolvedAid = anilistId?.takeIf { it > 0 } ?: resolveCanonicalAniListId(animeId)
        return _savedAnime.value.any { entry ->
            entry.id == animeId || (resolvedAid != null && (entry.anilistId == resolvedAid || resolveCanonicalAniListId(entry.id) == resolvedAid))
        }
    }

    fun findSavedEntry(animeId: String, anilistId: Int? = null): SavedAnimeEntry? {
        val resolvedAid = anilistId?.takeIf { it > 0 } ?: resolveCanonicalAniListId(animeId)
        return _savedAnime.value.firstOrNull { entry ->
            entry.id == animeId || (resolvedAid != null && (entry.anilistId == resolvedAid || resolveCanonicalAniListId(entry.id) == resolvedAid))
        }
    }

    fun toggleSaved(anime: AnimeSummary, sourceName: String, anilistId: Int? = null): Boolean {
        val resolvedAid = anilistId?.takeIf { it > 0 } ?: resolveCanonicalAniListId(anime.id)
        val current = _savedAnime.value
        val existing = current.firstOrNull { entry ->
            entry.id == anime.id || (resolvedAid != null && (entry.anilistId == resolvedAid || resolveCanonicalAniListId(entry.id) == resolvedAid))
        }
        val updated = if (existing != null) {
            current.filterNot { it.id == existing.id }
        } else {
            listOf(
                SavedAnimeEntry(
                    id = anime.id,
                    url = anime.url,
                    title = anime.title,
                    thumbnailUrl = anime.thumbnailUrl,
                    sourceId = anime.sourceId,
                    sourceName = sourceName,
                    mediaType = anime.mediaType,
                    addedAtMs = System.currentTimeMillis(),
                    status = LibraryStatus.PLAN_TO_WATCH,
                    isFavorite = false,
                    anilistId = resolvedAid
                )
            ) + current
        }
        _savedAnime.value = updated
        persistSavedAnime(updated)
        return existing == null
    }

    fun setLibraryStatus(
        anime: AnimeSummary,
        sourceName: String,
        status: LibraryStatus,
        anilistId: Int? = null
    ) {
        val resolvedAniListId = anilistId?.takeIf { it > 0 } ?: resolveCanonicalAniListId(anime.id)
        val animeKey = EpisodeCompletionLogic.canonicalAnimeKey(resolvedAniListId, anime.sourceId, anime.id)
        removeAutoOptOutKey(animeKey)
        val current = _savedAnime.value
        val existing = current.firstOrNull { entry ->
            entry.id == anime.id || (resolvedAniListId != null && (entry.anilistId == resolvedAniListId || resolveCanonicalAniListId(entry.id) == resolvedAniListId))
        }
        val updated = if (existing != null) {
            val replacement = existing.copy(
                title = anime.title.ifBlank { existing.title },
                thumbnailUrl = anime.thumbnailUrl ?: existing.thumbnailUrl,
                status = status,
                statusMode = WatchlistStatusMode.MANUAL,
                anilistId = resolvedAniListId ?: existing.anilistId
            )
            current.map { if (it.id == existing.id) replacement else it }
        } else {
            listOf(
                SavedAnimeEntry(
                    id = anime.id,
                    url = anime.url,
                    title = anime.title,
                    thumbnailUrl = anime.thumbnailUrl,
                    sourceId = anime.sourceId,
                    sourceName = sourceName,
                    mediaType = anime.mediaType,
                    addedAtMs = System.currentTimeMillis(),
                    status = status,
                    statusMode = WatchlistStatusMode.MANUAL,
                    isFavorite = false,
                    anilistId = resolvedAniListId
                )
            ) + current
        }
        val deduped = EpisodeCompletionLogic.deduplicateSavedAnime(updated, ::resolveCanonicalAniListId)
        _savedAnime.value = deduped
        persistSavedAnime(deduped)
    }

    fun toggleFavorite(
        anime: AnimeSummary,
        sourceName: String,
        anilistId: Int? = null
    ): Boolean {
        val resolvedAid = anilistId?.takeIf { it > 0 } ?: resolveCanonicalAniListId(anime.id)
        val current = _savedAnime.value
        val existing = current.firstOrNull { entry ->
            entry.id == anime.id || (resolvedAid != null && (entry.anilistId == resolvedAid || resolveCanonicalAniListId(entry.id) == resolvedAid))
        }
        val newFav = !(existing?.isFavorite ?: false)
        val updated = if (existing != null) {
            val replacement = existing.copy(
                isFavorite = newFav,
                anilistId = anilistId ?: existing.anilistId
            )
            current.map { if (it.id == existing.id) replacement else it }
        } else {
            listOf(
                SavedAnimeEntry(
                    id = anime.id,
                    url = anime.url,
                    title = anime.title,
                    thumbnailUrl = anime.thumbnailUrl,
                    sourceId = anime.sourceId,
                    sourceName = sourceName,
                    mediaType = anime.mediaType,
                    addedAtMs = System.currentTimeMillis(),
                    status = LibraryStatus.PLAN_TO_WATCH,
                    isFavorite = true,
                    anilistId = anilistId
                )
            ) + current
        }
        _savedAnime.value = updated
        persistSavedAnime(updated)
        return newFav
    }

    fun removeSaved(animeId: String) {
        val updated = _savedAnime.value.filterNot { it.id == animeId }
        _savedAnime.value = updated
        persistSavedAnime(updated)
    }

    fun getHistoryForAnime(animeId: String): WatchHistoryEntry? =
        _watchHistory.value.firstOrNull { it.animeId == animeId }

    fun getEpisodeProgress(episodeId: String): EpisodeProgressEntry? =
        _episodeProgress.value[episodeId]

    fun getResumePositionMs(episodeId: String): Long {
        val ep = _episodeProgress.value[episodeId]
        if (ep != null) {
            return if (ep.isCompleted) 0L else ep.positionMs.coerceAtLeast(0L)
        }
        val entry = _watchHistory.value.firstOrNull { it.episodeId == episodeId } ?: return 0L
        return if (entry.isCompleted) 0L else entry.positionMs.coerceAtLeast(0L)
    }

    /**
     * Resolves resume position using canonical AniList + season + episode identity so
     * switching CloudStream providers or Subbed/Dubbed preserves progress safely.
     */
    fun getCanonicalResumePositionMs(
        animeId: String,
        sourceId: String,
        episode: AnimeEpisode,
        anilistId: Int? = null
    ): Long {
        val resolvedAid = anilistId?.takeIf { it > 0 } ?: getCachedAniListId(animeId)
        val animeKey = EpisodeCompletionLogic.canonicalAnimeKey(resolvedAid, sourceId, animeId)
        val canonical = EpisodeCompletionLogic.resolveCanonicalProgress(
            episodeId = episode.id,
            animeKey = animeKey,
            season = episode.season,
            episodeNumber = episode.episodeNumber,
            progressMap = _episodeProgress.value,
            resolveAniListId = ::getCachedAniListId
        )
        if (canonical != null) {
            return EpisodeCompletionLogic.resolveSafeResumePositionMs(canonical)
        }
        return getResumePositionMs(episode.id)
    }

    fun recordProgress(
        anime: AnimeSummary,
        sourceName: String,
        episode: AnimeEpisode,
        positionMs: Long,
        durationMs: Long,
        anilistId: Int? = null,
        watchTimeDeltaMs: Long = 0L,
        lastWatchedQualified: Boolean = false
    ) {
        val safePos = positionMs.coerceAtLeast(0L)
        val safeDur = durationMs.coerceAtLeast(0L)
        val safeDelta = watchTimeDeltaMs.coerceIn(0L, EpisodeCompletionLogic.MAX_SINGLE_TICK_MS)
        if (safePos == 0L && safeDur == 0L && safeDelta == 0L) return
        val now = System.currentTimeMillis()
        val resolvedHistoryAniListId = anilistId?.takeIf { it > 0 } ?: resolveCanonicalAniListId(anime.id)
        val canonicalKey = EpisodeCompletionLogic.canonicalAnimeKey(
            anilistId = resolvedHistoryAniListId,
            sourceId = anime.sourceId,
            animeId = anime.id
        )
        val previousLastWatchedAtMs = _watchHistory.value
            .filter { entry ->
                val aid = entry.anilistId?.takeIf { it > 0 } ?: resolveCanonicalAniListId(entry.animeId)
                EpisodeCompletionLogic.canonicalAnimeKey(aid, entry.sourceId, entry.animeId) == canonicalKey
            }
            .maxOfOrNull { it.lastWatchedAtMs } ?: 0L
        val resolvedLastWatchedAtMs = ContinueWatchingLogic.resolveLastWatchedAtMs(
            previousLastWatchedAtMs = previousLastWatchedAtMs,
            sessionQualified = lastWatchedQualified,
            nowMs = now
        )
        val entry = WatchHistoryEntry(
            animeId = anime.id,
            animeUrl = anime.url,
            animeTitle = anime.title,
            thumbnailUrl = anime.thumbnailUrl,
            sourceId = anime.sourceId,
            sourceName = sourceName,
            episodeId = episode.id,
            episodeUrl = episode.url,
            episodeName = episode.name,
            episodeNumber = episode.episodeNumber,
            dubStatus = episode.dubStatus,
            positionMs = safePos,
            durationMs = safeDur,
            updatedAtMs = now,
            anilistId = resolvedHistoryAniListId,
            lastWatchedAtMs = resolvedLastWatchedAtMs
        )
        val updated = EpisodeCompletionLogic
            .deduplicateWatchHistory(listOf(entry) + _watchHistory.value, ::resolveCanonicalAniListId)
            .take(MAX_HISTORY)
        _watchHistory.value = updated
        persistWatchHistory(updated)

        val existingEp = _episodeProgress.value[episode.id]
        val playerCfg = _playerPrefs.value
        val autoMarkedNow = EpisodeCompletionLogic.shouldAutoMarkWatched(
            positionMs = safePos,
            durationMs = safeDur,
            autoMarkEnabled = playerCfg.autoMarkWatched,
            thresholdPercent = playerCfg.watchedThresholdPercent
        )
        val resolvedWatched = EpisodeCompletionLogic.resolveWatchedState(
            previouslyWatched = existingEp?.isWatched ?: false,
            manualOverride = existingEp?.manualOverride,
            autoMarkedNow = autoMarkedNow
        )
        val resolvedWatchedAt = when {
            resolvedWatched && existingEp?.watchedAtMs != null -> existingEp.watchedAtMs
            resolvedWatched -> now
            else -> null
        }
        val resolvedAniListId = anilistId?.takeIf { it > 0 }
            ?: existingEp?.anilistId
            ?: getCachedAniListId(anime.id)

        val epEntry = EpisodeProgressEntry(
            episodeId = episode.id,
            animeId = anime.id,
            sourceId = anime.sourceId,
            season = episode.season ?: existingEp?.season,
            dubStatus = episode.dubStatus ?: existingEp?.dubStatus,
            positionMs = safePos,
            durationMs = if (safeDur > 0L) safeDur else (existingEp?.durationMs ?: 0L),
            updatedAtMs = now,
            isWatched = resolvedWatched,
            manualOverride = existingEp?.manualOverride,
            watchedAtMs = resolvedWatchedAt,
            anilistId = resolvedAniListId,
            episodeNumber = episode.episodeNumber ?: existingEp?.episodeNumber,
            actualWatchTimeMs = (existingEp?.actualWatchTimeMs ?: 0L) + safeDelta
        )
        val nextEpMap = _episodeProgress.value.toMutableMap()
        nextEpMap[episode.id] = epEntry
        val trimmed = if (nextEpMap.size > MAX_EPISODE_PROGRESS) {
            nextEpMap.entries
                .sortedByDescending { it.value.updatedAtMs }
                .take(MAX_EPISODE_PROGRESS)
                .associate { it.key to it.value }
        } else {
            nextEpMap
        }
        _episodeProgress.value = trimmed
        persistEpisodeProgress(trimmed)

        if (safeDelta > 0L) {
            val dayKey = DataDashboardLogic.formatLocalDayKey(now)
            val nextDaily = DataDashboardLogic.mergeDailyWatchTime(_dailyWatchTime.value, dayKey, safeDelta)
            _dailyWatchTime.value = nextDaily
            persistDailyWatchTime(nextDaily)
        }

        // Only genuine qualified playback activity automatically restores a previously dismissed anime.
        if (lastWatchedQualified && canonicalKey in _dismissedContinueWatching.value) {
            val restored = ContinueWatchingLogic.restore(_dismissedContinueWatching.value, canonicalKey)
            _dismissedContinueWatching.value = restored
            persistDismissedContinueWatching(restored)
        }
    }

    fun dismissFromContinueWatching(entry: WatchHistoryEntry, nowMs: Long = System.currentTimeMillis()) {
        val canonicalKey = ContinueWatchingLogic.canonicalKey(entry)
        val next = ContinueWatchingLogic.dismiss(_dismissedContinueWatching.value, canonicalKey, nowMs)
        _dismissedContinueWatching.value = next
        persistDismissedContinueWatching(next)
    }

    fun restoreToContinueWatching(entry: WatchHistoryEntry) {
        val canonicalKey = ContinueWatchingLogic.canonicalKey(entry)
        val next = ContinueWatchingLogic.restore(_dismissedContinueWatching.value, canonicalKey)
        if (next != _dismissedContinueWatching.value) {
            _dismissedContinueWatching.value = next
            persistDismissedContinueWatching(next)
        }
    }

    fun removeWatchHistoryEntry(entry: WatchHistoryEntry) {
        val updated = ContinueWatchingLogic.removeHistoryEntry(
            history = _watchHistory.value,
            target = entry,
            resolveAniListId = ::resolveCanonicalAniListId
        )
        if (updated.size != _watchHistory.value.size) {
            _watchHistory.value = updated
            persistWatchHistory(updated)
        }
    }

    fun restoreWatchHistoryEntry(entry: WatchHistoryEntry) {
        val updated = ContinueWatchingLogic.restoreHistoryEntry(
            history = _watchHistory.value,
            entry = entry,
            resolveAniListId = ::resolveCanonicalAniListId
        ).take(MAX_HISTORY)
        _watchHistory.value = updated
        persistWatchHistory(updated)
    }

    fun togglePinnedAnime(entry: PinnedAnimeEntry) {
        val next = PinnedAnimeLogic.toggle(_pinnedAnime.value, entry)
        _pinnedAnime.value = next
        persistPinnedAnime(next)
    }

    fun unpinAnime(canonicalKey: String) {
        val next = PinnedAnimeLogic.unpin(_pinnedAnime.value, canonicalKey)
        if (next != _pinnedAnime.value) {
            _pinnedAnime.value = next
            persistPinnedAnime(next)
        }
    }

    /**
     * Explicit manual Mark Watched / Mark Unwatched override.
     * Preserves resume position, duration, and accumulated watch time.
     */
    fun setEpisodeWatchedOverride(
        anime: AnimeSummary,
        episode: AnimeEpisode,
        watched: Boolean,
        anilistId: Int? = null
    ) {
        val now = System.currentTimeMillis()
        val existing = _episodeProgress.value[episode.id]
        val resolvedAniListId = anilistId?.takeIf { it > 0 }
            ?: existing?.anilistId
            ?: getCachedAniListId(anime.id)
        val updated = EpisodeProgressEntry(
            episodeId = episode.id,
            animeId = anime.id,
            sourceId = anime.sourceId,
            season = episode.season ?: existing?.season,
            dubStatus = episode.dubStatus ?: existing?.dubStatus,
            positionMs = existing?.positionMs ?: 0L,
            durationMs = existing?.durationMs ?: 0L,
            updatedAtMs = now,
            isWatched = watched,
            manualOverride = watched,
            watchedAtMs = if (watched) (existing?.watchedAtMs ?: now) else null,
            anilistId = resolvedAniListId,
            episodeNumber = episode.episodeNumber ?: existing?.episodeNumber,
            actualWatchTimeMs = existing?.actualWatchTimeMs ?: 0L
        )
        val nextEpMap = _episodeProgress.value.toMutableMap()
        nextEpMap[episode.id] = updated

        // Synchronize manual override across any existing cached entries sharing the same
        // canonical episode identity (other providers / sub / dub variants).
        if (episode.episodeNumber != null && episode.episodeNumber > 0f) {
            val targetAnimeKey = EpisodeCompletionLogic.canonicalAnimeKey(resolvedAniListId, anime.sourceId, anime.id)
            val targetEpKey = EpisodeCompletionLogic.canonicalEpisodeKey(
                animeKey = targetAnimeKey,
                season = episode.season ?: existing?.season,
                episodeNumber = episode.episodeNumber,
                episodeId = episode.id
            )
            for ((otherId, other) in _episodeProgress.value) {
                if (otherId == episode.id) continue
                val otherAid = other.anilistId ?: getCachedAniListId(other.animeId)
                val otherAnimeKey = EpisodeCompletionLogic.canonicalAnimeKey(otherAid, other.sourceId, other.animeId)
                if (otherAnimeKey != targetAnimeKey) continue
                val otherEpKey = EpisodeCompletionLogic.canonicalEpisodeKey(
                    animeKey = otherAnimeKey,
                    season = other.season,
                    episodeNumber = other.episodeNumber,
                    episodeId = other.episodeId
                )
                if (otherEpKey == targetEpKey) {
                    nextEpMap[otherId] = other.copy(
                        isWatched = watched,
                        manualOverride = watched,
                        watchedAtMs = if (watched) (other.watchedAtMs ?: now) else null,
                        updatedAtMs = now
                    )
                }
            }
        }
        _episodeProgress.value = nextEpMap
        persistEpisodeProgress(nextEpMap)
    }

    /**
     * Derives local-first viewing statistics from persisted episode, history, and library records.
     * Deduplicates sub/dub and alternate-source episodes using canonical AniList + season + episode keys.
     * Never invents historic watch durations for legacy v1.0.0 records.
     */
    fun computeViewingStats(
        knownTotalEpisodesByAnimeKey: Map<String, Int> = emptyMap(),
        airingAnimeKeys: Set<String> = emptySet()
    ): ViewingStats {
        val savedList = _savedAnime.value
        val historyList = _watchHistory.value
        val progressMap = _episodeProgress.value

        val savedByKey = savedList.associateBy {
            EpisodeCompletionLogic.canonicalAnimeKey(it.anilistId, it.sourceId, it.id)
        }
        val historyByKey = historyList.associateBy {
            val aid = getCachedAniListId(it.animeId)
            EpisodeCompletionLogic.canonicalAnimeKey(aid, it.sourceId, it.animeId)
        }

        val watchedKeysGlobal = HashSet<String>()
        val watchedByAnime = HashMap<String, MutableSet<String>>()
        val watchTimeByAnime = HashMap<String, Long>()
        val lastWatchedByAnime = HashMap<String, Long>()
        val lastEpByAnime = HashMap<String, String>()
        var totalWatchTimeMs = 0L
        var lastActivityMs = 0L

        progressMap.values.forEach { ep ->
            val aid = ep.anilistId ?: getCachedAniListId(ep.animeId)
            val animeKey = EpisodeCompletionLogic.canonicalAnimeKey(aid, ep.sourceId, ep.animeId)
            val epKey = EpisodeCompletionLogic.canonicalEpisodeKey(
                animeKey = animeKey,
                season = ep.season,
                episodeNumber = ep.episodeNumber,
                episodeId = ep.episodeId
            )

            if (ep.actualWatchTimeMs > 0L) {
                totalWatchTimeMs += ep.actualWatchTimeMs
                watchTimeByAnime[animeKey] = (watchTimeByAnime[animeKey] ?: 0L) + ep.actualWatchTimeMs
            }

            if (ep.updatedAtMs > lastActivityMs) {
                lastActivityMs = ep.updatedAtMs
            }
            if (ep.updatedAtMs >= (lastWatchedByAnime[animeKey] ?: 0L)) {
                lastWatchedByAnime[animeKey] = ep.updatedAtMs
                lastEpByAnime[animeKey] = ep.episodeId
            }

            if (ep.isCompleted) {
                watchedKeysGlobal += epKey
                watchedByAnime.getOrPut(animeKey) { HashSet() } += epKey
            }
        }

        historyList.forEach { h ->
            if (h.updatedAtMs > lastActivityMs) lastActivityMs = h.updatedAtMs
        }

        val allAnimeKeys = (savedByKey.keys + historyByKey.keys + watchedByAnime.keys + lastWatchedByAnime.keys)
        val perAnime = HashMap<String, AnimeViewingStats>(allAnimeKeys.size)
        var completedCount = 0
        var watchingCount = 0

        for (animeKey in allAnimeKeys) {
            val saved = savedByKey[animeKey]
            val hist = historyByKey[animeKey]
            val uniqueWatched = watchedByAnime[animeKey]?.size ?: 0
            val knownTotal = knownTotalEpisodesByAnimeKey[animeKey]
            val isAiring = animeKey in airingAnimeKeys

            val isCompleted = when {
                saved?.status == LibraryStatus.COMPLETED -> true
                !isAiring && knownTotal != null && knownTotal > 0 && uniqueWatched >= knownTotal -> true
                else -> false
            }
            if (isCompleted) completedCount++
            if (!isCompleted && (saved?.status == LibraryStatus.WATCHING || (hist != null && uniqueWatched > 0))) {
                watchingCount++
            }

            val anilistId = saved?.anilistId ?: animeKey.takeIf { it.startsWith("anilist:") }
                ?.removePrefix("anilist:")?.toIntOrNull()
            perAnime[animeKey] = AnimeViewingStats(
                animeKey = animeKey,
                anilistId = anilistId,
                title = saved?.title ?: hist?.animeTitle ?: "Untitled",
                uniqueEpisodesWatched = uniqueWatched,
                totalWatchTimeMs = watchTimeByAnime[animeKey] ?: 0L,
                lastWatchedAtMs = maxOf(lastWatchedByAnime[animeKey] ?: 0L, hist?.lastWatchedAtMs ?: 0L),
                lastWatchedEpisodeId = lastEpByAnime[animeKey] ?: hist?.episodeId,
                addedAtMs = saved?.addedAtMs,
                watchlistStatus = saved?.status,
                isCompleted = isCompleted
            )
        }

        return ViewingStats(
            uniqueEpisodesWatched = watchedKeysGlobal.size,
            completedAnimeCount = completedCount,
            currentlyWatchingCount = watchingCount,
            totalWatchTimeMs = totalWatchTimeMs,
            lastPlaybackActivityMs = lastActivityMs,
            perAnime = perAnime
        )
    }

    fun removeHistory(animeId: String) {
        val updated = _watchHistory.value.filterNot { it.animeId == animeId }
        _watchHistory.value = updated
        persistWatchHistory(updated)
    }

    fun clearHistory() {
        _watchHistory.value = emptyList()
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    fun addSearchQuery(raw: String) {
        val q = raw.trim()
        if (q.isEmpty()) return
        val updated = (listOf(q) + _searchHistory.value.filterNot { it.equals(q, ignoreCase = true) })
            .take(MAX_SEARCH_HISTORY)
        _searchHistory.value = updated
        persistSearchHistory(updated)
    }

    fun removeSearchQuery(query: String) {
        val updated = _searchHistory.value.filterNot { it.equals(query, ignoreCase = true) }
        _searchHistory.value = updated
        persistSearchHistory(updated)
    }

    fun clearSearchHistory() {
        _searchHistory.value = emptyList()
        prefs.edit().remove(KEY_SEARCH_HISTORY).apply()
    }

    fun updatePlayerPrefs(updated: PlayerPreferences) {
        _playerPrefs.value = updated
        val sa = updated.subtitleAppearance
        val saObj = JSONObject().apply {
            put("bottomPaddingFraction", sa.bottomPaddingFraction.toDouble())
            put("fontScale", sa.fontScale.toDouble())
            put("isBold", sa.isBold)
            put("isItalic", sa.isItalic)
            put("fontFamily", sa.fontFamily.name)
            put("textColorArgb", sa.textColorArgb)
            put("backgroundStyle", sa.backgroundStyle.name)
            put("backgroundOpacity", sa.backgroundOpacity.toDouble())
            put("edgeStyle", sa.edgeStyle.name)
            put("overrideEmbeddedStyles", sa.overrideEmbeddedStyles)
        }
        val obj = JSONObject().apply {
            put("defaultSpeed", updated.defaultSpeed.toDouble())
            put("autoPlayNext", updated.autoPlayNext)
            put("preferredQuality", updated.preferredQuality)
            updated.preferredServerHost?.let { put("preferredServerHost", it) }
            put("subtitleAppearance", saObj)
            put("developerModeEnabled", updated.developerModeEnabled)
            put("autoMarkWatched", updated.autoMarkWatched)
            put("watchedThresholdPercent", EpisodeCompletionLogic.normalizeThresholdPercent(updated.watchedThresholdPercent))
            put("preferredAnimeVersion", updated.preferredAnimeVersion.name)
            put("preferredStreamingSourceId", updated.preferredStreamingSourceId.ifBlank {
                com.jeiziproductions.yipyip.otaku.core.matching.SourcePriorityLogic.AUTO_SOURCE_ID
            })
            put("preferredSubtitleLanguage", updated.preferredSubtitleLanguage.ifBlank {
                com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.DEFAULT_SUBTITLE_LANGUAGE
            })
            put("volumeBoostEnabled", updated.volumeBoostEnabled)
            put("skipButtonPosition", updated.skipButtonPosition.name)
            put("upNextPosition", updated.upNextPosition.name)
            put("swapSideButtons", updated.swapSideButtons)
        }
        prefs.edit().putString(KEY_PLAYER_PREFS, obj.toString()).apply()
    }

    fun updateSubtitleAppearance(appearance: SubtitleAppearancePrefs) {
        val clamped = appearance.copy(
            bottomPaddingFraction = appearance.bottomPaddingFraction.coerceIn(0.05f, 0.35f),
            fontScale = appearance.fontScale.coerceIn(0.65f, 1.65f),
            backgroundOpacity = appearance.backgroundOpacity.coerceIn(0.1f, 0.95f)
        )
        updatePlayerPrefs(_playerPrefs.value.copy(subtitleAppearance = clamped))
    }

    private fun loadSavedAnime(): List<SavedAnimeEntry> {
        val raw = prefs.getString(KEY_SAVED, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val url = o.optString("url")
                    val sourceId = o.optString("sourceId")
                    if (id.isBlank() || url.isBlank() || sourceId.isBlank()) continue
                    add(
                        SavedAnimeEntry(
                            id = id,
                            url = url,
                            title = o.optString("title").ifBlank { "Untitled" },
                            thumbnailUrl = o.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                            sourceId = sourceId,
                            sourceName = o.optString("sourceName").ifBlank { sourceId },
                            mediaType = o.optString("mediaType").takeIf { it.isNotBlank() },
                            addedAtMs = o.optLong("addedAtMs", 0L),
                            status = if (o.has("status") && o.isNull("status")) {
                                null
                            } else {
                                LibraryStatus.fromNameOrDefault(o.optString("status").takeIf { it.isNotBlank() && it != "null" })
                            },
                            statusMode = WatchlistStatusMode.fromNameOrDefault(
                                if (o.has("statusMode")) o.optString("statusMode") else null
                            ),
                            isFavorite = o.optBoolean("isFavorite", false),
                            anilistId = if (o.has("anilistId") && !o.isNull("anilistId")) o.optInt("anilistId") else null
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistSavedAnime(list: List<SavedAnimeEntry>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("url", e.url)
                    put("title", e.title)
                    e.thumbnailUrl?.let { put("thumbnailUrl", it) }
                    put("sourceId", e.sourceId)
                    put("sourceName", e.sourceName)
                    e.mediaType?.let { put("mediaType", it) }
                    put("addedAtMs", e.addedAtMs)
                    if (e.status != null) put("status", e.status.name) else put("status", JSONObject.NULL)
                    put("statusMode", e.statusMode.name)
                    put("isFavorite", e.isFavorite)
                    e.anilistId?.let { put("anilistId", it) }
                }
            )
        }
        prefs.edit().putString(KEY_SAVED, arr.toString()).apply()
    }

    private fun loadWatchHistory(): List<WatchHistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val animeId = o.optString("animeId")
                    val episodeId = o.optString("episodeId")
                    val sourceId = o.optString("sourceId")
                    if (animeId.isBlank() || episodeId.isBlank() || sourceId.isBlank()) continue
                    val legacyUpdatedAtMs = o.optLong("updatedAtMs", 0L)
                    val persistedLastWatched = if (o.has("lastWatchedAtMs") && !o.isNull("lastWatchedAtMs")) {
                        o.optLong("lastWatchedAtMs", 0L)
                    } else {
                        0L
                    }
                    add(
                        WatchHistoryEntry(
                            animeId = animeId,
                            animeUrl = o.optString("animeUrl"),
                            animeTitle = o.optString("animeTitle").ifBlank { "Untitled" },
                            thumbnailUrl = o.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                            sourceId = sourceId,
                            sourceName = o.optString("sourceName").ifBlank { sourceId },
                            episodeId = episodeId,
                            episodeUrl = o.optString("episodeUrl"),
                            episodeName = o.optString("episodeName").ifBlank { "Episode" },
                            episodeNumber = if (o.has("episodeNumber") && !o.isNull("episodeNumber")) {
                                o.optDouble("episodeNumber").toFloat()
                            } else null,
                            dubStatus = o.optString("dubStatus").takeIf { it.isNotBlank() },
                            positionMs = o.optLong("positionMs", 0L),
                            durationMs = o.optLong("durationMs", 0L),
                            updatedAtMs = legacyUpdatedAtMs,
                            anilistId = if (o.has("anilistId") && !o.isNull("anilistId")) o.optInt("anilistId").takeIf { it > 0 } else null,
                            lastWatchedAtMs = if (persistedLastWatched > 0L) persistedLastWatched else legacyUpdatedAtMs
                        )
                    )
                }
            }.sortedWith(ContinueWatchingLogic.recencyComparator)
        }.getOrDefault(emptyList()).also { loaded ->
            if (!prefs.getBoolean(KEY_LAST_WATCHED_MIGRATION_DONE, false)) {
                if (loaded.isNotEmpty()) {
                    persistWatchHistory(loaded)
                }
                prefs.edit().putBoolean(KEY_LAST_WATCHED_MIGRATION_DONE, true).apply()
            }
        }
    }

    private fun persistWatchHistory(list: List<WatchHistoryEntry>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("animeId", e.animeId)
                    put("animeUrl", e.animeUrl)
                    put("animeTitle", e.animeTitle)
                    e.thumbnailUrl?.let { put("thumbnailUrl", it) }
                    put("sourceId", e.sourceId)
                    put("sourceName", e.sourceName)
                    put("episodeId", e.episodeId)
                    put("episodeUrl", e.episodeUrl)
                    put("episodeName", e.episodeName)
                    e.episodeNumber?.let { put("episodeNumber", it.toDouble()) }
                    e.dubStatus?.let { put("dubStatus", it) }
                    put("positionMs", e.positionMs)
                    put("durationMs", e.durationMs)
                    put("updatedAtMs", e.updatedAtMs)
                    put("lastWatchedAtMs", e.lastWatchedAtMs)
                    e.anilistId?.takeIf { it > 0 }?.let { put("anilistId", it) }
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    private fun loadEpisodeProgress(): Map<String, EpisodeProgressEntry> {
        val raw = prefs.getString(KEY_EPISODE_PROGRESS, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, EpisodeProgressEntry>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = root.optJSONObject(id) ?: continue
                val animeId = o.optString("animeId")
                val sourceId = o.optString("sourceId")
                if (animeId.isBlank() || sourceId.isBlank()) continue
                val posMs = o.optLong("positionMs", 0L)
                val durMs = o.optLong("durationMs", 0L)
                val legacyCompleted = durMs > 0L && (posMs.toDouble() / durMs.toDouble()) >= 0.90
                val isWatched = if (o.has("isWatched")) o.optBoolean("isWatched", false) else legacyCompleted
                val manualOverride = if (o.has("manualOverride") && !o.isNull("manualOverride")) {
                    o.optBoolean("manualOverride")
                } else {
                    null
                }
                result[id] = EpisodeProgressEntry(
                    episodeId = id,
                    animeId = animeId,
                    sourceId = sourceId,
                    season = if (o.has("season") && !o.isNull("season")) o.optInt("season") else null,
                    dubStatus = o.optString("dubStatus").takeIf { it.isNotBlank() },
                    positionMs = posMs,
                    durationMs = durMs,
                    updatedAtMs = o.optLong("updatedAtMs", 0L),
                    isWatched = isWatched,
                    manualOverride = manualOverride,
                    watchedAtMs = if (o.has("watchedAtMs") && !o.isNull("watchedAtMs")) o.optLong("watchedAtMs") else null,
                    anilistId = if (o.has("anilistId") && !o.isNull("anilistId")) o.optInt("anilistId") else null,
                    episodeNumber = if (o.has("episodeNumber") && !o.isNull("episodeNumber")) {
                        o.optDouble("episodeNumber").toFloat()
                    } else null,
                    actualWatchTimeMs = o.optLong("actualWatchTimeMs", 0L).coerceAtLeast(0L)
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun persistEpisodeProgress(map: Map<String, EpisodeProgressEntry>) {
        val root = JSONObject()
        map.forEach { (id, e) ->
            root.put(
                id,
                JSONObject().apply {
                    put("animeId", e.animeId)
                    put("sourceId", e.sourceId)
                    e.season?.let { put("season", it) }
                    e.dubStatus?.let { put("dubStatus", it) }
                    put("positionMs", e.positionMs)
                    put("durationMs", e.durationMs)
                    put("updatedAtMs", e.updatedAtMs)
                    put("isWatched", e.isWatched)
                    if (e.manualOverride != null) put("manualOverride", e.manualOverride) else put("manualOverride", JSONObject.NULL)
                    e.watchedAtMs?.let { put("watchedAtMs", it) }
                    e.anilistId?.let { put("anilistId", it) }
                    e.episodeNumber?.let { put("episodeNumber", it.toDouble()) }
                    put("actualWatchTimeMs", e.actualWatchTimeMs)
                }
            )
        }
        prefs.edit().putString(KEY_EPISODE_PROGRESS, root.toString()).apply()
    }

    private fun loadDailyWatchTime(): Map<String, Long> {
        val raw = prefs.getString(KEY_DAILY_WATCH_TIME, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = LinkedHashMap<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optLong(k, 0L)
                if (k.isNotBlank() && v > 0L) map[k] = v
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun persistDailyWatchTime(map: Map<String, Long>) {
        val obj = JSONObject()
        map.forEach { (dayKey, ms) ->
            if (ms > 0L) obj.put(dayKey, ms)
        }
        prefs.edit().putString(KEY_DAILY_WATCH_TIME, obj.toString()).apply()
    }

    private fun loadDismissedContinueWatching(): Map<String, Long> {
        val raw = prefs.getString(KEY_DISMISSED_CONTINUE_WATCHING, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val map = LinkedHashMap<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optLong(k, 0L)
                if (k.isNotBlank() && v > 0L) map[k] = v
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun persistDismissedContinueWatching(map: Map<String, Long>) {
        val obj = JSONObject()
        map.forEach { (key, ms) ->
            if (key.isNotBlank() && ms > 0L) obj.put(key, ms)
        }
        prefs.edit().putString(KEY_DISMISSED_CONTINUE_WATCHING, obj.toString()).apply()
    }

    private fun loadPinnedAnime(): List<PinnedAnimeEntry> {
        val raw = prefs.getString(KEY_PINNED_ANIME, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = ArrayList<PinnedAnimeEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("canonicalKey").takeIf { it.isNotBlank() } ?: continue
                val animeId = o.optString("animeId").takeIf { it.isNotBlank() } ?: continue
                list += PinnedAnimeEntry(
                    canonicalKey = key,
                    anilistId = if (o.has("anilistId") && !o.isNull("anilistId")) o.optInt("anilistId").takeIf { it > 0 } else null,
                    animeId = animeId,
                    animeUrl = o.optString("animeUrl"),
                    title = o.optString("title").ifBlank { "Untitled" },
                    thumbnailUrl = o.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                    sourceId = o.optString("sourceId"),
                    sourceName = o.optString("sourceName"),
                    pinnedAtMs = o.optLong("pinnedAtMs", 0L)
                )
            }
            PinnedAnimeLogic.deduplicate(list)
        }.getOrDefault(emptyList())
    }

    private fun persistPinnedAnime(list: List<PinnedAnimeEntry>) {
        val arr = JSONArray()
        PinnedAnimeLogic.deduplicate(list).forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("canonicalKey", e.canonicalKey)
                    e.anilistId?.takeIf { it > 0 }?.let { put("anilistId", it) }
                    put("animeId", e.animeId)
                    put("animeUrl", e.animeUrl)
                    put("title", e.title)
                    e.thumbnailUrl?.let { put("thumbnailUrl", it) }
                    put("sourceId", e.sourceId)
                    put("sourceName", e.sourceName)
                    put("pinnedAtMs", e.pinnedAtMs)
                }
            )
        }
        prefs.edit().putString(KEY_PINNED_ANIME, arr.toString()).apply()
    }

    private fun loadSearchHistory(): List<String> {
        val raw = prefs.getString(KEY_SEARCH_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistSearchHistory(list: List<String>) {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs.edit().putString(KEY_SEARCH_HISTORY, arr.toString()).apply()
    }

    private fun loadPlayerPrefs(): PlayerPreferences {
        val raw = prefs.getString(KEY_PLAYER_PREFS, null) ?: return PlayerPreferences()
        return runCatching {
            val o = JSONObject(raw)
            val saObj = o.optJSONObject("subtitleAppearance")
            val sa = if (saObj != null) {
                SubtitleAppearancePrefs(
                    bottomPaddingFraction = saObj.optDouble("bottomPaddingFraction", 0.14).toFloat().coerceIn(0.05f, 0.35f),
                    fontScale = saObj.optDouble("fontScale", 1.0).toFloat().coerceIn(0.65f, 1.65f),
                    isBold = saObj.optBoolean("isBold", false),
                    isItalic = saObj.optBoolean("isItalic", false),
                    fontFamily = SubtitleFontFamily.fromNameOrDefault(saObj.optString("fontFamily")),
                    textColorArgb = saObj.optInt("textColorArgb", 0xFFFFFFFF.toInt()),
                    backgroundStyle = SubtitleBackgroundStyle.fromNameOrDefault(saObj.optString("backgroundStyle")),
                    backgroundOpacity = saObj.optDouble("backgroundOpacity", 0.55).toFloat().coerceIn(0.1f, 0.95f),
                    edgeStyle = SubtitleEdgeStyle.fromNameOrDefault(saObj.optString("edgeStyle")),
                    overrideEmbeddedStyles = saObj.optBoolean("overrideEmbeddedStyles", true)
                )
            } else {
                SubtitleAppearancePrefs()
            }
            PlayerPreferences(
                defaultSpeed = o.optDouble("defaultSpeed", 1.0).toFloat().coerceIn(0.5f, 2.5f),
                autoPlayNext = o.optBoolean("autoPlayNext", true),
                preferredQuality = o.optString("preferredQuality", "Auto").ifBlank { "Auto" },
                preferredServerHost = o.optString("preferredServerHost").takeIf { it.isNotBlank() },
                subtitleAppearance = sa,
                developerModeEnabled = o.optBoolean("developerModeEnabled", false),
                autoMarkWatched = o.optBoolean("autoMarkWatched", true),
                watchedThresholdPercent = EpisodeCompletionLogic.normalizeThresholdPercent(
                    o.optInt("watchedThresholdPercent", EpisodeCompletionLogic.DEFAULT_THRESHOLD_PERCENT)
                ),
                preferredAnimeVersion = PreferredAnimeVersion.fromNameOrDefault(
                    if (o.has("preferredAnimeVersion")) o.optString("preferredAnimeVersion") else null
                ),
                preferredStreamingSourceId = o.optString(
                    "preferredStreamingSourceId",
                    com.jeiziproductions.yipyip.otaku.core.matching.SourcePriorityLogic.AUTO_SOURCE_ID
                ).ifBlank {
                    com.jeiziproductions.yipyip.otaku.core.matching.SourcePriorityLogic.AUTO_SOURCE_ID
                },
                preferredSubtitleLanguage = o.optString(
                    "preferredSubtitleLanguage",
                    com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.DEFAULT_SUBTITLE_LANGUAGE
                ).ifBlank {
                    com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.DEFAULT_SUBTITLE_LANGUAGE
                },
                volumeBoostEnabled = o.optBoolean("volumeBoostEnabled", true),
                skipButtonPosition = com.jeiziproductions.yipyip.otaku.core.player.PlayerOverlayCorner.fromNameOrDefault(
                    if (o.has("skipButtonPosition")) o.optString("skipButtonPosition") else null
                ),
                upNextPosition = com.jeiziproductions.yipyip.otaku.core.player.PlayerOverlayCorner.fromNameOrDefault(
                    if (o.has("upNextPosition")) o.optString("upNextPosition") else null
                ),
                swapSideButtons = o.optBoolean("swapSideButtons", false)
            )
        }.getOrDefault(PlayerPreferences())
    }

    private fun loadAnimePlaybackPrefs(): Map<String, AnimePlaybackPreferences> {
        val raw = prefs.getString(KEY_ANIME_PREFS, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, AnimePlaybackPreferences>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = root.optJSONObject(id) ?: continue
                result[id] = AnimePlaybackPreferences(
                    preferredQuality = o.optString("preferredQuality").takeIf { it.isNotBlank() },
                    preferredFormat = o.optString("preferredFormat").takeIf { it.isNotBlank() },
                    preferredServerHost = o.optString("preferredServerHost").takeIf { it.isNotBlank() },
                    preferredSubtitleLang = o.optString("preferredSubtitleLang").takeIf { it.isNotBlank() },
                    subtitlesEnabled = if (o.has("subtitlesEnabled")) o.optBoolean("subtitlesEnabled") else null
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun persistAnimePlaybackPrefs(map: Map<String, AnimePlaybackPreferences>) {
        val root = JSONObject()
        map.forEach { (id, p) ->
            root.put(
                id,
                JSONObject().apply {
                    p.preferredQuality?.let { put("preferredQuality", it) }
                    p.preferredFormat?.let { put("preferredFormat", it) }
                    p.preferredServerHost?.let { put("preferredServerHost", it) }
                    p.preferredSubtitleLang?.let { put("preferredSubtitleLang", it) }
                    p.subtitlesEnabled?.let { put("subtitlesEnabled", it) }
                }
            )
        }
        prefs.edit().putString(KEY_ANIME_PREFS, root.toString()).apply()
    }

    // Per-episode + subtitle-language timing offsets in ms ("$episodeId|$lang" -> offsetMs)
    private val _subtitleOffsets = MutableStateFlow(loadSubtitleOffsets())
    val subtitleOffsets: StateFlow<Map<String, Long>> = _subtitleOffsets.asStateFlow()

    fun getSubtitleOffsetMs(episodeId: String, language: String): Long {
        val key = "${episodeId}|${language.trim().lowercase()}"
        return _subtitleOffsets.value[key] ?: 0L
    }

    fun setSubtitleOffsetMs(episodeId: String, language: String, offsetMs: Long) {
        if (episodeId.isBlank() || language.isBlank()) return
        val key = "${episodeId}|${language.trim().lowercase()}"
        val next = if (offsetMs == 0L) {
            _subtitleOffsets.value - key
        } else {
            _subtitleOffsets.value + (key to offsetMs.coerceIn(-10_000L, 10_000L))
        }
        _subtitleOffsets.value = next
        persistSubtitleOffsets(next)
    }

    private fun loadSubtitleOffsets(): Map<String, Long> {
        val raw = prefs.getString(KEY_SUB_OFFSETS, null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val map = LinkedHashMap<String, Long>()
            val keys = o.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = o.optLong(k, 0L)
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun persistSubtitleOffsets(map: Map<String, Long>) {
        val o = JSONObject()
        map.forEach { (k, v) -> if (v != 0L) o.put(k, v) }
        prefs.edit().putString(KEY_SUB_OFFSETS, o.toString()).apply()
    }

    private fun loadAniListMappings(): Map<String, Int> {
        val raw = prefs.getString(KEY_ANILIST_MAP, null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val map = LinkedHashMap<String, Int>()
            val keys = o.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = o.optInt(k, 0)
                if (k.isNotBlank() && v > 0) map[k] = v
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun persistAniListMappings(map: Map<String, Int>) {
        val o = JSONObject()
        map.forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString(KEY_ANILIST_MAP, o.toString()).apply()
    }

    private fun loadAniListProviderLinks(): Map<Int, ProviderSourceLink> {
        val raw = prefs.getString(KEY_ANILIST_LINKS, null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val map = LinkedHashMap<Int, ProviderSourceLink>()
            val keys = o.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val id = k.toIntOrNull() ?: continue
                val item = o.optJSONObject(k) ?: continue
                val animeId = item.optString("providerAnimeId").ifBlank { item.optString("id") }
                val url = item.optString("providerUrl").ifBlank { item.optString("url") }
                val sourceId = item.optString("sourceId")
                if (animeId.isBlank() || url.isBlank() || sourceId.isBlank()) continue
                val methodRaw = item.optString("matchMethod")
                val method = if (methodRaw.equals("AUTO", ignoreCase = true)) MatchMethod.AUTO else MatchMethod.MANUAL
                map[id] = ProviderSourceLink(
                    anilistId = id,
                    sourceId = sourceId,
                    sourceName = item.optString("sourceName").ifBlank { sourceId.substringAfterLast(':') },
                    providerAnimeId = animeId,
                    providerUrl = url,
                    displayTitle = item.optString("displayTitle").ifBlank { item.optString("title").ifBlank { "Untitled" } },
                    thumbnailUrl = item.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                    mediaType = item.optString("mediaType").takeIf { it.isNotBlank() },
                    matchMethod = method,
                    confidence = if (item.has("confidence") && !item.isNull("confidence")) item.optInt("confidence") else null,
                    verifiedAtMs = item.optLong("verifiedAtMs", 0L)
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun persistAniListProviderLinks(map: Map<Int, ProviderSourceLink>) {
        val root = JSONObject()
        map.forEach { (anilistId, link) ->
            root.put(
                anilistId.toString(),
                JSONObject().apply {
                    put("anilistId", link.anilistId)
                    put("sourceId", link.sourceId)
                    put("sourceName", link.sourceName)
                    put("providerAnimeId", link.providerAnimeId)
                    put("providerUrl", link.providerUrl)
                    put("displayTitle", link.displayTitle)
                    link.thumbnailUrl?.let { put("thumbnailUrl", it) }
                    link.mediaType?.let { put("mediaType", it) }
                    put("matchMethod", link.matchMethod.name)
                    link.confidence?.let { put("confidence", it) }
                    put("verifiedAtMs", link.verifiedAtMs)
                }
            )
        }
        prefs.edit().putString(KEY_ANILIST_LINKS, root.toString()).apply()
    }

    private fun addAutoOptOutKey(key: String) {
        if (key.isBlank()) return
        val next = _autoOptOutKeys.value + key
        _autoOptOutKeys.value = next
        persistAutoOptOutKeys(next)
    }

    private fun removeAutoOptOutKey(key: String) {
        if (key.isBlank() || key !in _autoOptOutKeys.value) return
        val next = _autoOptOutKeys.value - key
        _autoOptOutKeys.value = next
        persistAutoOptOutKeys(next)
    }

    private fun loadAutoOptOutKeys(): Set<String> {
        val raw = prefs.getString(KEY_AUTO_OPT_OUT_KEYS, null) ?: return emptySet()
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

    private fun persistAutoOptOutKeys(keys: Set<String>) {
        val arr = JSONArray()
        keys.forEach { arr.put(it) }
        prefs.edit().putString(KEY_AUTO_OPT_OUT_KEYS, arr.toString()).apply()
    }

    private fun loadLastWorkingServers(): Map<String, com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerRecord> {
        val raw = prefs.getString(KEY_LAST_WORKING_SERVERS, null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = LinkedHashMap<String, com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerRecord>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val o = root.optJSONObject(k) ?: continue
                val animeKey = o.optString("canonicalAnimeKey")
                val sourceId = o.optString("sourceId")
                if (animeKey.isBlank() || sourceId.isBlank()) continue
                result[k] = com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerRecord(
                    canonicalAnimeKey = animeKey,
                    sourceId = sourceId,
                    dubVariant = o.optString("dubVariant"),
                    serverName = o.optString("serverName").takeIf { it.isNotBlank() },
                    serverHost = o.optString("serverHost").takeIf { it.isNotBlank() },
                    preferredQuality = o.optString("preferredQuality").takeIf { it.isNotBlank() },
                    preferredFormat = o.optString("preferredFormat").takeIf { it.isNotBlank() },
                    updatedAtMs = o.optLong("updatedAtMs", 0L)
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun persistLastWorkingServers(
        map: Map<String, com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerRecord>
    ) {
        val root = JSONObject()
        map.forEach { (k, r) ->
            root.put(
                k,
                JSONObject().apply {
                    put("canonicalAnimeKey", r.canonicalAnimeKey)
                    put("sourceId", r.sourceId)
                    put("dubVariant", r.dubVariant)
                    r.serverName?.let { put("serverName", it) }
                    r.serverHost?.let { put("serverHost", it) }
                    r.preferredQuality?.let { put("preferredQuality", it) }
                    r.preferredFormat?.let { put("preferredFormat", it) }
                    put("updatedAtMs", r.updatedAtMs)
                }
            )
        }
        prefs.edit().putString(KEY_LAST_WORKING_SERVERS, root.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "yipyip_otaku_library_prefs"
        private const val KEY_SAVED = "saved_anime"
        private const val KEY_HISTORY = "watch_history"
        private const val KEY_LAST_WATCHED_MIGRATION_DONE = "watch_history_last_watched_migrated_v1"
        private const val KEY_EPISODE_PROGRESS = "episode_progress"
        private const val KEY_DAILY_WATCH_TIME = "daily_watch_time_ms"
        private const val KEY_DISMISSED_CONTINUE_WATCHING = "dismissed_continue_watching_ms"
        private const val KEY_PINNED_ANIME = "pinned_anime"
        private const val KEY_SEARCH_HISTORY = "search_history"
        private const val KEY_PLAYER_PREFS = "player_prefs"
        private const val KEY_ANIME_PREFS = "anime_playback_prefs"
        private const val KEY_LAST_WORKING_SERVERS = "last_working_playback_servers"
        private const val KEY_ANILIST_MAP = "anilist_mappings"
        private const val KEY_ANILIST_LINKS = "anilist_provider_links"
        private const val KEY_SUB_OFFSETS = "subtitle_offsets"
        private const val KEY_HOME_SECTION_ORDER = "home_section_order"
        private const val KEY_HOME_ORDER_VERSION = "home_order_version"
        private const val CURRENT_HOME_ORDER_VERSION = 3
        private const val KEY_HOME_GENRE = "home_selected_genre"
        private const val KEY_HOME_CALENDAR_OPTION = "home_calendar_option"
        private const val KEY_HIDDEN_HOME_SECTIONS = "hidden_home_sections"
        private const val KEY_AUTO_OPT_OUT_KEYS = "auto_status_opt_out_keys"
        private const val MAX_HISTORY = 100
        private const val MAX_EPISODE_PROGRESS = 500
        private const val MAX_SEARCH_HISTORY = 12
        private const val MAX_LAST_WORKING_SERVERS = 200
    }
}
