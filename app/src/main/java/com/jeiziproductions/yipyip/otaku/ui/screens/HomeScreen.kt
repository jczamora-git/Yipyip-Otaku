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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.anilist.ANILIST_GENRES
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListCatalogCategory
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionId
import com.jeiziproductions.yipyip.otaku.core.library.PinnedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.WatchHistoryEntry
import com.jeiziproductions.yipyip.otaku.ui.app.AniListFeedState
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBrandMark
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuErrorBanner
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIconButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterPlaceholder
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchShortcut
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSectionHeader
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
    onOpenAiringCalendar: () -> Unit,
    onRefreshDiscovery: () -> Unit,
    onSaveHomeLayout: (List<HomeSectionId>, Set<HomeSectionId>) -> Unit = { _, _ -> },
    onOpenRecommendations: (RecommendationsTab) -> Unit = {},
    onScrollingChanged: (Boolean) -> Unit = {},
    hideHeaderLogo: Boolean = false,
    onHeaderLogoBounds: ((Rect) -> Unit)? = null,
    onDismissContinueWatching: (WatchHistoryEntry) -> Unit = {},
    onUndoDismissContinueWatching: (WatchHistoryEntry) -> Unit = {},
    onOpenPinnedAnime: (PinnedAnimeEntry) -> Unit = {},
    onUnpinAnime: (String) -> Unit = {}
) {
    val activeSource = state.selectedSource
    val continueWatching = state.continueWatching
    val pinnedAnime = state.pinnedAnime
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
                                            Box(modifier = Modifier.width(ContinuePosterWidth)) {
                                                OtakuPosterCard(
                                                    title = entry.animeTitle,
                                                    posterUrl = entry.thumbnailUrl,
                                                    subtitle = entry.episodeName,
                                                    badge = entry.sourceName,
                                                    progressFraction = entry.progressFraction,
                                                    variant = OtakuPosterVariant.CONTINUE_WATCHING,
                                                    onClick = { onOpenHistoryDetails(entry) },
                                                    onLongClick = { openMenuAnimeId = entry.animeId },
                                                    onLongClickLabel = "Remove from Continue Watching",
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                OtakuIconButton(
                                                    onClick = { onResumeHistory(entry) },
                                                    icon = OtakuIcons.Play,
                                                    contentDescription = "Resume ${entry.animeTitle}",
                                                    tint = OtakuColors.TextPrimary,
                                                    containerColor = OtakuColors.Background.copy(alpha = 0.78f),
                                                    borderColor = OtakuColors.BorderStrong,
                                                    visualSize = 30.dp,
                                                    touchTargetSize = 38.dp,
                                                    iconSize = 14.dp,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(4.dp)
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

                    HomeSectionId.FOR_YOU -> {
                        if (state.recommendationPrefs.personalizedEnabled && state.recommendationFeed.forYou.isNotEmpty()) {
                            item(key = sectionId.stableId) {
                                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                    OtakuSectionHeader(
                                        title = "For You",
                                        actionLabel = "See All",
                                        onAction = { onOpenRecommendations(RecommendationsTab.FOR_YOU) },
                                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                                    ) {
                                        items(
                                            state.recommendationFeed.forYou.take(12),
                                            key = { "home_fy:${it.media.id}" }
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

                    HomeSectionId.BECAUSE_YOU_WATCHED -> {
                        val firstGroup = state.recommendationFeed.becauseYouWatched.firstOrNull()
                        if (state.recommendationPrefs.personalizedEnabled && firstGroup != null && firstGroup.items.isNotEmpty()) {
                            item(key = sectionId.stableId) {
                                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                    OtakuSectionHeader(
                                        title = firstGroup.heading,
                                        actionLabel = "See All",
                                        onAction = { onOpenRecommendations(RecommendationsTab.BECAUSE_YOU_WATCHED) },
                                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                    )
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                                    ) {
                                        items(
                                            firstGroup.items.take(12),
                                            key = { "home_byw:${it.media.id}" }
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

                    HomeSectionId.TRENDING -> {
                        item(key = sectionId.stableId) {
                            DiscoveryCarouselSection(
                                title = "Trending Now",
                                feed = state.trendingFeed,
                                onSeeAll = { onOpenSeeAll(AniListCatalogCategory.TRENDING) },
                                onItemClick = onOpenAniListAnime,
                                onRetry = onRefreshDiscovery
                            )
                        }
                    }

                    HomeSectionId.SEASONAL -> {
                        item(key = sectionId.stableId) {
                            DiscoveryCarouselSection(
                                title = state.seasonalLabel.ifBlank { "This Season" },
                                feed = state.seasonalFeed,
                                onSeeAll = { onOpenSeeAll(AniListCatalogCategory.SEASONAL) },
                                onItemClick = onOpenAniListAnime,
                                onRetry = onRefreshDiscovery
                            )
                        }
                    }

                    HomeSectionId.TOP_RATED -> {
                        item(key = sectionId.stableId) {
                            DiscoveryCarouselSection(
                                title = "Top Rated",
                                feed = state.topRatedFeed,
                                onSeeAll = { onOpenSeeAll(AniListCatalogCategory.TOP_RATED) },
                                onItemClick = onOpenAniListAnime,
                                onRetry = onRefreshDiscovery
                            )
                        }
                    }

                    HomeSectionId.EXPLORE -> {
                        item(key = sectionId.stableId) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = OtakuMetrics.ScreenHorizontal),
                                verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)
                            ) {
                                OtakuSectionHeader(title = "Explore")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                                ) {
                                    ExploreNavCard(
                                        title = "Genres",
                                        subtitle = "Filter by one or more",
                                        onClick = { onOpenGenre(ANILIST_GENRES.first()) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ExploreNavCard(
                                        title = "Calendar",
                                        subtitle = "Next 7 days airing",
                                        onClick = onOpenAiringCalendar,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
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
private fun ExploreNavCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(OtakuMetrics.CardPadding),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = OtakuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = OtakuColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
