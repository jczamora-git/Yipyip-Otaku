package com.jeiziproductions.yipyip.otaku.ui.screens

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.app.ProviderSearchGroup
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuErrorBanner
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

/**
 * Clean multi-source Search screen:
 * - Uses shared `OtakuPageHeader` and `OtakuSearchField`.
 * - Live AniList title suggestions with poster thumbnails.
 * - Grouped CloudStream provider results with `See All`.
 */
@Composable
fun SearchScreen(
    state: OtakuAppState,
    onQueryChange: (String) -> Unit,
    onSearch: (String?) -> Unit,
    onOpenBrowseGroup: (ProviderSearchGroup) -> Unit,
    onOpenAnime: (AnimeSummary, String?) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenExtensions: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val hasSources = state.animeSources.isNotEmpty()
    val showSuggestions = state.searchQuery.trim().length >= 2 &&
        (state.aniListSuggestions.isNotEmpty() || state.isLoadingSuggestions) &&
        !state.isMultiSearching

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
            .imePadding()
    ) {
        OtakuPageHeader(
            title = "Search",
            subtitle = if (hasSources) {
                "${state.animeSources.size} source${if (state.animeSources.size == 1) "" else "s"} available"
            } else null
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = OtakuMetrics.ScreenHorizontal,
                    end = OtakuMetrics.ScreenHorizontal,
                    top = OtakuMetrics.Space8,
                    bottom = OtakuMetrics.Space12
                ),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
        ) {
            OtakuSearchField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = "Search anime...",
                onSubmit = {
                    focusManager.clearFocus()
                    onSearch(null)
                }
            )

            if (state.isMultiSearching || state.isLoadingSuggestions) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = OtakuColors.Accent,
                    trackColor = OtakuColors.Border
                )
            }
        }

        // Live AniList title suggestions (tapping submits title to CloudStream multi-source search)
        if (showSuggestions) {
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
                            onSearch(media.displayTitle)
                        }
                    )
                }
            }
            return@Column
        }

        if (!hasSources) {
            OtakuEmptyState(
                title = "No anime source loaded",
                description = "Download and load a compatible CloudStream plugin in Extensions to search playable anime.",
                actionLabel = "Go to Extensions",
                onAction = onOpenExtensions,
                modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8)
            )
            return@Column
        }

        LazyColumn(
            contentPadding = PaddingValues(top = OtakuMetrics.Space4, bottom = OtakuMetrics.Space32),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space24),
            modifier = Modifier.fillMaxSize()
        ) {
            state.searchError?.let { err ->
                item(key = "search_err") {
                    OtakuErrorBanner(
                        message = err,
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    )
                }
            }

            if (state.multiSourceResults.isEmpty() && !state.isMultiSearching && state.searchHistory.isNotEmpty()) {
                item(key = "recent_history") {
                    Column(
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal),
                        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                    ) {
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

            if (state.multiSourceResults.isEmpty() && !state.isMultiSearching && !state.searchAttempted) {
                item(key = "search_idle") {
                    OtakuEmptyState(
                        title = "Search across ${state.animeSources.size} source(s)",
                        description = "Start typing for live AniList title suggestions, or submit to query all loaded providers.",
                        actionLabel = if (state.searchQuery.isNotBlank()) "Search Now" else null,
                        onAction = if (state.searchQuery.isNotBlank()) {
                            {
                                focusManager.clearFocus()
                                onSearch(null)
                            }
                        } else null,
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
                imageVector = OtakuIcons.Search,
                contentDescription = "Search providers",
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
