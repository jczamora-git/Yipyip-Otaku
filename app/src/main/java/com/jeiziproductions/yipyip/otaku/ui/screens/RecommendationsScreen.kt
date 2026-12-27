package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationFeed
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationSnapshot
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIconButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSegmentedControl
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSelectionRow
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

enum class RecommendationsTab(val index: Int, val label: String) {
    FOR_YOU(0, "For You"),
    BECAUSE_YOU_WATCHED(1, "Because You Watched"),
    INTERESTED(2, "Interested")
}

private data class FeedbackSheetTarget(
    val media: AniListMedia,
    val reason: String?,
    val isInterested: Boolean
)

/**
 * Permanent Recommendations page accessed from Yipyip -> Data -> Recommendations.
 * Always browsable regardless of whether Surprise Recommendations are disabled.
 */
@Composable
fun RecommendationsScreen(
    feed: RecommendationFeed,
    interested: Map<Int, RecommendationSnapshot>,
    savedAniListIds: Set<Int>,
    initialTab: RecommendationsTab = RecommendationsTab.FOR_YOU,
    onBack: () -> Unit,
    onOpenAniListAnime: (AniListMedia) -> Unit,
    onMarkInterested: (AniListMedia) -> Unit,
    onRemoveInterested: (Int) -> Unit,
    onMarkNotForMe: (AniListMedia) -> Unit,
    onSaveToWatchlist: (AniListMedia) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.index) }
    var feedbackTarget by remember { mutableStateOf<FeedbackSheetTarget?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = "Recommendations",
            subtitle = "Local-first picks from your activity",
            onBack = onBack
        )

        OtakuSegmentedControl(
            options = listOf("For You", "Because...", "Interested"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier.padding(
                horizontal = OtakuMetrics.ScreenHorizontal,
                vertical = OtakuMetrics.Space12
            )
        )

        when (selectedTab) {
            0 -> {
                if (feed.forYou.isEmpty()) {
                    OtakuEmptyState(
                        title = "Not enough activity yet",
                        description = "Watch a couple of episodes, favorite a title, or mark recommendations as Interested to personalize this list.",
                        icon = OtakuIcons.Sparkle,
                        modifier = Modifier.padding(OtakuMetrics.ScreenHorizontal)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        contentPadding = PaddingValues(
                            horizontal = OtakuMetrics.ScreenHorizontal,
                            vertical = OtakuMetrics.Space8
                        ),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap),
                        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(feed.forYou, key = { "fy:${it.media.id}" }) { item ->
                            RecommendationPosterTile(
                                media = item.media,
                                subtitle = item.reason,
                                isInterested = item.media.id in interested,
                                variant = OtakuPosterVariant.CATALOG_GRID,
                                onOpen = { onOpenAniListAnime(item.media) },
                                onOpenMenu = {
                                    feedbackTarget = FeedbackSheetTarget(
                                        media = item.media,
                                        reason = item.reason,
                                        isInterested = item.media.id in interested
                                    )
                                }
                            )
                        }
                    }
                }
            }

            1 -> {
                if (feed.becauseYouWatched.isEmpty()) {
                    OtakuEmptyState(
                        title = "No viewing anchors yet",
                        description = "Complete an anime, favorite a title, or watch multiple episodes to unlock contextual recommendations.",
                        icon = OtakuIcons.Sparkle,
                        modifier = Modifier.padding(OtakuMetrics.ScreenHorizontal)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = OtakuMetrics.Space8),
                        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space24)
                    ) {
                        items(
                            feed.becauseYouWatched,
                            key = { "byw:${it.anchorAniListId ?: it.anchorTitle}" }
                        ) { group ->
                            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                Text(
                                    text = group.heading,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary,
                                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                                ) {
                                    items(group.items, key = { "byw_item:${group.anchorTitle}:${it.media.id}" }) { item ->
                                        RecommendationPosterTile(
                                            media = item.media,
                                            subtitle = item.media.scoreOutOfTen?.let { "★ ${"%.1f".format(it)}" } ?: item.media.format,
                                            isInterested = item.media.id in interested,
                                            variant = OtakuPosterVariant.STANDARD,
                                            onOpen = { onOpenAniListAnime(item.media) },
                                            onOpenMenu = {
                                                feedbackTarget = FeedbackSheetTarget(
                                                    media = item.media,
                                                    reason = item.reason,
                                                    isInterested = item.media.id in interested
                                                )
                                            },
                                            modifier = Modifier.width(124.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                val list = remember(interested) {
                    interested.values.sortedByDescending { it.savedAtMs }
                }
                if (list.isEmpty()) {
                    OtakuEmptyState(
                        title = "No Interested titles yet",
                        description = "Mark recommendations as Interested to save them here without cluttering your Library.",
                        icon = OtakuIcons.Bookmark,
                        modifier = Modifier.padding(OtakuMetrics.ScreenHorizontal)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        contentPadding = PaddingValues(
                            horizontal = OtakuMetrics.ScreenHorizontal,
                            vertical = OtakuMetrics.Space8
                        ),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap),
                        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(list, key = { "int:${it.anilistId}" }) { snap ->
                            val media = remember(snap) { snap.toAniListMedia() }
                            RecommendationPosterTile(
                                media = media,
                                subtitle = media.genres.take(2).joinToString(" · ").ifBlank { media.format },
                                isInterested = true,
                                variant = OtakuPosterVariant.CATALOG_GRID,
                                onOpen = { onOpenAniListAnime(media) },
                                onOpenMenu = {
                                    feedbackTarget = FeedbackSheetTarget(
                                        media = media,
                                        reason = "Saved in Interested",
                                        isInterested = true
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    feedbackTarget?.let { target ->
        val alreadySaved = target.media.id in savedAniListIds
        OtakuAdaptiveModal(
            title = target.media.displayTitle,
            subtitle = target.reason,
            onDismiss = { feedbackTarget = null }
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
                    title = if (target.isInterested) "Remove from Interested" else "Interested",
                    subtitle = if (target.isInterested) {
                        "Removes from your Interested collection"
                    } else {
                        "Boosts similar picks; does not add to Library"
                    },
                    selected = target.isInterested,
                    onClick = {
                        if (target.isInterested) {
                            onRemoveInterested(target.media.id)
                        } else {
                            onMarkInterested(target.media)
                        }
                        feedbackTarget = null
                    }
                )
                OtakuSelectionRow(
                    title = if (alreadySaved) "Already in Watchlist" else "Save to Watchlist",
                    subtitle = if (alreadySaved) {
                        "Your existing library status is preserved"
                    } else {
                        "Adds to Plan to Watch in your local library"
                    },
                    selected = alreadySaved,
                    onClick = {
                        if (!alreadySaved) onSaveToWatchlist(target.media)
                        feedbackTarget = null
                    }
                )
                OtakuSelectionRow(
                    title = "Not for me",
                    subtitle = "Hides this anime from recommendations (reversible)",
                    selected = false,
                    onClick = {
                        onMarkNotForMe(target.media)
                        feedbackTarget = null
                    }
                )
            }
        }
    }
}

@Composable
internal fun RecommendationPosterTile(
    media: AniListMedia,
    subtitle: String?,
    isInterested: Boolean,
    variant: OtakuPosterVariant,
    onOpen: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        OtakuPosterCard(
            title = media.displayTitle,
            posterUrl = media.coverImageUrl,
            subtitle = subtitle,
            badge = if (isInterested) "Saved" else null,
            variant = variant,
            onClick = onOpen,
            modifier = Modifier.fillMaxWidth()
        )
        OtakuIconButton(
            onClick = onOpenMenu,
            icon = OtakuIcons.MoreVertical,
            contentDescription = "Recommendation options for ${media.displayTitle}",
            tint = OtakuColors.TextPrimary,
            containerColor = OtakuColors.Background.copy(alpha = 0.78f),
            borderColor = OtakuColors.BorderStrong,
            visualSize = 28.dp,
            touchTargetSize = 36.dp,
            iconSize = 15.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
        )
    }
}
