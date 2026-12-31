package com.jeiziproductions.yipyip.otaku.ui.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jeiziproductions.yipyip.otaku.core.anilist.ANILIST_GENRES
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListAiringEntry
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListCatalogCategory
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListClient
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListResult
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListSearchFilters
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListTag
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamEngineStatus
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginEntry
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamRepo
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamRepositoryManager
import com.jeiziproductions.yipyip.otaku.core.cloudstream.ExtensionRestoreState
import com.jeiziproductions.yipyip.otaku.core.error.SourceError
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorCategory
import com.jeiziproductions.yipyip.otaku.core.error.SourceResult
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionId
import com.jeiziproductions.yipyip.otaku.core.library.AnimePlaybackPreferences
import com.jeiziproductions.yipyip.otaku.core.library.AutoStatusLogic
import com.jeiziproductions.yipyip.otaku.core.library.ContinueWatchingLogic
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollection
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollectionItem
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollectionLogic
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollectionStore
import com.jeiziproductions.yipyip.otaku.core.library.PinnedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.EpisodeCompletionLogic
import com.jeiziproductions.yipyip.otaku.core.library.EpisodeProgressEntry
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.MatchMethod
import com.jeiziproductions.yipyip.otaku.core.library.OtakuLibraryStore
import com.jeiziproductions.yipyip.otaku.core.library.PlayerPreferences
import com.jeiziproductions.yipyip.otaku.core.library.ProviderSourceLink
import com.jeiziproductions.yipyip.otaku.core.library.SavedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleAppearancePrefs
import com.jeiziproductions.yipyip.otaku.core.library.ViewingStats
import com.jeiziproductions.yipyip.otaku.core.library.WatchHistoryEntry
import com.jeiziproductions.yipyip.otaku.core.recommendations.BecauseYouWatchedGroup
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationEngine
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationFeed
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationItem
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationPreferences
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationSnapshot
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationStore
import com.jeiziproductions.yipyip.otaku.core.reminders.ReminderPreferences
import com.jeiziproductions.yipyip.otaku.core.reminders.WatchlistReminderLogic
import com.jeiziproductions.yipyip.otaku.core.reminders.WatchlistReminderSnapshot
import com.jeiziproductions.yipyip.otaku.core.reminders.WatchlistReminderStore
import com.jeiziproductions.yipyip.otaku.core.matching.AutoMatchOutcome
import com.jeiziproductions.yipyip.otaku.core.matching.SourceMatcher
import com.jeiziproductions.yipyip.otaku.core.model.AnimeDetails
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRegistry
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRouter
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTab
import com.jeiziproductions.yipyip.otaku.ui.screens.LibraryCategory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

sealed interface OtakuOverlay {
    data object AnimeDetailsRoute : OtakuOverlay
    data object PlayerRoute : OtakuOverlay
    data object DiagnosticsRoute : OtakuOverlay
    data object BrowseResultsRoute : OtakuOverlay
    data object DiscoverySeeAllRoute : OtakuOverlay
    data object GenresRoute : OtakuOverlay
    data object AiringCalendarRoute : OtakuOverlay
    data object LibraryCategoryRoute : OtakuOverlay
    data object CollectionDetailsRoute : OtakuOverlay
    data object DownloadsRoute : OtakuOverlay
    data class AnimeDownloadDetailsRoute(val canonicalAnimeKey: String) : OtakuOverlay
    data object ExtensionsRoute : OtakuOverlay
    data object SettingsRoute : OtakuOverlay
    data object SubtitleSettingsRoute : OtakuOverlay
    data object AboutRoute : OtakuOverlay
    data object HelpCenterRoute : OtakuOverlay
    data object DataRoute : OtakuOverlay
    data object RecommendationsRoute : OtakuOverlay
    data object WatchlistRemindersRoute : OtakuOverlay
    data class HelpRoute(val topic: com.jeiziproductions.yipyip.otaku.ui.screens.HelpTopic) : OtakuOverlay
}

data class AniListFeedState(
    val items: List<AniListMedia> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val page: Int = 1,
    val hasNextPage: Boolean = false
)

data class ProviderSearchGroup(
    val source: SourceDescriptor,
    val items: List<AnimeSummary> = emptyList(),
    val hasNextPage: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null
)

data class OtakuAppState(
    val selectedTab: OtakuTab = OtakuTab.HOME,
    val overlayStack: List<OtakuOverlay> = emptyList(),

    // Sources & CloudStream repository layer
    val animeSources: List<SourceDescriptor> = emptyList(),
    val selectedSource: SourceDescriptor? = null,
    val repositories: List<CloudStreamRepo> = emptyList(),
    val plugins: List<CloudStreamPluginEntry> = emptyList(),
    val engineStatus: CloudStreamEngineStatus = CloudStreamEngineStatus(),
    val isExtensionsBusy: Boolean = false,
    val isRestoringExtensions: Boolean = false,
    val extensionRestoreState: ExtensionRestoreState = ExtensionRestoreState.IDLE,
    val repoUrlInput: String = "",

    // Search
    val searchQuery: String = "",
    val searchAllSources: Boolean = true,
    val searchResults: List<AnimeSummary> = emptyList(),
    val searchPage: Int = 1,
    val hasNextSearchPage: Boolean = false,
    val isSearching: Boolean = false,
    val isLoadingMoreSearch: Boolean = false,
    val searchError: String? = null,
    val searchAttempted: Boolean = false,
    val searchHistory: List<String> = emptyList(),
    val quickSuggestions: List<AnimeSummary> = emptyList(),
    val aniListSuggestions: List<AniListMedia> = emptyList(),
    val isLoadingSuggestions: Boolean = false,
    val multiSourceResults: List<ProviderSearchGroup> = emptyList(),
    val isMultiSearching: Boolean = false,

    // Advanced AniList catalog search & filters (independent from CloudStream source search)
    val searchFilters: AniListSearchFilters = AniListSearchFilters(),
    val catalogResults: List<AniListMedia> = emptyList(),
    val catalogPage: Int = 1,
    val catalogHasNextPage: Boolean = false,
    val isLoadingCatalog: Boolean = false,
    val isLoadingMoreCatalog: Boolean = false,
    val catalogError: String? = null,
    val availableGenres: List<String> = ANILIST_GENRES,
    val availableTags: List<AniListTag> = emptyList(),
    val isLoadingFilterMetadata: Boolean = false,

    // Separate presentation state for Search Shuffle / Surprise Me
    val isShuffleMode: Boolean = false,
    val shuffleResults: List<AniListMedia> = emptyList(),
    val isLoadingShuffle: Boolean = false,
    val shuffleError: String? = null,

    // AniList Discovery Home feeds
    val trendingFeed: AniListFeedState = AniListFeedState(),
    val popularFeed: AniListFeedState = AniListFeedState(),
    val topRatedFeed: AniListFeedState = AniListFeedState(),
    val seasonalFeed: AniListFeedState = AniListFeedState(),
    val recentlyAiredFeed: AniListFeedState = AniListFeedState(),
    val seasonalLabel: String = "",
    val airingSchedule: List<AniListAiringEntry> = emptyList(),
    val isLoadingAiring: Boolean = false,
    val airingError: String? = null,
    val recentlyAiredSchedule: List<AniListAiringEntry> = emptyList(),
    val isLoadingRecentlyAired: Boolean = false,
    val recentlyAiredError: String? = null,
    val homeSelectedGenre: String = ANILIST_GENRES.first(),
    val homeGenreFeed: AniListFeedState = AniListFeedState(),
    val homeCalendarOptionKey: String = com.jeiziproductions.yipyip.otaku.core.home.Discovery2Logic.CALENDAR_TODAY_KEY,
    val initialCalendarDayKey: String? = null,
    val isRefreshingDiscovery: Boolean = false,
    val lastDiscoveryUpdatedMs: Long = 0L,

    // Discovery See All grid
    val seeAllCategory: AniListCatalogCategory = AniListCatalogCategory.TRENDING,
    val seeAllFeed: AniListFeedState = AniListFeedState(),
    val isLoadingMoreSeeAll: Boolean = false,

    // Genres browse screen
    val selectedGenre: String = ANILIST_GENRES.first(),
    val selectedGenres: Set<String> = setOf(ANILIST_GENRES.first()),
    val isMultiGenreMode: Boolean = false,
    val genreFeed: AniListFeedState = AniListFeedState(),
    val isLoadingMoreGenre: Boolean = false,

    // AniList enrichment & Find Sources (for AniList-only items)
    val currentAniListMedia: AniListMedia? = null,
    val isEnrichingDetails: Boolean = false,
    val showCorrectMatchSheet: Boolean = false,
    val correctMatchQuery: String = "",
    val correctMatchResults: List<AniListMedia> = emptyList(),
    val isSearchingCorrectMatch: Boolean = false,
    val showFindSourcesSheet: Boolean = false,
    val findSourceQuery: String = "",
    val findSourceGroups: List<ProviderSearchGroup> = emptyList(),
    val isFindingSources: Boolean = false,
    val isAutoMatchingSource: Boolean = false,
    val currentSourceLink: ProviderSourceLink? = null,
    val isLinkedSourceUnavailable: Boolean = false,

    // Browse / View All results grid (uses searchAnime, never getMainPage)
    val browseSource: SourceDescriptor? = null,
    val browseQuery: String = "",
    val browseResults: List<AnimeSummary> = emptyList(),
    val browsePage: Int = 1,
    val browseHasNextPage: Boolean = false,
    val isLoadingBrowse: Boolean = false,
    val isLoadingMoreBrowse: Boolean = false,
    val browseError: String? = null,

    // Details & Episodes
    val currentAnime: AnimeSummary? = null,
    val currentSourceName: String = "",
    val animeDetails: AnimeDetails? = null,
    val episodes: List<AnimeEpisode> = emptyList(),
    val isLoadingDetails: Boolean = false,
    val isLoadingEpisodes: Boolean = false,
    val detailsError: String? = null,
    val detailsErrorInfo: SourceError? = null,
    val episodesError: String? = null,
    val episodesErrorInfo: SourceError? = null,

    // In-details source switcher (Dantotsu-inspired)
    val showSourceSwitcher: Boolean = false,
    val switchTargetSource: SourceDescriptor? = null,
    val switchSearchResults: List<AnimeSummary> = emptyList(),
    val isSearchingAlternateSource: Boolean = false,
    val switchSourceError: String? = null,

    // Stream resolution & Player
    val resolvingEpisode: AnimeEpisode? = null,
    val resolvedStreams: List<StreamCandidate> = emptyList(),
    val streamResolutionError: String? = null,
    val showStreamPicker: Boolean = false,
    val activeEpisode: AnimeEpisode? = null,
    val activeStream: StreamCandidate? = null,
    val activeDubFilter: String? = null,
    val activeSeasonFilter: Int? = null,
    val resumePositionMs: Long = 0L,
    val isSwitchingEpisode: Boolean = false,
    val loadingEpisode: AnimeEpisode? = null,
    val episodeLoadError: String? = null,
    val failedEpisode: AnimeEpisode? = null,

    // Library & Preferences
    val savedAnime: List<SavedAnimeEntry> = emptyList(),
    val watchHistory: List<WatchHistoryEntry> = emptyList(),
    val selectedLibraryCategory: LibraryCategory = LibraryCategory.WATCHING,
    val customCollections: List<CustomCollection> = emptyList(),
    val selectedCollectionId: String? = null,
    val episodeProgress: Map<String, EpisodeProgressEntry> = emptyMap(),
    val dailyWatchTimeMs: Map<String, Long> = emptyMap(),
    val dismissedContinueWatching: Map<String, Long> = emptyMap(),
    val pinnedAnime: List<PinnedAnimeEntry> = emptyList(),
    val playerPrefs: PlayerPreferences = PlayerPreferences(),
    val currentAnimePlaybackPrefs: AnimePlaybackPreferences = AnimePlaybackPreferences(),
    val subtitleOffsets: Map<String, Long> = emptyMap(),
    val homeSectionOrder: List<HomeSectionId> = HomeSectionId.DEFAULT_ORDER,
    val hiddenHomeSections: Set<HomeSectionId> = emptySet(),
    val recommendationPrefs: RecommendationPreferences = RecommendationPreferences(),
    val interestedRecommendations: Map<Int, RecommendationSnapshot> = emptyMap(),
    val rejectedRecommendations: Map<Int, RecommendationSnapshot> = emptyMap(),
    val hiddenRecommendationGroups: Map<Int, RecommendationSnapshot> = emptyMap(),
    val recommendationFeed: RecommendationFeed = RecommendationFeed(),
    val recommendationsInitialTab: com.jeiziproductions.yipyip.otaku.ui.screens.RecommendationsTab =
        com.jeiziproductions.yipyip.otaku.ui.screens.RecommendationsTab.FOR_YOU,
    val reminderPrefs: ReminderPreferences = ReminderPreferences(),
    val reminderSnapshot: WatchlistReminderSnapshot = WatchlistReminderSnapshot(),
    val reminderSuppressedCount: Int = 0,
    val settingsInitialCategory: String? = null
) {
    val activeOverlay: OtakuOverlay? get() = overlayStack.lastOrNull()
    val continueWatching: List<WatchHistoryEntry>
        get() = ContinueWatchingLogic.filter(watchHistory, dismissedContinueWatching)
    val recentlyWatched: List<WatchHistoryEntry> get() = watchHistory
    val currentSavedEntry: SavedAnimeEntry?
        get() {
            val animeId = currentAnime?.id
            val anilistId = animeDetails?.anilistId ?: currentAniListMedia?.id
            return savedAnime.firstOrNull {
                (animeId != null && it.id == animeId) || (anilistId != null && it.anilistId == anilistId)
            }
        }
    val isCurrentAnimeSaved: Boolean get() = currentSavedEntry != null
    val isCurrentAnimeFavorite: Boolean get() = currentSavedEntry?.isFavorite == true

    /**
     * Up Next episodes strictly filtered to the active Sub/Dub variant and season.
     * Falls back to retaining valid unclassified episodes rather than returning an empty list.
     */
    val upNextEpisodes: List<AnimeEpisode>
        get() {
            val all = episodes.distinctBy { it.id }
            if (all.isEmpty()) return emptyList()
            val dub = activeDubFilter ?: activeEpisode?.dubStatus
            val dubFiltered = if (!dub.isNullOrBlank()) {
                val matching = all.filter { it.dubStatus.equals(dub, ignoreCase = true) }
                if (matching.isNotEmpty()) matching else all
            } else {
                all
            }
            val season = activeSeasonFilter
            return if (season != null && season > 0) {
                val matchingSeason = dubFiltered.filter { it.season == season }
                if (matchingSeason.isNotEmpty()) matchingSeason else dubFiltered
            } else {
                dubFiltered
            }
        }
}

