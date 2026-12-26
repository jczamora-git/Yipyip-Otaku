package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuErrorBanner
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

/**
 * Full-screen provider Browse results grid opened via "See All" on a multi-source search group.
 * Uses paginated `searchAnime` only — intentionally does NOT call `MainAPI.getMainPage()`.
 */
@Composable
fun BrowseResultsScreen(
    state: OtakuAppState,
    onBack: () -> Unit,
    onOpenAnime: (AnimeSummary, String) -> Unit,
    onLoadMore: () -> Unit
) {
    val source = state.browseSource ?: return
    val results = state.browseResults

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = source.name,
            subtitle = buildString {
                append("\"${state.browseQuery}\"")
                if (results.isNotEmpty()) append(" • ${results.size} result${if (results.size == 1) "" else "s"}")
            },
            onBack = onBack
        )

        if (state.isLoadingBrowse && results.isEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = OtakuColors.Accent,
                trackColor = OtakuColors.Border
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 108.dp),
            contentPadding = PaddingValues(
                horizontal = OtakuMetrics.ScreenHorizontal,
                vertical = OtakuMetrics.Space16
            ),
            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16),
            modifier = Modifier.fillMaxSize()
        ) {
            state.browseError?.let { error ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OtakuErrorBanner(message = error)
                }
            }

            if (results.isEmpty() && !state.isLoadingBrowse && state.browseError == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OtakuEmptyState(
                        title = "No results on ${source.name}",
                        description = "No titles matched \"${state.browseQuery}\"."
                    )
                }
            }

            items(results, key = { it.id }) { anime ->
                OtakuPosterCard(
                    title = anime.title,
                    posterUrl = anime.thumbnailUrl,
                    subtitle = anime.mediaType ?: anime.score?.let { "★ ${"%.1f".format(it)}" },
                    variant = OtakuPosterVariant.CATALOG_GRID,
                    onClick = { onOpenAnime(anime, source.name) }
                )
            }

            if (state.browseHasNextPage && results.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = OtakuMetrics.Space8),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isLoadingMoreBrowse) {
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
}
