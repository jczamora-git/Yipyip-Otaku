package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.anilist.ANILIST_GENRES
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuErrorBanner
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuFilterPill
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSegmentedControl
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

@Composable
fun GenresScreen(
    state: OtakuAppState,
    onBack: () -> Unit,
    onApplyGenreFilters: (Set<String>, Boolean) -> Unit,
    onOpenAniListAnime: (AniListMedia) -> Unit,
    onLoadMore: () -> Unit
) {
    val feed = state.genreFeed
    var showFilterSheet by remember { mutableStateOf(false) }

    val summaryLabel = remember(state.selectedGenres) {
        val sorted = state.selectedGenres.sorted()
        when {
            sorted.isEmpty() -> "All Genres"
            sorted.size == 1 -> sorted.first()
            else -> "${sorted.first()} +${sorted.size - 1}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = "Explore Genres",
            subtitle = if (state.isMultiGenreMode && state.selectedGenres.size > 1) {
                "$summaryLabel • Matches any"
            } else "$summaryLabel • AniList Catalog",
            onBack = onBack,
            trailing = {
                OtakuFilterPill(
                    label = "Filter",
                    selected = state.selectedGenres.isNotEmpty(),
                    onClick = { showFilterSheet = true }
                )
            }
        )

        if (feed.isLoading && feed.items.isEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = OtakuColors.Accent,
                trackColor = OtakuColors.Border
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 112.dp),
            contentPadding = PaddingValues(
                horizontal = OtakuMetrics.ScreenHorizontal,
                vertical = OtakuMetrics.Space16
            ),
            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16),
            modifier = Modifier.fillMaxSize()
        ) {
            feed.error?.let { err ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OtakuErrorBanner(
                        message = err,
                        actionLabel = "Retry",
                        onAction = { onApplyGenreFilters(state.selectedGenres, state.isMultiGenreMode) }
                    )
                }
            }

            if (feed.items.isEmpty() && !feed.isLoading && feed.error == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OtakuEmptyState(
                        title = "No matching anime",
                        description = "AniList returned no items for $summaryLabel.",
                        actionLabel = "Filter Genres",
                        onAction = { showFilterSheet = true }
                    )
                }
            }

            items(feed.items, key = { it.id }) { media ->
                OtakuPosterCard(
                    title = media.displayTitle,
                    posterUrl = media.coverImageUrl,
                    subtitle = media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" } ?: media.format,
                    variant = OtakuPosterVariant.CATALOG_GRID,
                    onClick = { onOpenAniListAnime(media) }
                )
            }

            if (feed.hasNextPage && feed.items.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = OtakuMetrics.Space8),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isLoadingMoreGenre) {
                            CircularProgressIndicator(
                                color = OtakuColors.Accent,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            OtakuCompactButton(label = "Load More", onClick = onLoadMore)
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        var genreQuery by remember(showFilterSheet) { mutableStateOf("") }
        var draftMultiMode by remember(showFilterSheet) { mutableStateOf(state.isMultiGenreMode) }
        var draftSelection by remember(showFilterSheet) { mutableStateOf(state.selectedGenres) }

        val visibleGenres = remember(genreQuery) {
            val q = genreQuery.trim()
            if (q.isEmpty()) ANILIST_GENRES
            else ANILIST_GENRES.filter { it.contains(q, ignoreCase = true) }
        }

        OtakuAdaptiveModal(
            title = "Select Genres",
            subtitle = if (draftMultiMode) "Multiple mode: matches any selected genre" else "Single mode: pick one genre",
            onDismiss = { showFilterSheet = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OtakuTextButton(
                        onClick = { draftSelection = emptySet() },
                        label = "Clear",
                        color = OtakuColors.TextSecondary
                    )
                    Spacer(Modifier.weight(1f))
                    OtakuOutlinedButton(
                        onClick = { showFilterSheet = false },
                        modifier = Modifier.height(OtakuMetrics.ButtonHeight)
                    ) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = {
                            val applied = if (draftSelection.isEmpty()) setOf(ANILIST_GENRES.first()) else draftSelection
                            onApplyGenreFilters(applied, draftMultiMode)
                            showFilterSheet = false
                        },
                        modifier = Modifier.height(OtakuMetrics.ButtonHeight)
                    ) {
                        Text("Apply", maxLines = 1, softWrap = false)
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
                OtakuSegmentedControl(
                    options = listOf("Single", "Multiple"),
                    selectedIndex = if (draftMultiMode) 1 else 0,
                    onSelect = { idx ->
                        val nextMulti = idx == 1
                        if (!nextMulti && draftSelection.size > 1) {
                            // Predictable rule: keep the first alphabetically selected genre when switching to Single
                            draftSelection = setOf(draftSelection.sorted().first())
                        }
                        draftMultiMode = nextMulti
                    }
                )

                OtakuSearchField(
                    value = genreQuery,
                    onValueChange = { genreQuery = it },
                    placeholder = "Search genres..."
                )

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 128.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    contentPadding = PaddingValues(bottom = OtakuMetrics.Space12)
                ) {
                    items(visibleGenres, key = { it }) { genre ->
                        val selected = genre in draftSelection
                        OtakuFilterPill(
                            label = genre,
                            selected = selected,
                            showCheck = draftMultiMode,
                            onClick = {
                                draftSelection = if (draftMultiMode) {
                                    if (selected) draftSelection - genre else draftSelection + genre
                                } else {
                                    setOf(genre)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