class OtakuViewModel(
    private val cloudStreamManager: CloudStreamRepositoryManager,
    private val router: SourceRouter,
    private val libraryStore: OtakuLibraryStore,
    private val aniListClient: AniListClient,
    private val recommendationStore: RecommendationStore? = null,
    private val reminderStore: WatchlistReminderStore? = null,
    private val collectionStore: CustomCollectionStore? = null
) : ViewModel() {

    private val localState = MutableStateFlow(OtakuAppState(seasonalLabel = aniListClient.currentSeason().label))
    private var searchJob: Job? = null
    private var quickSearchJob: Job? = null
    private var browseJob: Job? = null
    private var enrichJob: Job? = null
    private var findSourcesJob: Job? = null
    private var findSourcesDebounceJob: Job? = null
    private var correctMatchJob: Job? = null
    private var autoMatchJob: Job? = null
    private var genreJob: Job? = null
    private var homeGenreJob: Job? = null
    private val homeGenreCache = LinkedHashMap<String, AniListFeedState>()
    private var catalogJob: Job? = null
    private var filterMetaJob: Job? = null
    private var shuffleJob: Job? = null
    private var shuffleGeneration: Long = 0L
    private var recentlyShuffledIds: List<Int> = emptyList()
    private var lastShuffleTapMs: Long = 0L
    private var playEpisodeJob: Job? = null
    private var playEpisodeGeneration: Long = 0L
    private val failedStreamUrlsForEpisode = mutableSetOf<String>()
    // In-memory cache of ambiguous/empty auto-match results: anilistId -> checkedAtMs
    private val autoMatchNegativeCache = mutableMapOf<Int, Long>()
    private val knownAniListMedia = MutableStateFlow<Map<Int, AniListMedia>>(emptyMap())
    private val _recInterestedFallback = MutableStateFlow<Map<Int, RecommendationSnapshot>>(emptyMap())
    private val _recRejectedFallback = MutableStateFlow<Map<Int, RecommendationSnapshot>>(emptyMap())
    private val _recHiddenGroupsFallback = MutableStateFlow<Map<Int, RecommendationSnapshot>>(emptyMap())
    private val _recPrefsFallback = MutableStateFlow(RecommendationPreferences())
    private val _remPrefsFallback = MutableStateFlow(ReminderPreferences())
    private val _remSnoozedFallback = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val _remSuppressedFallback = MutableStateFlow<Set<String>>(emptySet())
    private val _collectionsFallback = MutableStateFlow<List<CustomCollection>>(emptyList())

    private val recInterestedFlow: StateFlow<Map<Int, RecommendationSnapshot>>
        get() = recommendationStore?.interested ?: _recInterestedFallback
    private val recRejectedFlow: StateFlow<Map<Int, RecommendationSnapshot>>
        get() = recommendationStore?.rejected ?: _recRejectedFallback
    private val recHiddenGroupsFlow: StateFlow<Map<Int, RecommendationSnapshot>>
        get() = recommendationStore?.hiddenGroups ?: _recHiddenGroupsFallback
    private val recPrefsFlow: StateFlow<RecommendationPreferences>
        get() = recommendationStore?.preferences ?: _recPrefsFallback
    private val remPrefsFlow: StateFlow<ReminderPreferences>
        get() = reminderStore?.preferences ?: _remPrefsFallback
    private val remSnoozedFlow: StateFlow<Map<String, Long>>
        get() = reminderStore?.snoozedUntil ?: _remSnoozedFallback
    private val remSuppressedFlow: StateFlow<Set<String>>
        get() = reminderStore?.suppressedKeys ?: _remSuppressedFallback
    private val collectionsFlow: StateFlow<List<CustomCollection>>
        get() = collectionStore?.collections ?: _collectionsFallback

    val uiState: StateFlow<OtakuAppState> = combine(
        localState,
        combine(
            cloudStreamManager.repositories,
            cloudStreamManager.plugins,
            cloudStreamManager.isBusy,
            cloudStreamManager.restoreState
        ) { r, p, b, rs ->
            CsTuple(r, p, b, rs)
        },
        combine(cloudStreamManager.engineStatus, router.registrySnapshot) { status, snap ->
            Pair(status, snap)
        },
        combine(
            combine(
                libraryStore.savedAnime,
                libraryStore.watchHistory,
                libraryStore.episodeProgress,
                libraryStore.homeSectionOrder,
                libraryStore.hiddenHomeSections
            ) { s, h, ep, order, hidden ->
                HistAndOrder(s, h, ep, order, hidden)
            },
            libraryStore.searchHistory,
            libraryStore.playerPrefs,
            libraryStore.animePlaybackPrefs,
            combine(
                libraryStore.subtitleOffsets,
                libraryStore.dailyWatchTime,
                libraryStore.dismissedContinueWatching,
                libraryStore.pinnedAnime
            ) { offsets, daily, dismissed, pinned ->
                LibraryExtras(offsets, daily, dismissed, pinned)
            }
        ) { histBundle, searches, prefs, animePrefsMap, extras ->
            LibraryTuple(
                histBundle.saved,
                histBundle.history,
                histBundle.episodeProgress,
                histBundle.homeOrder,
                histBundle.hiddenHomeSections,
                searches,
                prefs,
                animePrefsMap,
                extras.subtitleOffsets,
                extras.dailyWatchTimeMs,
                extras.dismissedContinueWatching,
                extras.pinnedAnime
            )
        },
        combine(
            recInterestedFlow,
            recRejectedFlow,
            recPrefsFlow,
            knownAniListMedia,
            combine(
                remPrefsFlow,
                remSnoozedFlow,
                remSuppressedFlow,
                collectionsFlow,
                recHiddenGroupsFlow
            ) { rp, rs, rsup, cols, hiddenGroups ->
                RemAndCollections(rp, rs, rsup, cols, hiddenGroups)
            }
        ) { interested, rejected, recPrefs, knownMedia, remBundle ->
            RecTuple(
                interested,
                rejected,
                remBundle.hiddenGroups,
                recPrefs,
                knownMedia,
                remBundle.remPrefs,
                remBundle.remSnoozed,
                remBundle.remSuppressed,
                remBundle.collections
            )
        }
    ) { local, cs, enginePair, lib, rec ->
        val (repos, plugins, csBusy, restoreState) = cs
        val (engineStatus, snap) = enginePair
        val animeSources = snap.animeDescriptors
        val selectedId = router.selectedSourceId.value
        val resolvedSelected = animeSources.firstOrNull { it.id == selectedId }
            ?: animeSources.firstOrNull()
        if (resolvedSelected != null && selectedId != resolvedSelected.id) {
            router.selectSource(resolvedSelected.id)
        }
        val activeAnimePrefs = local.currentAnime?.id?.let { lib.animePrefsMap[it] } ?: AnimePlaybackPreferences()
        val pool = buildList {
            addAll(local.trendingFeed.items)
            addAll(local.popularFeed.items)
            addAll(local.topRatedFeed.items)
            addAll(local.seasonalFeed.items)
            addAll(local.recentlyAiredFeed.items)
            addAll(rec.knownMedia.values)
        }
        val stats = libraryStore.computeViewingStats()
        val recFeed = RecommendationEngine.generate(
            candidatePool = pool,
            savedAnime = lib.saved,
            stats = stats,
            interested = rec.interested,
            rejected = rec.rejected,
            knownMediaById = rec.knownMedia,
            personalizedEnabled = rec.prefs.personalizedEnabled,
            hiddenGroupSourceIds = rec.hiddenGroups.keys
        )
        val knownTotals = rec.knownMedia.mapNotNull { (id, m) ->
            m.episodes?.takeIf { it > 0 }?.let { "anilist:$id" to it }
        }.toMap()
        val unreleasedKeys = rec.knownMedia.values
            .filter { it.status.equals("NOT_YET_RELEASED", ignoreCase = true) }
            .map { "anilist:${it.id}" }
            .toSet()
        val remSnap = WatchlistReminderLogic.evaluate(
            savedAnime = lib.saved,
            stats = stats,
            preferences = rec.remPrefs,
            snoozedUntilByKey = rec.remSnoozed,
            suppressedKeys = rec.remSuppressed,
            nowMs = System.currentTimeMillis(),
            knownTotalEpisodesByKey = knownTotals,
            unreleasedAnimeKeys = unreleasedKeys
        )
        local.copy(
            animeSources = animeSources,
            selectedSource = resolvedSelected,
            repositories = repos,
            plugins = plugins,
            engineStatus = engineStatus,
            isExtensionsBusy = csBusy,
            isRestoringExtensions = restoreState == ExtensionRestoreState.RESTORING,
            extensionRestoreState = restoreState,
            savedAnime = lib.saved,
            watchHistory = lib.history,
            episodeProgress = lib.episodeProgress,
            dailyWatchTimeMs = lib.dailyWatchTimeMs,
            dismissedContinueWatching = lib.dismissedContinueWatching,
            pinnedAnime = lib.pinnedAnime,
            searchHistory = lib.searches,
            playerPrefs = lib.prefs,
            currentAnimePlaybackPrefs = activeAnimePrefs,
            subtitleOffsets = lib.subtitleOffsets,
            homeSectionOrder = lib.homeOrder,
            hiddenHomeSections = lib.hiddenHomeSections,
            recommendationPrefs = rec.prefs,
            interestedRecommendations = rec.interested,
            rejectedRecommendations = rec.rejected,
            hiddenRecommendationGroups = rec.hiddenGroups,
            recommendationFeed = recFeed,
            reminderPrefs = rec.remPrefs,
            reminderSnapshot = remSnap,
            reminderSuppressedCount = rec.remSuppressed.size,
            customCollections = rec.collections
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = OtakuAppState()
    )

    private data class RemAndCollections(
        val remPrefs: ReminderPreferences,
        val remSnoozed: Map<String, Long>,
        val remSuppressed: Set<String>,
        val collections: List<CustomCollection>,
        val hiddenGroups: Map<Int, RecommendationSnapshot>
    )

    private data class RecTuple(
        val interested: Map<Int, RecommendationSnapshot>,
        val rejected: Map<Int, RecommendationSnapshot>,
        val hiddenGroups: Map<Int, RecommendationSnapshot>,
        val prefs: RecommendationPreferences,
        val knownMedia: Map<Int, AniListMedia>,
        val remPrefs: ReminderPreferences,
        val remSnoozed: Map<String, Long>,
        val remSuppressed: Set<String>,
        val collections: List<CustomCollection>
    )

    private data class HistAndOrder(
        val saved: List<SavedAnimeEntry>,
        val history: List<WatchHistoryEntry>,
        val episodeProgress: Map<String, EpisodeProgressEntry>,
        val homeOrder: List<HomeSectionId>,
        val hiddenHomeSections: Set<HomeSectionId>
    )

    private data class CsTuple(
        val repos: List<CloudStreamRepo>,
        val plugins: List<CloudStreamPluginEntry>,
        val busy: Boolean,
        val restoreState: ExtensionRestoreState
    )

    private data class LibraryTuple(
        val saved: List<SavedAnimeEntry>,
        val history: List<WatchHistoryEntry>,
        val episodeProgress: Map<String, EpisodeProgressEntry>,
        val homeOrder: List<HomeSectionId>,
        val hiddenHomeSections: Set<HomeSectionId>,
        val searches: List<String>,
        val prefs: PlayerPreferences,
        val animePrefsMap: Map<String, AnimePlaybackPreferences>,
        val subtitleOffsets: Map<String, Long>,
        val dailyWatchTimeMs: Map<String, Long>,
        val dismissedContinueWatching: Map<String, Long>,
        val pinnedAnime: List<PinnedAnimeEntry>
    )

    private data class LibraryExtras(
        val subtitleOffsets: Map<String, Long>,
        val dailyWatchTimeMs: Map<String, Long>,
        val dismissedContinueWatching: Map<String, Long>,
        val pinnedAnime: List<PinnedAnimeEntry>
    )

    init {
        val savedHomeGenre = libraryStore.homeSelectedGenre.value.takeIf { it in ANILIST_GENRES }
            ?: ANILIST_GENRES.first()
        val savedCalendarOption = libraryStore.homeCalendarOptionKey.value
        localState.update {
            it.copy(
                homeSelectedGenre = savedHomeGenre,
                homeCalendarOptionKey = savedCalendarOption
            )
        }
        viewModelScope.launch {
            cloudStreamManager.ensureDefaultRepositoryInitialized()
        }
        loadDiscoveryFeeds(forceRefresh = false)
    }

    fun refreshDiscovery() {
        loadDiscoveryFeeds(forceRefresh = true)
    }

    private fun loadDiscoveryFeeds(forceRefresh: Boolean) {
        if (forceRefresh) {
            localState.update { it.copy(isRefreshingDiscovery = true) }
        }
        fetchHomeFeed(AniListCatalogCategory.TRENDING, forceRefresh) { feed ->
            localState.update { it.copy(trendingFeed = feed) }
        }
        fetchHomeFeed(AniListCatalogCategory.POPULAR, forceRefresh) { feed ->
            localState.update { it.copy(popularFeed = feed) }
        }
        fetchHomeFeed(AniListCatalogCategory.TOP_RATED, forceRefresh) { feed ->
            localState.update { it.copy(topRatedFeed = feed) }
        }
        fetchHomeFeed(AniListCatalogCategory.SEASONAL, forceRefresh) { feed ->
            localState.update { it.copy(seasonalFeed = feed) }
        }
        fetchHomeFeed(AniListCatalogCategory.RECENTLY_AIRED, forceRefresh) { feed ->
            localState.update { it.copy(recentlyAiredFeed = feed) }
        }
        loadAiringCalendar(forceRefresh = forceRefresh)
        loadRecentlyAired(forceRefresh = forceRefresh)
        loadHomeGenreFeed(localState.value.homeSelectedGenre, forceRefresh = forceRefresh)
        if (forceRefresh) {
            viewModelScope.launch {
                delay(600L)
                localState.update {
                    it.copy(
                        isRefreshingDiscovery = false,
                        lastDiscoveryUpdatedMs = aniListClient.lastFetchedAtMs
                    )
                }
            }
        }
    }

    private fun fetchHomeFeed(
        category: AniListCatalogCategory,
        forceRefresh: Boolean = false,
        apply: (AniListFeedState) -> Unit
    ) {
        val existing = when (category) {
            AniListCatalogCategory.TRENDING -> localState.value.trendingFeed
            AniListCatalogCategory.POPULAR -> localState.value.popularFeed
            AniListCatalogCategory.TOP_RATED -> localState.value.topRatedFeed
            AniListCatalogCategory.SEASONAL -> localState.value.seasonalFeed
            AniListCatalogCategory.RECENTLY_AIRED -> localState.value.recentlyAiredFeed
            AniListCatalogCategory.GENRE -> localState.value.genreFeed
        }
        if (existing.items.isEmpty()) {
            apply(AniListFeedState(isLoading = true))
        }
        viewModelScope.launch {
            when (val res = aniListClient.fetchFeed(category, page = 1, perPage = 16, forceRefresh = forceRefresh)) {
                is AniListResult.Success -> {
                    apply(
                        AniListFeedState(
                            items = res.data.items,
                            isLoading = false,
                            error = null,
                            page = res.data.currentPage,
                            hasNextPage = res.data.hasNextPage
                        )
                    )
                    if (aniListClient.lastFetchedAtMs > localState.value.lastDiscoveryUpdatedMs) {
                        localState.update { it.copy(lastDiscoveryUpdatedMs = aniListClient.lastFetchedAtMs) }
                    }
                }
                is AniListResult.Failure -> {
                    // Preserve existing cached content on refresh failure
                    apply(
                        existing.copy(
                            isLoading = false,
                            error = res.message
                        )
                    )
                }
            }
        }
    }

    fun openSeeAll(category: AniListCatalogCategory) {
        val seed = when (category) {
            AniListCatalogCategory.TRENDING -> localState.value.trendingFeed
            AniListCatalogCategory.POPULAR -> localState.value.popularFeed
            AniListCatalogCategory.TOP_RATED -> localState.value.topRatedFeed
            AniListCatalogCategory.SEASONAL -> localState.value.seasonalFeed
            AniListCatalogCategory.RECENTLY_AIRED -> localState.value.recentlyAiredFeed
            AniListCatalogCategory.GENRE -> localState.value.genreFeed
        }
        localState.update {
            it.copy(
                seeAllCategory = category,
                seeAllFeed = seed,
                isLoadingMoreSeeAll = false,
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.DiscoverySeeAllRoute } + OtakuOverlay.DiscoverySeeAllRoute
            )
        }
        if (seed.items.isEmpty() && !seed.isLoading) {
            loadMoreSeeAll(reset = true)
        }
    }

    fun loadMoreSeeAll(reset: Boolean = false) {
        val state = localState.value
        val current = state.seeAllFeed
        if (!reset && (state.isLoadingMoreSeeAll || current.isLoading || !current.hasNextPage)) return
        val nextPage = if (reset) 1 else current.page + 1
        viewModelScope.launch {
            localState.update {
                if (reset) it.copy(seeAllFeed = AniListFeedState(isLoading = true))
                else it.copy(isLoadingMoreSeeAll = true)
            }
            when (val res = aniListClient.fetchFeed(state.seeAllCategory, page = nextPage, perPage = 24)) {
                is AniListResult.Success -> localState.update {
                    val merged = if (reset) res.data.items else (it.seeAllFeed.items + res.data.items).distinctBy { m -> m.id }
                    it.copy(
                        seeAllFeed = AniListFeedState(
                            items = merged,
                            isLoading = false,
                            error = null,
                            page = res.data.currentPage,
                            hasNextPage = res.data.hasNextPage
                        ),
                        isLoadingMoreSeeAll = false
                    )
                }
                is AniListResult.Failure -> localState.update {
                    it.copy(
                        seeAllFeed = it.seeAllFeed.copy(isLoading = false, error = res.message),
                        isLoadingMoreSeeAll = false
                    )
                }
            }
        }
    }

    fun openGenres(initialGenre: String? = null) {
        val targetSet = if (!initialGenre.isNullOrBlank()) {
            setOf(initialGenre)
        } else {
            localState.value.selectedGenres.ifEmpty { setOf(ANILIST_GENRES.first()) }
        }
        val mode = if (!initialGenre.isNullOrBlank()) false else localState.value.isMultiGenreMode
        localState.update {
            it.copy(
                selectedGenre = targetSet.first(),
                selectedGenres = targetSet,
                isMultiGenreMode = mode,
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.GenresRoute } + OtakuOverlay.GenresRoute
            )
        }
        applyGenreFilters(targetSet, mode)
    }

    fun selectGenre(genre: String) {
        applyGenreFilters(setOf(genre), isMultiMode = false)
    }

    fun applyGenreFilters(genres: Set<String>, isMultiMode: Boolean) {
        genreJob?.cancel()
        val normalized = genres.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val queryKey = normalized.sorted().joinToString(",")
        localState.update {
            it.copy(
                selectedGenre = normalized.firstOrNull() ?: "",
                selectedGenres = normalized,
                isMultiGenreMode = isMultiMode,
                genreFeed = AniListFeedState(isLoading = true),
                isLoadingMoreGenre = false
            )
        }
        genreJob = viewModelScope.launch {
            when (
                val res = aniListClient.fetchFeed(
                    category = AniListCatalogCategory.GENRE,
                    page = 1,
                    perPage = 24,
                    genres = normalized.sorted()
                )
            ) {
                is AniListResult.Success -> {
                    val currentKey = localState.value.selectedGenres.sorted().joinToString(",")
                    if (currentKey == queryKey) {
                        localState.update {
                            it.copy(
                                genreFeed = AniListFeedState(
                                    items = res.data.items,
                                    isLoading = false,
                                    error = null,
                                    page = res.data.currentPage,
                                    hasNextPage = res.data.hasNextPage
                                )
                            )
                        }
                    }
                }
                is AniListResult.Failure -> {
                    val currentKey = localState.value.selectedGenres.sorted().joinToString(",")
                    if (currentKey == queryKey) {
                        localState.update {
                            it.copy(genreFeed = AniListFeedState(isLoading = false, error = res.message))
                        }
                    }
                }
            }
        }
    }

    fun loadMoreGenre() {
        val state = localState.value
        if (state.isLoadingMoreGenre || state.genreFeed.isLoading || !state.genreFeed.hasNextPage) return
        val genresList = state.selectedGenres.sorted()
        val queryKey = genresList.joinToString(",")
        val nextPage = state.genreFeed.page + 1
        genreJob = viewModelScope.launch {
            localState.update { it.copy(isLoadingMoreGenre = true) }
            when (
                val res = aniListClient.fetchFeed(
                    category = AniListCatalogCategory.GENRE,
                    page = nextPage,
                    perPage = 24,
                    genres = genresList
                )
            ) {
                is AniListResult.Success -> {
                    if (localState.value.selectedGenres.sorted().joinToString(",") == queryKey) {
                        localState.update {
                            it.copy(
                                genreFeed = AniListFeedState(
                                    items = (it.genreFeed.items + res.data.items).distinctBy { m -> m.id },
                                    isLoading = false,
                                    error = null,
                                    page = res.data.currentPage,
                                    hasNextPage = res.data.hasNextPage
                                ),
                                isLoadingMoreGenre = false
                            )
                        }
                    }
                }
                is AniListResult.Failure -> localState.update {
                    it.copy(
                        genreFeed = it.genreFeed.copy(isLoading = false, error = res.message),
                        isLoadingMoreGenre = false
                    )
                }
            }
        }
    }

    fun selectHomeGenre(genre: String) {
        val clean = genre.trim().takeIf { it.isNotBlank() && it in ANILIST_GENRES } ?: return
        libraryStore.saveHomeSelectedGenre(clean)
        localState.update { it.copy(homeSelectedGenre = clean) }
        loadHomeGenreFeed(clean, forceRefresh = false)
    }

    fun loadHomeGenreFeed(genre: String = localState.value.homeSelectedGenre, forceRefresh: Boolean = false) {
        val clean = genre.trim().takeIf { it.isNotBlank() } ?: ANILIST_GENRES.first()
        if (!forceRefresh) {
            homeGenreCache[clean]?.takeIf { it.items.isNotEmpty() }?.let { cached ->
                localState.update { it.copy(homeSelectedGenre = clean, homeGenreFeed = cached) }
                return
            }
        }
        homeGenreJob?.cancel()
        localState.update {
            it.copy(
                homeSelectedGenre = clean,
                homeGenreFeed = AniListFeedState(isLoading = true)
            )
        }
        homeGenreJob = viewModelScope.launch {
            when (
                val res = aniListClient.fetchFeed(
                    category = AniListCatalogCategory.GENRE,
                    page = 1,
                    perPage = 18,
                    genres = listOf(clean),
                    forceRefresh = forceRefresh
                )
            ) {
                is AniListResult.Success -> {
                    val feed = AniListFeedState(
                        items = res.data.items,
                        isLoading = false,
                        error = null,
                        page = res.data.currentPage,
                        hasNextPage = res.data.hasNextPage
                    )
                    homeGenreCache[clean] = feed
                    if (localState.value.homeSelectedGenre == clean) {
                        localState.update { it.copy(homeGenreFeed = feed) }
                    }
                }
                is AniListResult.Failure -> {
                    if (localState.value.homeSelectedGenre == clean) {
                        localState.update {
                            it.copy(homeGenreFeed = AniListFeedState(isLoading = false, error = res.message))
                        }
                    }
                }
            }
        }
    }

    fun selectHomeCalendarOption(key: String) {
        val clean = key.trim().ifBlank { return }
        libraryStore.saveHomeCalendarOptionKey(clean)
        localState.update { it.copy(homeCalendarOptionKey = clean) }
    }

    fun openAiringCalendar(initialOptionKey: String? = null) {
        localState.update {
            it.copy(
                initialCalendarDayKey = initialOptionKey,
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.AiringCalendarRoute } + OtakuOverlay.AiringCalendarRoute
            )
        }
        if (localState.value.airingSchedule.isEmpty() && !localState.value.isLoadingAiring) {
            loadAiringCalendar()
        }
    }

    fun loadAiringCalendar(forceRefresh: Boolean = false) {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val startSec = cal.timeInMillis / 1000L
        val endSec = startSec + (7L * 24L * 3600L)
        if (localState.value.airingSchedule.isEmpty()) {
            localState.update { it.copy(isLoadingAiring = true, airingError = null) }
        }
        viewModelScope.launch {
            when (
                val res = aniListClient.fetchAiringSchedule(
                    startUnixSeconds = startSec,
                    endUnixSeconds = endSec,
                    page = 1,
                    perPage = 50,
                    sortDesc = false,
                    forceRefresh = forceRefresh
                )
            ) {
                is AniListResult.Success -> localState.update {
                    it.copy(
                        airingSchedule = res.data.items,
                        isLoadingAiring = false,
                        airingError = null
                    )
                }
                is AniListResult.Failure -> localState.update {
                    it.copy(
                        isLoadingAiring = false,
                        airingError = res.message
                    )
                }
            }
        }
    }

    fun loadRecentlyAired(forceRefresh: Boolean = false) {
        val nowSec = System.currentTimeMillis() / 1000L
        val startSec = nowSec - (com.jeiziproductions.yipyip.otaku.core.home.Discovery2Logic.RECENTLY_AIRED_WINDOW_HOURS * 3600L)
        if (localState.value.recentlyAiredSchedule.isEmpty()) {
            localState.update { it.copy(isLoadingRecentlyAired = true, recentlyAiredError = null) }
        }
        viewModelScope.launch {
            when (
                val res = aniListClient.fetchAiringSchedule(
                    startUnixSeconds = startSec,
                    endUnixSeconds = nowSec,
                    page = 1,
                    perPage = 50,
                    sortDesc = true,
                    forceRefresh = forceRefresh
                )
            ) {
                is AniListResult.Success -> {
                    val filtered = com.jeiziproductions.yipyip.otaku.core.home.Discovery2Logic.filterAndSortRecentlyAired(
                        entries = res.data.items,
                        nowUnixSeconds = nowSec
                    )
                    localState.update {
                        it.copy(
                            recentlyAiredSchedule = filtered,
                            isLoadingRecentlyAired = false,
                            recentlyAiredError = null
                        )
                    }
                }
                is AniListResult.Failure -> localState.update {
                    it.copy(
                        isLoadingRecentlyAired = false,
                        recentlyAiredError = res.message
                    )
                }
            }
        }
    }

    // Navigation

    fun selectTab(tab: OtakuTab) {
        localState.update { it.copy(selectedTab = tab, overlayStack = emptyList()) }
    }

    fun openLibraryCategory(category: LibraryCategory) {
        localState.update {
            it.copy(
                selectedLibraryCategory = category,
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.LibraryCategoryRoute } + OtakuOverlay.LibraryCategoryRoute
            )
        }
    }

    fun openCollection(collectionId: String) {
        localState.update {
            it.copy(
                selectedCollectionId = collectionId,
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.CollectionDetailsRoute } + OtakuOverlay.CollectionDetailsRoute
            )
        }
    }

    fun createCollection(name: String, description: String = ""): CustomCollection? =
        collectionStore?.createCollection(name, description)

    fun updateCollection(collectionId: String, name: String, description: String) {
        collectionStore?.updateCollection(collectionId, name, description)
    }

    fun deleteCollection(collectionId: String) {
        collectionStore?.deleteCollection(collectionId)
        localState.update { state ->
            if (state.selectedCollectionId == collectionId) {
                state.copy(
                    selectedCollectionId = null,
                    overlayStack = state.overlayStack.filterNot { it == OtakuOverlay.CollectionDetailsRoute }
                )
            } else {
                state
            }
        }
    }

    fun removeAnimeFromCollection(collectionId: String, animeKey: String) {
        collectionStore?.removeAnimeFromCollection(collectionId, animeKey)
    }

    fun toggleCurrentAnimeInCollection(collectionId: String) {
        val item = buildCurrentCollectionItem() ?: return
        collectionStore?.toggleAnimeInCollection(collectionId, item)
    }

    fun createCollectionAndAddCurrentAnime(name: String, description: String) {
        val item = buildCurrentCollectionItem() ?: return
        val created = collectionStore?.createCollection(name, description) ?: return
        collectionStore.addAnimeToCollection(created.id, item)
    }

    private fun buildCurrentCollectionItem(): CustomCollectionItem? {
        val anime = localState.value.currentAnime ?: return null
        val details = localState.value.animeDetails
        val anilistId = details?.anilistId ?: localState.value.currentAniListMedia?.id
        val sourceName = localState.value.currentSourceName.ifBlank {
            anime.sourceId.substringAfterLast(':')
        }
        val key = CustomCollectionLogic.canonicalItemKey(
            anilistId = anilistId,
            sourceId = anime.sourceId,
            animeId = anime.id
        )
        return CustomCollectionItem(
            animeKey = key,
            animeId = anime.id,
            url = anime.url,
            title = (details?.title ?: anime.title).ifBlank { "Untitled" },
            thumbnailUrl = details?.thumbnailUrl ?: anime.thumbnailUrl,
            sourceId = anime.sourceId,
            sourceName = sourceName,
            mediaType = details?.mediaType ?: anime.mediaType,
            anilistId = anilistId,
            addedAtMs = System.currentTimeMillis()
        )
    }

    fun openDiagnostics() {
        localState.update { it.copy(overlayStack = it.overlayStack + OtakuOverlay.DiagnosticsRoute) }
    }

    fun openDownloads() {
        localState.update {
            it.copy(overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.DownloadsRoute } + OtakuOverlay.DownloadsRoute)
        }
    }

    fun openAnimeDownloadDetails(canonicalAnimeKey: String) {
        val route = OtakuOverlay.AnimeDownloadDetailsRoute(canonicalAnimeKey)
        localState.update {
            it.copy(overlayStack = it.overlayStack.filterNot { o -> o == route } + route)
        }
    }

    fun navigateBack(): Boolean {
        val current = localState.value
        if (current.showCorrectMatchSheet) {
            dismissCorrectMatchSheet()
            return true
        }
        if (current.showFindSourcesSheet) {
            dismissFindSourcesSheet()
            return true
        }
        if (current.showSourceSwitcher) {
            dismissSourceSwitcher()
            return true
        }
        if (current.showStreamPicker) {
            dismissStreamPicker()
            return true
        }
        if (current.overlayStack.isNotEmpty()) {
            val popped = current.overlayStack.last()
            if (popped == OtakuOverlay.PlayerRoute) {
                playEpisodeJob?.cancel()
                playEpisodeJob = null
                playEpisodeGeneration++
            }
            localState.update {
                it.copy(
                    overlayStack = it.overlayStack.dropLast(1),
                    isSwitchingEpisode = if (popped == OtakuOverlay.PlayerRoute) false else it.isSwitchingEpisode,
                    loadingEpisode = if (popped == OtakuOverlay.PlayerRoute) null else it.loadingEpisode,
                    episodeLoadError = if (popped == OtakuOverlay.PlayerRoute) null else it.episodeLoadError,
                    failedEpisode = if (popped == OtakuOverlay.PlayerRoute) null else it.failedEpisode
                )
            }
            return true
        }
        if (current.selectedTab != OtakuTab.HOME) {
            localState.update { it.copy(selectedTab = OtakuTab.HOME) }
            return true
        }
        return false
    }

    // Sources & Extensions

    fun selectSource(sourceId: String) {
        searchJob?.cancel()
        router.selectSource(sourceId)
        localState.update {
            it.copy(
                searchAllSources = false,
                searchResults = emptyList(),
                searchPage = 1,
                hasNextSearchPage = false,
                searchError = null,
                searchAttempted = false,
                quickSuggestions = emptyList()
            )
        }
    }

    fun selectAllSources() {
        searchJob?.cancel()
        localState.update {
            it.copy(
                searchAllSources = true,
                searchError = null
            )
        }
    }

    fun updateRepoUrlInput(url: String) {
        localState.update { it.copy(repoUrlInput = url) }
    }

    fun addRepository() {
        val url = localState.value.repoUrlInput.trim()
        if (url.isEmpty()) return
        viewModelScope.launch {
            cloudStreamManager.addAndFetchRepository(url)
            localState.update { it.copy(repoUrlInput = "") }
        }
    }

    fun refreshRepository(url: String) {
        viewModelScope.launch {
            cloudStreamManager.refreshRepository(url)
        }
    }

    fun downloadPlugin(pluginKey: String) {
        viewModelScope.launch {
            cloudStreamManager.downloadAndInspectPlugin(pluginKey)
        }
    }

    fun approveAndLoadPlugin(pluginKey: String) {
        viewModelScope.launch {
            cloudStreamManager.approveAndLoadPlugin(pluginKey)
        }
    }

    fun installAndLoadPlugin(pluginKey: String) {
        viewModelScope.launch {
            cloudStreamManager.installAndLoadPlugin(pluginKey)
        }
    }

    suspend fun installAndLoadPluginSuspending(pluginKey: String) {
        cloudStreamManager.installAndLoadPlugin(pluginKey)
    }

    suspend fun approveAndLoadPluginSuspending(pluginKey: String) {
        cloudStreamManager.approveAndLoadPlugin(pluginKey)
    }

    fun unloadPlugin(pluginKey: String) {
        viewModelScope.launch {
            cloudStreamManager.unloadPlugin(pluginKey)
        }
    }

    fun removePlugin(pluginKey: String) {
        viewModelScope.launch {
            cloudStreamManager.removeDownloadedPlugin(pluginKey)
        }
    }

    // Search

    fun updateSearchQuery(query: String) {
        localState.update { it.copy(searchQuery = query) }
        quickSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            localState.update { it.copy(aniListSuggestions = emptyList(), quickSuggestions = emptyList(), isLoadingSuggestions = false) }
            // Refresh default discovery catalog when clearing query (unless already loaded with current filters)
            if (localState.value.catalogResults.isEmpty() && !localState.value.isLoadingCatalog) {
                loadAniListCatalog(reset = true, queryOverride = "")
            }
            return
        }
        if (trimmed.length < 2) {
            localState.update { it.copy(aniListSuggestions = emptyList(), quickSuggestions = emptyList(), isLoadingSuggestions = false) }
            return
        }
        quickSearchJob = viewModelScope.launch {
            localState.update { it.copy(isLoadingSuggestions = true) }
            delay(400L)
            when (val res = aniListClient.searchSuggestions(trimmed, page = 1, perPage = 8)) {
                is AniListResult.Success -> {
                    if (localState.value.searchQuery.trim() == trimmed) {
                        localState.update {
                            it.copy(
                                aniListSuggestions = res.data.items,
                                isLoadingSuggestions = false
                            )
                        }
                    }
                }
                is AniListResult.Failure -> {
                    if (localState.value.searchQuery.trim() == trimmed) {
                        localState.update { it.copy(aniListSuggestions = emptyList(), isLoadingSuggestions = false) }
                    }
                }
            }
        }
    }

    fun ensureFilterMetadataLoaded() {
        val current = localState.value
        if (current.availableTags.isNotEmpty() || current.isLoadingFilterMetadata) return
        filterMetaJob?.cancel()
        filterMetaJob = viewModelScope.launch {
            localState.update { it.copy(isLoadingFilterMetadata = true) }
            val genresDef = async { aniListClient.fetchGenreCollection() }
            val tagsDef = async { aniListClient.fetchTagCollection() }
            val genresRes = genresDef.await()
            val tagsRes = tagsDef.await()
            localState.update { state ->
                state.copy(
                    availableGenres = when (genresRes) {
                        is AniListResult.Success -> genresRes.data.ifEmpty { state.availableGenres }
                        is AniListResult.Failure -> state.availableGenres
                    },
                    availableTags = when (tagsRes) {
                        is AniListResult.Success -> tagsRes.data
                        is AniListResult.Failure -> state.availableTags
                    },
                    isLoadingFilterMetadata = false
                )
            }
        }
    }

    fun applySearchFilters(filters: AniListSearchFilters) {
        localState.update { it.copy(searchFilters = filters) }
        loadAniListCatalog(reset = true, filtersOverride = filters)
        if (localState.value.isShuffleMode) {
            shuffleAnime()
        }
    }

    fun clearSearchFilters() {
        val empty = AniListSearchFilters()
        localState.update { it.copy(searchFilters = empty) }
        loadAniListCatalog(reset = true, filtersOverride = empty)
        if (localState.value.isShuffleMode) {
            shuffleAnime()
        }
    }

    /**
     * Fetches up to 12 unique random anime suggestions from AniList using the currently
     * applied search filters without modifying typed query, history, or normal search results.
     */
    fun shuffleAnime() {
        val now = System.currentTimeMillis()
        if (now - lastShuffleTapMs < com.jeiziproductions.yipyip.otaku.core.anilist.AniListShuffleLogic.MIN_SHUFFLE_COOLDOWN_MS &&
            localState.value.isLoadingShuffle
        ) {
            return
        }
        lastShuffleTapMs = now
        val appliedFilters = localState.value.searchFilters
        val hasFilters = !appliedFilters.isEmpty
        val generation = ++shuffleGeneration
        shuffleJob?.cancel()

        localState.update {
            it.copy(
                isShuffleMode = true,
                isLoadingShuffle = true,
                shuffleError = null
            )
        }

        shuffleJob = viewModelScope.launch {
            try {
                val primary = com.jeiziproductions.yipyip.otaku.core.anilist.AniListShuffleLogic.pickPrimaryRequest(
                    hasFilters = hasFilters
                )
                val primaryRes = aniListClient.searchCatalog(
                    queryText = null,
                    filters = appliedFilters,
                    page = primary.page,
                    perPage = com.jeiziproductions.yipyip.otaku.core.anilist.AniListShuffleLogic.PER_PAGE,
                    sortOverride = listOf(primary.sort)
                )
                if (generation != shuffleGeneration) return@launch

                when (primaryRes) {
                    is AniListResult.Failure -> {
                        localState.update {
                            if (generation != shuffleGeneration) it
                            else it.copy(isLoadingShuffle = false, shuffleError = primaryRes.message)
                        }
                    }
                    is AniListResult.Success -> {
                        val pool = primaryRes.data.items.toMutableList()
                        val secondary = com.jeiziproductions.yipyip.otaku.core.anilist.AniListShuffleLogic.pickSecondaryRequest(
                            primary = primary,
                            hasFilters = hasFilters,
                            primaryHasNextPage = primaryRes.data.hasNextPage
                        )
                        if (secondary != null) {
                            val secRes = aniListClient.searchCatalog(
                                queryText = null,
                                filters = appliedFilters,
                                page = secondary.page,
                                perPage = com.jeiziproductions.yipyip.otaku.core.anilist.AniListShuffleLogic.PER_PAGE,
                                sortOverride = listOf(secondary.sort)
                            )
                            if (generation != shuffleGeneration) return@launch
                            if (secRes is AniListResult.Success) {
                                pool += secRes.data.items
                            }
                        }

                        val picked = com.jeiziproductions.yipyip.otaku.core.anilist.AniListShuffleLogic.selectUniqueRandomBatch(
                            pool = pool,
                            recentlyShownIds = recentlyShuffledIds.toSet(),
                            limit = com.jeiziproductions.yipyip.otaku.core.anilist.AniListShuffleLogic.RESULT_LIMIT
                        )
                        recentlyShuffledIds = com.jeiziproductions.yipyip.otaku.core.anilist.AniListShuffleLogic.updateRecentHistory(
                            previous = recentlyShuffledIds,
                            newlyShown = picked
                        )
                        localState.update {
                            if (generation != shuffleGeneration) it
                            else it.copy(
                                isShuffleMode = true,
                                shuffleResults = picked,
                                isLoadingShuffle = false,
                                shuffleError = null
                            )
                        }
                    }
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                if (generation != shuffleGeneration) return@launch
                localState.update {
                    if (generation != shuffleGeneration) it
                    else it.copy(
                        isLoadingShuffle = false,
                        shuffleError = e.message?.takeIf { m -> m.isNotBlank() } ?: "Couldn't load random suggestions."
                    )
                }
            }
        }
    }

    fun exitShuffleMode() {
        shuffleJob?.cancel()
        shuffleGeneration++
        localState.update {
            it.copy(
                isShuffleMode = false,
                isLoadingShuffle = false,
                shuffleError = null
            )
        }
    }

    fun loadAniListCatalog(
        reset: Boolean = true,
        filtersOverride: AniListSearchFilters? = null,
        queryOverride: String? = null
    ) {
        val stateNow = localState.value
        val activeFilters = filtersOverride ?: stateNow.searchFilters
        val activeQuery = (queryOverride ?: stateNow.searchQuery).trim()
        val nextPage = if (reset) 1 else (stateNow.catalogPage + 1)

        if (!reset && (!stateNow.catalogHasNextPage || stateNow.isLoadingMoreCatalog || stateNow.isLoadingCatalog)) {
            return
        }

        if (reset) {
            catalogJob?.cancel()
            localState.update {
                it.copy(
                    isLoadingCatalog = true,
                    isLoadingMoreCatalog = false,
                    catalogError = null,
                    catalogPage = 1
                )
            }
        } else {
            localState.update {
                it.copy(
                    isLoadingMoreCatalog = true,
                    catalogError = null
                )
            }
        }

        catalogJob = viewModelScope.launch {
            try {
                when (
                    val res = aniListClient.searchCatalog(
                        queryText = activeQuery.takeIf { it.isNotEmpty() },
                        filters = activeFilters,
                        page = nextPage,
                        perPage = 20
                    )
                ) {
                    is AniListResult.Success -> {
                        localState.update { current ->
                            // Ignore stale result if filters/query changed while in flight
                            if (current.searchFilters != activeFilters || current.searchQuery.trim() != activeQuery) {
                                current
                            } else {
                                val merged = if (reset) {
                                    res.data.items.distinctBy { it.id }
                                } else {
                                    (current.catalogResults + res.data.items).distinctBy { it.id }
                                }
                                current.copy(
                                    catalogResults = merged,
                                    catalogPage = res.data.currentPage,
                                    catalogHasNextPage = res.data.hasNextPage,
                                    isLoadingCatalog = false,
                                    isLoadingMoreCatalog = false,
                                    catalogError = null
                                )
                            }
                        }
                    }
                    is AniListResult.Failure -> {
                        localState.update { current ->
                            if (current.searchFilters != activeFilters || current.searchQuery.trim() != activeQuery) {
                                current
                            } else {
                                current.copy(
                                    isLoadingCatalog = false,
                                    isLoadingMoreCatalog = false,
                                    catalogError = res.message
                                )
                            }
                        }
                    }
                }
            } catch (c: CancellationException) {
                throw c
            }
        }
    }

    fun runSearch(overrideQuery: String? = null) {
        val query = (overrideQuery ?: localState.value.searchQuery).trim()
        if (query.isEmpty()) return
        quickSearchJob?.cancel()
        searchJob?.cancel()
        localState.update {
            it.copy(
                quickSuggestions = emptyList(),
                aniListSuggestions = emptyList(),
                isLoadingSuggestions = false
            )
        }

        val sources = uiState.value.animeSources
        if (sources.isEmpty()) {
            localState.update {
                it.copy(
                    searchQuery = query,
                    searchAttempted = true,
                    searchError = "No anime source is loaded. Download and approve an extension in Extensions."
                )
            }
            return
        }

        libraryStore.addSearchQuery(query)

        // Update AniList catalog alongside CloudStream multi-source search without mixing raw results.
        loadAniListCatalog(reset = true, queryOverride = query)

        // Always perform concurrent multi-source search across all loaded CloudStream providers.
        runMultiSourceSearch(query, sources)
    }

    private fun runMultiSourceSearch(query: String, sources: List<SourceDescriptor>) {
        val initialGroups = sources.map { ProviderSearchGroup(source = it, isLoading = true) }
        localState.update {
            it.copy(
                searchQuery = query,
                isSearching = false,
                isMultiSearching = true,
                searchError = null,
                searchAttempted = true,
                multiSourceResults = initialGroups
            )
        }
        val semaphore = Semaphore(MULTI_SEARCH_CONCURRENCY)
        searchJob = viewModelScope.launch {
            try {
                coroutineScope {
                    sources.map { source ->
                        async {
                            semaphore.withPermit {
                                val res = router.searchAnime(source.id, query, page = 1)
                                val updatedGroup = when (res) {
                                    is SourceResult.Success -> {
                                        if (res.data.items.isNotEmpty()) {
                                            cloudStreamManager.markSourceFunctional(source.id)
                                        }
                                        ProviderSearchGroup(
                                            source = source,
                                            items = res.data.items.distinctBy { it.id },
                                            hasNextPage = res.data.hasNextPage,
                                            isLoading = false,
                                            error = null
                                        )
                                    }
                                    is SourceResult.Failure -> {
                                        ProviderSearchGroup(
                                            source = source,
                                            items = emptyList(),
                                            hasNextPage = false,
                                            isLoading = false,
                                            error = res.error.message
                                        )
                                    }
                                }
                                localState.update { state ->
                                    state.copy(
                                        multiSourceResults = state.multiSourceResults.map { g ->
                                            if (g.source.id == source.id) updatedGroup else g
                                        }
                                    )
                                }
                            }
                        }
                    }.awaitAll()
                }
            } catch (c: CancellationException) {
                throw c
            } finally {
                localState.update { it.copy(isMultiSearching = false) }
            }
        }
    }

    fun openBrowseForProvider(group: ProviderSearchGroup) {
        val query = localState.value.searchQuery.trim()
        browseJob?.cancel()
        localState.update {
            it.copy(
                browseSource = group.source,
                browseQuery = query,
                browseResults = group.items.distinctBy { item -> item.id },
                browsePage = 1,
                browseHasNextPage = group.hasNextPage,
                isLoadingBrowse = false,
                isLoadingMoreBrowse = false,
                browseError = group.error,
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.BrowseResultsRoute } + OtakuOverlay.BrowseResultsRoute
            )
        }
    }

    fun loadMoreBrowse() {
        val state = localState.value
        val source = state.browseSource ?: return
        if (state.isLoadingBrowse || state.isLoadingMoreBrowse || !state.browseHasNextPage) return
        val nextPage = state.browsePage + 1
        val query = state.browseQuery.trim()
        if (query.isEmpty()) return

        browseJob = viewModelScope.launch {
            localState.update { it.copy(isLoadingMoreBrowse = true, browseError = null) }
            when (val res = router.searchAnime(source.id, query, page = nextPage)) {
                is SourceResult.Success -> {
                    localState.update {
                        it.copy(
                            isLoadingMoreBrowse = false,
                            browseResults = (it.browseResults + res.data.items).distinctBy { item -> item.id },
                            browsePage = nextPage,
                            browseHasNextPage = res.data.hasNextPage
                        )
                    }
                }
                is SourceResult.Failure -> {
                    localState.update {
                        it.copy(
                            isLoadingMoreBrowse = false,
                            browseError = res.error.message
                        )
                    }
                }
            }
        }
    }

    fun removeSearchHistoryItem(query: String) {
        libraryStore.removeSearchQuery(query)
    }

    fun loadMoreSearch() {
        val state = uiState.value
        val source = state.selectedSource ?: return
        if (state.isSearching || state.isLoadingMoreSearch || !state.hasNextSearchPage) return
        val nextPage = state.searchPage + 1
        val query = state.searchQuery.trim()
        if (query.isEmpty()) return

        viewModelScope.launch {
            localState.update { it.copy(isLoadingMoreSearch = true, searchError = null) }
            when (val res = router.searchAnime(source.id, query, page = nextPage)) {
                is SourceResult.Success -> {
                    localState.update {
                        it.copy(
                            isLoadingMoreSearch = false,
                            searchResults = (it.searchResults + res.data.items).distinctBy { item -> item.id },
                            searchPage = nextPage,
                            hasNextSearchPage = res.data.hasNextPage
                        )
                    }
                }
                is SourceResult.Failure -> {
                    localState.update {
                        it.copy(
                            isLoadingMoreSearch = false,
                            searchError = res.error.message
                        )
                    }
                }
            }
        }
    }

    fun clearSearchHistory() {
        libraryStore.clearSearchHistory()
    }

    // Anime Details & Episodes

    fun openAniListAnime(media: AniListMedia) {
        val existingLink = libraryStore.getProviderSourceLink(media.id)
        if (existingLink != null) {
            val isLoaded = uiState.value.animeSources.any { it.id == existingLink.sourceId }
            if (isLoaded) {
                openAnime(existingLink.toAnimeSummary(), sourceNameHint = existingLink.sourceName, knownLink = existingLink)
                return
            }
        }
        enrichJob?.cancel()
        autoMatchJob?.cancel()
        val summary = AnimeSummary(
            id = "anilist:${media.id}",
            url = "https://anilist.co/anime/${media.id}",
            title = media.displayTitle,
            thumbnailUrl = media.coverImageUrl,
            sourceId = "anilist",
            mediaType = media.format,
            score = media.scoreOutOfTen
        )
        localState.update {
            it.copy(
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.AnimeDetailsRoute } + OtakuOverlay.AnimeDetailsRoute,
                currentAnime = summary,
                currentSourceName = if (existingLink != null) "${existingLink.sourceName} (unavailable)" else "AniList Catalog",
                currentAniListMedia = media,
                currentSourceLink = existingLink,
                isLinkedSourceUnavailable = existingLink != null,
                animeDetails = media.toAnimeDetails(summary),
                episodes = emptyList(),
                isLoadingDetails = false,
                isLoadingEpisodes = false,
                isEnrichingDetails = true,
                isAutoMatchingSource = false,
                detailsError = null,
                episodesError = null,
                streamResolutionError = null,
                showStreamPicker = false,
                resolvedStreams = emptyList(),
                resolvingEpisode = null
            )
        }
        enrichJob = viewModelScope.launch {
            val resolvedMedia = when (val res = aniListClient.fetchMediaDetails(media.id)) {
                is AniListResult.Success -> {
                    cacheKnownAniListMedia(res.data)
                    if (localState.value.currentAnime?.id == summary.id) {
                        localState.update {
                            it.copy(
                                currentAniListMedia = res.data,
                                animeDetails = res.data.toAnimeDetails(summary),
                                isEnrichingDetails = false
                            )
                        }
                    }
                    res.data
                }
                is AniListResult.Failure -> {
                    if (localState.value.currentAnime?.id == summary.id) {
                        localState.update { it.copy(isEnrichingDetails = false) }
                    }
                    media
                }
            }
            if (existingLink == null && localState.value.currentAnime?.id == summary.id) {
                tryAutoMatchForAniList(resolvedMedia)
            }
        }
    }

    private fun tryAutoMatchForAniList(media: AniListMedia) {
        val rawSources = uiState.value.animeSources
        if (rawSources.isEmpty()) return
        // Record stable activation order for any newly seen eligible sources
        cloudStreamManager.recordSourceActivatedOrder(rawSources.map { it.id })
        val orderedSources = com.jeiziproductions.yipyip.otaku.core.matching.SourcePriorityLogic.orderEligibleSources(
            sources = rawSources,
            globalPreferredSourceId = libraryStore.playerPrefs.value.preferredStreamingSourceId,
            installedOrderIds = cloudStreamManager.sourceInstallOrderIds.value,
            explicitPerAnimeSourceId = libraryStore.getProviderSourceLink(media.id)?.sourceId
        )
        val negChecked = autoMatchNegativeCache[media.id]
        if (negChecked != null && (System.currentTimeMillis() - negChecked) < AUTO_MATCH_NEGATIVE_TTL_MS) {
            return
        }
        autoMatchJob?.cancel()
        autoMatchJob = viewModelScope.launch {
            localState.update { it.copy(isAutoMatchingSource = true) }
            val variants = SourceMatcher.buildSearchVariants(media)
            val groups = mutableListOf<ProviderSearchGroup>()
            try {
                // Search eligible providers sequentially in priority order so the first reliable
                // matching provider wins without redundant requests across lower-priority sources.
                for (source in orderedSources) {
                    val sourceCandidates = mutableListOf<Pair<AnimeSummary, String>>()
                    var lastGroup: ProviderSearchGroup? = null
                    for (variant in variants) {
                        val res = kotlinx.coroutines.withTimeoutOrNull(AUTO_MATCH_SOURCE_TIMEOUT_MS) {
                            router.searchAnime(source.id, variant, page = 1)
                        }
                        when (res) {
                            is SourceResult.Success -> {
                                val distinct = res.data.items.distinctBy { it.id }
                                if (distinct.isNotEmpty()) {
                                    cloudStreamManager.markSourceFunctional(source.id)
                                }
                                lastGroup = ProviderSearchGroup(
                                    source = source,
                                    items = distinct,
                                    hasNextPage = res.data.hasNextPage
                                )
                                distinct.forEach { sourceCandidates += it to source.name }
                                val eval = SourceMatcher.evaluate(media, sourceCandidates)
                                if (eval is AutoMatchOutcome.Matched) {
                                    val best = eval.best
                                    val link = ProviderSourceLink(
                                        anilistId = media.id,
                                        sourceId = best.anime.sourceId,
                                        sourceName = best.sourceName,
                                        providerAnimeId = best.anime.id,
                                        providerUrl = best.anime.url,
                                        displayTitle = best.anime.title,
                                        thumbnailUrl = best.anime.thumbnailUrl,
                                        mediaType = best.anime.mediaType,
                                        matchMethod = MatchMethod.AUTO,
                                        confidence = best.score,
                                        verifiedAtMs = System.currentTimeMillis()
                                    )
                                    libraryStore.saveAniListProviderLink(link)
                                    if (localState.value.currentAniListMedia?.id == media.id) {
                                        localState.update { it.copy(isAutoMatchingSource = false, currentSourceLink = link) }
                                        openAnime(best.anime, sourceNameHint = best.sourceName, knownLink = link)
                                    }
                                    return@launch
                                }
                            }
                            is SourceResult.Failure -> {
                                if (lastGroup == null) {
                                    lastGroup = ProviderSearchGroup(source = source, error = res.error.message)
                                }
                            }
                            null -> {
                                if (lastGroup == null) {
                                    lastGroup = ProviderSearchGroup(source = source, error = "Search timed out.")
                                }
                            }
                        }
                    }
                    lastGroup?.let { groups += it }
                }
                autoMatchNegativeCache[media.id] = System.currentTimeMillis()
                if (localState.value.currentAniListMedia?.id == media.id) {
                    localState.update {
                        it.copy(
                            isAutoMatchingSource = false,
                            findSourceGroups = groups
                        )
                    }
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Throwable) {
                if (localState.value.currentAniListMedia?.id == media.id) {
                    localState.update { it.copy(isAutoMatchingSource = false) }
                }
            }
        }
    }

    fun openAnime(
        anime: AnimeSummary,
        sourceNameHint: String? = null,
        knownLink: ProviderSourceLink? = null
    ) {
        if (anime.sourceId == "anilist") {
            val id = anime.id.removePrefix("anilist:").toIntOrNull()
            if (id != null) {
                openAniListAnime(
                    AniListMedia(
                        id = id,
                        titleRomaji = anime.title,
                        coverImageUrl = anime.thumbnailUrl,
                        format = anime.mediaType
                    )
                )
            }
            return
        }
        val resolvedSourceName = sourceNameHint
            ?: uiState.value.animeSources.firstOrNull { it.id == anime.sourceId }?.name
            ?: anime.sourceId.substringAfterLast(':')

        enrichJob?.cancel()
        autoMatchJob?.cancel()
        val cachedAniListId = knownLink?.anilistId ?: libraryStore.getCachedAniListId(anime.id)
        val resolvedLink = knownLink ?: cachedAniListId?.let { libraryStore.getProviderSourceLink(it) }
        val preservedAniList = localState.value.currentAniListMedia?.takeIf { it.id == cachedAniListId }
        // Seed details with already-loaded AniList metadata immediately so Relations/Recommendations/Cast never vanish
        val seededDetails = preservedAniList?.toAnimeDetails(anime)?.copy(isAniListOnly = false)
        localState.update {
            it.copy(
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.AnimeDetailsRoute } + OtakuOverlay.AnimeDetailsRoute,
                currentAnime = anime,
                currentSourceName = resolvedSourceName,
                currentAniListMedia = preservedAniList,
                currentSourceLink = resolvedLink,
                isLinkedSourceUnavailable = false,
                isAutoMatchingSource = false,
                animeDetails = seededDetails,
                episodes = emptyList(),
                isLoadingDetails = true,
                isLoadingEpisodes = true,
                isEnrichingDetails = false,
                detailsError = null,
                detailsErrorInfo = null,
                episodesError = null,
                episodesErrorInfo = null,
                streamResolutionError = null,
                showStreamPicker = false,
                resolvedStreams = emptyList(),
                resolvingEpisode = null
            )
        }

        viewModelScope.launch {
            // Safe automatic recovery if an installed, previously approved extension isn't registered yet.
            val restored = cloudStreamManager.tryRestoreProviderForSource(anime.sourceId, allowUnapproved = false)
            if (restored) {
                val refreshedName = uiState.value.animeSources.firstOrNull { it.id == anime.sourceId }?.name
                if (!refreshedName.isNullOrBlank()) {
                    localState.update { it.copy(currentSourceName = refreshedName, isLinkedSourceUnavailable = false) }
                }
            }

            var loadedDetails: AnimeDetails? = null
            when (val detailsRes = router.getAnimeDetails(anime.sourceId, anime)) {
                is SourceResult.Success -> {
                    cloudStreamManager.markSourceFunctional(anime.sourceId)
                    loadedDetails = detailsRes.data
                    localState.update { state ->
                        val activeAl = state.currentAniListMedia
                        val merged = if (activeAl != null && activeAl.id == cachedAniListId) {
                            detailsRes.data.mergeWithAniList(activeAl)
                        } else {
                            detailsRes.data
                        }
                        state.copy(
                            isLoadingDetails = false,
                            animeDetails = merged,
                            detailsError = null,
                            detailsErrorInfo = null
                        )
                    }
                }
                is SourceResult.Failure -> {
                    localState.update {
                        it.copy(
                            isLoadingDetails = false,
                            isLinkedSourceUnavailable = detailsRes.error.category == SourceErrorCategory.NOT_FOUND,
                            detailsError = detailsRes.error.message,
                            detailsErrorInfo = detailsRes.error
                        )
                    }
                }
            }

            // Reuses the adapter's 60s in-memory load() cache when details succeeded.
            when (val epRes = router.getEpisodes(anime.sourceId, anime)) {
                is SourceResult.Success -> {
                    if (epRes.data.isNotEmpty()) {
                        cloudStreamManager.markSourceFunctional(anime.sourceId)
                    }
                    localState.update {
                        it.copy(
                            isLoadingEpisodes = false,
                            episodes = epRes.data,
                            episodesError = null,
                            episodesErrorInfo = null
                        )
                    }
                }
                is SourceResult.Failure -> {
                    localState.update {
                        it.copy(
                            isLoadingEpisodes = false,
                            isLinkedSourceUnavailable = epRes.error.category == SourceErrorCategory.NOT_FOUND,
                            episodesError = epRes.error.message,
                            episodesErrorInfo = epRes.error
                        )
                    }
                }
            }

            // Enrich non-blocking with AniList metadata (never overwrites CloudStream URLs or episodes).
            enrichCurrentAnimeWithAniList(anime, loadedDetails)
        }
    }

    private fun enrichCurrentAnimeWithAniList(anime: AnimeSummary, details: AnimeDetails?) {
        enrichJob?.cancel()
        enrichJob = viewModelScope.launch {
            localState.update { it.copy(isEnrichingDetails = true) }
            val cachedId = libraryStore.getCachedAniListId(anime.id)
            val result = if (cachedId != null) {
                aniListClient.fetchMediaDetails(cachedId)
            } else {
                aniListClient.findConservativeMatch(
                    title = details?.title ?: anime.title,
                    altTitles = details?.alternativeTitles.orEmpty(),
                    year = details?.year,
                    mediaType = details?.mediaType ?: anime.mediaType
                )
            }
            val matched = when (result) {
                is AniListResult.Success -> result.data
                is AniListResult.Failure -> null
            }
            if (matched != null && localState.value.currentAnime?.id == anime.id) {
                libraryStore.saveAniListMapping(anime.id, matched.id)
                localState.update { state ->
                    state.copy(
                        currentAniListMedia = matched,
                        animeDetails = state.animeDetails?.mergeWithAniList(matched)
                            ?: matched.toAnimeDetails(anime).copy(isAniListOnly = false),
                        isEnrichingDetails = false
                    )
                }
            } else if (localState.value.currentAnime?.id == anime.id) {
                localState.update { it.copy(isEnrichingDetails = false) }
            }
        }
    }

    fun openCorrectMatchSheet() {
        val seed = localState.value.animeDetails?.title ?: localState.value.currentAnime?.title.orEmpty()
        localState.update {
            it.copy(
                showCorrectMatchSheet = true,
                correctMatchQuery = seed,
                correctMatchResults = emptyList()
            )
        }
        if (seed.isNotBlank()) searchAniListMatches(seed)
    }

    fun dismissCorrectMatchSheet() {
        correctMatchJob?.cancel()
        localState.update { it.copy(showCorrectMatchSheet = false, isSearchingCorrectMatch = false) }
    }

    fun searchAniListMatches(query: String) {
        localState.update { it.copy(correctMatchQuery = query) }
        correctMatchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            localState.update { it.copy(correctMatchResults = emptyList(), isSearchingCorrectMatch = false) }
            return
        }
        correctMatchJob = viewModelScope.launch {
            localState.update { it.copy(isSearchingCorrectMatch = true) }
            when (val res = aniListClient.searchSuggestions(trimmed, page = 1, perPage = 10)) {
                is AniListResult.Success -> localState.update {
                    it.copy(correctMatchResults = res.data.items, isSearchingCorrectMatch = false)
                }
                is AniListResult.Failure -> localState.update {
                    it.copy(correctMatchResults = emptyList(), isSearchingCorrectMatch = false)
                }
            }
        }
    }

    fun applyAniListMatch(media: AniListMedia) {
        val anime = localState.value.currentAnime ?: return
        dismissCorrectMatchSheet()
        libraryStore.saveAniListMapping(anime.id, media.id)
        localState.update { it.copy(isEnrichingDetails = true, currentAniListMedia = media) }
        viewModelScope.launch {
            val full = when (val res = aniListClient.fetchMediaDetails(media.id)) {
                is AniListResult.Success -> {
                    cacheKnownAniListMedia(res.data)
                    res.data
                }
                is AniListResult.Failure -> media
            }
            if (localState.value.currentAnime?.id == anime.id) {
                localState.update { state ->
                    state.copy(
                        currentAniListMedia = full,
                        animeDetails = if (state.animeDetails?.isAniListOnly == true) {
                            full.toAnimeDetails(anime)
                        } else {
                            state.animeDetails?.mergeWithAniList(full) ?: full.toAnimeDetails(anime).copy(isAniListOnly = false)
                        },
                        isEnrichingDetails = false
                    )
                }
            }
        }
    }

    fun openFindSources(overrideQuery: String? = null) {
        val sources = uiState.value.animeSources
        val query = (overrideQuery
            ?: localState.value.currentAniListMedia?.displayTitle
            ?: localState.value.animeDetails?.title
            ?: localState.value.currentAnime?.title
            ?: "").trim()
        if (query.isEmpty()) return
        findSourcesJob?.cancel()
        val initial = sources.map { ProviderSearchGroup(source = it, isLoading = true) }
        localState.update {
            it.copy(
                showFindSourcesSheet = true,
                findSourceQuery = query,
                findSourceGroups = initial,
                isFindingSources = sources.isNotEmpty()
            )
        }
        if (sources.isEmpty()) return
        val semaphore = Semaphore(MULTI_SEARCH_CONCURRENCY)
        findSourcesJob = viewModelScope.launch {
            try {
                coroutineScope {
                    sources.map { source ->
                        async {
                            semaphore.withPermit {
                                val res = router.searchAnime(source.id, query, page = 1)
                                val updated = when (res) {
                                    is SourceResult.Success -> {
                                        if (res.data.items.isNotEmpty()) cloudStreamManager.markSourceFunctional(source.id)
                                        ProviderSearchGroup(
                                            source = source,
                                            items = res.data.items.distinctBy { it.id },
                                            hasNextPage = res.data.hasNextPage,
                                            isLoading = false
                                        )
                                    }
                                    is SourceResult.Failure -> ProviderSearchGroup(
                                        source = source,
                                        isLoading = false,
                                        error = res.error.message
                                    )
                                }
                                localState.update { st ->
                                    st.copy(
                                        findSourceGroups = st.findSourceGroups.map { g ->
                                            if (g.source.id == source.id) updated else g
                                        }
                                    )
                                }
                            }
                        }
                    }.awaitAll()
                }
            } catch (c: CancellationException) {
                throw c
            } finally {
                localState.update { it.copy(isFindingSources = false) }
            }
        }
    }

    fun updateFindSourceQuery(query: String) {
        localState.update { it.copy(findSourceQuery = query) }
        findSourcesDebounceJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        findSourcesDebounceJob = viewModelScope.launch {
            delay(400L)
            if (localState.value.showFindSourcesSheet && localState.value.findSourceQuery.trim() == trimmed) {
                executeFindSourcesSearch(trimmed)
            }
        }
    }

    private fun executeFindSourcesSearch(query: String) {
        val sources = uiState.value.animeSources
        if (sources.isEmpty() || query.isBlank()) return
        findSourcesJob?.cancel()
        val existingById = localState.value.findSourceGroups.associateBy { it.source.id }
        localState.update {
            it.copy(
                findSourceGroups = sources.map { s ->
                    existingById[s.id]?.copy(isLoading = true, error = null)
                        ?: ProviderSearchGroup(source = s, isLoading = true)
                },
                isFindingSources = true
            )
        }
        val semaphore = Semaphore(MULTI_SEARCH_CONCURRENCY)
        findSourcesJob = viewModelScope.launch {
            try {
                coroutineScope {
                    sources.map { source ->
                        async {
                            semaphore.withPermit {
                                val res = router.searchAnime(source.id, query, page = 1)
                                val updated = when (res) {
                                    is SourceResult.Success -> {
                                        if (res.data.items.isNotEmpty()) cloudStreamManager.markSourceFunctional(source.id)
                                        ProviderSearchGroup(
                                            source = source,
                                            items = res.data.items.distinctBy { it.id },
                                            hasNextPage = res.data.hasNextPage,
                                            isLoading = false
                                        )
                                    }
                                    is SourceResult.Failure -> ProviderSearchGroup(
                                        source = source,
                                        isLoading = false,
                                        error = res.error.message
                                    )
                                }
                                localState.update { st ->
                                    st.copy(
                                        findSourceGroups = st.findSourceGroups.map { g ->
                                            if (g.source.id == source.id) updated else g
                                        }
                                    )
                                }
                            }
                        }
                    }.awaitAll()
                }
            } catch (c: CancellationException) {
                throw c
            } finally {
                localState.update { it.copy(isFindingSources = false) }
            }
        }
    }

    fun clearSourceAndRetryAutoMatch() {
        val media = localState.value.currentAniListMedia ?: return
        autoMatchNegativeCache.remove(media.id)
        libraryStore.clearAniListProviderLink(media.id)
        dismissFindSourcesSheet()
        openAniListAnime(media)
    }

    fun dismissFindSourcesSheet() {
        findSourcesDebounceJob?.cancel()
        findSourcesJob?.cancel()
        localState.update { it.copy(showFindSourcesSheet = false, isFindingSources = false) }
    }

    fun selectFoundProviderSource(match: AnimeSummary, sourceName: String) {
        val anilistId = localState.value.currentAniListMedia?.id
            ?: localState.value.animeDetails?.anilistId
        dismissFindSourcesSheet()
        val link = anilistId?.let {
            ProviderSourceLink(
                anilistId = it,
                sourceId = match.sourceId,
                sourceName = sourceName,
                providerAnimeId = match.id,
                providerUrl = match.url,
                displayTitle = match.title,
                thumbnailUrl = match.thumbnailUrl,
                mediaType = match.mediaType,
                matchMethod = MatchMethod.MANUAL,
                confidence = 100,
                verifiedAtMs = System.currentTimeMillis()
            ).also(libraryStore::saveAniListProviderLink)
        }
        openAnime(match, sourceNameHint = sourceName, knownLink = link)
    }

    private fun AniListMedia.toAnimeDetails(summary: AnimeSummary): AnimeDetails = AnimeDetails(
        id = summary.id,
        url = summary.url,
        title = displayTitle,
        description = cleanDescription,
        genres = genres,
        status = status?.replace('_', ' ')?.lowercase()?.replaceFirstChar { it.uppercase() },
        thumbnailUrl = coverImageUrl ?: summary.thumbnailUrl,
        backgroundPosterUrl = bannerImageUrl,
        alternativeTitles = allTitles.filterNot { it.equals(displayTitle, ignoreCase = true) },
        year = seasonYear,
        score = scoreOutOfTen,
        durationMinutes = durationMinutes,
        actors = characters,
        recommendations = (
            relations.map { rel ->
                AnimeSummary(
                    id = "anilist:${rel.id}",
                    url = "https://anilist.co/anime/${rel.id}",
                    title = rel.displayTitle,
                    thumbnailUrl = rel.coverImageUrl,
                    sourceId = "anilist",
                    mediaType = rel.format,
                    relationType = rel.relationType,
                    score = rel.scoreOutOfTen
                )
            } + recommendations.map { rec ->
                AnimeSummary(
                    id = "anilist:${rec.id}",
                    url = "https://anilist.co/anime/${rec.id}",
                    title = rec.displayTitle,
                    thumbnailUrl = rec.coverImageUrl,
                    sourceId = "anilist",
                    mediaType = rec.format,
                    relationType = null,
                    score = rec.scoreOutOfTen
                )
            }
        ).distinctBy { it.id },
        nextAiring = nextAiring,
        anilistId = id,
        studios = studios,
        seasonLabel = seasonLabel,
        isAniListOnly = true,
        sourceId = summary.sourceId,
        mediaType = format ?: summary.mediaType
    )

    private fun AnimeDetails.mergeWithAniList(media: AniListMedia): AnimeDetails {
        val aniListRelations = media.relations.map { rel ->
            AnimeSummary(
                id = "anilist:${rel.id}",
                url = "https://anilist.co/anime/${rel.id}",
                title = rel.displayTitle,
                thumbnailUrl = rel.coverImageUrl,
                sourceId = "anilist",
                mediaType = rel.format,
                relationType = rel.relationType,
                score = rel.scoreOutOfTen
            )
        }
        val aniListRecs = media.recommendations.map { rec ->
            AnimeSummary(
                id = "anilist:${rec.id}",
                url = "https://anilist.co/anime/${rec.id}",
                title = rec.displayTitle,
                thumbnailUrl = rec.coverImageUrl,
                sourceId = "anilist",
                mediaType = rec.format,
                relationType = null,
                score = rec.scoreOutOfTen
            )
        }
        val mergedRelatedAndRecs = (aniListRelations + aniListRecs + recommendations)
            .distinctBy { it.id }

        return copy(
            description = if (description.isNullOrBlank()) media.cleanDescription else description,
            genres = if (genres.isEmpty()) media.genres else genres,
            status = status ?: media.status?.replace('_', ' ')?.lowercase()?.replaceFirstChar { it.uppercase() },
            thumbnailUrl = thumbnailUrl ?: media.coverImageUrl,
            backgroundPosterUrl = backgroundPosterUrl ?: media.bannerImageUrl,
            alternativeTitles = (alternativeTitles + media.allTitles)
                .filter { it.isNotBlank() && !it.equals(title, ignoreCase = true) }
                .distinct(),
            year = year ?: media.seasonYear,
            score = score ?: media.scoreOutOfTen,
            durationMinutes = durationMinutes ?: media.durationMinutes,
            actors = if (actors.isEmpty()) media.characters else actors,
            recommendations = mergedRelatedAndRecs,
            nextAiring = nextAiring ?: media.nextAiring,
            anilistId = media.id,
            studios = if (studios.isEmpty()) media.studios else studios,
            seasonLabel = seasonLabel ?: media.seasonLabel
        )
    }

    fun retryLoadEpisodes() {
        val anime = localState.value.currentAnime ?: return
        viewModelScope.launch {
            localState.update { it.copy(isLoadingEpisodes = true, episodesError = null, episodesErrorInfo = null) }
            val restored = cloudStreamManager.tryRestoreProviderForSource(anime.sourceId, allowUnapproved = false)
            if (restored) {
                localState.update { it.copy(isLinkedSourceUnavailable = false) }
            }
            when (val epRes = router.getEpisodes(anime.sourceId, anime)) {
                is SourceResult.Success -> localState.update {
                    it.copy(
                        isLoadingEpisodes = false,
                        isLinkedSourceUnavailable = false,
                        episodes = epRes.data,
                        episodesError = null,
                        episodesErrorInfo = null
                    )
                }
                is SourceResult.Failure -> localState.update {
                    it.copy(
                        isLoadingEpisodes = false,
                        isLinkedSourceUnavailable = epRes.error.category == SourceErrorCategory.NOT_FOUND,
                        episodesError = epRes.error.message,
                        episodesErrorInfo = epRes.error
                    )
                }
            }
        }
    }

    /**
     * Explicit user tap on "Load Extension" from the friendly source recovery card.
     * Attempts to load the installed matching plugin; if unavailable, navigates to Extensions
     * without losing saved library/history data.
     */
    fun loadExtensionForCurrentAnime() {
        val anime = localState.value.currentAnime ?: return
        viewModelScope.launch {
            localState.update { it.copy(isLoadingEpisodes = true, episodesError = null, episodesErrorInfo = null) }
            val restored = cloudStreamManager.tryRestoreProviderForSource(anime.sourceId, allowUnapproved = true)
            if (restored) {
                localState.update { it.copy(isLinkedSourceUnavailable = false) }
                retryLoadEpisodes()
            } else {
                localState.update {
                    it.copy(
                        isLoadingEpisodes = false,
                        overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.ExtensionsRoute } + OtakuOverlay.ExtensionsRoute
                    )
                }
            }
        }
    }

    fun openExtensionsFromDetails() {
        openExtensions()
    }

    fun openExtensions() {
        localState.update {
            it.copy(
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.ExtensionsRoute } + OtakuOverlay.ExtensionsRoute
            )
        }
    }

    fun openSettings(initialCategory: String? = null) {
        localState.update {
            it.copy(
                settingsInitialCategory = initialCategory,
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.SettingsRoute } + OtakuOverlay.SettingsRoute
            )
        }
    }

    fun openReminderSettings() {
        openSettings(initialCategory = "NOTIFICATIONS_REMINDERS")
    }

    fun openSubtitleSettings() {
        localState.update {
            it.copy(
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.SubtitleSettingsRoute } + OtakuOverlay.SubtitleSettingsRoute
            )
        }
    }

    fun openAbout() {
        localState.update {
            it.copy(
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.AboutRoute } + OtakuOverlay.AboutRoute
            )
        }
    }

    fun openHelpCenter() {
        localState.update {
            it.copy(
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.HelpCenterRoute } + OtakuOverlay.HelpCenterRoute
            )
        }
    }

    fun openData() {
        localState.update {
            it.copy(
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.DataRoute } + OtakuOverlay.DataRoute
            )
        }
    }

    fun openRecommendations(
        initialTab: com.jeiziproductions.yipyip.otaku.ui.screens.RecommendationsTab =
            com.jeiziproductions.yipyip.otaku.ui.screens.RecommendationsTab.FOR_YOU
    ) {
        localState.update {
            it.copy(
                recommendationsInitialTab = initialTab,
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.RecommendationsRoute } + OtakuOverlay.RecommendationsRoute
            )
        }
    }

    fun markRecommendationInterested(media: AniListMedia) {
        val snap = RecommendationSnapshot.from(media)
        recommendationStore?.markInterested(snap)
        knownAniListMedia.update { it + (media.id to media) }
    }

    fun removeRecommendationInterested(anilistId: Int) {
        recommendationStore?.removeInterested(anilistId)
    }

    fun markRecommendationNotForMe(media: AniListMedia) {
        val snap = RecommendationSnapshot.from(media)
        recommendationStore?.markNotForMe(snap)
    }

    fun undoRecommendationNotForMe(anilistId: Int) {
        recommendationStore?.undoNotForMe(anilistId)
    }

    fun clearRecommendationFeedback() {
        recommendationStore?.clearAllFeedback()
    }

    fun hideRecommendationGroup(group: BecauseYouWatchedGroup) {
        val snap = group.toSnapshot() ?: return
        recommendationStore?.hideGroup(snap)
    }

    fun restoreRecommendationGroup(anilistId: Int) {
        recommendationStore?.restoreGroup(anilistId)
    }

    fun openRecommendationAnchorAnime(anilistId: Int, fallbackTitle: String, coverUrl: String? = null) {
        val existing = knownAniListMedia.value[anilistId]
        val media = existing ?: AniListMedia(
            id = anilistId,
            titleRomaji = fallbackTitle,
            titleEnglish = fallbackTitle,
            coverImageUrl = coverUrl
        )
        openAniListAnime(media)
    }

    fun saveRecommendationToWatchlist(media: AniListMedia) {
        val existing = libraryStore.findSavedEntry("anilist:${media.id}", anilistId = media.id)
        if (existing != null) return
        val summary = AnimeSummary(
            id = "anilist:${media.id}",
            url = "https://anilist.co/anime/${media.id}",
            title = media.displayTitle,
            thumbnailUrl = media.coverImageUrl,
            sourceId = "anilist",
            mediaType = media.format
        )
        libraryStore.setLibraryStatus(
            anime = summary,
            sourceName = "AniList Catalog",
            status = LibraryStatus.PLAN_TO_WATCH,
            anilistId = media.id
        )
    }

    fun setPersonalizedRecommendationsEnabled(enabled: Boolean) {
        recommendationStore?.setPersonalizedEnabled(enabled)
    }

    fun setSurpriseRecommendationsEnabled(enabled: Boolean) {
        recommendationStore?.setSurpriseEnabled(enabled)
    }

    fun recordSurpriseRecommendationShown() {
        recommendationStore?.recordSurpriseShown()
    }

    fun cacheKnownAniListMedia(media: AniListMedia) {
        if (media.id <= 0) return
        knownAniListMedia.update { current ->
            val prev = current[media.id]
            if (prev == null || media.recommendations.size >= prev.recommendations.size) {
                current + (media.id to media)
            } else {
                current
            }
        }
    }

    fun openWatchlistReminders() {
        localState.update {
            it.copy(
                overlayStack = it.overlayStack.filterNot { o -> o == OtakuOverlay.WatchlistRemindersRoute } + OtakuOverlay.WatchlistRemindersRoute
            )
        }
    }

    fun setReminderNotificationsEnabled(enabled: Boolean) {
        reminderStore?.setNotificationsEnabled(enabled)
    }

    fun setReminderWatchingThresholdDays(days: Int) {
        reminderStore?.setWatchingThresholdDays(days)
    }

    fun setReminderPlanToWatchThresholdDays(days: Int) {
        reminderStore?.setPlanToWatchThresholdDays(days)
    }

    fun setReminderFrequencyDays(days: Int) {
        reminderStore?.setFrequencyDays(days)
    }

    fun snoozeReminder(animeKey: String, days: Int) {
        reminderStore?.snooze(animeKey, days)
    }

    fun unsnoozeReminder(animeKey: String) {
        reminderStore?.clearSnooze(animeKey)
    }

    fun suppressReminder(animeKey: String) {
        reminderStore?.suppress(animeKey)
    }

    fun clearSuppressedReminders() {
        reminderStore?.clearAllSuppressed()
    }

    fun markSavedAnimeOnHold(entry: SavedAnimeEntry) {
        libraryStore.setLibraryStatus(
            anime = entry.toAnimeSummary(),
            sourceName = entry.sourceName,
            status = LibraryStatus.ON_HOLD,
            anilistId = entry.anilistId
        )
    }

    fun handleReminderDeepLink(animeId: String?, anilistId: Int?) {
        if (animeId.isNullOrBlank() && (anilistId == null || anilistId <= 0)) return
        val match = libraryStore.savedAnime.value.firstOrNull {
            (!animeId.isNullOrBlank() && it.id == animeId) ||
                (anilistId != null && anilistId > 0 && it.anilistId == anilistId)
        } ?: return
        openAnime(match.toAnimeSummary(), sourceNameHint = match.sourceName)
    }

    fun saveHomeSectionOrder(order: List<HomeSectionId>) {
        libraryStore.saveHomeSectionOrder(order)
    }

    fun saveHomeLayout(order: List<HomeSectionId>, hidden: Set<HomeSectionId>) {
        libraryStore.saveHomeLayout(order, hidden)
    }

    fun resetHomeSectionOrder() {
        libraryStore.resetHomeSectionOrder()
    }

    fun computeViewingStats(): ViewingStats = libraryStore.computeViewingStats()

    fun openHelp(topic: com.jeiziproductions.yipyip.otaku.ui.screens.HelpTopic) {
        localState.update {
            it.copy(
                overlayStack = it.overlayStack.filterNot { o -> o is OtakuOverlay.HelpRoute } + OtakuOverlay.HelpRoute(topic)
            )
        }
    }

    fun setDeveloperModeEnabled(enabled: Boolean) {
        val current = libraryStore.playerPrefs.value
        if (current.developerModeEnabled == enabled) return
        libraryStore.updatePlayerPrefs(current.copy(developerModeEnabled = enabled))
    }

    fun clearMetadataCache() {
        aniListClient.clearCache()
    }

    /**
     * Safely restores installed, compatible, previously approved extensions whose providers
     * are not yet registered. Never downloads or executes unapproved plugins.
     */
    fun restoreActiveExtensions() {
        viewModelScope.launch {
            cloudStreamManager.autoRestoreApprovedPlugins(forceRetry = true)
        }
    }

    fun toggleSavedCurrentAnime() {
        val anime = localState.value.currentAnime ?: return
        val sourceName = localState.value.currentSourceName.ifBlank { anime.sourceId }
        val details = localState.value.animeDetails
        val anilistId = details?.anilistId ?: localState.value.currentAniListMedia?.id
        val merged = if (details != null) {
            anime.copy(
                title = details.title.ifBlank { anime.title },
                thumbnailUrl = details.thumbnailUrl ?: anime.thumbnailUrl,
                mediaType = details.mediaType ?: anime.mediaType
            )
        } else {
            anime
        }
        libraryStore.toggleSaved(merged, sourceName, anilistId = anilistId)
    }

    fun setAutoLibraryStatusForCurrentAnime() {
        val state = localState.value
        val anime = state.currentAnime ?: return
        val sourceName = state.currentSourceName.ifBlank { anime.sourceId }
        val details = state.animeDetails
        val anilistId = details?.anilistId ?: state.currentAniListMedia?.id
        val merged = if (details != null) {
            anime.copy(
                title = details.title.ifBlank { anime.title },
                thumbnailUrl = details.thumbnailUrl ?: anime.thumbnailUrl,
                mediaType = details.mediaType ?: anime.mediaType
            )
        } else anime
        val media = state.currentAniListMedia
        libraryStore.setAutoLibraryStatus(
            anime = merged,
            sourceName = sourceName,
            anilistId = anilistId,
            knownTotalEpisodes = media?.episodes?.takeIf { it > 0 },
            isSeasonFinishedAiring = AutoStatusLogic.isSeasonFinishedAiring(media?.status)
        )
    }

    fun setLibraryStatusForCurrentAnime(status: LibraryStatus) {
        val anime = localState.value.currentAnime ?: return
        val sourceName = localState.value.currentSourceName.ifBlank { anime.sourceId }
        val details = localState.value.animeDetails
        val anilistId = details?.anilistId ?: localState.value.currentAniListMedia?.id
        val merged = if (details != null) {
            anime.copy(
                title = details.title.ifBlank { anime.title },
                thumbnailUrl = details.thumbnailUrl ?: anime.thumbnailUrl,
                mediaType = details.mediaType ?: anime.mediaType
            )
        } else anime
        libraryStore.setLibraryStatus(merged, sourceName, status, anilistId = anilistId)
    }

    fun clearLibraryStatusForCurrentAnime() {
        val anime = localState.value.currentAnime ?: return
        val anilistId = localState.value.animeDetails?.anilistId ?: localState.value.currentAniListMedia?.id
        libraryStore.clearLibraryStatus(anime.id, anilistId)
    }

    fun changeWatchlistStatus(entry: SavedAnimeEntry, status: LibraryStatus) {
        libraryStore.setLibraryStatus(
            anime = entry.toAnimeSummary(),
            sourceName = entry.sourceName,
            status = status,
            anilistId = entry.anilistId
        )
    }

    fun removeFromWatchlist(entry: SavedAnimeEntry) {
        libraryStore.clearLibraryStatus(entry.id, entry.anilistId)
    }

    fun restoreWatchlistEntry(entry: SavedAnimeEntry) {
        libraryStore.restoreWatchlistEntry(entry)
    }

    fun toggleFavoriteCurrentAnime() {
        val anime = localState.value.currentAnime ?: return
        val sourceName = localState.value.currentSourceName.ifBlank { anime.sourceId }
        val details = localState.value.animeDetails
        val anilistId = details?.anilistId ?: localState.value.currentAniListMedia?.id
        val merged = if (details != null) {
            anime.copy(
                title = details.title.ifBlank { anime.title },
                thumbnailUrl = details.thumbnailUrl ?: anime.thumbnailUrl,
                mediaType = details.mediaType ?: anime.mediaType
            )
        } else anime
        libraryStore.toggleFavorite(merged, sourceName, anilistId = anilistId)
    }

    fun removeSavedAnime(animeId: String) {
        libraryStore.removeSaved(animeId)
    }

    fun removeHistoryEntry(animeId: String) {
        libraryStore.removeHistory(animeId)
    }

    fun clearWatchHistory() {
        libraryStore.clearHistory()
    }

    fun removeWatchHistoryEntry(entry: WatchHistoryEntry) {
        libraryStore.removeWatchHistoryEntry(entry)
    }

    fun restoreWatchHistoryEntry(entry: WatchHistoryEntry) {
        libraryStore.restoreWatchHistoryEntry(entry)
    }

    fun dismissFromContinueWatching(entry: WatchHistoryEntry) {
        libraryStore.dismissFromContinueWatching(entry)
    }

    fun restoreToContinueWatching(entry: WatchHistoryEntry) {
        libraryStore.restoreToContinueWatching(entry)
    }

    fun togglePinnedAnime(entry: PinnedAnimeEntry) {
        libraryStore.togglePinnedAnime(entry)
    }

    fun unpinAnime(canonicalKey: String) {
        libraryStore.unpinAnime(canonicalKey)
    }

    // Stream Resolution & Playback

    fun resolveEpisode(
        episode: AnimeEpisode,
        animeOverride: AnimeSummary? = null,
        dubFilter: String? = episode.dubStatus,
        seasonFilter: Int? = null,
        forceShowPicker: Boolean = false
    ) {
        val anime = animeOverride ?: localState.value.currentAnime ?: return
        if (!forceShowPicker) {
            playEpisodeAuto(
                episode = episode,
                anime = anime,
                dubFilter = dubFilter ?: episode.dubStatus,
                seasonFilter = seasonFilter
            )
            return
        }
        viewModelScope.launch {
            localState.update {
                it.copy(
                    currentAnime = anime,
                    resolvingEpisode = episode,
                    activeDubFilter = dubFilter ?: episode.dubStatus,
                    activeSeasonFilter = seasonFilter,
                    resolvedStreams = emptyList(),
                    streamResolutionError = null,
                    showStreamPicker = true
                )
            }
            when (val res = router.resolveStreams(anime.sourceId, episode)) {
                is SourceResult.Success -> {
                    if (res.data.isNotEmpty()) {
                        cloudStreamManager.markSourceFunctional(anime.sourceId)
                    }
                    localState.update {
                        it.copy(
                            resolvedStreams = res.data,
                            streamResolutionError = if (res.data.isEmpty()) "No playable streams were returned for this episode." else null
                        )
                    }
                }
                is SourceResult.Failure -> {
                    localState.update {
                        it.copy(
                            resolvedStreams = emptyList(),
                            streamResolutionError = res.error.message
                        )
                    }
                }
            }
        }
    }

    private fun currentCanonicalAnimeKey(anime: AnimeSummary): String {
        val latest = localState.value
        val anilistId = latest.animeDetails?.anilistId ?: latest.currentAniListMedia?.id
        return EpisodeCompletionLogic.canonicalAnimeKey(
            anilistId = anilistId,
            sourceId = anime.sourceId,
            animeId = anime.id
        )
    }

    /**
     * Normal automatic playback flow: navigates straight into the player, matches the saved
     * last working server for this anime + source + sub/dub variant, and begins playback
     * without showing the Choose a Stream sheet.
     */
    private fun playEpisodeAuto(
        episode: AnimeEpisode,
        anime: AnimeSummary,
        dubFilter: String?,
        seasonFilter: Int?
    ) {
        playEpisodeJob?.cancel()
        val generation = ++playEpisodeGeneration
        failedStreamUrlsForEpisode.clear()

        val stateNow = localState.value
        val animePrefs = libraryStore.getAnimePlaybackPrefs(anime.id)
        val effectiveQuality = animePrefs.preferredQuality ?: stateNow.playerPrefs.preferredQuality
        val globalPreferredHost = animePrefs.preferredServerHost ?: stateNow.playerPrefs.preferredServerHost
        val canonicalKey = currentCanonicalAnimeKey(anime)
        val savedServer = libraryStore.getLastWorkingServer(canonicalKey, anime.sourceId, dubFilter ?: episode.dubStatus)

        localState.update { state ->
            state.copy(
                currentAnime = anime,
                showStreamPicker = false,
                activeEpisode = episode,
                activeDubFilter = dubFilter ?: episode.dubStatus,
                activeSeasonFilter = seasonFilter ?: state.activeSeasonFilter,
                activeStream = null,
                resolvedStreams = emptyList(),
                resumePositionMs = 0L,
                isSwitchingEpisode = true,
                loadingEpisode = episode,
                episodeLoadError = null,
                failedEpisode = null,
                streamResolutionError = null,
                overlayStack = state.overlayStack.filterNot { o -> o == OtakuOverlay.PlayerRoute } + OtakuOverlay.PlayerRoute
            )
        }

        playEpisodeJob = viewModelScope.launch {
            try {
                when (val res = router.resolveStreams(anime.sourceId, episode)) {
                    is SourceResult.Success -> {
                        if (generation != playEpisodeGeneration) return@launch
                        if (res.data.isNotEmpty()) {
                            cloudStreamManager.markSourceFunctional(anime.sourceId)
                        }
                        val best = com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerLogic.selectBestCandidate(
                            candidates = res.data,
                            savedServer = savedServer,
                            preferredQuality = effectiveQuality,
                            globalPreferredHost = globalPreferredHost
                        )
                        if (best != null) {
                            val latest = localState.value
                            val anilistId = latest.animeDetails?.anilistId ?: latest.currentAniListMedia?.id
                            val resumeMs = libraryStore.getCanonicalResumePositionMs(
                                animeId = anime.id,
                                sourceId = anime.sourceId,
                                episode = episode,
                                anilistId = anilistId
                            )
                            localState.update {
                                if (generation != playEpisodeGeneration) it
                                else it.copy(
                                    activeEpisode = episode,
                                    activeDubFilter = dubFilter ?: it.activeDubFilter ?: episode.dubStatus,
                                    resolvedStreams = res.data,
                                    activeStream = best,
                                    resumePositionMs = resumeMs,
                                    isSwitchingEpisode = false,
                                    loadingEpisode = null,
                                    episodeLoadError = null,
                                    failedEpisode = null,
                                    streamResolutionError = null
                                )
                            }
                        } else {
                            val msg = "No playable streams found for ${episode.name}."
                            localState.update {
                                if (generation != playEpisodeGeneration) it
                                else it.copy(
                                    activeStream = null,
                                    isSwitchingEpisode = false,
                                    loadingEpisode = null,
                                    episodeLoadError = msg,
                                    failedEpisode = episode,
                                    streamResolutionError = msg
                                )
                            }
                        }
                    }
                    is SourceResult.Failure -> {
                        if (generation != playEpisodeGeneration) return@launch
                        val msg = res.error.message
                        localState.update {
                            if (generation != playEpisodeGeneration) it
                            else it.copy(
                                activeStream = null,
                                isSwitchingEpisode = false,
                                loadingEpisode = null,
                                episodeLoadError = msg,
                                failedEpisode = episode,
                                streamResolutionError = msg
                            )
                        }
                    }
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (generation != playEpisodeGeneration) return@launch
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "Couldn't load ${episode.name}."
                localState.update {
                    if (generation != playEpisodeGeneration) it
                    else it.copy(
                        activeStream = null,
                        isSwitchingEpisode = false,
                        loadingEpisode = null,
                        episodeLoadError = msg,
                        failedEpisode = episode,
                        streamResolutionError = msg
                    )
                }
            }
        }
    }

    /**
     * Persists the last working playback server ONLY after playback reaches STATE_READY.
     * Never overwrites per-anime source/provider links or saves temporary URLs/tokens.
     */
    fun onPlaybackStartedSuccessfully(episode: AnimeEpisode, stream: StreamCandidate) {
        val stateNow = localState.value
        val anime = stateNow.currentAnime ?: return
        val dubVariant = stateNow.activeDubFilter ?: episode.dubStatus
        val canonicalKey = currentCanonicalAnimeKey(anime)
        libraryStore.saveLastWorkingServer(
            canonicalAnimeKey = canonicalKey,
            sourceId = anime.sourceId,
            dubStatus = dubVariant,
            stream = stream
        )
    }

    /**
     * Attempts a bounded automatic fallback to the next eligible compatible stream when the
     * active stream fails. Never overwrites the saved last working server on failure.
     */
    fun recoverFromPlaybackError(failedStream: StreamCandidate, currentPositionMs: Long): Boolean {
        val stateNow = localState.value
        val anime = stateNow.currentAnime ?: return false
        val episode = stateNow.activeEpisode ?: return false
        val failedUrl = failedStream.url.trim()
        if (failedUrl.isNotBlank()) {
            failedStreamUrlsForEpisode += failedUrl
        }
        if (failedStreamUrlsForEpisode.size >= com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerLogic.MAX_AUTO_FALLBACK_ATTEMPTS) {
            return false
        }
        val animePrefs = libraryStore.getAnimePlaybackPrefs(anime.id)
        val effectiveQuality = animePrefs.preferredQuality ?: stateNow.playerPrefs.preferredQuality
        val globalPreferredHost = animePrefs.preferredServerHost ?: stateNow.playerPrefs.preferredServerHost
        val next = com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerLogic.selectBestCandidate(
            candidates = stateNow.resolvedStreams,
            savedServer = null,
            preferredQuality = effectiveQuality,
            globalPreferredHost = globalPreferredHost,
            excludedUrls = failedStreamUrlsForEpisode
        ) ?: return false

        localState.update {
            it.copy(
                activeStream = next,
                resumePositionMs = currentPositionMs.coerceAtLeast(it.resumePositionMs),
                episodeLoadError = null,
                failedEpisode = null
            )
        }
        return true
    }

    fun resumeHistoryEntry(entry: WatchHistoryEntry) {
        val anime = entry.toAnimeSummary()
        val episode = entry.toAnimeEpisode()
        localState.update {
            it.copy(
                currentAnime = anime,
                currentSourceName = entry.sourceName
            )
        }
        resolveEpisode(episode, animeOverride = anime)
    }

    fun dismissStreamPicker() {
        localState.update {
            it.copy(
                showStreamPicker = false,
                resolvingEpisode = null,
                streamResolutionError = null
            )
        }
    }

    fun startPlayback(episode: AnimeEpisode, stream: StreamCandidate) {
        playEpisodeJob?.cancel()
        playEpisodeJob = null
        playEpisodeGeneration++
        failedStreamUrlsForEpisode.clear()
        val stateNow = localState.value
        val anime = stateNow.currentAnime
        val anilistId = stateNow.animeDetails?.anilistId ?: stateNow.currentAniListMedia?.id
        val resumeMs = if (anime != null) {
            libraryStore.getCanonicalResumePositionMs(
                animeId = anime.id,
                sourceId = anime.sourceId,
                episode = episode,
                anilistId = anilistId
            )
        } else {
            libraryStore.getResumePositionMs(episode.id)
        }
        localState.update { state ->
            state.copy(
                showStreamPicker = false,
                activeEpisode = episode,
                activeStream = stream,
                activeDubFilter = state.activeDubFilter ?: episode.dubStatus,
                resumePositionMs = resumeMs,
                isSwitchingEpisode = false,
                loadingEpisode = null,
                episodeLoadError = null,
                failedEpisode = null,
                overlayStack = state.overlayStack.filterNot { o -> o == OtakuOverlay.PlayerRoute } + OtakuOverlay.PlayerRoute
            )
        }
    }

    fun saveAnimeQualityPref(stream: StreamCandidate) {
        val animeId = localState.value.currentAnime?.id ?: return
        val host = runCatching { java.net.URI(stream.url).host?.lowercase()?.removePrefix("www.") }.getOrNull()
        libraryStore.updateAnimeQualityPref(
            animeId = animeId,
            preferredQuality = stream.quality.takeIf { it.isNotBlank() },
            preferredFormat = stream.streamType.name,
            preferredServerHost = host
        )
    }

    fun saveAnimeSubtitlePref(language: String?, enabled: Boolean) {
        val animeId = localState.value.currentAnime?.id ?: return
        libraryStore.updateAnimeSubtitlePref(
            animeId = animeId,
            preferredSubtitleLang = language,
            subtitlesEnabled = enabled
        )
    }

    fun saveSubtitleOffset(episodeId: String, language: String, offsetMs: Long) {
        libraryStore.setSubtitleOffsetMs(episodeId, language, offsetMs)
    }

    fun switchActiveStream(stream: StreamCandidate, currentPositionMs: Long) {
        localState.update {
            it.copy(
                activeStream = stream,
                resumePositionMs = currentPositionMs.coerceAtLeast(0L)
            )
        }
    }

    fun playNextEpisode() {
        playAdjacentEpisode(offset = 1)
    }

    fun playPreviousEpisode() {
        playAdjacentEpisode(offset = -1)
    }

    fun playEpisodeDirect(target: AnimeEpisode) {
        val state = localState.value
        val anime = state.currentAnime ?: return
        val alreadyActiveAndReady =
            target.id == state.activeEpisode?.id &&
                !state.isSwitchingEpisode &&
                state.episodeLoadError == null &&
                state.activeStream != null
        if (alreadyActiveAndReady) return

        // Cancel any in-flight episode resolution so rapid switching never leaves stale results.
        playEpisodeJob?.cancel()
        val generation = ++playEpisodeGeneration
        failedStreamUrlsForEpisode.clear()

        val animePrefs = libraryStore.getAnimePlaybackPrefs(anime.id)
        val effectiveQuality = animePrefs.preferredQuality ?: state.playerPrefs.preferredQuality
        val effectiveServer = animePrefs.preferredServerHost ?: state.playerPrefs.preferredServerHost
        val canonicalKey = currentCanonicalAnimeKey(anime)
        val savedServer = libraryStore.getLastWorkingServer(
            canonicalAnimeKey = canonicalKey,
            sourceId = anime.sourceId,
            dubStatus = state.activeDubFilter ?: target.dubStatus
        )

        // Immediately stop previous playback and clear stale stream/duration/progress state.
        localState.update {
            it.copy(
                activeEpisode = target,
                activeDubFilter = it.activeDubFilter ?: target.dubStatus,
                activeStream = null,
                resolvedStreams = emptyList(),
                resumePositionMs = 0L,
                isSwitchingEpisode = true,
                loadingEpisode = target,
                episodeLoadError = null,
                failedEpisode = null,
                streamResolutionError = null
            )
        }

        playEpisodeJob = viewModelScope.launch {
            try {
                when (val res = router.resolveStreams(anime.sourceId, target)) {
                    is SourceResult.Success -> {
                        if (generation != playEpisodeGeneration) return@launch
                        if (res.data.isNotEmpty()) {
                            cloudStreamManager.markSourceFunctional(anime.sourceId)
                        }
                        val best = com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerLogic.selectBestCandidate(
                            candidates = res.data,
                            savedServer = savedServer,
                            preferredQuality = effectiveQuality,
                            globalPreferredHost = effectiveServer
                        )
                        if (best != null) {
                            val latest = localState.value
                            val anilistId = latest.animeDetails?.anilistId ?: latest.currentAniListMedia?.id
                            val resumeMs = libraryStore.getCanonicalResumePositionMs(
                                animeId = anime.id,
                                sourceId = anime.sourceId,
                                episode = target,
                                anilistId = anilistId
                            )
                            localState.update {
                                if (generation != playEpisodeGeneration) it
                                else it.copy(
                                    activeEpisode = target,
                                    activeDubFilter = it.activeDubFilter ?: target.dubStatus,
                                    resolvedStreams = res.data,
                                    activeStream = best,
                                    resumePositionMs = resumeMs,
                                    isSwitchingEpisode = false,
                                    loadingEpisode = null,
                                    episodeLoadError = null,
                                    failedEpisode = null,
                                    streamResolutionError = null
                                )
                            }
                        } else {
                            val msg = "No playable streams found for ${target.name}."
                            localState.update {
                                if (generation != playEpisodeGeneration) it
                                else it.copy(
                                    activeStream = null,
                                    isSwitchingEpisode = false,
                                    loadingEpisode = null,
                                    episodeLoadError = msg,
                                    failedEpisode = target,
                                    streamResolutionError = msg
                                )
                            }
                        }
                    }
                    is SourceResult.Failure -> {
                        if (generation != playEpisodeGeneration) return@launch
                        val msg = res.error.message
                        localState.update {
                            if (generation != playEpisodeGeneration) it
                            else it.copy(
                                activeStream = null,
                                isSwitchingEpisode = false,
                                loadingEpisode = null,
                                episodeLoadError = msg,
                                failedEpisode = target,
                                streamResolutionError = msg
                            )
                        }
                    }
                }
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (generation != playEpisodeGeneration) return@launch
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "Couldn't load ${target.name}."
                localState.update {
                    if (generation != playEpisodeGeneration) it
                    else it.copy(
                        activeStream = null,
                        isSwitchingEpisode = false,
                        loadingEpisode = null,
                        episodeLoadError = msg,
                        failedEpisode = target,
                        streamResolutionError = msg
                    )
                }
            }
        }
    }

    private fun playAdjacentEpisode(offset: Int) {
        val state = localState.value
        val active = state.activeEpisode ?: return
        val list = state.upNextEpisodes
        val idx = list.indexOfFirst { it.id == active.id }
        val targetIdx = idx + offset
        if (idx >= 0 && targetIdx in list.indices) {
            playEpisodeDirect(list[targetIdx])
        }
    }

    fun savePlaybackProgress(
        positionMs: Long,
        durationMs: Long,
        watchTimeDeltaMs: Long = 0L,
        lastWatchedQualified: Boolean = false
    ) {
        val state = localState.value
        val anime = state.currentAnime ?: return
        val episode = state.activeEpisode ?: return
        if (positionMs < 0L) return
        val sourceName = state.currentSourceName.ifBlank {
            state.animeSources.firstOrNull { it.id == anime.sourceId }?.name ?: anime.sourceId
        }
        val anilistId = state.animeDetails?.anilistId ?: state.currentAniListMedia?.id
        libraryStore.recordProgress(
            anime = anime,
            sourceName = sourceName,
            episode = episode,
            positionMs = positionMs,
            durationMs = durationMs,
            anilistId = anilistId,
            watchTimeDeltaMs = watchTimeDeltaMs,
            lastWatchedQualified = lastWatchedQualified
        )
        val media = state.currentAniListMedia
        libraryStore.recalculateAutoStatus(
            anime = anime,
            sourceName = sourceName,
            anilistId = anilistId,
            knownTotalEpisodes = media?.episodes?.takeIf { it > 0 },
            isSeasonFinishedAiring = AutoStatusLogic.isSeasonFinishedAiring(media?.status)
        )
    }

    fun setEpisodeWatchedOverride(episode: AnimeEpisode, watched: Boolean) {
        val state = localState.value
        val anime = state.currentAnime ?: return
        val sourceName = state.currentSourceName.ifBlank {
            state.animeSources.firstOrNull { it.id == anime.sourceId }?.name ?: anime.sourceId
        }
        val anilistId = state.animeDetails?.anilistId ?: state.currentAniListMedia?.id
        libraryStore.setEpisodeWatchedOverride(
            anime = anime,
            episode = episode,
            watched = watched,
            anilistId = anilistId
        )
        val media = state.currentAniListMedia
        libraryStore.recalculateAutoStatus(
            anime = anime,
            sourceName = sourceName,
            anilistId = anilistId,
            knownTotalEpisodes = media?.episodes?.takeIf { it > 0 },
            isSeasonFinishedAiring = AutoStatusLogic.isSeasonFinishedAiring(media?.status)
        )
    }

    fun updatePlayerPreferences(prefs: PlayerPreferences) {
        libraryStore.updatePlayerPrefs(prefs)
    }

    fun updateSubtitleAppearance(appearance: SubtitleAppearancePrefs) {
        libraryStore.updateSubtitleAppearance(appearance)
    }

    fun setPreferredServerHost(host: String?) {
        val current = libraryStore.playerPrefs.value
        libraryStore.updatePlayerPrefs(current.copy(preferredServerHost = host))
    }

    // In-details Source Switcher

    fun openSourceSwitcher() {
        localState.update {
            it.copy(
                showSourceSwitcher = true,
                switchTargetSource = null,
                switchSearchResults = emptyList(),
                isSearchingAlternateSource = false,
                switchSourceError = null
            )
        }
    }

    fun dismissSourceSwitcher() {
        localState.update {
            it.copy(
                showSourceSwitcher = false,
                switchTargetSource = null,
                switchSearchResults = emptyList(),
                isSearchingAlternateSource = false,
                switchSourceError = null
            )
        }
    }

    fun searchAlternateSource(targetSource: SourceDescriptor) {
        val title = localState.value.animeDetails?.title
            ?: localState.value.currentAnime?.title
            ?: return
        viewModelScope.launch {
            localState.update {
                it.copy(
                    switchTargetSource = targetSource,
                    switchSearchResults = emptyList(),
                    isSearchingAlternateSource = true,
                    switchSourceError = null
                )
            }
            when (val res = router.searchAnime(targetSource.id, title, page = 1)) {
                is SourceResult.Success -> {
                    if (res.data.items.isNotEmpty()) {
                        cloudStreamManager.markSourceFunctional(targetSource.id)
                    }
                    localState.update {
                        it.copy(
                            isSearchingAlternateSource = false,
                            switchSearchResults = res.data.items.distinctBy { item -> item.id },
                            switchSourceError = if (res.data.items.isEmpty()) {
                                "No matches for \"$title\" on ${targetSource.name}."
                            } else null
                        )
                    }
                }
                is SourceResult.Failure -> {
                    localState.update {
                        it.copy(
                            isSearchingAlternateSource = false,
                            switchSourceError = res.error.message
                        )
                    }
                }
            }
        }
    }

    /**
     * Retries stream resolution for the currently active or failed episode so expired links
     * are freshly extracted rather than re-preparing a broken URL.
     */
    fun retryCurrentEpisode() {
        val state = localState.value
        val target = state.failedEpisode ?: state.loadingEpisode ?: state.activeEpisode ?: return
        val anime = state.currentAnime ?: return
        playEpisodeJob?.cancel()
        val generation = ++playEpisodeGeneration
        failedStreamUrlsForEpisode.clear()

        val animePrefs = libraryStore.getAnimePlaybackPrefs(anime.id)
        val effectiveQuality = animePrefs.preferredQuality ?: state.playerPrefs.preferredQuality
        val effectiveServer = animePrefs.preferredServerHost ?: state.playerPrefs.preferredServerHost
        val canonicalKey = currentCanonicalAnimeKey(anime)
        val savedServer = libraryStore.getLastWorkingServer(
            canonicalAnimeKey = canonicalKey,
            sourceId = anime.sourceId,
            dubStatus = state.activeDubFilter ?: target.dubStatus
        )

        localState.update {
            it.copy(
                activeEpisode = target,
                activeStream = null,
                resolvedStreams = emptyList(),
                isSwitchingEpisode = true,
                loadingEpisode = target,
                episodeLoadError = null,
                failedEpisode = null,
                streamResolutionError = null
            )
        }

        playEpisodeJob = viewModelScope.launch {
            try {
                when (val res = router.resolveStreams(anime.sourceId, target)) {
                    is SourceResult.Success -> {
                        if (generation != playEpisodeGeneration) return@launch
                        val best = com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerLogic.selectBestCandidate(
                            candidates = res.data,
                            savedServer = savedServer,
                            preferredQuality = effectiveQuality,
                            globalPreferredHost = effectiveServer
                        )
                        if (best != null) {
                            val latest = localState.value
                            val anilistId = latest.animeDetails?.anilistId ?: latest.currentAniListMedia?.id
                            val resumeMs = libraryStore.getCanonicalResumePositionMs(
                                animeId = anime.id,
                                sourceId = anime.sourceId,
                                episode = target,
                                anilistId = anilistId
                            )
                            localState.update {
                                if (generation != playEpisodeGeneration) it
                                else it.copy(
                                    activeEpisode = target,
                                    resolvedStreams = res.data,
                                    activeStream = best,
                                    resumePositionMs = resumeMs,
                                    isSwitchingEpisode = false,
                                    loadingEpisode = null,
                                    episodeLoadError = null,
                                    failedEpisode = null,
                                    streamResolutionError = null
                                )
                            }
                        } else {
                            val msg = "No playable streams found for ${target.name}."
                            localState.update {
                                if (generation != playEpisodeGeneration) it
                                else it.copy(
                                    activeStream = null,
                                    isSwitchingEpisode = false,
                                    loadingEpisode = null,
                                    episodeLoadError = msg,
                                    failedEpisode = target,
                                    streamResolutionError = msg
                                )
                            }
                        }
                    }
                    is SourceResult.Failure -> {
                        if (generation != playEpisodeGeneration) return@launch
                        val msg = res.error.message
                        localState.update {
                            if (generation != playEpisodeGeneration) it
                            else it.copy(
                                activeStream = null,
                                isSwitchingEpisode = false,
                                loadingEpisode = null,
                                episodeLoadError = msg,
                                failedEpisode = target,
                                streamResolutionError = msg
                            )
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (generation != playEpisodeGeneration) return@launch
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "Couldn't load ${target.name}."
                localState.update {
                    if (generation != playEpisodeGeneration) it
                    else it.copy(
                        activeStream = null,
                        isSwitchingEpisode = false,
                        loadingEpisode = null,
                        episodeLoadError = msg,
                        failedEpisode = target,
                        streamResolutionError = msg
                    )
                }
            }
        }
    }

    /**
     * Switches the active playback source directly from the player error recovery flow:
     * matches the same canonical anime on [targetSource], locates the equivalent logical
     * episode (matching season/number), and resolves its stream while preserving canonical
     * progress, watched status, library status, and custom collections.
     */
    fun switchPlayerToSource(targetSource: SourceDescriptor) {
        val state = localState.value
        val currentEp = state.activeEpisode ?: state.failedEpisode ?: return
        val media = state.currentAniListMedia
        val currentTitle = media?.displayTitle ?: state.animeDetails?.title ?: state.currentAnime?.title ?: return
        val preferredVersion = state.playerPrefs.preferredAnimeVersion
        val animePrefs = state.currentAnime?.let { libraryStore.getAnimePlaybackPrefs(it.id) }
        val effectiveQuality = animePrefs?.preferredQuality ?: state.playerPrefs.preferredQuality
        val effectiveServer = animePrefs?.preferredServerHost ?: state.playerPrefs.preferredServerHost

        playEpisodeJob?.cancel()
        val generation = ++playEpisodeGeneration

        localState.update {
            it.copy(
                activeStream = null,
                resolvedStreams = emptyList(),
                isSwitchingEpisode = true,
                loadingEpisode = currentEp,
                episodeLoadError = null,
                failedEpisode = currentEp,
                streamResolutionError = null
            )
        }

        playEpisodeJob = viewModelScope.launch {
            try {
                val variants = if (media != null) SourceMatcher.buildSearchVariants(media) else listOf(currentTitle)
                var matchedAnime: AnimeSummary? = null
                for (q in variants) {
                    val searchRes = kotlinx.coroutines.withTimeoutOrNull(AUTO_MATCH_SOURCE_TIMEOUT_MS) {
                        router.searchAnime(targetSource.id, q, page = 1)
                    }
                    if (searchRes is SourceResult.Success && searchRes.data.items.isNotEmpty()) {
                        if (media != null) {
                            val eval = SourceMatcher.evaluate(
                                media,
                                searchRes.data.items.map { it to targetSource.name }
                            )
                            if (eval is AutoMatchOutcome.Matched) {
                                matchedAnime = eval.best.anime
                                break
                            }
                        } else {
                            val normTarget = SourceMatcher.normalizeTitle(currentTitle)
                            matchedAnime = searchRes.data.items.firstOrNull {
                                SourceMatcher.normalizeTitle(it.title) == normTarget
                            }
                            if (matchedAnime != null) break
                        }
                    }
                }
                if (generation != playEpisodeGeneration) return@launch
                if (matchedAnime == null) {
                    val msg = "No exact match found on ${targetSource.name}."
                    localState.update {
                        if (generation != playEpisodeGeneration) it
                        else it.copy(
                            isSwitchingEpisode = false,
                            loadingEpisode = null,
                            episodeLoadError = msg,
                            failedEpisode = currentEp,
                            streamResolutionError = msg
                        )
                    }
                    return@launch
                }

                val epRes = kotlinx.coroutines.withTimeoutOrNull(AUTO_MATCH_SOURCE_TIMEOUT_MS) {
                    router.getEpisodes(targetSource.id, matchedAnime)
                }
                if (generation != playEpisodeGeneration) return@launch
                val fetchedEpisodes = if (epRes is SourceResult.Success) epRes.data else emptyList()
                if (fetchedEpisodes.isEmpty()) {
                    val msg = "No episodes available on ${targetSource.name}."
                    localState.update {
                        if (generation != playEpisodeGeneration) it
                        else it.copy(
                            isSwitchingEpisode = false,
                            loadingEpisode = null,
                            episodeLoadError = msg,
                            failedEpisode = currentEp,
                            streamResolutionError = msg
                        )
                    }
                    return@launch
                }

                val sameNum = fetchedEpisodes.filter { ep ->
                    val numMatch = currentEp.episodeNumber != null &&
                        ep.episodeNumber != null &&
                        ep.episodeNumber == currentEp.episodeNumber
                    val seasonMatch = currentEp.season == null || ep.season == null || ep.season == currentEp.season
                    numMatch && seasonMatch
                }
                val matchedEp = sameNum.firstOrNull {
                    com.jeiziproductions.yipyip.otaku.core.player.SmartLanguageLogic.isDubOptionCompatible(
                        it.dubStatus,
                        preferredVersion
                    )
                } ?: sameNum.firstOrNull()
                    ?: fetchedEpisodes.firstOrNull { it.name.equals(currentEp.name, ignoreCase = true) }

                if (matchedEp == null) {
                    val msg = "Equivalent episode wasn't found on ${targetSource.name}."
                    localState.update {
                        if (generation != playEpisodeGeneration) it
                        else it.copy(
                            isSwitchingEpisode = false,
                            loadingEpisode = null,
                            episodeLoadError = msg,
                            failedEpisode = currentEp,
                            streamResolutionError = msg
                        )
                    }
                    return@launch
                }

                val streamRes = router.resolveStreams(targetSource.id, matchedEp)
                if (generation != playEpisodeGeneration) return@launch
                when (streamRes) {
                    is SourceResult.Success -> {
                        val grouped = com.jeiziproductions.yipyip.otaku.ui.stream.StreamGrouping.group(
                            streamRes.data,
                            effectiveQuality,
                            effectiveServer
                        )
                        val best = grouped.recommended?.candidate ?: streamRes.data.firstOrNull()
                        if (best != null) {
                            cloudStreamManager.markSourceFunctional(targetSource.id)
                            val anilistId = media?.id ?: state.animeDetails?.anilistId
                            if (anilistId != null && anilistId > 0) {
                                libraryStore.saveAniListMapping(matchedAnime.id, anilistId)
                            }
                            val resumeMs = libraryStore.getCanonicalResumePositionMs(
                                animeId = matchedAnime.id,
                                sourceId = targetSource.id,
                                episode = matchedEp,
                                anilistId = anilistId
                            )
                            localState.update {
                                if (generation != playEpisodeGeneration) it
                                else it.copy(
                                    currentAnime = matchedAnime,
                                    currentSourceName = targetSource.name,
                                    episodes = fetchedEpisodes,
                                    activeEpisode = matchedEp,
                                    activeDubFilter = matchedEp.dubStatus,
                                    resolvedStreams = streamRes.data,
                                    activeStream = best,
                                    resumePositionMs = resumeMs,
                                    isSwitchingEpisode = false,
                                    loadingEpisode = null,
                                    episodeLoadError = null,
                                    failedEpisode = null,
                                    streamResolutionError = null
                                )
                            }
                        } else {
                            val msg = "No playable streams found on ${targetSource.name}."
                            localState.update {
                                if (generation != playEpisodeGeneration) it
                                else it.copy(
                                    isSwitchingEpisode = false,
                                    loadingEpisode = null,
                                    episodeLoadError = msg,
                                    failedEpisode = currentEp,
                                    streamResolutionError = msg
                                )
                            }
                        }
                    }
                    is SourceResult.Failure -> {
                        val msg = streamRes.error.message
                        localState.update {
                            if (generation != playEpisodeGeneration) it
                            else it.copy(
                                isSwitchingEpisode = false,
                                loadingEpisode = null,
                                episodeLoadError = msg,
                                failedEpisode = currentEp,
                                streamResolutionError = msg
                            )
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                if (generation != playEpisodeGeneration) return@launch
                val msg = e.message?.takeIf { it.isNotBlank() } ?: "Couldn't switch to ${targetSource.name}."
                localState.update {
                    if (generation != playEpisodeGeneration) it
                    else it.copy(
                        isSwitchingEpisode = false,
                        loadingEpisode = null,
                        episodeLoadError = msg,
                        failedEpisode = currentEp,
                        streamResolutionError = msg
                    )
                }
            }
        }
    }

    fun selectAlternateSourceMatch(match: AnimeSummary, sourceName: String) {
        autoMatchJob?.cancel()
        dismissSourceSwitcher()
        val state = localState.value
        val anilistId = state.currentAniListMedia?.id
            ?: state.animeDetails?.anilistId
            ?: state.currentAnime?.id?.let { libraryStore.getCachedAniListId(it) }
        val manualLink = if (anilistId != null && anilistId > 0) {
            ProviderSourceLink(
                anilistId = anilistId,
                sourceId = match.sourceId,
                sourceName = sourceName,
                providerAnimeId = match.id,
                providerUrl = match.url,
                displayTitle = match.title,
                thumbnailUrl = match.thumbnailUrl,
                mediaType = match.mediaType,
                matchMethod = MatchMethod.MANUAL,
                confidence = 100,
                verifiedAtMs = System.currentTimeMillis()
            ).also { link ->
                libraryStore.saveAniListProviderLink(link)
            }
        } else null
        router.selectSource(match.sourceId)
        openAnime(match, sourceNameHint = sourceName, knownLink = manualLink)
    }

    companion object {
        private const val MULTI_SEARCH_CONCURRENCY = 3
        private const val AUTO_MATCH_NEGATIVE_TTL_MS = 10 * 60_000L
        private const val AUTO_MATCH_SOURCE_TIMEOUT_MS = 12_000L
    }

    class Factory(
        private val cloudStreamManager: CloudStreamRepositoryManager,
        private val router: SourceRouter,
        private val libraryStore: OtakuLibraryStore,
        private val aniListClient: AniListClient,
        private val recommendationStore: RecommendationStore? = null,
        private val reminderStore: WatchlistReminderStore? = null,
        private val collectionStore: CustomCollectionStore? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OtakuViewModel(
                cloudStreamManager,
                router,
                libraryStore,
                aniListClient,
                recommendationStore,
                reminderStore,
                collectionStore
            ) as T
        }
    }
}
