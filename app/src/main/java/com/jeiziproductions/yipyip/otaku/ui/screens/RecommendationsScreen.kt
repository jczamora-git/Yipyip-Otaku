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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.core.recommendations.BecauseYouWatchedGroup
import com.jeiziproductions.yipyip.otaku.core.recommendations.BecauseYouWatchedPagination
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationFeed
import com.jeiziproductions.yipyip.otaku.core.recommendations.RecommendationSnapshot
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIconButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSelectionRow
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import kotlinx.coroutines.launch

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
 * Focused destination view for a specific recommendation section:
 * - For You -> dedicated full grid (no redundant segmented control)
 * - Because You Watched -> multi-anime contextual rails with lazy pagination,
 *   per-group Hide/Undo/Restore, and independent individual item feedback
 * - Interested -> dedicated full grid (independent of Favorites and Watchlist)
 */
@Composable
fun RecommendationsScreen(
    feed: RecommendationFeed,
    interested: Map<Int, RecommendationSnapshot>,
    savedAniListIds: Set<Int>,
    initialTab: RecommendationsTab = RecommendationsTab.FOR_YOU,
    hiddenGroups: Map<Int, RecommendationSnapshot> = emptyMap(),
    personalizedEnabled: Boolean = true,
    onBack: () -> Unit,
    onOpenAniListAnime: (AniListMedia) -> Unit,
    onMarkInterested: (AniListMedia) -> Unit,
    onRemoveInterested: (Int) -> Unit,
    onMarkNotForMe: (AniListMedia) -> Unit,
    onSaveToWatchlist: (AniListMedia) -> Unit,
    onHideGroup: (BecauseYouWatchedGroup) -> Unit = {},
    onRestoreGroup: (Int) -> Unit = {},
    onOpenSourceAnime: (Int, String, String?) -> Unit = { _, _, _ -> }
) {
    var feedbackTarget by remember { mutableStateOf<FeedbackSheetTarget?>(null) }
    var groupMenuTarget by remember { mutableStateOf<BecauseYouWatchedGroup?>(null) }
    var showHiddenGroupsSheet by remember { mutableStateOf(false) }
    var visibleGroupCount by rememberSaveable { mutableIntStateOf(BecauseYouWatchedPagination.INITIAL_PAGE_SIZE) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val (headerTitle, headerSubtitle) = when (initialTab) {
        RecommendationsTab.FOR_YOU -> "For You" to "Personalized picks from your activity"
        RecommendationsTab.BECAUSE_YOU_WATCHED -> "Because You Watched" to "Suggestions inspired by your watch history"
        RecommendationsTab.INTERESTED -> "Interested" to "Saved from recommendations"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            OtakuPageHeader(
                title = headerTitle,
                subtitle = headerSubtitle,
                onBack = onBack
            )

            when (initialTab) {
                RecommendationsTab.FOR_YOU -> {
                    if (!personalizedEnabled) {
                        OtakuEmptyState(
                            title = "Personalized recommendations are off",
                            description = "Enable Personalized Recommendations in App Settings to see For You suggestions.",
                            icon = OtakuIcons.Sparkle,
                            modifier = Modifier.padding(OtakuMetrics.ScreenHorizontal)
                        )
                    } else if (feed.forYou.isEmpty()) {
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
                                vertical = OtakuMetrics.Space12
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

                RecommendationsTab.BECAUSE_YOU_WATCHED -> {
                    val allGroups = feed.becauseYouWatched
                    val displayedGroups = remember(allGroups, visibleGroupCount) {
                        BecauseYouWatchedPagination.slice(allGroups, visibleGroupCount)
                    }
                    val remainingGroups = (allGroups.size - displayedGroups.size).coerceAtLeast(0)

                    when {
                        !personalizedEnabled -> {
                            OtakuEmptyState(
                                title = "Personalized recommendations are off",
                                description = "Turn on Personalized Recommendations in App Settings to view suggestions based on your watch history.",
                                icon = OtakuIcons.Sparkle,
                                modifier = Modifier.padding(OtakuMetrics.ScreenHorizontal)
                            )
                        }

                        allGroups.isEmpty() && hiddenGroups.isNotEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(OtakuMetrics.ScreenHorizontal),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                            ) {
                                OtakuEmptyState(
                                    title = "All recommendation groups are hidden",
                                    description = "Restore hidden source groups to see suggestions inspired by your watch history.",
                                    icon = OtakuIcons.Sparkle
                                )
                                OtakuOutlinedButton(
                                    onClick = { showHiddenGroupsSheet = true },
                                    compact = true
                                ) {
                                    Text(
                                        text = "Manage Hidden Groups (${hiddenGroups.size})",
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        allGroups.isEmpty() -> {
                            OtakuEmptyState(
                                title = "No recommendations yet",
                                description = "Watch a few episodes to discover related anime.",
                                icon = OtakuIcons.Sparkle,
                                modifier = Modifier.padding(OtakuMetrics.ScreenHorizontal)
                            )
                        }

                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = OtakuMetrics.Space8, bottom = OtakuMetrics.Space32),
                                verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space24)
                            ) {
                                item(key = "byw_context_header") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = OtakuMetrics.ScreenHorizontal),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Based on ${allGroups.size} anime you've watched",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = OtakuColors.TextMuted,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (hiddenGroups.isNotEmpty()) {
                                            OtakuTextButton(
                                                onClick = { showHiddenGroupsSheet = true },
                                                label = "Hidden (${hiddenGroups.size})",
                                                color = OtakuColors.TextSecondary
                                            )
                                        }
                                    }
                                }

                                items(
                                    displayedGroups,
                                    key = { "byw:${it.anchorAniListId ?: it.anchorTitle}" }
                                ) { group ->
                                    Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    start = OtakuMetrics.ScreenHorizontal,
                                                    end = OtakuMetrics.Space8
                                                ),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                                        ) {
                                            Text(
                                                text = group.heading,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = OtakuColors.TextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            OtakuIconButton(
                                                onClick = { groupMenuTarget = group },
                                                icon = OtakuIcons.MoreVertical,
                                                contentDescription = "Group options for ${group.anchorTitle}",
                                                tint = OtakuColors.TextSecondary,
                                                containerColor = OtakuColors.Background,
                                                visualSize = 36.dp,
                                                touchTargetSize = 48.dp,
                                                iconSize = 18.dp
                                            )
                                        }

                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                                        ) {
                                            items(group.items, key = { "byw_item:${group.anchorAniListId ?: group.anchorTitle}:${it.media.id}" }) { item ->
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

                                if (remainingGroups > 0) {
                                    item(key = "byw_load_more") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = OtakuMetrics.ScreenHorizontal),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            OtakuOutlinedButton(
                                                onClick = {
                                                    visibleGroupCount += BecauseYouWatchedPagination.PAGE_STEP
                                                },
                                                compact = true
                                            ) {
                                                Text(
                                                    text = "Load More ($remainingGroups left)",
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }

                                item(key = "byw_bottom_spacer") {
                                    Spacer(Modifier.padding(bottom = OtakuMetrics.Space12))
                                }
                            }
                        }
                    }
                }

                RecommendationsTab.INTERESTED -> {
                    val list = remember(interested) {
                        interested.values.sortedByDescending { it.savedAtMs }
                    }
                    if (list.isEmpty()) {
                        OtakuEmptyState(
                            title = "No Interested titles yet",
                            description = "Mark recommendations as Interested to save them here independently of Favorites and Watchlist.",
                            icon = OtakuIcons.Bookmark,
                            modifier = Modifier.padding(OtakuMetrics.ScreenHorizontal)
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 112.dp),
                            contentPadding = PaddingValues(
                                horizontal = OtakuMetrics.ScreenHorizontal,
                                vertical = OtakuMetrics.Space12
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

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = OtakuMetrics.Space12)
        )
    }

    // Group overflow menu sheet (independent of individual item feedback)
    groupMenuTarget?.let { group ->
        OtakuAdaptiveModal(
            title = group.anchorTitle,
            subtitle = "Recommendation group options",
            onDismiss = { groupMenuTarget = null }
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
                if (group.anchorAniListId != null && group.anchorAniListId > 0) {
                    OtakuSelectionRow(
                        title = "View Source Anime",
                        subtitle = "Open details for ${group.anchorTitle}",
                        selected = false,
                        onClick = {
                            groupMenuTarget = null
                            onOpenSourceAnime(group.anchorAniListId, group.anchorTitle, group.anchorCoverImageUrl)
                        }
                    )
                }
                OtakuSelectionRow(
                    title = "Hide This Group",
                    subtitle = "Keeps your watch history, library, and individual feedback unchanged",
                    selected = false,
                    onClick = {
                        val anchorId = group.anchorAniListId
                        onHideGroup(group)
                        groupMenuTarget = null
                        if (anchorId != null && anchorId > 0) {
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val result = snackbarHostState.showSnackbar(
                                    message = "Recommendation group hidden",
                                    actionLabel = "Undo",
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    onRestoreGroup(anchorId)
                                }
                            }
                        }
                    }
                )
            }
        }
    }

    if (showHiddenGroupsSheet) {
        HiddenRecommendationGroupsSheet(
            hiddenGroups = hiddenGroups,
            onRestoreGroup = onRestoreGroup,
            onDismiss = { showHiddenGroupsSheet = false }
        )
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
                        "Removes from Interested without touching Library"
                    } else {
                        "Boosts similar picks; does not add to Watchlist"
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

/**
 * Shared modal listing hidden "Because You Watched" source anime groups with
 * individual Restore actions. Reused by RecommendationsScreen and SettingsScreen.
 */
@Composable
fun HiddenRecommendationGroupsSheet(
    hiddenGroups: Map<Int, RecommendationSnapshot>,
    onRestoreGroup: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val list = remember(hiddenGroups) {
        hiddenGroups.values.sortedByDescending { it.savedAtMs }
    }
    OtakuAdaptiveModal(
        title = "Hidden Recommendation Groups",
        subtitle = "Restore source anime groups without affecting watch history",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = OtakuMetrics.ScreenHorizontal,
                    end = OtakuMetrics.ScreenHorizontal,
                    top = OtakuMetrics.Space4,
                    bottom = OtakuMetrics.Space16
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (list.isEmpty()) {
                Text(
                    text = "No recommendation groups are currently hidden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextSecondary
                )
            } else {
                list.forEach { snap ->
                    OtakuSelectionRow(
                        title = snap.title,
                        subtitle = "Hidden group · Tap to restore",
                        selected = false,
                        onClick = { onRestoreGroup(snap.anilistId) }
                    )
                }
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
