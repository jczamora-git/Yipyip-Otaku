package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListSearchFilters
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.app.ProviderSearchGroup
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuErrorBanner
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMotion
import com.jeiziproductions.yipyip.otaku.ui.theme.rememberReducedMotionEnabled

/**
 * Discovery-style Search screen combining:
 * - Advanced AniList metadata catalog & filters (Release Status, Season, Year, Genres, Tags)
 * - Live AniList title suggestions while typing
 * - Preserved CloudStream multi-source provider search (kept clearly separate)
 */
@Composable
fun SearchScreen(
    state: OtakuAppState,
    onQueryChange: (String) -> Unit,
    onSearch: (String?) -> Unit,
    onShuffle: () -> Unit = {},
    onExitShuffle: () -> Unit = {},
    onApplyFilters: (AniListSearchFilters) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onOpenFilters: () -> Unit = {},
    onLoadCatalog: () -> Unit = {},
    onLoadMoreCatalog: () -> Unit = {},
    onOpenAniListAnime: (AniListMedia) -> Unit = {},
    onOpenBrowseGroup: (ProviderSearchGroup) -> Unit,
    onOpenAnime: (AnimeSummary, String?) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenExtensions: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val reducedMotion = rememberReducedMotionEnabled()
    val fastDuration = OtakuMotion.durationOrZero(OtakuMotion.FastMs, reducedMotion)
    var showFiltersSheet by remember { mutableStateOf(false) }
    val gridState = rememberLazyGridState()
    val hasSources = state.animeSources.isNotEmpty()
    val filters = state.searchFilters
    val showSuggestions = state.searchQuery.trim().length >= 2 &&
        (state.aniListSuggestions.isNotEmpty() || state.isLoadingSuggestions) &&
        !state.isMultiSearching
    val showingProviderResults = state.multiSourceResults.isNotEmpty() || state.isMultiSearching

    LaunchedEffect(Unit) {
        if (state.catalogResults.isEmpty() && !state.isLoadingCatalog && state.catalogError == null) {
            onLoadCatalog()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
            .imePadding()
    ) {
        OtakuPageHeader(
            title = "Search",
            subtitle = "Discover anime with AniList"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = OtakuMetrics.ScreenHorizontal,
                    end = OtakuMetrics.ScreenHorizontal,
                    top = OtakuMetrics.Space4,
                    bottom = OtakuMetrics.Space8
                ),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                OtakuSearchField(
                    value = state.searchQuery,
                    onValueChange = onQueryChange,
                    placeholder = "Search anime...",
                    onSubmit = {
                        focusManager.clearFocus()
                        onSearch(null)
                    },
                    modifier = Modifier.weight(1f)
                )

                androidx.compose.material3.IconButton(
                    onClick = {
                        focusManager.clearFocus()
                        onOpenFilters()
                        showFiltersSheet = true
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val filterBg by animateColorAsState(
                            targetValue = if (filters.isEmpty) OtakuColors.SurfaceElevated else OtakuColors.SelectedControl,
                            animationSpec = tween(fastDuration, easing = OtakuMotion.StandardEasing),
                            label = "filter_btn_bg"
                        )
                        val filterTint by animateColorAsState(
                            targetValue = if (filters.isEmpty) OtakuColors.TextPrimary else OtakuColors.SelectedControlText,
                            animationSpec = tween(fastDuration, easing = OtakuMotion.StandardEasing),
                            label = "filter_btn_tint"
                        )
                        Surface(
                            color = filterBg,
                            shape = CircleShape,
                            border = BorderStroke(0.7.dp, if (filters.isEmpty) OtakuColors.Border else OtakuColors.SelectedControl),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = OtakuIcons.Filter,
                                    contentDescription = if (filters.activeFilterCount > 0) {
                                        "Filters, ${filters.activeFilterCount} active"
                                    } else {
                                        "Filters"
                                    },
                                    tint = filterTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (filters.activeFilterCount > 0) {
                            Surface(
                                color = OtakuColors.TextPrimary,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, OtakuColors.Background),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (filters.activeFilterCount > 9) "9+" else filters.activeFilterCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp),
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = OtakuColors.Background,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                androidx.compose.material3.IconButton(
                    onClick = {
                        focusManager.clearFocus()
                        onShuffle()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    val shuffleBg by animateColorAsState(
                        targetValue = if (state.isShuffleMode) OtakuColors.SelectedControl else OtakuColors.SurfaceElevated,
                        animationSpec = tween(fastDuration, easing = OtakuMotion.StandardEasing),
                        label = "shuffle_btn_bg"
                    )
                    val shuffleTint by animateColorAsState(
                        targetValue = if (state.isShuffleMode) OtakuColors.SelectedControlText else OtakuColors.TextPrimary,
                        animationSpec = tween(fastDuration, easing = OtakuMotion.StandardEasing),
                        label = "shuffle_btn_tint"
                    )
                    Surface(
                        color = shuffleBg,
                        shape = CircleShape,
                        border = BorderStroke(0.7.dp, if (state.isShuffleMode) OtakuColors.SelectedControl else OtakuColors.Border),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = OtakuIcons.Shuffle,
                                contentDescription = "Discover random anime",
                                tint = shuffleTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Applied filter chips (removable individually with smooth expand/collapse)
            AnimatedVisibility(
                visible = !filters.isEmpty,
                enter = expandVertically(tween(fastDuration)) + fadeIn(tween(fastDuration)),
                exit = shrinkVertically(tween(fastDuration)) + fadeOut(tween(fastDuration))
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                ) {
                    filters.status?.let { st ->
                        item(key = "chip_status") {
                            RemovableFilterChip(
                                label = st.label,
                                onRemove = { onApplyFilters(filters.copy(status = null)) }
                            )
                        }
                    }
                    filters.season?.let { se ->
                        item(key = "chip_season") {
                            RemovableFilterChip(
                                label = se.label,
                                onRemove = { onApplyFilters(filters.copy(season = null)) }
                            )
                        }
                    }
                    filters.year?.let { yr ->
                        item(key = "chip_year") {
                            RemovableFilterChip(
                                label = yr.toString(),
                                onRemove = { onApplyFilters(filters.copy(year = null)) }
                            )
                        }
                    }
                    items(filters.genres.sorted(), key = { "chip_g:$it" }) { genre ->
                        RemovableFilterChip(
                            label = genre,
                            onRemove = { onApplyFilters(filters.copy(genres = filters.genres - genre)) }
                        )
                    }
                    items(filters.tags.sorted(), key = { "chip_t:$it" }) { tag ->
                        RemovableFilterChip(
                            label = tag,
                            onRemove = { onApplyFilters(filters.copy(tags = filters.tags - tag)) }
                        )
                    }
                }
            }

            if (state.isMultiSearching || state.isLoadingSuggestions) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = OtakuColors.Accent,
                    trackColor = OtakuColors.Border
                )
            }
        }

        // Separate Shuffle / Surprise Me results view (preserves query, history, filters)
        if (state.isShuffleMode) {
            val shuffleGridState = rememberLazyGridState()
            LazyVerticalGrid(
                state = shuffleGridState,
                columns = GridCells.Adaptive(minSize = 108.dp),
                contentPadding = PaddingValues(
                    horizontal = OtakuMetrics.ScreenHorizontal,
                    vertical = OtakuMetrics.Space8
                ),
                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap),
                verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16),
                modifier = Modifier.fillMaxSize()
            ) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "shuffle_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Surprise Me",
                            style = MaterialTheme.typography.titleLarge,
                            color = OtakuColors.TextPrimary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OtakuTextButton(
                                onClick = onShuffle,
                                label = "Shuffle Again",
                                color = OtakuColors.TextPrimary
                            )
                            OtakuTextButton(
                                onClick = onExitShuffle,
                                label = "Back",
                                color = OtakuColors.TextSecondary
                            )
                        }
                    }
                }

                when {
                    state.isLoadingShuffle -> {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "shuffle_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = OtakuColors.Accent, strokeWidth = 2.6.dp)
                            }
                        }
                    }
                    state.shuffleError != null -> {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "shuffle_error") {
                            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)) {
                                OtakuErrorBanner(message = state.shuffleError)
                                OtakuOutlinedButton(onClick = onShuffle) {
                                    Text("Retry", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                    state.shuffleResults.isEmpty() -> {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "shuffle_empty") {
                            OtakuEmptyState(
                                title = "No anime match these filters.",
                                description = "Try removing a filter or shuffling again.",
                                actionLabel = if (!filters.isEmpty) "Clear Filters" else "Shuffle Again",
                                onAction = if (!filters.isEmpty) onClearFilters else onShuffle
                            )
                        }
                    }
                    else -> {
                        items(state.shuffleResults, key = { "shuf:${it.id}" }) { media ->
                            OtakuPosterCard(
                                title = media.displayTitle,
                                posterUrl = media.coverImageUrl,
                                subtitle = listOfNotNull(
                                    media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" },
                                    media.seasonYear?.toString()
                                ).joinToString(" · ").takeIf { it.isNotEmpty() },
                                variant = OtakuPosterVariant.CATALOG_GRID,
                                onClick = { onOpenAniListAnime(media) }
                            )
                        }
                    }
                }
            }
        } else if (showSuggestions) {
            LazyColumn(
                contentPadding = PaddingValues(
                    horizontal = OtakuMetrics.ScreenHorizontal,
                    vertical = OtakuMetrics.Space4
                ),
                verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Text(
                        text = "Suggestions • AniList",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted,
                        modifier = Modifier.padding(bottom = OtakuMetrics.Space4)
                    )
                }
                items(state.aniListSuggestions, key = { "al:${it.id}" }) { media ->
                    AniListSuggestionRow(
                        media = media,
                        onClick = {
                            focusManager.clearFocus()
                            onOpenAniListAnime(media)
                        }
                    )
                }
            }
        } else if (showingProviderResults && state.searchQuery.isNotBlank()) {
            // Preserved CloudStream multi-source provider search results (kept clearly separate)
            LazyColumn(
                contentPadding = PaddingValues(top = OtakuMetrics.Space4, bottom = OtakuMetrics.Space32),
                verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space24),
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.catalogResults.isNotEmpty() || state.isLoadingCatalog) {
                    item(key = "catalog_strip_with_sources") {
                        Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                            Text(
                                text = "AniList Catalog",
                                style = MaterialTheme.typography.titleLarge,
                                color = OtakuColors.TextPrimary,
                                modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                            ) {
                                items(state.catalogResults.take(12), key = { "al_strip:${it.id}" }) { media ->
                                    OtakuPosterCard(
                                        title = media.displayTitle,
                                        posterUrl = media.coverImageUrl,
                                        subtitle = media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" } ?: media.seasonYear?.toString(),
                                        variant = OtakuPosterVariant.STANDARD,
                                        onClick = { onOpenAniListAnime(media) },
                                        modifier = Modifier.width(120.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                state.searchError?.let { err ->
                    item(key = "search_err") {
                        OtakuErrorBanner(
                            message = err,
                            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                        )
                    }
                }

                items(state.multiSourceResults, key = { it.source.id }) { group ->
                    Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = OtakuMetrics.ScreenHorizontal),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = group.source.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (group.isLoading) {
                                    CircularProgressIndicator(
                                        color = OtakuColors.Accent,
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                            if (group.items.isNotEmpty()) {
                                OtakuTextButton(
                                    onClick = { onOpenBrowseGroup(group) },
                                    label = "See All",
                                    color = OtakuColors.TextSecondary
                                )
                            }
                        }

                        when {
                            group.error != null -> {
                                OtakuErrorBanner(
                                    message = "${group.source.name}: ${group.error}",
                                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                )
                            }
                            !group.isLoading && group.items.isEmpty() -> {
                                Text(
                                    text = "No results on ${group.source.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OtakuColors.TextMuted,
                                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                )
                            }
                            group.items.isNotEmpty() -> {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                                ) {
                                    items(group.items.take(12), key = { it.id }) { anime ->
                                        OtakuPosterCard(
                                            title = anime.title,
                                            posterUrl = anime.thumbnailUrl,
                                            subtitle = anime.mediaType ?: anime.score?.let { "★ ${"%.1f".format(it)}" },
                                            variant = OtakuPosterVariant.SEARCH_RESULT,
                                            onClick = { onOpenAnime(anime, group.source.name) },
                                            modifier = Modifier.width(124.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Default AniList Discover Anime / Filtered Search Results poster grid
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = 108.dp),
                contentPadding = PaddingValues(
                    horizontal = OtakuMetrics.ScreenHorizontal,
                    vertical = OtakuMetrics.Space8
                ),
                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap),
                verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16),
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.searchHistory.isNotEmpty() && state.searchQuery.isBlank() && filters.isEmpty) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "recent_history") {
                        Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recent Searches",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OtakuColors.TextSecondary
                                )
                                OtakuTextButton(
                                    onClick = onClearHistory,
                                    label = "Clear",
                                    color = OtakuColors.TextMuted
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)) {
                                items(state.searchHistory, key = { it }) { query ->
                                    RecentSearchChip(
                                        query = query,
                                        onClick = {
                                            focusManager.clearFocus()
                                            onSearch(query)
                                        },
                                        onRemove = { onRemoveHistoryItem(query) }
                                    )
                                }
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }, key = "catalog_heading") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (filters.isEmpty && state.searchQuery.isBlank()) "Discover Anime" else "Search Results",
                            style = MaterialTheme.typography.titleLarge,
                            color = OtakuColors.TextPrimary
                        )
                        if (!hasSources) {
                            OtakuTextButton(
                                onClick = onOpenExtensions,
                                label = "Add Source",
                                color = OtakuColors.TextSecondary
                            )
                        }
                    }
                }

                when {
                    state.isLoadingCatalog && state.catalogResults.isEmpty() -> {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "catalog_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = OtakuColors.Accent, strokeWidth = 2.6.dp)
                            }
                        }
                    }
                    state.catalogError != null && state.catalogResults.isEmpty() -> {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "catalog_error") {
                            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)) {
                                OtakuErrorBanner(message = state.catalogError)
                                OtakuOutlinedButton(onClick = onLoadCatalog) {
                                    Text("Retry", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                    state.catalogResults.isEmpty() -> {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "catalog_empty") {
                            OtakuEmptyState(
                                title = "No anime match these filters.",
                                description = "Try removing a filter or widening your season, year, genre, or tag selection.",
                                actionLabel = if (!filters.isEmpty) "Clear Filters" else null,
                                onAction = if (!filters.isEmpty) onClearFilters else null
                            )
                        }
                    }
                    else -> {
                        items(state.catalogResults, key = { "cat:${it.id}" }) { media ->
                            OtakuPosterCard(
                                title = media.displayTitle,
                                posterUrl = media.coverImageUrl,
                                subtitle = listOfNotNull(
                                    media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" },
                                    media.seasonYear?.toString()
                                ).joinToString(" · ").takeIf { it.isNotEmpty() },
                                variant = OtakuPosterVariant.CATALOG_GRID,
                                onClick = { onOpenAniListAnime(media) }
                            )
                        }
                        if (state.catalogHasNextPage) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "catalog_load_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = OtakuMetrics.Space12),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (state.isLoadingMoreCatalog) {
                                        CircularProgressIndicator(
                                            color = OtakuColors.Accent,
                                            strokeWidth = 2.2.dp,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    } else {
                                        OtakuOutlinedButton(onClick = onLoadMoreCatalog) {
                                            Text("Load More", maxLines = 1, softWrap = false)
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

    if (showFiltersSheet) {
        SearchFiltersSheet(
            appliedFilters = filters,
            availableGenres = state.availableGenres,
            availableTags = state.availableTags,
            isLoadingMetadata = state.isLoadingFilterMetadata,
            onApply = { updated ->
                showFiltersSheet = false
                onApplyFilters(updated)
            },
            onDismiss = { showFiltersSheet = false }
        )
    }
}

@Composable
private fun AniListSuggestionRow(
    media: AniListMedia,
    onClick: () -> Unit
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(OtakuColors.SurfaceElevated)
            ) {
                if (!media.coverImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = media.coverImageUrl,
                        contentDescription = media.displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = media.displayTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OtakuColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(
                    media.format,
                    media.seasonYear?.toString(),
                    media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" }
                ).joinToString(" • ")
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = OtakuIcons.ChevronRight,
                contentDescription = "Open anime details",
                tint = OtakuColors.TextMuted,
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(OtakuMetrics.IconInline)
            )
        }
    }
}

@Composable
private fun RecentSearchChip(
    query: String,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        color = OtakuColors.SurfaceElevated,
        shape = CircleShape,
        border = BorderStroke(0.7.dp, OtakuColors.Border)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = 32.dp)
                .clickable(onClick = onClick)
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = query,
                style = MaterialTheme.typography.labelMedium,
                color = OtakuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = OtakuIcons.Close,
                    contentDescription = "Remove $query",
                    tint = OtakuColors.TextMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
