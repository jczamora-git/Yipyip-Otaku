package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.anilist.ANILIST_GENRES
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListCatalogCategory
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.home.Discovery2Logic
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionId
import com.jeiziproductions.yipyip.otaku.core.library.PinnedAnimeEntry
import com.jeiziproductions.yipyip.otaku.ui.components.AutoRotatingFeaturedCarousel
import com.jeiziproductions.yipyip.otaku.ui.components.CinematicFeaturedCard
import com.jeiziproductions.yipyip.otaku.ui.components.CompactAnimeListRow
import com.jeiziproductions.yipyip.otaku.ui.components.CompactResumeCard
import com.jeiziproductions.yipyip.otaku.ui.components.RankedPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.ThreeRowHorizontalCarousel
import com.jeiziproductions.yipyip.otaku.core.library.WatchHistoryEntry
import com.jeiziproductions.yipyip.otaku.ui.app.AniListFeedState
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBrandMark
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactDropdown
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuErrorBanner
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIconButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterPlaceholder
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchShortcut
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSectionHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMotion
import com.jeiziproductions.yipyip.otaku.ui.theme.rememberReducedMotionEnabled
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CarouselPosterWidth = 124.dp
private val ContinuePosterWidth = 132.dp

/**
 * Artwork-first, monochrome Yipyip Otaku Discover / Home screen:
 * 1. Brand header with optional update timestamp
 * 2. Unified search shortcut (`OtakuSearchShortcut`)
 * 3. Continue Watching (local state only)
 * 4. Trending Now (AniList)
 * 5. This Season (AniList)
 * 6. Top Rated (AniList)
 * 7. Explore (Genres & Airing Calendar cards)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: OtakuAppState,
    onOpenSearch: () -> Unit,
    onOpenLibrary: (initialTab: Int) -> Unit,
    onOpenExtensions: () -> Unit,
    onResumeHistory: (WatchHistoryEntry) -> Unit,
    onOpenHistoryDetails: (WatchHistoryEntry) -> Unit,
    onOpenAniListAnime: (AniListMedia) -> Unit,
    onOpenSeeAll: (AniListCatalogCategory) -> Unit,
    onOpenGenre: (String) -> Unit,
    onOpenAiringCalendar: (String?) -> Unit,
    onRefreshDiscovery: () -> Unit,
    onSaveHomeLayout: (List<HomeSectionId>, Set<HomeSectionId>) -> Unit = { _, _ -> },
    onOpenRecommendations: (RecommendationsTab) -> Unit = {},
    onScrollingChanged: (Boolean) -> Unit = {},
    hideHeaderLogo: Boolean = false,
    onHeaderLogoBounds: ((Rect) -> Unit)? = null,
    onDismissContinueWatching: (WatchHistoryEntry) -> Unit = {},
    onUndoDismissContinueWatching: (WatchHistoryEntry) -> Unit = {},
    onOpenPinnedAnime: (PinnedAnimeEntry) -> Unit = {},
    onUnpinAnime: (String) -> Unit = {},
    isHomeActive: Boolean = true,
    onSelectHomeGenre: (String) -> Unit = {},
    onRetryHomeGenre: () -> Unit = {},
    onSelectHomeCalendarOption: (String) -> Unit = {}
) {
    val activeSource = state.selectedSource
    val continueWatching = state.continueWatching
    val pinnedAnime = state.pinnedAnime
    val nowMs = remember(state.airingSchedule, state.recentlyAiredSchedule) { System.currentTimeMillis() }
    val nowUnixSeconds = nowMs / 1000L
    val calendarDayOptions = remember(nowMs) { Discovery2Logic.buildCalendarDayOptions(nowMs) }
    val selectedCalendarOption = remember(state.homeCalendarOptionKey, calendarDayOptions) {
        Discovery2Logic.resolveValidCalendarOption(state.homeCalendarOptionKey, calendarDayOptions)
    }
    val filteredCalendarEntries = remember(state.airingSchedule, selectedCalendarOption, nowMs) {
        Discovery2Logic.filterAndSortCalendarEntries(state.airingSchedule, selectedCalendarOption, nowMs)
    }
    val trendingIds = remember(state.trendingFeed.items) { state.trendingFeed.items.map { it.id }.toSet() }
    val homeForYouItems = remember(state.recommendationFeed.forYou, trendingIds) {
        Discovery2Logic.softDeduplicate(state.recommendationFeed.forYou, trendingIds) { it.media.id }
    }
    val forYouAndTrendingIds = remember(trendingIds, homeForYouItems) {
        trendingIds + homeForYouItems.take(12).map { it.media.id }.toSet()
    }
    val bannerByAniListId = remember(
        state.trendingFeed.items,
        state.seasonalFeed.items,
        state.topRatedFeed.items,
        state.recommendationFeed.forYou
    ) {
        buildMap<Int, String> {
            (state.trendingFeed.items + state.seasonalFeed.items + state.topRatedFeed.items + state.recommendationFeed.forYou.map { it.media })
                .forEach { m ->
                    val b = m.bannerImageUrl
                    if (!b.isNullOrBlank()) put(m.id, b)
                }
        }
    }
    var activeForYouIndex by remember { mutableStateOf(0) }
    var activeSeasonalIndex by remember { mutableStateOf(0) }
    val displayOrder = remember(state.homeSectionOrder, state.hiddenHomeSections, pinnedAnime.isNotEmpty()) {
        com.jeiziproductions.yipyip.otaku.core.home.HomeSectionOrdering.effectiveDisplayOrder(
            savedOrder = state.homeSectionOrder,
            hidden = state.hiddenHomeSections,
            hasPinnedAnime = pinnedAnime.isNotEmpty()
        )
    }
    val updatedFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    var showEditHomeSheet by remember { mutableStateOf(false) }
    var openMenuAnimeId by remember { mutableStateOf<String?>(null) }
    var openPinMenuKey by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val isForYouVisible by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.any { it.key == HomeSectionId.FOR_YOU.stableId }
        }
    }
    val isSeasonalVisible by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.any { it.key == HomeSectionId.SEASONAL.stableId }
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        onScrollingChanged(listState.isScrollInProgress)
    }

    Box(modifier = Modifier.fillMaxSize()) {
    PullToRefreshBox(
        isRefreshing = state.isRefreshingDiscovery,
        onRefresh = onRefreshDiscovery,
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(top = OtakuMetrics.Space12, bottom = OtakuMetrics.Space32),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space24)
        ) {
            // A. Fixed Header with Edit Home button
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        OtakuBrandMark(
                            hideLogo = hideHeaderLogo,
                            onLogoBoundsInRoot = onHeaderLogoBounds
                        )
                        if (state.lastDiscoveryUpdatedMs > 0L) {
                            Text(
                                text = "Updated ${updatedFmt.format(Date(state.lastDiscoveryUpdatedMs))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextMuted
                            )
                        }
                    }
                    OtakuIconButton(
                        onClick = { showEditHomeSheet = true },
                        icon = OtakuIcons.ReorderList,
                        contentDescription = "Edit Home",
                        tint = OtakuColors.TextPrimary,
                        containerColor = OtakuColors.Surface,
                        borderColor = OtakuColors.Border,
                        visualSize = 38.dp,
                        touchTargetSize = 44.dp,
                        iconSize = 19.dp
                    )
                }
            }

            // B. Unified Search Shortcut
            item(key = "search_bar") {
                OtakuSearchShortcut(
                    placeholder = "Search anime...",
                    onClick = onOpenSearch,
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                )
            }

            // Setup banner only when zero streaming sources are loaded and auto-restore is not pending
            if (activeSource == null && !state.isRestoringExtensions) {
                item(key = "setup_banner") {
                    Surface(
                        color = OtakuColors.Surface,
                        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                        border = BorderStroke(0.8.dp, OtakuColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = OtakuMetrics.CardPadding,
                                vertical = OtakuMetrics.CardPaddingCompact
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Connect a streaming source",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OtakuColors.TextPrimary
                                )
                                Text(
                                    text = "Load an extension to stream episodes.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary
                                )
                            }
                            OtakuCompactButton(
                                label = "Extensions",
                                onClick = onOpenExtensions,
                                primary = true
                            )
                        }
                    }
                }
            }

            // Reorderable Home sections driven by persisted HomeSectionId order and visibility.
            // Pinned is always promoted first when non-empty without mutating saved ordering.
            for (sectionId in displayOrder) {
                when (sectionId) {
                    HomeSectionId.PINNED -> {
                        if (pinnedAnime.isNotEmpty()) {
                            item(key = sectionId.stableId) {
                                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                    OtakuSectionHeader(
                                        title = "Pinned",
                                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                                    ) {
                                        items(pinnedAnime, key = { "pin:${it.canonicalKey}" }) { entry ->
                                            val pinMenuExpanded = openPinMenuKey == entry.canonicalKey
                                            Box(modifier = Modifier.width(CarouselPosterWidth)) {
                                                OtakuPosterCard(
                                                    title = entry.title,
                                                    posterUrl = entry.thumbnailUrl,
                                                    subtitle = entry.sourceName.takeIf { it.isNotBlank() },
                                                    variant = OtakuPosterVariant.STANDARD,
                                                    onClick = { onOpenPinnedAnime(entry) },
                                                    onLongClick = { openPinMenuKey = entry.canonicalKey },
                                                    onLongClickLabel = "Unpin from Home",
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                DropdownMenu(
                                                    expanded = pinMenuExpanded,
                                                    onDismissRequest = { openPinMenuKey = null },
                                                    containerColor = OtakuColors.SurfaceElevated,
                                                    shape = RoundedCornerShape(14.dp),
                                                    border = BorderStroke(0.7.dp, OtakuColors.Border)
                                                ) {
                                                    DropdownMenuItem(
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = OtakuIcons.Pin,
                                                                contentDescription = null,
                                                                tint = OtakuColors.TextSecondary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        },
                                                        text = {
                                                            Text(
                                                                text = "Unpin from Home",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = OtakuColors.TextPrimary,
                                                                maxLines = 1,
                                                                softWrap = false
                                                            )
                                                        },
                                                        onClick = {
                                                            openPinMenuKey = null
                                                            onUnpinAnime(entry.canonicalKey)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSectionId.CONTINUE_WATCHING -> {
                        if (continueWatching.isNotEmpty()) {
                            item(key = sectionId.stableId) {
                                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                    OtakuSectionHeader(
                                        title = "Continue Watching",
                                        actionLabel = "See All",
                                        onAction = { onOpenLibrary(6) },
                                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                                    ) {
                                        items(continueWatching.take(12), key = { it.animeId }) { entry ->
                                            val menuExpanded = openMenuAnimeId == entry.animeId
                                            Box {
                                                CompactResumeCard(
                                                    title = entry.animeTitle,
                                                    episodeLabel = entry.episodeName,
                                                    posterUrl = entry.thumbnailUrl,
                                                    bannerUrl = entry.anilistId?.let { bannerByAniListId[it] },
                                                    progressFraction = entry.progressFraction,
                                                    onClick = { onOpenHistoryDetails(entry) },
                                                    onResume = { onResumeHistory(entry) },
                                                    onLongClick = { openMenuAnimeId = entry.animeId }
                                                )
                                                DropdownMenu(
                                                    expanded = menuExpanded,
                                                    onDismissRequest = { openMenuAnimeId = null },
                                                    containerColor = OtakuColors.SurfaceElevated,
                                                    shape = RoundedCornerShape(14.dp),
                                                    border = BorderStroke(0.7.dp, OtakuColors.Border)
                                                ) {
                                                    DropdownMenuItem(
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = OtakuIcons.Close,
                                                                contentDescription = null,
                                                                tint = OtakuColors.TextSecondary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        },
                                                        text = {
                                                            Text(
                                                                text = "Remove from Continue Watching",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = OtakuColors.TextPrimary,
                                                                maxLines = 1,
                                                                softWrap = false
                                                            )
                                                        },
                                                        onClick = {
                                                            openMenuAnimeId = null
                                                            onDismissContinueWatching(entry)
                                                            snackbarScope.launch {
                                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                                val res = snackbarHostState.showSnackbar(
                                                                    message = "Removed from Continue Watching",
                                                                    actionLabel = "Undo",
                                                                    duration = SnackbarDuration.Short
                                                                )
                                                                if (res == SnackbarResult.ActionPerformed) {
                                                                    onUndoDismissContinueWatching(entry)
                                                                }
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSectionId.RECENTLY_AIRED -> {
                        val recentlyAired = state.recentlyAiredSchedule
                        if (recentlyAired.isNotEmpty()) {
                            item(key = sectionId.stableId) {
                                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                    OtakuSectionHeader(
                                        title = "Recently Aired",
                                        actionLabel = "See All",
                                        onAction = { onOpenAiringCalendar(null) },
                                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                    )
                                    ThreeRowHorizontalCarousel(
                                        items = recentlyAired.take(18),
                                        keyPrefix = "home_ra",
                                        itemKey = { "${it.media.id}:${it.episode}" }
                                    ) { _, entry ->
                                        val rel = Discovery2Logic.formatRelativeAiredTime(
                                            airingAtUnixSeconds = entry.airingAtUnixSeconds,
                                            nowUnixSeconds = nowUnixSeconds
                                        )
                                        val sub = if (rel.isNotBlank()) "EP ${entry.episode} · $rel" else "EP ${entry.episode}"
                                        CompactAnimeListRow(
                                            title = entry.media.displayTitle,
                                            subtitle = sub,
                                            posterUrl = entry.media.coverImageUrl,
                                            onClick = { onOpenAniListAnime(entry.media) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HomeSectionId.FOR_YOU -> {
                        if (state.recommendationPrefs.personalizedEnabled && homeForYouItems.isNotEmpty()) {
                            val featuredPool = homeForYouItems.take(10)
                            item(key = sectionId.stableId) {
                                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                    OtakuSectionHeader(
                                        title = "For You",
                                        actionLabel = "See All",
                                        onAction = { onOpenRecommendations(RecommendationsTab.FOR_YOU) },
                                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                    )
                                    AutoRotatingFeaturedCarousel(
                                        items = featuredPool,
                                        intervalMs = Discovery2Logic.FEATURED_CAROUSEL_INTERVAL_MS,
                                        transitionDurationMs = Discovery2Logic.FEATURED_CAROUSEL_TRANSITION_MS,
                                        isVisible = isForYouVisible,
                                        isActiveDestination = isHomeActive,
                                        debugLabel = "For You",
                                        itemKey = { idx -> "fy:${featuredPool.getOrNull(idx)?.media?.id ?: idx}" },
                                        onActiveIndexChanged = { activeForYouIndex = it }
                                    ) { featured ->
                                        CinematicFeaturedCard(
                                            eyebrow = featured.reason.takeIf { it.isNotBlank() } ?: "Picked For You",
                                            title = featured.media.displayTitle,
                                            subtitle = listOfNotNull(
                                                featured.media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" },
                                                featured.media.format,
                                                featured.media.seasonYear?.toString()
                                            ).joinToString(" · "),
                                            imageUrl = featured.media.bannerImageUrl ?: featured.media.coverImageUrl,
                                            onClick = { onOpenAniListAnime(featured.media) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HomeSectionId.BECAUSE_YOU_WATCHED -> {
                        val groups = state.recommendationFeed.becauseYouWatched.take(2)
                        if (state.recommendationPrefs.personalizedEnabled && groups.isNotEmpty()) {
                            item(key = sectionId.stableId) {
                                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16)) {
                                    groups.forEachIndexed { gIdx, group ->
                                        val dedupItems = Discovery2Logic.softDeduplicate(
                                            items = group.items,
                                            seenAniListIds = forYouAndTrendingIds,
                                            idSelector = { it.media.id }
                                        ).take(12)
                                        if (dedupItems.isNotEmpty()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = OtakuMetrics.ScreenHorizontal),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    if (!group.anchorCoverImageUrl.isNullOrBlank()) {
                                                        coil3.compose.AsyncImage(
                                                            model = group.anchorCoverImageUrl,
                                                            contentDescription = null,
                                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                            modifier = Modifier
                                                                .size(34.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(OtakuColors.SurfaceElevated)
                                                        )
                                                    }
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                                    ) {
                                                        Text(
                                                            text = "BECAUSE YOU WATCHED",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = OtakuColors.TextMuted,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = group.anchorTitle.ifBlank { group.heading },
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = OtakuColors.TextPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    if (gIdx == 0) {
                                                        OtakuTextButton(
                                                            label = "See All",
                                                            onClick = { onOpenRecommendations(RecommendationsTab.BECAUSE_YOU_WATCHED) },
                                                            color = OtakuColors.TextSecondary
                                                        )
                                                    }
                                                }
                                                LazyRow(
                                                    contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                                                ) {
                                                    items(
                                                        dedupItems,
                                                        key = { "home_byw:${group.anchorAniListId ?: gIdx}:${it.media.id}" }
                                                    ) { item ->
                                                        OtakuPosterCard(
                                                            title = item.media.displayTitle,
                                                            posterUrl = item.media.coverImageUrl,
                                                            subtitle = item.media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" } ?: item.media.format,
                                                            variant = OtakuPosterVariant.STANDARD,
                                                            onClick = { onOpenAniListAnime(item.media) },
                                                            modifier = Modifier.width(CarouselPosterWidth)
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

                    HomeSectionId.TRENDING -> {
                        val trendingItems = state.trendingFeed.items
                        item(key = sectionId.stableId) {
                            if (trendingItems.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                    OtakuSectionHeader(
                                        title = "Trending Now",
                                        actionLabel = "See All",
                                        onAction = { onOpenSeeAll(AniListCatalogCategory.TRENDING) },
                                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                                    ) {
                                        itemsIndexed(
                                            trendingItems.take(12),
                                            key = { _, m -> "home_tr:${m.id}" }
                                        ) { idx, media ->
                                            RankedPosterCard(
                                                rank = idx + 1,
                                                title = media.displayTitle,
                                                posterUrl = media.coverImageUrl,
                                                subtitle = media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" } ?: media.format,
                                                onClick = { onOpenAniListAnime(media) }
                                            )
                                        }
                                    }
                                }
                            } else {
                                DiscoveryCarouselSection(
                                    title = "Trending Now",
                                    feed = state.trendingFeed,
                                    onSeeAll = { onOpenSeeAll(AniListCatalogCategory.TRENDING) },
                                    onItemClick = onOpenAniListAnime,
                                    onRetry = onRefreshDiscovery
                                )
                            }
                        }
                    }

                    HomeSectionId.SEASONAL -> {
                        val seasonalItems = state.seasonalFeed.items
                        item(key = sectionId.stableId) {
                            if (seasonalItems.isNotEmpty()) {
                                val featuredPool = seasonalItems.take(10)
                                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                    OtakuSectionHeader(
                                        title = state.seasonalLabel.ifBlank { "This Season" },
                                        actionLabel = "See All",
                                        onAction = { onOpenSeeAll(AniListCatalogCategory.SEASONAL) },
                                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                    )
                                    AutoRotatingFeaturedCarousel(
                                        items = featuredPool,
                                        intervalMs = Discovery2Logic.FEATURED_CAROUSEL_INTERVAL_MS,
                                        transitionDurationMs = Discovery2Logic.FEATURED_CAROUSEL_TRANSITION_MS,
                                        isVisible = isSeasonalVisible,
                                        isActiveDestination = isHomeActive,
                                        debugLabel = "This Season",
                                        itemKey = { idx -> "se:${featuredPool.getOrNull(idx)?.id ?: idx}" },
                                        onActiveIndexChanged = { activeSeasonalIndex = it }
                                    ) { featured ->
                                        CinematicFeaturedCard(
                                            eyebrow = state.seasonalLabel.ifBlank { "This Season" },
                                            title = featured.displayTitle,
                                            subtitle = listOfNotNull(
                                                featured.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" },
                                                featured.format,
                                                featured.episodes?.let { "$it ep" }
                                            ).joinToString(" · "),
                                            imageUrl = featured.bannerImageUrl ?: featured.coverImageUrl,
                                            onClick = { onOpenAniListAnime(featured) }
                                        )
                                    }
                                }
                            } else {
                                DiscoveryCarouselSection(
                                    title = state.seasonalLabel.ifBlank { "This Season" },
                                    feed = state.seasonalFeed,
                                    onSeeAll = { onOpenSeeAll(AniListCatalogCategory.SEASONAL) },
                                    onItemClick = onOpenAniListAnime,
                                    onRetry = onRefreshDiscovery
                                )
                            }
                        }
                    }

                    HomeSectionId.TOP_RATED -> {
                        val topRatedItems = state.topRatedFeed.items
                        item(key = sectionId.stableId) {
                            if (topRatedItems.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                    OtakuSectionHeader(
                                        title = "Top Rated",
                                        actionLabel = "See All",
                                        onAction = { onOpenSeeAll(AniListCatalogCategory.TOP_RATED) },
                                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                    )
                                    ThreeRowHorizontalCarousel(
                                        items = topRatedItems.take(18),
                                        keyPrefix = "home_top",
                                        itemKey = { it.id }
                                    ) { idx, media ->
                                        val sub = media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" } ?: media.format.orEmpty()
                                        CompactAnimeListRow(
                                            rank = idx + 1,
                                            title = media.displayTitle,
                                            subtitle = sub,
                                            posterUrl = media.coverImageUrl,
                                            onClick = { onOpenAniListAnime(media) }
                                        )
                                    }
                                }
                            } else {
                                DiscoveryCarouselSection(
                                    title = "Top Rated",
                                    feed = state.topRatedFeed,
                                    onSeeAll = { onOpenSeeAll(AniListCatalogCategory.TOP_RATED) },
                                    onItemClick = onOpenAniListAnime,
                                    onRetry = onRefreshDiscovery
                                )
                            }
                        }
                    }

                    HomeSectionId.GENRES -> {
                        val genreFeed = state.homeGenreFeed
                        item(key = sectionId.stableId) {
                            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = OtakuMetrics.ScreenHorizontal),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                                ) {
                                    Text(
                                        text = "Genres",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OtakuColors.TextPrimary,
                                        maxLines = 1
                                    )
                                    OtakuCompactDropdown(
                                        selectedLabel = state.homeSelectedGenre,
                                        options = ANILIST_GENRES,
                                        selectedOption = state.homeSelectedGenre,
                                        optionLabel = { it },
                                        onSelect = onSelectHomeGenre,
                                        maxMenuHeight = 144.dp,
                                        showScrollIndicators = true
                                    )
                                    Box(modifier = Modifier.weight(1f))
                                    OtakuTextButton(
                                        label = "See All",
                                        onClick = { onOpenGenre(state.homeSelectedGenre) },
                                        color = OtakuColors.TextSecondary
                                    )
                                }
                                when {
                                    genreFeed.isLoading && genreFeed.items.isEmpty() -> {
                                        Row(
                                            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal),
                                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                                        ) {
                                            repeat(3) {
                                                OtakuPosterPlaceholder(modifier = Modifier.width(CarouselPosterWidth))
                                            }
                                        }
                                    }
                                    genreFeed.error != null && genreFeed.items.isEmpty() -> {
                                        OtakuErrorBanner(
                                            message = genreFeed.error,
                                            actionLabel = "Retry",
                                            onAction = onRetryHomeGenre,
                                            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                        )
                                    }
                                    genreFeed.items.isEmpty() -> {
                                        Text(
                                            text = "No anime found for ${state.homeSelectedGenre}.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OtakuColors.TextMuted,
                                            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                        )
                                    }
                                    else -> {
                                        ThreeRowHorizontalCarousel(
                                            items = genreFeed.items.take(18),
                                            keyPrefix = "home_gn_${state.homeSelectedGenre}",
                                            itemKey = { it.id }
                                        ) { _, media ->
                                            val sub = listOfNotNull(
                                                media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" },
                                                media.format,
                                                media.seasonYear?.toString()
                                            ).joinToString(" · ")
                                            CompactAnimeListRow(
                                                title = media.displayTitle,
                                                subtitle = sub,
                                                posterUrl = media.coverImageUrl,
                                                onClick = { onOpenAniListAnime(media) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSectionId.CALENDAR -> {
                        item(key = sectionId.stableId) {
                            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = OtakuMetrics.ScreenHorizontal),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                                ) {
                                    Text(
                                        text = "Calendar",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OtakuColors.TextPrimary,
                                        maxLines = 1
                                    )
                                    OtakuCompactDropdown(
                                        selectedLabel = selectedCalendarOption.label,
                                        options = calendarDayOptions,
                                        selectedOption = selectedCalendarOption,
                                        optionLabel = { it.label },
                                        onSelect = { onSelectHomeCalendarOption(it.key) },
                                        maxMenuHeight = 144.dp,
                                        showScrollIndicators = true
                                    )
                                    Box(modifier = Modifier.weight(1f))
                                    OtakuTextButton(
                                        label = "See All",
                                        onClick = { onOpenAiringCalendar(selectedCalendarOption.key) },
                                        color = OtakuColors.TextSecondary
                                    )
                                }
                                when {
                                    state.isLoadingAiring && state.airingSchedule.isEmpty() -> {
                                        Row(
                                            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal),
                                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                                        ) {
                                            repeat(3) {
                                                OtakuPosterPlaceholder(modifier = Modifier.width(CarouselPosterWidth))
                                            }
                                        }
                                    }
                                    state.airingError != null && state.airingSchedule.isEmpty() -> {
                                        OtakuErrorBanner(
                                            message = state.airingError,
                                            actionLabel = "Retry",
                                            onAction = onRefreshDiscovery,
                                            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                        )
                                    }
                                    filteredCalendarEntries.isEmpty() -> {
                                        Text(
                                            text = "No scheduled broadcasts for ${selectedCalendarOption.label}.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OtakuColors.TextMuted,
                                            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                        )
                                    }
                                    else -> {
                                        ThreeRowHorizontalCarousel(
                                            items = filteredCalendarEntries.take(18),
                                            keyPrefix = "home_cal_${selectedCalendarOption.key}",
                                            itemKey = { "${it.media.id}:${it.episode}" }
                                        ) { _, entry ->
                                            val timeLabel = Discovery2Logic.formatCalendarEntryTime(
                                                airingAtUnixSeconds = entry.airingAtUnixSeconds,
                                                includeDate = selectedCalendarOption.isMultiDay
                                            )
                                            val sub = if (timeLabel.isNotBlank()) "EP ${entry.episode} · $timeLabel" else "EP ${entry.episode}"
                                            CompactAnimeListRow(
                                                title = entry.media.displayTitle,
                                                subtitle = sub,
                                                posterUrl = entry.media.coverImageUrl,
                                                onClick = { onOpenAniListAnime(entry.media) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    @Suppress("DEPRECATION")
                    HomeSectionId.EXPLORE -> Unit
                }
            }
        }
    }
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = OtakuMetrics.Space12)
    )
    }

    if (showEditHomeSheet) {
        EditHomeSheet(
            currentOrder = state.homeSectionOrder,
            currentHidden = state.hiddenHomeSections,
            onSave = { updatedOrder, updatedHidden ->
                onSaveHomeLayout(updatedOrder, updatedHidden)
                showEditHomeSheet = false
            },
            onDismiss = { showEditHomeSheet = false }
        )
    }
}

@Composable
private fun DiscoveryCarouselSection(
    title: String,
    feed: AniListFeedState,
    onSeeAll: () -> Unit,
    onItemClick: (AniListMedia) -> Unit,
    onRetry: () -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val sectionState = when {
        feed.isLoading && feed.items.isEmpty() -> 0
        feed.error != null && feed.items.isEmpty() -> 1
        feed.items.isNotEmpty() -> 2
        else -> 3
    }

    Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
        OtakuSectionHeader(
            title = title,
            actionLabel = "See All",
            onAction = onSeeAll,
            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
        )
        AnimatedContent(
            targetState = sectionState,
            transitionSpec = {
                if (reducedMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(tween(OtakuMotion.FadeThroughMs, easing = OtakuMotion.DecelerateEasing)) togetherWith
                        fadeOut(tween(OtakuMotion.FastMs, easing = OtakuMotion.StandardEasing))
                }
            },
            label = "discovery_section_$title"
        ) { target ->
            when (target) {
                0 -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                    ) {
                        items(5) {
                            OtakuPosterPlaceholder(modifier = Modifier.width(CarouselPosterWidth))
                        }
                    }
                }
                1 -> {
                    OtakuErrorBanner(
                        message = feed.error.orEmpty(),
                        actionLabel = "Retry",
                        onAction = onRetry,
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    )
                }
                2 -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                    ) {
                        items(feed.items, key = { it.id }) { media ->
                            OtakuPosterCard(
                                title = media.displayTitle,
                                posterUrl = media.coverImageUrl,
                                subtitle = media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" } ?: media.format,
                                variant = OtakuPosterVariant.STANDARD,
                                onClick = { onItemClick(media) },
                                modifier = Modifier.width(CarouselPosterWidth)
                            )
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}
