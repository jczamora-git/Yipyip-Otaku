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
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListCatalogCategory
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuErrorBanner
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

@Composable
fun DiscoverySeeAllScreen(
    state: OtakuAppState,
    onBack: () -> Unit,
    onOpenAniListAnime: (AniListMedia) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit
) {
    val category = state.seeAllCategory
    val feed = state.seeAllFeed
    val title = if (category == AniListCatalogCategory.SEASONAL && state.seasonalLabel.isNotBlank()) {
        state.seasonalLabel
    } else category.title

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = title,
            subtitle = "AniList Catalog",
            onBack = onBack
        )

        if (feed.isLoading && feed.items.isEmpty()) {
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
            feed.error?.let { err ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OtakuErrorBanner(
                        message = err,
                        actionLabel = "Retry",
                        onAction = onRetry
                    )
                }
            }

            if (feed.items.isEmpty() && !feed.isLoading && feed.error == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    OtakuEmptyState(
                        title = "No anime found",
                        description = "AniList returned no items for this section."
                    )
                }
            }

            items(feed.items, key = { it.id }) { media ->
                OtakuPosterCard(
                    title = media.displayTitle,
                    posterUrl = media.coverImageUrl,
                    subtitle = media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" } ?: media.format,
                    badge = media.nextAiring?.let { "EP ${it.episode}" },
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
                        if (state.isLoadingMoreSeeAll) {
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
