package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.error.SourceError
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorCategory
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollectionLogic
import com.jeiziproductions.yipyip.otaku.core.library.EpisodeCompletionLogic
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.MatchMethod
import com.jeiziproductions.yipyip.otaku.core.library.WatchlistStatusMode
import com.jeiziproductions.yipyip.otaku.core.matching.MatchConfidence
import com.jeiziproductions.yipyip.otaku.core.matching.ScoredSourceCandidate
import com.jeiziproductions.yipyip.otaku.core.matching.SourceMatcher
import com.jeiziproductions.yipyip.otaku.core.model.AnimeActor
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuErrorBanner
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuFilterPill
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIconButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSegmentedControl
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSelectionRow
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSourceErrorCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTopVignette
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTroubleshootingSheet
import com.jeiziproductions.yipyip.otaku.ui.stream.SourceSwitcherSheet
import com.jeiziproductions.yipyip.otaku.ui.stream.StreamSelectorSheet
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMotion
import com.jeiziproductions.yipyip.otaku.ui.theme.rememberReducedMotionEnabled
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DetailsCarouselPosterWidth = 118.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimeDetailsScreen(
    state: OtakuAppState,
    onBack: () -> Unit,
    onSetAutoLibraryStatus: () -> Unit = {},
    onSetLibraryStatus: (LibraryStatus) -> Unit,
    onClearLibraryStatus: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleCollection: (collectionId: String) -> Unit = {},
    onCreateCollectionAndAdd: (name: String, description: String) -> Unit = { _, _ -> },
    onOpenCorrectMatch: () -> Unit,
    onDismissCorrectMatch: () -> Unit,
    onSearchCorrectMatch: (String) -> Unit,
    onSelectCorrectMatch: (AniListMedia) -> Unit,
    onOpenFindSources: (String?) -> Unit,
    onUpdateFindSourceQuery: (String) -> Unit,
    onClearSourceAndRetryAutoMatch: () -> Unit,
    onDismissFindSources: () -> Unit,
    onSelectFoundSource: (AnimeSummary, String) -> Unit,
    onOpenSourceSwitcher: () -> Unit,
    onDismissSourceSwitcher: () -> Unit,
    onSearchAlternateSource: (SourceDescriptor) -> Unit,
    onSelectAlternateSourceMatch: (AnimeSummary, String) -> Unit,
    onOpenRecommendation: (AnimeSummary, String) -> Unit,
    onSelectEpisode: (AnimeEpisode, dubFilter: String?, seasonFilter: Int?) -> Unit,
    onSetEpisodeWatchedOverride: (AnimeEpisode, Boolean) -> Unit = { _, _ -> },
    downloadRecords: List<com.jeiziproductions.yipyip.otaku.core.downloads.DownloadRecord> = emptyList(),
    onRequestDownload: (AnimeEpisode) -> Unit = {},
    onPlayOfflineEpisode: (AnimeEpisode, com.jeiziproductions.yipyip.otaku.core.downloads.DownloadRecord) -> Unit = { _, _ -> },
    onPauseDownload: (String) -> Unit = {},
    onResumeDownload: (String) -> Unit = {},
    onCancelDownload: (String) -> Unit = {},
    onShowDownload: (canonicalAnimeKey: String) -> Unit = {},
    onRetryEpisodes: () -> Unit,
    onLoadExtension: () -> Unit = {},
    onOpenExtensions: () -> Unit = {},
    onSelectStream: (AnimeEpisode, StreamCandidate) -> Unit,
    onSetDefaultServer: (String?) -> Unit,
    onDismissStreamPicker: () -> Unit,
    isPinned: Boolean = false,
    onTogglePin: () -> Unit = {},
    onShareAnime: () -> Unit = {}
) {
    val context = LocalContext.current
    val anime = state.currentAnime ?: return
    val details = state.animeDetails
    val title = details?.title ?: anime.title
    val posterUrl = details?.thumbnailUrl ?: anime.thumbnailUrl
    val backdropUrl = details?.backgroundPosterUrl?.takeIf { it.isNotBlank() }
    val posterHeaders = details?.posterHeaders?.takeIf { it.isNotEmpty() } ?: anime.posterHeaders
    val mediaType = details?.mediaType ?: anime.mediaType
    val status = details?.status
    val description = details?.description
    val genres = details?.genres.orEmpty()
    val actors = details?.actors.orEmpty()
    val relations = details?.recommendations.orEmpty().filter { !it.relationType.isNullOrBlank() }
    val recommendations = details?.recommendations.orEmpty().filter { it.relationType.isNullOrBlank() }
    val altTitles = details?.alternativeTitles.orEmpty()
    val studios = details?.studios.orEmpty()
    val isAniListOnly = details?.isAniListOnly == true || anime.sourceId == "anilist"
    val sourceLabel = state.currentSourceName.ifBlank { anime.sourceId.substringAfterLast(':') }
    val history = state.watchHistory.firstOrNull { it.animeId == anime.id }
    val currentStatus = state.currentSavedEntry?.status
    val currentStatusMode = state.currentSavedEntry?.statusMode

    fun buildImageModel(url: String?): Any? {
        if (url.isNullOrBlank()) return null
        if (posterHeaders.isEmpty()) return url
        val headerBuilder = NetworkHeaders.Builder()
        posterHeaders.forEach { (k, v) -> headerBuilder.set(k, v) }
        return ImageRequest.Builder(context)
            .data(url)
            .httpHeaders(headerBuilder.build())
            .build()
    }

    var expandSynopsis by remember(anime.id) { mutableStateOf(false) }
    var showLibrarySheet by remember { mutableStateOf(false) }
    var showCreateCollectionModal by remember { mutableStateOf(false) }
    var showTroubleshootingSheet by remember { mutableStateOf(false) }
    var episodeActionTarget by remember { mutableStateOf<AnimeEpisode?>(null) }
    val currentAnimeKey = remember(anime.id, anime.sourceId, details?.anilistId, state.currentAniListMedia?.id) {
        CustomCollectionLogic.canonicalItemKey(
            anilistId = details?.anilistId ?: state.currentAniListMedia?.id,
            sourceId = anime.sourceId,
            animeId = anime.id
        )
    }
    val memberCollectionCount = remember(state.customCollections, currentAnimeKey) {
        state.customCollections.count { CustomCollectionLogic.containsItem(it, currentAnimeKey) }
    }
    val isInLibraryOrCollections = currentStatus != null || memberCollectionCount > 0
    // 0 = Info, 1 = Watch (defaults to Watch when a playable CloudStream source is loaded)
    val defaultTab = if (isAniListOnly) 0 else 1
    var selectedTab by remember(anime.id) { mutableIntStateOf(defaultTab) }

    val dubOptions = remember(state.episodes) {
        state.episodes.mapNotNull { it.dubStatus }.distinct()
    }
    var selectedDub by remember(anime.id, dubOptions, state.playerPrefs.preferredAnimeVersion) {
        mutableStateOf(
            EpisodeCompletionLogic.resolvePreferredDubOption(
                availableOptions = dubOptions,
                preferred = state.playerPrefs.preferredAnimeVersion
            )
        )
    }
    val dubFiltered = remember(state.episodes, selectedDub) {
        if (selectedDub == null) state.episodes else state.episodes.filter { it.dubStatus == selectedDub }
    }
    val seasonOptions = remember(dubFiltered) {
        dubFiltered.mapNotNull { it.season }.filter { it > 0 }.distinct().sorted()
    }
    var selectedSeason by remember(anime.id, selectedDub, seasonOptions) {
        mutableStateOf<Int?>(null)
    }
    val visibleEpisodes = remember(dubFiltered, selectedSeason) {
        if (selectedSeason == null) dubFiltered else dubFiltered.filter { it.season == selectedSeason }
    }

    val nextUnwatchedAfterHistory = remember(visibleEpisodes, history, state.episodeProgress, currentAnimeKey) {
        if (history == null) {
            visibleEpisodes.firstOrNull {
                EpisodeCompletionLogic.resolveCanonicalProgress(
                    episodeId = it.id,
                    animeKey = currentAnimeKey,
                    season = it.season,
                    episodeNumber = it.episodeNumber,
                    progressMap = state.episodeProgress
                )?.isCompleted != true
            } ?: visibleEpisodes.firstOrNull()
        } else if (!history.isCompleted) {
            state.episodes.firstOrNull { it.id == history.episodeId } ?: history.toAnimeEpisode()
        } else {
            val idx = visibleEpisodes.indexOfFirst { it.id == history.episodeId }
            val after = if (idx >= 0) visibleEpisodes.drop(idx + 1) else visibleEpisodes
            after.firstOrNull {
                EpisodeCompletionLogic.resolveCanonicalProgress(
                    episodeId = it.id,
                    animeKey = currentAnimeKey,
                    season = it.season,
                    episodeNumber = it.episodeNumber,
                    progressMap = state.episodeProgress
                )?.isCompleted != true
            } ?: visibleEpisodes.firstOrNull {
                EpisodeCompletionLogic.resolveCanonicalProgress(
                    episodeId = it.id,
                    animeKey = currentAnimeKey,
                    season = it.season,
                    episodeNumber = it.episodeNumber,
                    progressMap = state.episodeProgress
                )?.isCompleted != true
            } ?: state.episodes.firstOrNull { it.id == history.episodeId }
                ?: history.toAnimeEpisode()
        }
    }

    val ctaLabel = when {
        isAniListOnly -> if (state.isAutoMatchingSource) "Matching..." else "Find Sources"
        history != null && !history.isCompleted -> "Continue Watching"
        history != null && history.isCompleted && nextUnwatchedAfterHistory != null && nextUnwatchedAfterHistory.id != history.episodeId ->
            "Watch Next"
        else -> "Watch Now"
    }

    // Track Manage Library navigation mode (single compact sheet, no stacked modals).
    // 0 = Root, 1 = Watchlist Status, 2 = Custom Collections
    var librarySheetMode by remember { mutableStateOf(0) }

    // Track terminal FAILED download events observed during this view so historical failures
    // never pop up retroactively and dismissed failures do not reopen on recomposition/rotation.
    val animeDownloadsForFailure = remember(downloadRecords, currentAnimeKey) {
        downloadRecords.filter {
            it.canonicalAnimeKey == currentAnimeKey &&
                it.state == com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.FAILED
        }
    }
    var seenFailureEventKeys by remember(currentAnimeKey) {
        mutableStateOf(animeDownloadsForFailure.map { "${it.downloadId}|${it.updatedAtMs}" }.toSet())
    }
    var activeFailureSheetRecord by remember(currentAnimeKey) {
        mutableStateOf<com.jeiziproductions.yipyip.otaku.core.downloads.DownloadRecord?>(null)
    }
    LaunchedEffect(animeDownloadsForFailure) {
        val newestUnseen = animeDownloadsForFailure.firstOrNull {
            "${it.downloadId}|${it.updatedAtMs}" !in seenFailureEventKeys
        }
        if (newestUnseen != null) {
            seenFailureEventKeys = seenFailureEventKeys + "${newestUnseen.downloadId}|${newestUnseen.updatedAtMs}"
            activeFailureSheetRecord = newestUnseen
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = OtakuMetrics.Space32)
        ) {
            // Artwork-first Hero Header
            item(key = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(292.dp)
                ) {
                    if (backdropUrl != null) {
                        AsyncImage(
                            model = buildImageModel(backdropUrl),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (!posterUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = buildImageModel(posterUrl),
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .blur(18.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(OtakuColors.SurfaceHighlight, OtakuColors.Background)
                                    )
                                )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.55f),
                                        Color.Black.copy(alpha = 0.25f),
                                        OtakuColors.Background
                                    )
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(
                                horizontal = OtakuMetrics.ScreenHorizontal,
                                vertical = OtakuMetrics.Space12
                            ),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, OtakuColors.BorderStrong),
                            color = OtakuColors.SurfaceElevated,
                            modifier = Modifier
                                .width(104.dp)
                                .aspectRatio(2f / 3f)
                        ) {
                            if (!posterUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = buildImageModel(posterUrl),
                                    contentDescription = title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = OtakuColors.TextPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (altTitles.isNotEmpty()) {
                                Text(
                                    text = altTitles.take(1).joinToString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                details?.year?.let { OtakuBadge(label = it.toString()) }
                                details?.score?.let {
                                    OtakuBadge(
                                        label = "★ ${"%.1f".format(it)}",
                                        color = OtakuColors.TextPrimary
                                    )
                                }
                                mediaType?.let { OtakuBadge(label = it) }
                                status?.let { OtakuBadge(label = it, color = OtakuColors.StatusSuccess) }
                                details?.contentRating?.let { OtakuBadge(label = it) }
                                if (details?.comingSoon == true) {
                                    OtakuBadge(label = "Coming Soon", color = OtakuColors.StatusWarning)
                                }
                            }
                        }
                    }
                }
            }

            // Primary Action + Add to List + Bookmark Control
            item(key = "actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = OtakuMetrics.ScreenHorizontal,
                            vertical = OtakuMetrics.Space12
                        ),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryPlayButton(
                        label = ctaLabel,
                        icon = if (isAniListOnly) OtakuIcons.Search else OtakuIcons.Play,
                        onClick = {
                            if (isAniListOnly) {
                                onOpenFindSources(null)
                            } else {
                                selectedTab = 1
                                nextUnwatchedAfterHistory?.let { onSelectEpisode(it, selectedDub, selectedSeason) }
                            }
                        },
                        enabled = (isAniListOnly && !state.isAutoMatchingSource) || nextUnwatchedAfterHistory != null,
                        loading = isAniListOnly && state.isAutoMatchingSource,
                        modifier = Modifier.weight(1f)
                    )

                    OtakuIconButton(
                        onClick = {
                            librarySheetMode = 0
                            showLibrarySheet = true
                        },
                        icon = if (isInLibraryOrCollections) {
                            OtakuIcons.LibraryAdded
                        } else {
                            OtakuIcons.LibraryAdd
                        },
                        contentDescription = if (isInLibraryOrCollections) {
                            "Manage Library"
                        } else {
                            "Add to Library"
                        },
                        tint = OtakuColors.TextPrimary,
                        containerColor = if (isInLibraryOrCollections) {
                            OtakuColors.SurfaceHighlight
                        } else {
                            OtakuColors.Surface
                        },
                        borderColor = if (isInLibraryOrCollections) {
                            OtakuColors.SelectedControl
                        } else {
                            OtakuColors.BorderStrong
                        },
                        visualSize = OtakuMetrics.PrimaryButtonHeight,
                        touchTargetSize = OtakuMetrics.MinTouchTarget,
                        iconSize = 22.dp
                    )

                    val isFav = state.isCurrentAnimeFavorite
                    val reducedMotion = rememberReducedMotionEnabled()
                    val favContainer by animateColorAsState(
                        targetValue = if (isFav) OtakuColors.SurfaceHighlight else OtakuColors.Surface,
                        animationSpec = if (reducedMotion) snap() else tween(OtakuMotion.FastMs),
                        label = "fav_container"
                    )
                    val favBorder by animateColorAsState(
                        targetValue = if (isFav) OtakuColors.SelectedControl else OtakuColors.BorderStrong,
                        animationSpec = if (reducedMotion) snap() else tween(OtakuMotion.FastMs),
                        label = "fav_border"
                    )
                    val favScale by animateFloatAsState(
                        targetValue = if (isFav) 1.06f else 1f,
                        animationSpec = if (reducedMotion) snap() else tween(OtakuMotion.FastMs),
                        label = "fav_scale"
                    )
                    OtakuIconButton(
                        onClick = onToggleFavorite,
                        icon = if (isFav) OtakuIcons.HeartFilled else OtakuIcons.Heart,
                        contentDescription = if (isFav) "Remove from Favorites" else "Add to Favorites",
                        tint = if (isFav) OtakuColors.TextPrimary else OtakuColors.TextSecondary,
                        containerColor = favContainer,
                        borderColor = favBorder,
                        visualSize = OtakuMetrics.PrimaryButtonHeight,
                        touchTargetSize = OtakuMetrics.MinTouchTarget,
                        iconSize = 21.dp,
                        modifier = Modifier.graphicsLayer {
                            scaleX = favScale
                            scaleY = favScale
                        }
                    )
                }
            }

            if (state.isLoadingDetails || state.isEnrichingDetails || state.isAutoMatchingSource) {
                item(key = "loading_bar") {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = OtakuMetrics.ScreenHorizontal),
                        color = OtakuColors.Accent,
                        trackColor = OtakuColors.Border
                    )
                }
            }

            state.detailsErrorInfo?.let { errInfo ->
                // Suppress duplicate raw card on details if the exact same source failure shows in Watch tab
                if (selectedTab == 0) {
                    item(key = "details_error") {
                        OtakuSourceErrorCard(
                            error = errInfo,
                            extensionName = sourceLabel,
                            onRetry = onRetryEpisodes,
                            onLoadExtension = onLoadExtension,
                            onChangeSource = {
                                if (isAniListOnly || state.isLinkedSourceUnavailable || details?.anilistId != null) {
                                    onOpenFindSources(null)
                                } else {
                                    onOpenSourceSwitcher()
                                }
                            },
                            onHowToFix = { showTroubleshootingSheet = true },
                            modifier = Modifier.padding(
                                horizontal = OtakuMetrics.ScreenHorizontal,
                                vertical = OtakuMetrics.Space8
                            )
                        )
                    }
                }
            } ?: state.detailsError?.let { err ->
                if (selectedTab == 0) {
                    item(key = "details_error_legacy") {
                        OtakuSourceErrorCard(
                            error = SourceError(SourceErrorCategory.UNKNOWN, err),
                            extensionName = sourceLabel,
                            onRetry = onRetryEpisodes,
                            onChangeSource = { onOpenFindSources(null) },
                            modifier = Modifier.padding(
                                horizontal = OtakuMetrics.ScreenHorizontal,
                                vertical = OtakuMetrics.Space8
                            )
                        )
                    }
                }
            }

            // Segmented INFO | WATCH control
            item(key = "tabs") {
                OtakuSegmentedControl(
                    options = listOf("Info", "Watch"),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    modifier = Modifier.padding(
                        horizontal = OtakuMetrics.ScreenHorizontal,
                        vertical = OtakuMetrics.Space12
                    )
                )
            }

            if (selectedTab == 0) {
                // ===== INFO TAB =====
                if (!description.isNullOrBlank()) {
                    item(key = "synopsis") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandSynopsis = !expandSynopsis }
                                .padding(
                                    horizontal = OtakuMetrics.ScreenHorizontal,
                                    vertical = OtakuMetrics.Space8
                                ),
                            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space4)
                        ) {
                            Text(
                                text = description.trim(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = OtakuColors.TextSecondary,
                                maxLines = if (expandSynopsis) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (expandSynopsis) "Show less" else "Show more",
                                style = MaterialTheme.typography.labelMedium,
                                color = OtakuColors.TextPrimary
                            )
                        }
                    }
                }

                // Next airing notice
                details?.nextAiring?.let { na ->
                    item(key = "next_airing") {
                        val dateText = formatEpochSeconds(na.unixTimeSeconds)
                        val epLabel = buildString {
                            na.season?.takeIf { it > 0 }?.let { append("S$it ") }
                            append("Ep ${na.episode}")
                        }
                        Surface(
                            color = OtakuColors.Surface,
                            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                            border = BorderStroke(0.7.dp, OtakuColors.BorderStrong),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = OtakuMetrics.ScreenHorizontal,
                                    vertical = OtakuMetrics.Space8
                                )
                        ) {
                            Text(
                                text = "Next Airing: $epLabel • $dateText",
                                style = MaterialTheme.typography.labelMedium,
                                color = OtakuColors.TextPrimary,
                                modifier = Modifier.padding(horizontal = OtakuMetrics.Space16, vertical = 12.dp)
                            )
                        }
                    }
                }

                // Genres
                if (genres.isNotEmpty()) {
                    item(key = "genres") {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = OtakuMetrics.ScreenHorizontal,
                                    vertical = OtakuMetrics.Space8
                                ),
                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                        ) {
                            genres.forEach { genre ->
                                OtakuBadge(label = genre, color = OtakuColors.TextSecondary)
                            }
                        }
                    }
                }

                // Studios + AniList Correct Match
                if (studios.isNotEmpty() || details?.anilistId != null) {
                    item(key = "meta_footer") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = OtakuMetrics.ScreenHorizontal,
                                    vertical = OtakuMetrics.Space4
                                ),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (studios.isNotEmpty()) {
                                Text(
                                    text = "Studios: ${studios.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                            if (details?.anilistId != null) {
                                OtakuTextButton(
                                    onClick = onOpenCorrectMatch,
                                    label = "Correct Match",
                                    color = OtakuColors.TextMuted
                                )
                            }
                        }
                    }
                }

                // Characters & Voice Actors
                if (actors.isNotEmpty()) {
                    item(key = "cast") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = OtakuMetrics.Space20),
                            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)
                        ) {
                            Text(
                                text = "Characters & Cast",
                                style = MaterialTheme.typography.titleLarge,
                                color = OtakuColors.TextPrimary,
                                modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                            ) {
                                items(
                                    actors,
                                    key = { "${it.name}:${it.roleString ?: it.role ?: ""}:${it.voiceActorName ?: ""}" }
                                ) { actor ->
                                    CastMemberCard(
                                        actor = actor,
                                        imageModel = buildImageModel(actor.imageUrl),
                                        vaImageModel = buildImageModel(actor.voiceActorImageUrl)
                                    )
                                }
                            }
                        }
                    }
                }

                // Relations
                if (relations.isNotEmpty()) {
                    item(key = "relations") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = OtakuMetrics.SectionSpacing),
                            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)
                        ) {
                            Text(
                                text = "Relations",
                                style = MaterialTheme.typography.titleLarge,
                                color = OtakuColors.TextPrimary,
                                modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                            ) {
                                items(relations, key = { "rel:${it.id}" }) { rel ->
                                    OtakuPosterCard(
                                        title = rel.title,
                                        posterUrl = rel.thumbnailUrl,
                                        subtitle = rel.relationType ?: rel.mediaType,
                                        badge = rel.relationType,
                                        variant = OtakuPosterVariant.STANDARD,
                                        onClick = { onOpenRecommendation(rel, "AniList Catalog") },
                                        modifier = Modifier.width(DetailsCarouselPosterWidth)
                                    )
                                }
                            }
                        }
                    }
                }

                // Recommendations
                if (recommendations.isNotEmpty()) {
                    item(key = "recommendations") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = OtakuMetrics.SectionSpacing),
                            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)
                        ) {
                            Text(
                                text = "Recommendations",
                                style = MaterialTheme.typography.titleLarge,
                                color = OtakuColors.TextPrimary,
                                modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                            ) {
                                items(recommendations, key = { "rec:${it.id}" }) { rec ->
                                    OtakuPosterCard(
                                        title = rec.title,
                                        posterUrl = rec.thumbnailUrl,
                                        subtitle = rec.mediaType ?: rec.score?.let { "★ ${"%.1f".format(it)}" },
                                        variant = OtakuPosterVariant.STANDARD,
                                        onClick = { onOpenRecommendation(rec, sourceLabel) },
                                        modifier = Modifier.width(DetailsCarouselPosterWidth)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // ===== WATCH TAB =====
                val sourceChipLabel = when {
                    state.isAutoMatchingSource -> "Finding..."
                    state.isLinkedSourceUnavailable -> "${state.currentSourceLink?.sourceName ?: "Source"} (off)"
                    isAniListOnly -> "Find Source"
                    else -> sourceLabel
                }
                val sourceMatchSubtitle = when {
                    state.isAutoMatchingSource -> "Searching loaded providers..."
                    state.isLinkedSourceUnavailable -> "Saved extension is currently unloaded."
                    isAniListOnly -> "Pick a CloudStream source to watch."
                    state.currentSourceLink?.matchMethod == MatchMethod.AUTO -> "Auto-matched"
                    state.currentSourceLink?.matchMethod == MatchMethod.MANUAL -> "Manually linked"
                    else -> "CloudStream source"
                }

                if (isAniListOnly) {
                    item(key = "episodes_header_empty_source") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = OtakuMetrics.ScreenHorizontal,
                                    vertical = OtakuMetrics.Space12
                                ),
                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Episodes",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = sourceMatchSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            WatchSourceDropdown(
                                label = sourceChipLabel,
                                matchSubtitle = sourceMatchSubtitle,
                                activeSourceId = anime.sourceId,
                                sources = state.animeSources,
                                isAniListOnly = true,
                                isUnavailable = state.isLinkedSourceUnavailable,
                                onOpenFindSources = { onOpenFindSources(null) },
                                onSelectAlternateSource = { target ->
                                    onOpenSourceSwitcher()
                                    onSearchAlternateSource(target)
                                }
                            )
                        }
                    }
                }

                if (!isAniListOnly) {
                    item(key = "episodes_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = OtakuMetrics.ScreenHorizontal,
                                    vertical = OtakuMetrics.Space12
                                ),
                            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val watchedCountInView = remember(visibleEpisodes, state.episodeProgress, history, currentAnimeKey) {
                                    visibleEpisodes.count { ep ->
                                        val prog = EpisodeCompletionLogic.resolveCanonicalProgress(
                                            episodeId = ep.id,
                                            animeKey = currentAnimeKey,
                                            season = ep.season,
                                            episodeNumber = ep.episodeNumber,
                                            progressMap = state.episodeProgress
                                        )
                                        prog?.isCompleted ?: (history?.episodeId == ep.id && history.isCompleted)
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (state.episodesError != null || state.episodesErrorInfo != null) {
                                                "Episodes"
                                            } else {
                                                "Episodes (${visibleEpisodes.size})"
                                            },
                                            style = MaterialTheme.typography.titleLarge,
                                            color = OtakuColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (state.isLoadingEpisodes) {
                                            CircularProgressIndicator(
                                                color = OtakuColors.Accent,
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                        }
                                    }
                                    if (watchedCountInView > 0 && visibleEpisodes.isNotEmpty() && state.episodesError == null && state.episodesErrorInfo == null) {
                                        Text(
                                            text = "$watchedCountInView of ${visibleEpisodes.size} watched",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OtakuColors.TextSecondary
                                        )
                                    }
                                }
                                WatchSourceDropdown(
                                    label = sourceChipLabel,
                                    matchSubtitle = sourceMatchSubtitle,
                                    activeSourceId = anime.sourceId,
                                    sources = state.animeSources,
                                    isAniListOnly = false,
                                    isUnavailable = state.isLinkedSourceUnavailable,
                                    onOpenFindSources = {
                                        if (state.isLinkedSourceUnavailable || details?.anilistId != null) {
                                            onOpenFindSources(null)
                                        } else {
                                            onOpenSourceSwitcher()
                                        }
                                    },
                                    onSelectAlternateSource = { target ->
                                        if (details?.anilistId != null) {
                                            onOpenFindSources(null)
                                        } else {
                                            onOpenSourceSwitcher()
                                            onSearchAlternateSource(target)
                                        }
                                    }
                                )
                            }

                            if (dubOptions.size > 1) {
                                val selectedIdx = dubOptions.indexOf(selectedDub).coerceAtLeast(0)
                                OtakuSegmentedControl(
                                    options = dubOptions,
                                    selectedIndex = selectedIdx,
                                    onSelect = { idx -> selectedDub = dubOptions[idx] }
                                )
                            }

                            if (seasonOptions.size > 1) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)) {
                                    item {
                                        OtakuFilterPill(
                                            label = "All Seasons",
                                            selected = selectedSeason == null,
                                            onClick = { selectedSeason = null }
                                        )
                                    }
                                    items(seasonOptions) { season ->
                                        OtakuFilterPill(
                                            label = "Season $season",
                                            selected = selectedSeason == season,
                                            onClick = { selectedSeason = season }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val epErrInfo = state.episodesErrorInfo ?: state.episodesError?.let {
                        SourceError(
                            category = if (it.contains("No registered provider", ignoreCase = true)) {
                                SourceErrorCategory.NOT_FOUND
                            } else if (it.contains("NoClassDefFoundError", ignoreCase = true) ||
                                it.contains("ClassNotFoundException", ignoreCase = true)
                            ) {
                                SourceErrorCategory.RUNTIME_LINKAGE
                            } else {
                                SourceErrorCategory.UNKNOWN
                            },
                            message = it
                        )
                    }
                    epErrInfo?.let { errInfo ->
                        item(key = "episodes_error") {
                            OtakuSourceErrorCard(
                                error = errInfo,
                                extensionName = sourceLabel,
                                onRetry = onRetryEpisodes,
                                onLoadExtension = onLoadExtension,
                                onChangeSource = {
                                    if (isAniListOnly || state.isLinkedSourceUnavailable || details?.anilistId != null) {
                                        onOpenFindSources(null)
                                    } else {
                                        onOpenSourceSwitcher()
                                    }
                                },
                                onHowToFix = { showTroubleshootingSheet = true },
                                modifier = Modifier.padding(
                                    horizontal = OtakuMetrics.ScreenHorizontal,
                                    vertical = OtakuMetrics.Space8
                                )
                            )
                        }
                    }

                    if (!state.isLoadingEpisodes && visibleEpisodes.isEmpty() && state.episodesError == null) {
                        item(key = "episodes_empty") {
                            OtakuEmptyState(
                                title = "No episodes available",
                                description = "This source did not return any episodes for this title.",
                                actionLabel = "Retry",
                                onAction = onRetryEpisodes,
                                modifier = Modifier.padding(
                                    horizontal = OtakuMetrics.ScreenHorizontal,
                                    vertical = OtakuMetrics.Space12
                                )
                            )
                        }
                    }

                    items(visibleEpisodes, key = { it.id }) { ep ->
                        val epProgress = remember(ep, state.episodeProgress, currentAnimeKey) {
                            EpisodeCompletionLogic.resolveCanonicalProgress(
                                episodeId = ep.id,
                                animeKey = currentAnimeKey,
                                season = ep.season,
                                episodeNumber = ep.episodeNumber,
                                progressMap = state.episodeProgress
                            )
                        }
                        val isCurrentHistory = history?.episodeId == ep.id
                        val progressFraction = epProgress?.progressFraction
                            ?: if (isCurrentHistory) history.progressFraction else 0f
                        val isCompleted = epProgress?.isCompleted
                            ?: (isCurrentHistory && history.isCompleted)
                        val thumbUrl = ep.thumbnailUrl ?: backdropUrl ?: posterUrl
                        val cleanTitle = ep.displayTitle?.takeIf { it.isNotBlank() } ?: ep.name
                        val epMeta = buildList {
                            ep.episodeNumber?.let { n ->
                                val formatted = if (n % 1f == 0f) n.toInt().toString() else n.toString()
                                add("EP $formatted")
                            }
                            ep.durationMinutes?.let { add("${it}m") }
                            if (ep.uploadDateEpochMs > 0L) add(formatEpochMillis(ep.uploadDateEpochMs))
                        }.joinToString(" • ")
                        val epCanonKey = EpisodeCompletionLogic.canonicalEpisodeKey(
                            animeKey = currentAnimeKey,
                            season = ep.season,
                            episodeNumber = ep.episodeNumber,
                            episodeId = ep.id
                        )
                        val epDlKey = com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic.canonicalDownloadKey(
                            epCanonKey,
                            ep.dubStatus
                        )
                        val epDownload = remember(downloadRecords, epDlKey) {
                            downloadRecords.firstOrNull {
                                it.state != com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.CANCELLED &&
                                    com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic.canonicalDownloadKey(
                                        it.canonicalEpisodeKey,
                                        it.dubStatus
                                    ) == epDlKey
                            }
                        }

                        Surface(
                            color = if (isCurrentHistory) OtakuColors.SurfaceHighlight else OtakuColors.Surface,
                            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                            border = BorderStroke(
                                0.7.dp,
                                if (isCurrentHistory) OtakuColors.SelectedControl.copy(alpha = 0.65f) else OtakuColors.Border
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = OtakuMetrics.ScreenHorizontal,
                                    vertical = OtakuMetrics.Space4
                                )
                                .clickable { onSelectEpisode(ep, selectedDub, selectedSeason) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(108.dp)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(OtakuColors.SurfaceHighlight, OtakuColors.SurfaceElevated)
                                            )
                                        )
                                ) {
                                    if (!thumbUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = buildImageModel(thumbUrl),
                                            contentDescription = cleanTitle,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    if (progressFraction > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .background(Color.Black.copy(alpha = 0.55f))
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                                                    .height(3.dp)
                                                    .background(OtakuColors.Accent)
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = cleanTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrentHistory) FontWeight.SemiBold else FontWeight.Medium,
                                        color = OtakuColors.TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (epMeta.isNotEmpty()) {
                                        Text(
                                            text = epMeta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OtakuColors.TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isCompleted || progressFraction > 0f) {
                                        Text(
                                            text = when {
                                                isCompleted && epProgress?.manualOverride != null -> "Watched"
                                                isCompleted -> "Watched"
                                                else -> "In Progress · ${(progressFraction * 100).toInt()}%"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCompleted) OtakuColors.StatusSuccess else OtakuColors.TextPrimary
                                        )
                                    }
                                    if (epDownload != null) {
                                        val dlBadgeText = when (epDownload.state) {
                                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.COMPLETED ->
                                                if (!epDownload.isFileMissing) "Downloaded" else null
                                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.QUEUED -> "Queued"
                                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.PREPARING -> "Preparing…"
                                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.DOWNLOADING ->
                                                if (epDownload.hasKnownProgress) "Downloading ${(epDownload.progressFraction * 100).toInt()}%" else "Downloading…"
                                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.PAUSED -> "Paused"
                                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.FAILED -> "Download Failed"
                                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.CANCELLED -> null
                                        }
                                        if (dlBadgeText != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (epDownload.state == com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.COMPLETED) {
                                                        OtakuIcons.CheckCircle
                                                    } else {
                                                        OtakuIcons.Download
                                                    },
                                                    contentDescription = null,
                                                    tint = OtakuColors.TextSecondary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = dlBadgeText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = OtakuColors.TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                OtakuIconButton(
                                    onClick = { episodeActionTarget = ep },
                                    icon = if (isCompleted) OtakuIcons.CheckCircle else OtakuIcons.MoreVertical,
                                    contentDescription = if (isCompleted) "Episode watched options" else "Episode options",
                                    tint = if (isCompleted) OtakuColors.StatusSuccess else OtakuColors.TextSecondary,
                                    containerColor = Color.Transparent,
                                    visualSize = 36.dp,
                                    touchTargetSize = 42.dp,
                                    iconSize = 20.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Fixed non-interactive top vignette so status-bar indicators stay readable while scrolling
        OtakuTopVignette(
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Fixed top overlay controls: Back (upper-left) & Share + Pin/Unpin (upper-right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = OtakuMetrics.Space8, vertical = OtakuMetrics.Space8)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OtakuIconButton(
                onClick = onBack,
                icon = OtakuIcons.Back,
                contentDescription = "Back",
                containerColor = Color.Black.copy(alpha = 0.56f),
                borderColor = Color.White.copy(alpha = 0.14f),
                visualSize = 38.dp,
                iconSize = OtakuMetrics.IconMedium
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space4),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OtakuIconButton(
                    onClick = onShareAnime,
                    icon = OtakuIcons.Share,
                    contentDescription = "Share anime",
                    tint = OtakuColors.TextPrimary,
                    containerColor = Color.Black.copy(alpha = 0.56f),
                    borderColor = Color.White.copy(alpha = 0.14f),
                    visualSize = 38.dp,
                    iconSize = OtakuMetrics.IconInline
                )
                OtakuIconButton(
                    onClick = onTogglePin,
                    icon = if (isPinned) OtakuIcons.PinFilled else OtakuIcons.Pin,
                    contentDescription = if (isPinned) "Unpin from Home" else "Pin to Home",
                    tint = if (isPinned) OtakuColors.SelectedControlText else OtakuColors.TextPrimary,
                    containerColor = if (isPinned) OtakuColors.SelectedControl else Color.Black.copy(alpha = 0.56f),
                    borderColor = if (isPinned) OtakuColors.SelectedControl else Color.White.copy(alpha = 0.14f),
                    visualSize = 38.dp,
                    iconSize = OtakuMetrics.IconInline
                )
            }
        }

        // Episode watched override action sheet
        episodeActionTarget?.let { targetEp ->
            val targetProgress = EpisodeCompletionLogic.resolveCanonicalProgress(
                episodeId = targetEp.id,
                animeKey = currentAnimeKey,
                season = targetEp.season,
                episodeNumber = targetEp.episodeNumber,
                progressMap = state.episodeProgress
            )
            val targetIsWatched = targetProgress?.isCompleted
                ?: (history?.episodeId == targetEp.id && history.isCompleted)
            val targetTitle = targetEp.displayTitle?.takeIf { it.isNotBlank() } ?: targetEp.name
            OtakuAdaptiveModal(
                title = targetTitle,
                subtitle = when {
                    targetIsWatched && targetProgress?.manualOverride == true -> "Manually marked watched"
                    targetIsWatched -> "Marked watched"
                    targetProgress != null && targetProgress.progressFraction > 0f ->
                        "In Progress · ${(targetProgress.progressFraction * 100).toInt()}%"
                    else -> "Not watched yet"
                },
                onDismiss = { episodeActionTarget = null }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = OtakuMetrics.ScreenHorizontal,
                            end = OtakuMetrics.ScreenHorizontal,
                            bottom = OtakuMetrics.Space16
                        ),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                ) {
                    OtakuSelectionRow(
                        title = "Play Episode",
                        selected = false,
                        onClick = {
                            episodeActionTarget = null
                            onSelectEpisode(targetEp, selectedDub, selectedSeason)
                        }
                    )
                    OtakuSelectionRow(
                        title = if (targetIsWatched) "Mark Unwatched" else "Mark Watched",
                        subtitle = if (targetIsWatched) {
                            "Overrides automatic completion; keeps resume position"
                        } else {
                            "Updates viewing stats without changing list status"
                        },
                        selected = targetIsWatched,
                        onClick = {
                            onSetEpisodeWatchedOverride(targetEp, !targetIsWatched)
                            episodeActionTarget = null
                        }
                    )
                    if (!isAniListOnly) {
                        val targetCanonEpKey = EpisodeCompletionLogic.canonicalEpisodeKey(
                            animeKey = currentAnimeKey,
                            season = targetEp.season,
                            episodeNumber = targetEp.episodeNumber,
                            episodeId = targetEp.id
                        )
                        val dlKey = com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic.canonicalDownloadKey(
                            targetCanonEpKey,
                            targetEp.dubStatus
                        )
                        val dlRecord = downloadRecords.firstOrNull {
                            it.state != com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.CANCELLED &&
                                com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic.canonicalDownloadKey(
                                    it.canonicalEpisodeKey,
                                    it.dubStatus
                                ) == dlKey
                        }
                        when (dlRecord?.state) {
                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.COMPLETED -> {
                                if (!dlRecord.isFileMissing) {
                                    OtakuSelectionRow(
                                        title = "Play Offline",
                                        subtitle = "${dlRecord.quality} · ${com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic.formatBytes(dlRecord.bytesDownloaded)}",
                                        selected = true,
                                        onClick = {
                                            episodeActionTarget = null
                                            onPlayOfflineEpisode(targetEp, dlRecord)
                                        }
                                    )
                                    OtakuSelectionRow(
                                        title = "Show Download",
                                        subtitle = "Open in Library > Downloads",
                                        selected = false,
                                        onClick = {
                                            episodeActionTarget = null
                                            onShowDownload(dlRecord.canonicalAnimeKey)
                                        }
                                    )
                                } else {
                                    OtakuSelectionRow(
                                        title = "Download Episode",
                                        subtitle = "Previous offline file missing — download again",
                                        selected = false,
                                        onClick = {
                                            episodeActionTarget = null
                                            onRequestDownload(targetEp)
                                        }
                                    )
                                }
                            }
                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.QUEUED,
                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.PREPARING,
                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.DOWNLOADING -> {
                                val pctText = if (dlRecord.totalBytes > 0L) {
                                    " · ${(dlRecord.progressFraction * 100).toInt()}%"
                                } else ""
                                OtakuSelectionRow(
                                    title = "Pause Download",
                                    subtitle = "${dlRecord.state.label}$pctText",
                                    selected = false,
                                    onClick = {
                                        onPauseDownload(dlRecord.downloadId)
                                        episodeActionTarget = null
                                    }
                                )
                                OtakuSelectionRow(
                                    title = "View Download Progress",
                                    subtitle = "Open in Library > Downloads",
                                    selected = false,
                                    onClick = {
                                        episodeActionTarget = null
                                        onShowDownload(dlRecord.canonicalAnimeKey)
                                    }
                                )
                                OtakuSelectionRow(
                                    title = "Cancel Download",
                                    subtitle = "Stop and remove partial file",
                                    selected = false,
                                    onClick = {
                                        onCancelDownload(dlRecord.downloadId)
                                        episodeActionTarget = null
                                    }
                                )
                            }
                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.PAUSED -> {
                                OtakuSelectionRow(
                                    title = "Resume Download",
                                    subtitle = "Paused · ${com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic.formatBytes(dlRecord.bytesDownloaded)}",
                                    selected = false,
                                    onClick = {
                                        onResumeDownload(dlRecord.downloadId)
                                        episodeActionTarget = null
                                    }
                                )
                                OtakuSelectionRow(
                                    title = "View Download Progress",
                                    subtitle = "Open in Library > Downloads",
                                    selected = false,
                                    onClick = {
                                        episodeActionTarget = null
                                        onShowDownload(dlRecord.canonicalAnimeKey)
                                    }
                                )
                                OtakuSelectionRow(
                                    title = "Cancel Download",
                                    subtitle = "Stop and remove partial file",
                                    selected = false,
                                    onClick = {
                                        onCancelDownload(dlRecord.downloadId)
                                        episodeActionTarget = null
                                    }
                                )
                            }
                            com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState.FAILED -> {
                                OtakuSelectionRow(
                                    title = "Choose Another Download",
                                    subtitle = "Select a different quality, server, or stream",
                                    selected = true,
                                    onClick = {
                                        episodeActionTarget = null
                                        onRequestDownload(targetEp)
                                    }
                                )
                                OtakuSelectionRow(
                                    title = "Retry Same Download",
                                    subtitle = dlRecord.errorMessage ?: "Download failed",
                                    selected = false,
                                    onClick = {
                                        onResumeDownload(dlRecord.downloadId)
                                        episodeActionTarget = null
                                    }
                                )
                                OtakuSelectionRow(
                                    title = "Remove Failed Download",
                                    subtitle = "Clear failed record and partial file",
                                    selected = false,
                                    onClick = {
                                        onCancelDownload(dlRecord.downloadId)
                                        episodeActionTarget = null
                                    }
                                )
                            }
                            else -> {
                                OtakuSelectionRow(
                                    title = "Download Episode",
                                    subtitle = "Save for offline playback",
                                    selected = false,
                                    onClick = {
                                        episodeActionTarget = null
                                        onRequestDownload(targetEp)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact Manage Library navigation flow (Root -> Watchlist Status / Custom Collections)
        if (showLibrarySheet) {
            val statusSummary = when {
                currentStatusMode == WatchlistStatusMode.AUTO && currentStatus != null -> "Auto - ${currentStatus.label}"
                currentStatus != null -> currentStatus.label
                else -> "Not in List"
            }
            val collectionSummary = when (memberCollectionCount) {
                0 -> "None"
                1 -> "1 Collection"
                else -> "$memberCollectionCount Collections"
            }
            val sheetTitle = when (librarySheetMode) {
                1 -> "Watchlist Status"
                2 -> "Custom Collections"
                else -> if (isInLibraryOrCollections) "Manage Library" else "Add to Library"
            }
            OtakuAdaptiveModal(
                title = sheetTitle,
                subtitle = title,
                onDismiss = {
                    if (librarySheetMode != 0) {
                        librarySheetMode = 0
                    } else {
                        showLibrarySheet = false
                    }
                },
                footer = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = OtakuMetrics.ScreenHorizontal,
                                vertical = OtakuMetrics.Space12
                            ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        if (librarySheetMode != 0) {
                            OtakuOutlinedButton(onClick = { librarySheetMode = 0 }, compact = true) {
                                Text("Back", maxLines = 1, softWrap = false)
                            }
                        }
                        OtakuPrimaryButton(
                            onClick = {
                                librarySheetMode = 0
                                showLibrarySheet = false
                            },
                            compact = true
                        ) {
                            Text("Done", maxLines = 1, softWrap = false)
                        }
                    }
                }
            ) {
                when (librarySheetMode) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = OtakuMetrics.ScreenHorizontal,
                                    end = OtakuMetrics.ScreenHorizontal,
                                    bottom = OtakuMetrics.Space12
                                ),
                            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                        ) {
                            OtakuSelectionRow(
                                title = "Watchlist Status",
                                subtitle = statusSummary,
                                selected = false,
                                onClick = { librarySheetMode = 1 }
                            )
                            OtakuSelectionRow(
                                title = "Custom Collections",
                                subtitle = collectionSummary,
                                selected = false,
                                onClick = { librarySheetMode = 2 }
                            )
                        }
                    }
                    1 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(
                                start = OtakuMetrics.ScreenHorizontal,
                                end = OtakuMetrics.ScreenHorizontal,
                                bottom = OtakuMetrics.Space12
                            ),
                            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                        ) {
                            item(key = "status_auto") {
                                val isAutoSelected = currentStatusMode == WatchlistStatusMode.AUTO && currentStatus != null
                                OtakuSelectionRow(
                                    title = "Auto (Recommended)",
                                    subtitle = if (isAutoSelected) {
                                        "Auto - ${currentStatus.label}"
                                    } else {
                                        "Updates automatically from episode progress"
                                    },
                                    selected = isAutoSelected,
                                    onClick = { onSetAutoLibraryStatus() }
                                )
                            }
                            items(LibraryStatus.entries, key = { "status_${it.name}" }) { opt ->
                                val isManualSelected = currentStatusMode != WatchlistStatusMode.AUTO && currentStatus == opt
                                OtakuSelectionRow(
                                    title = opt.label,
                                    subtitle = if (isManualSelected) "Manual override" else null,
                                    selected = isManualSelected,
                                    onClick = {
                                        if (isManualSelected) onClearLibraryStatus() else onSetLibraryStatus(opt)
                                    }
                                )
                            }
                            item(key = "status_none") {
                                OtakuSelectionRow(
                                    title = "Not in List",
                                    selected = currentStatus == null,
                                    onClick = { onClearLibraryStatus() }
                                )
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(
                                start = OtakuMetrics.ScreenHorizontal,
                                end = OtakuMetrics.ScreenHorizontal,
                                bottom = OtakuMetrics.Space12
                            ),
                            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                        ) {
                            item(key = "hdr_create_col") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    OtakuCompactButton(
                                        label = "Create New Collection",
                                        leadingIcon = OtakuIcons.Plus,
                                        onClick = { showCreateCollectionModal = true }
                                    )
                                }
                            }
                            if (state.customCollections.isEmpty()) {
                                item(key = "collections_empty") {
                                    Surface(
                                        color = OtakuColors.SurfaceElevated,
                                        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                                        border = BorderStroke(0.7.dp, OtakuColors.Border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "No collections yet. Create one to organize anime independently of watchlist status.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OtakuColors.TextSecondary,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            } else {
                                items(state.customCollections, key = { "col_pick_${it.id}" }) { col ->
                                    val included = CustomCollectionLogic.containsItem(col, currentAnimeKey)
                                    Surface(
                                        color = if (included) OtakuColors.SurfaceHighlight else OtakuColors.SurfaceElevated,
                                        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                                        border = BorderStroke(
                                            width = if (included) 1.1.dp else 0.7.dp,
                                            color = if (included) OtakuColors.SelectedControl else OtakuColors.Border
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
                                            .clickable { onToggleCollection(col.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            CollectionCoverArt(
                                                coverUrls = col.coverArtworkUrls,
                                                contentDescription = col.name,
                                                modifier = Modifier.size(40.dp)
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                Text(
                                                    text = col.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (included) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = OtakuColors.TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${col.count} anime",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = OtakuColors.TextSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                            Icon(
                                                imageVector = if (included) OtakuIcons.CheckCircle else OtakuIcons.CircleOutline,
                                                contentDescription = if (included) "Remove from ${col.name}" else "Add to ${col.name}",
                                                tint = if (included) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Actionable Download Failed sheet (shown once per distinct terminal FAILED event).
        activeFailureSheetRecord?.let { failedRec ->
            val targetEpisodeForFailed = state.episodes.firstOrNull { it.id == failedRec.episodeId }
                ?: AnimeEpisode(
                    id = failedRec.episodeId,
                    url = failedRec.episodeUrl,
                    name = failedRec.episodeName,
                    episodeNumber = failedRec.episodeNumber,
                    season = failedRec.season,
                    dubStatus = failedRec.dubStatus
                )
            val failureReason = failedRec.errorMessage?.takeIf { it.isNotBlank() }
                ?: "We couldn't download this episode using the available servers. You can retry or choose another quality."
            OtakuAdaptiveModal(
                title = "Download Failed",
                subtitle = "${failedRec.episodeName} · ${failedRec.quality}",
                onDismiss = { activeFailureSheetRecord = null },
                footer = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OtakuOutlinedButton(onClick = { activeFailureSheetRecord = null }, compact = true) {
                            Text("Dismiss", maxLines = 1, softWrap = false)
                        }
                    }
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                ) {
                    Text(
                        text = failureReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    OtakuSelectionRow(
                        title = "Retry Download",
                        subtitle = "Reuse automatic server selection and retry",
                        selected = false,
                        onClick = {
                            onResumeDownload(failedRec.downloadId)
                            activeFailureSheetRecord = null
                        }
                    )
                    OtakuSelectionRow(
                        title = "Choose Another Quality",
                        subtitle = "Open the Download Episode quality picker",
                        selected = false,
                        onClick = {
                            activeFailureSheetRecord = null
                            onRequestDownload(targetEpisodeForFailed)
                        }
                    )
                    OtakuSelectionRow(
                        title = "Choose Server Manually",
                        subtitle = "Pick a compatible mirror for this episode",
                        selected = false,
                        onClick = {
                            activeFailureSheetRecord = null
                            onRequestDownload(targetEpisodeForFailed)
                        }
                    )
                }
            }
        }

        if (showCreateCollectionModal) {
            CreateEditCollectionModal(
                title = "New Collection",
                confirmLabel = "Create & Add",
                onConfirm = { name, desc ->
                    onCreateCollectionAndAdd(name, desc)
                    showCreateCollectionModal = false
                },
                onDismiss = { showCreateCollectionModal = false }
            )
        }

        // Troubleshooting guide sheet for missing/unloaded extensions
        if (showTroubleshootingSheet) {
            OtakuTroubleshootingSheet(
                extensionName = sourceLabel,
                onOpenExtensions = onOpenExtensions,
                onRetry = {
                    showTroubleshootingSheet = false
                    onRetryEpisodes()
                },
                onDismiss = { showTroubleshootingSheet = false }
            )
        }

        // Grouped Stream Selector Bottom Sheet
        if (state.showStreamPicker && state.resolvingEpisode != null) {
            StreamSelectorSheet(
                episodeName = state.resolvingEpisode.name,
                streams = state.resolvedStreams,
                preferredQuality = state.playerPrefs.preferredQuality,
                preferredServerHost = state.playerPrefs.preferredServerHost,
                error = state.streamResolutionError,
                onSelectStream = { stream -> onSelectStream(state.resolvingEpisode, stream) },
                onSetDefaultServer = onSetDefaultServer,
                onDismiss = onDismissStreamPicker
            )
        }

        // Legacy in-details source switcher (when no AniList ID linked)
        if (state.showSourceSwitcher) {
            SourceSwitcherSheet(
                currentTitle = title,
                currentSourceId = anime.sourceId,
                sources = state.animeSources,
                targetSource = state.switchTargetSource,
                searchResults = state.switchSearchResults,
                isSearching = state.isSearchingAlternateSource,
                error = state.switchSourceError,
                onSelectSourceToSearch = onSearchAlternateSource,
                onSelectMatch = onSelectAlternateSourceMatch,
                onDismiss = onDismissSourceSwitcher
            )
        }

        // Find Streaming Sources Sheet (unified OtakuAdaptiveModal)
        if (state.showFindSourcesSheet) {
            var pendingSelection by remember(state.showFindSourcesSheet) {
                mutableStateOf<Pair<AnimeSummary, String>?>(null)
            }
            var showOtherResults by remember(state.showFindSourcesSheet, state.findSourceQuery) {
                mutableStateOf(false)
            }
            val aniListRef = state.currentAniListMedia

            val classifiedGroups = remember(state.findSourceGroups, aniListRef, showOtherResults) {
                state.findSourceGroups.map { group ->
                    val ranked = group.items.map { item ->
                        if (aniListRef != null) {
                            SourceMatcher.classify(aniListRef, item, group.source.name)
                        } else {
                            ScoredSourceCandidate(
                                anime = item,
                                sourceName = group.source.name,
                                score = 65,
                                confidence = MatchConfidence.LIKELY
                            )
                        }
                    }.sortedByDescending { it.score }
                    val confident = ranked.filter { it.confidence == MatchConfidence.EXACT || it.confidence == MatchConfidence.LIKELY }
                    val other = ranked.filter { it.confidence == MatchConfidence.UNCERTAIN || it.confidence == MatchConfidence.UNRELATED }
                    Triple(group, confident, other)
                }
            }
            val totalConfident = classifiedGroups.sumOf { it.second.size }
            val totalOther = classifiedGroups.sumOf { it.third.size }

            OtakuAdaptiveModal(
                title = "Find Sources",
                subtitle = "Results from installed extensions",
                onDismiss = onDismissFindSources,
                footer = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = OtakuMetrics.ScreenHorizontal,
                                vertical = OtakuMetrics.Space12
                            ),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OtakuOutlinedButton(
                            onClick = onDismissFindSources,
                            modifier = Modifier.height(OtakuMetrics.ButtonHeight)
                        ) {
                            Text("Cancel", maxLines = 1, softWrap = false)
                        }
                        OtakuPrimaryButton(
                            onClick = {
                                pendingSelection?.let { (match, srcName) ->
                                    onSelectFoundSource(match, srcName)
                                }
                            },
                            enabled = pendingSelection != null,
                            modifier = Modifier
                                .weight(1f)
                                .height(OtakuMetrics.ButtonHeight)
                        ) {
                            Text("Use Source", maxLines = 1, softWrap = false)
                        }
                    }
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                ) {
                    OtakuSearchField(
                        value = state.findSourceQuery,
                        onValueChange = onUpdateFindSourceQuery,
                        placeholder = "Search titles...",
                        onSubmit = { onOpenFindSources(state.findSourceQuery) }
                    )

                    if (state.currentSourceLink != null) {
                        OtakuTextButton(
                            onClick = onClearSourceAndRetryAutoMatch,
                            label = "Retry Match",
                            color = OtakuColors.TextSecondary,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }

                    if (state.isFindingSources) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = OtakuColors.Accent,
                            trackColor = OtakuColors.Border
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12),
                        contentPadding = PaddingValues(bottom = OtakuMetrics.Space12)
                    ) {
                        if (state.animeSources.isEmpty()) {
                            item {
                                OtakuEmptyState(
                                    title = "No extensions loaded",
                                    description = "Install and load a CloudStream anime extension in Extensions first."
                                )
                            }
                        } else {
                            if (!state.isFindingSources && totalConfident == 0 && !showOtherResults) {
                                item(key = "no_confident_match") {
                                    OtakuEmptyState(
                                        title = "No confident match found",
                                        description = "Try searching with a Romaji, English, or Japanese title, or inspect other results.",
                                        actionLabel = if (totalOther > 0) "Show Other ($totalOther)" else null,
                                        onAction = if (totalOther > 0) {
                                            { showOtherResults = true }
                                        } else null
                                    )
                                }
                            }

                            items(classifiedGroups, key = { it.first.source.id }) { (group, confident, other) ->
                                val visibleItems = if (showOtherResults) confident + other else confident
                                if (group.error == null && !group.isLoading && visibleItems.isEmpty()) {
                                    return@items
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)) {
                                    Text(
                                        text = "${group.source.name.uppercase(Locale.getDefault())}${if (group.isLoading) " • SEARCHING" else " (${visibleItems.size})"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OtakuColors.TextMuted
                                    )
                                    when {
                                        group.error != null -> OtakuErrorBanner(
                                            message = group.error,
                                            actionLabel = "Retry",
                                            onAction = { onOpenFindSources(state.findSourceQuery) }
                                        )
                                        else -> visibleItems.take(8).forEach { cand ->
                                            val match = cand.anime
                                            val isSelected = pendingSelection?.first?.id == match.id
                                            val confLabel = cand.confidence.label
                                            Surface(
                                                color = if (isSelected) OtakuColors.SurfaceHighlight else OtakuColors.SurfaceElevated,
                                                shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                                                border = BorderStroke(
                                                    width = if (isSelected) 1.2.dp else 0.7.dp,
                                                    color = if (isSelected) OtakuColors.SelectedControl else OtakuColors.Border
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { pendingSelection = match to group.source.name }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(42.dp, 62.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(OtakuColors.SurfaceHighlight)
                                                    ) {
                                                        if (!match.thumbnailUrl.isNullOrBlank()) {
                                                            AsyncImage(
                                                                model = match.thumbnailUrl,
                                                                contentDescription = match.title,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                        }
                                                    }
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                                    ) {
                                                        Text(
                                                            text = match.title,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                            color = OtakuColors.TextPrimary,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        val meta = listOfNotNull(
                                                            confLabel,
                                                            match.mediaType,
                                                            if (confLabel == null) "Other result" else null
                                                        ).joinToString(" • ")
                                                        Text(
                                                            text = meta,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (cand.confidence == MatchConfidence.EXACT) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = OtakuIcons.Check,
                                                            contentDescription = "Selected",
                                                            tint = OtakuColors.TextPrimary,
                                                            modifier = Modifier.size(OtakuMetrics.IconAction)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (!state.isFindingSources && totalOther > 0 && totalConfident > 0) {
                                item(key = "toggle_other_results") {
                                    OtakuTextButton(
                                        onClick = { showOtherResults = !showOtherResults },
                                        label = if (showOtherResults) "Hide other results" else "Show other results ($totalOther)",
                                        color = OtakuColors.TextSecondary,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // AniList Correct Match Sheet (unified OtakuAdaptiveModal)
        if (state.showCorrectMatchSheet) {
            OtakuAdaptiveModal(
                title = "Correct Match",
                subtitle = "Search AniList for the right entry",
                onDismiss = onDismissCorrectMatch,
                footer = {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = OtakuMetrics.ScreenHorizontal,
                                vertical = OtakuMetrics.Space12
                            ),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OtakuOutlinedButton(onClick = onDismissCorrectMatch, compact = true) {
                            Text("Close", maxLines = 1, softWrap = false)
                        }
                    }
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                ) {
                    OtakuSearchField(
                        value = state.correctMatchQuery,
                        onValueChange = onSearchCorrectMatch,
                        placeholder = "Search anime..."
                    )
                    if (state.isSearchingCorrectMatch) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = OtakuColors.Accent,
                            trackColor = OtakuColors.Border
                        )
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                        contentPadding = PaddingValues(bottom = OtakuMetrics.Space8)
                    ) {
                        items(state.correctMatchResults, key = { it.id }) { cand ->
                            Surface(
                                color = OtakuColors.SurfaceElevated,
                                shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                                border = BorderStroke(0.7.dp, OtakuColors.Border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectCorrectMatch(cand) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp, 60.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(OtakuColors.SurfaceHighlight)
                                    ) {
                                        if (!cand.coverImageUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = cand.coverImageUrl,
                                                contentDescription = cand.displayTitle,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cand.displayTitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = OtakuColors.TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = listOfNotNull(cand.format, cand.seasonYear?.toString()).joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OtakuColors.TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CastMemberCard(
    actor: AnimeActor,
    imageModel: Any?,
    vaImageModel: Any? = null
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = Modifier.width(126.dp)
    ) {
        Column(
            modifier = Modifier.padding(OtakuMetrics.Space12),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(OtakuColors.SurfaceHighlight),
                contentAlignment = Alignment.Center
            ) {
                if (imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = actor.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = actor.name.take(1).uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.titleMedium,
                        color = OtakuColors.TextSecondary
                    )
                }
            }
            Text(
                text = actor.name,
                style = MaterialTheme.typography.labelMedium,
                color = OtakuColors.TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val roleLabel = actor.roleString ?: actor.role
            if (!roleLabel.isNullOrBlank()) {
                Text(
                    text = roleLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!actor.voiceActorName.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (vaImageModel != null) {
                        AsyncImage(
                            model = vaImageModel,
                            contentDescription = actor.voiceActorName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                        )
                    }
                    Text(
                        text = actor.voiceActorName,
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun formatEpochSeconds(unixSeconds: Long): String {
    return runCatching {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(unixSeconds * 1000L))
    }.getOrDefault("")
}

private fun formatEpochMillis(epochMs: Long): String {
    return runCatching {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(epochMs))
    }.getOrDefault("")
}

/**
 * Compact anchored provider dropdown aligned beside the Episodes heading,
 * matching the visual language of [com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactDropdown]
 * while preserving the full CloudStream Find Sources / Source Switcher workflow.
 */
@Composable
private fun WatchSourceDropdown(
    label: String,
    matchSubtitle: String,
    activeSourceId: String,
    sources: List<SourceDescriptor>,
    isAniListOnly: Boolean,
    isUnavailable: Boolean,
    onOpenFindSources: () -> Unit,
    onSelectAlternateSource: (SourceDescriptor) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotionEnabled()
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            tween(durationMillis = OtakuMotion.FastMs, easing = OtakuMotion.StandardEasing)
        },
        label = "source_dropdown_chevron"
    )
    val distinctSources = remember(sources) { sources.distinctBy { it.id } }

    Box(modifier = modifier) {
        Surface(
            color = OtakuColors.SurfaceElevated,
            shape = CircleShape,
            border = BorderStroke(0.6.dp, OtakuColors.Border),
            modifier = Modifier
                .widthIn(max = 160.dp)
                .clip(CircleShape)
                .clickable { expanded = true }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (isAniListOnly || isUnavailable) OtakuColors.TextSecondary else OtakuColors.TextPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = OtakuIcons.ChevronDown,
                    contentDescription = "Change streaming source",
                    tint = OtakuColors.TextSecondary,
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = OtakuColors.SurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(0.6.dp, OtakuColors.Border)
        ) {
            // Current selection metadata header
            if (!isAniListOnly) {
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = matchSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = OtakuIcons.Check,
                                contentDescription = "Selected source",
                                tint = OtakuColors.TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    onClick = { expanded = false },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                )
                HorizontalDivider(color = OtakuColors.Border, thickness = 0.6.dp)
            }

            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        imageVector = OtakuIcons.Search,
                        contentDescription = null,
                        tint = OtakuColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                },
                text = {
                    Text(
                        text = if (isAniListOnly) "Find Sources" else "Switch / Link Source",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = OtakuColors.TextPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                },
                onClick = {
                    expanded = false
                    onOpenFindSources()
                },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                modifier = Modifier.heightIn(min = 44.dp)
            )

            val alternates = distinctSources.filter { it.id != activeSourceId }
            if (alternates.isNotEmpty()) {
                HorizontalDivider(color = OtakuColors.Border, thickness = 0.6.dp)
                alternates.take(8).forEach { source ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = source.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = OtakuColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelectAlternateSource(source)
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                }
            }
        }
    }
}
