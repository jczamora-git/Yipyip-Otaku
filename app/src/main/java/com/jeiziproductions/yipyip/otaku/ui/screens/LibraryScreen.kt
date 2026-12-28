package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollection
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.SavedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.WatchHistoryEntry
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSectionHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

enum class LibraryCategory(val title: String) {
    WATCHING("Watching"),
    PLAN_TO_WATCH("Plan to Watch"),
    COMPLETED("Completed"),
    ON_HOLD("On Hold"),
    FAVORITES("Favorites"),
    DROPPED("Dropped"),
    HISTORY("Watch History")
}

private val LibraryCarouselPosterWidth = 124.dp

/**
 * Discover-style sectioned Library screen:
 * - Preserves category sections (Watching, Completed, Plan to Watch, On Hold, Dropped, Favorites, Watch History).
 * - Uses shared `OtakuPageHeader`, `OtakuSearchField`, `OtakuSectionHeader`, and `OtakuPosterCard`.
 * - Local title search only (no network calls).
 */
@Composable
fun LibraryScreen(
    state: OtakuAppState,
    onOpenSearch: () -> Unit,
    onOpenCategory: (LibraryCategory) -> Unit,
    onOpenSaved: (SavedAnimeEntry) -> Unit,
    onOpenHistoryDetails: (WatchHistoryEntry) -> Unit,
    onOpenCollection: (CustomCollection) -> Unit = {},
    onCreateCollection: (name: String, description: String) -> Unit = { _, _ -> },
    downloadCompletedCount: Int = 0,
    downloadActiveCount: Int = 0,
    onOpenDownloads: () -> Unit = {}
) {
    var localQuery by remember { mutableStateOf("") }
    var showCreateCollectionModal by remember { mutableStateOf(false) }
    val q = localQuery.trim()

    fun matchesSaved(entry: SavedAnimeEntry): Boolean =
        q.isEmpty() || entry.title.contains(q, ignoreCase = true) || entry.sourceName.contains(q, ignoreCase = true)

    fun matchesHistory(entry: WatchHistoryEntry): Boolean =
        q.isEmpty() || entry.animeTitle.contains(q, ignoreCase = true) || entry.sourceName.contains(q, ignoreCase = true)

    val watching = remember(state.savedAnime, q) {
        state.savedAnime.filter { it.status == LibraryStatus.WATCHING && matchesSaved(it) }
    }
    val planToWatch = remember(state.savedAnime, q) {
        state.savedAnime.filter { it.status == LibraryStatus.PLAN_TO_WATCH && matchesSaved(it) }
    }
    val completed = remember(state.savedAnime, q) {
        state.savedAnime.filter { it.status == LibraryStatus.COMPLETED && matchesSaved(it) }
    }
    val onHold = remember(state.savedAnime, q) {
        state.savedAnime.filter { it.status == LibraryStatus.ON_HOLD && matchesSaved(it) }
    }
    val favorites = remember(state.savedAnime, q) {
        state.savedAnime.filter { it.isFavorite && matchesSaved(it) }
    }
    val dropped = remember(state.savedAnime, q) {
        state.savedAnime.filter { it.status == LibraryStatus.DROPPED && matchesSaved(it) }
    }
    val history = remember(state.watchHistory, q) {
        state.watchHistory.filter(::matchesHistory)
    }
    val collections = remember(state.customCollections, q) {
        if (q.isEmpty()) state.customCollections
        else state.customCollections.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.description.contains(q, ignoreCase = true)
        }
    }

    val isCompletelyEmpty = state.savedAnime.isEmpty() && state.watchHistory.isEmpty() && state.customCollections.isEmpty()
    val hasNoSearchHits = !isCompletelyEmpty &&
        collections.isEmpty() && watching.isEmpty() && planToWatch.isEmpty() && completed.isEmpty() &&
        onHold.isEmpty() && favorites.isEmpty() && dropped.isEmpty() && history.isEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background),
        contentPadding = PaddingValues(bottom = OtakuMetrics.Space32),
        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space24)
    ) {
        item(key = "library_header") {
            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)) {
                OtakuPageHeader(title = "Library")
                if (!isCompletelyEmpty) {
                    OtakuSearchField(
                        value = localQuery,
                        onValueChange = { localQuery = it },
                        placeholder = "Search library...",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    )
                }
                LibraryDownloadsEntryRow(
                    completedCount = downloadCompletedCount,
                    activeCount = downloadActiveCount,
                    onClick = onOpenDownloads,
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                )
            }
        }

        if (isCompletelyEmpty) {
            item(key = "library_empty") {
                OtakuEmptyState(
                    title = "Your library is empty",
                    description = "Save anime, set a watching status, start an episode, or create a custom collection.",
                    actionLabel = "Search Anime",
                    onAction = onOpenSearch,
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                )
            }
            item(key = "sec_collections_empty") {
                Column(
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)
                ) {
                    OtakuSectionHeader(
                        title = "My Collections",
                        actionLabel = "+ New",
                        onAction = { showCreateCollectionModal = true }
                    )
                }
            }
        } else if (hasNoSearchHits) {
            item(key = "library_no_hits") {
                OtakuEmptyState(
                    title = "No matches in library",
                    description = "No saved titles, watch history, or collections matched \"$q\".",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                )
            }
        } else {
            // Custom Collections section (playlist-style user organization)
            if (q.isEmpty() || collections.isNotEmpty()) {
                item(key = "sec_collections") {
                    Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                        OtakuSectionHeader(
                            title = "My Collections",
                            actionLabel = "+ New",
                            onAction = { showCreateCollectionModal = true },
                            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                        )
                        if (collections.isEmpty()) {
                            OtakuEmptyState(
                                title = "Create your first collection",
                                description = "Group anime by genre, mood, or favorites — independent of your watchlist status.",
                                actionLabel = "New Collection",
                                onAction = { showCreateCollectionModal = true },
                                modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                            )
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                            ) {
                                items(collections, key = { "col:${it.id}" }) { col ->
                                    CollectionCard(
                                        collection = col,
                                        onClick = { onOpenCollection(col) },
                                        modifier = Modifier.width(LibraryCarouselPosterWidth)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isCompletelyEmpty || hasNoSearchHits) {
            if (showCreateCollectionModal) {
                item(key = "create_col_anchor") {}
            }
        } else {

        if (watching.isNotEmpty()) {
            item(key = "sec_watching") {
                LibrarySavedSection(
                    title = "Watching",
                    items = watching,
                    watchHistory = state.watchHistory,
                    showProgress = true,
                    onSeeAll = { onOpenCategory(LibraryCategory.WATCHING) },
                    onClickItem = onOpenSaved
                )
            }
        }

        if (planToWatch.isNotEmpty()) {
            item(key = "sec_plan") {
                LibrarySavedSection(
                    title = "Plan to Watch",
                    items = planToWatch,
                    watchHistory = state.watchHistory,
                    showProgress = false,
                    onSeeAll = { onOpenCategory(LibraryCategory.PLAN_TO_WATCH) },
                    onClickItem = onOpenSaved
                )
            }
        }

        if (completed.isNotEmpty()) {
            item(key = "sec_completed") {
                LibrarySavedSection(
                    title = "Completed",
                    items = completed,
                    watchHistory = state.watchHistory,
                    showProgress = false,
                    onSeeAll = { onOpenCategory(LibraryCategory.COMPLETED) },
                    onClickItem = onOpenSaved
                )
            }
        }

        if (onHold.isNotEmpty()) {
            item(key = "sec_hold") {
                LibrarySavedSection(
                    title = "On Hold",
                    items = onHold,
                    watchHistory = state.watchHistory,
                    showProgress = true,
                    onSeeAll = { onOpenCategory(LibraryCategory.ON_HOLD) },
                    onClickItem = onOpenSaved
                )
            }
        }

        if (favorites.isNotEmpty()) {
            item(key = "sec_favorites") {
                LibrarySavedSection(
                    title = "Favorites",
                    items = favorites,
                    watchHistory = state.watchHistory,
                    showProgress = false,
                    onSeeAll = { onOpenCategory(LibraryCategory.FAVORITES) },
                    onClickItem = onOpenSaved
                )
            }
        }

        if (dropped.isNotEmpty()) {
            item(key = "sec_dropped") {
                LibrarySavedSection(
                    title = "Dropped",
                    items = dropped,
                    watchHistory = state.watchHistory,
                    showProgress = false,
                    onSeeAll = { onOpenCategory(LibraryCategory.DROPPED) },
                    onClickItem = onOpenSaved
                )
            }
        }

        if (history.isNotEmpty()) {
            item(key = "sec_history") {
                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                    OtakuSectionHeader(
                        title = "Watch History",
                        actionLabel = "See All",
                        onAction = { onOpenCategory(LibraryCategory.HISTORY) },
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                    ) {
                        items(history.take(12), key = { "hist:${it.animeId}" }) { entry ->
                            OtakuPosterCard(
                                title = entry.animeTitle,
                                posterUrl = entry.thumbnailUrl,
                                subtitle = entry.episodeName,
                                progressFraction = entry.progressFraction.takeIf { it > 0f },
                                variant = OtakuPosterVariant.STANDARD,
                                onClick = { onOpenHistoryDetails(entry) },
                                modifier = Modifier.width(LibraryCarouselPosterWidth)
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showCreateCollectionModal) {
        CreateEditCollectionModal(
            title = "New Collection",
            onConfirm = { name, desc ->
                onCreateCollection(name, desc)
                showCreateCollectionModal = false
            },
            onDismiss = { showCreateCollectionModal = false }
        )
    }
}

@Composable
private fun LibraryDownloadsEntryRow(
    completedCount: Int,
    activeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subtitle = buildString {
        append("$completedCount downloaded episode${if (completedCount == 1) "" else "s"}")
        if (activeCount > 0) append(" · $activeCount active")
    }
    androidx.compose.material3.Surface(
        color = OtakuColors.Surface,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(OtakuMetrics.CardRadius),
        border = androidx.compose.foundation.BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            androidx.compose.material3.Icon(
                imageVector = com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons.Download,
                contentDescription = null,
                tint = OtakuColors.TextPrimary,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "Downloads",
                    style = androidx.compose.material3.MaterialTheme.typography.titleSmall,
                    color = OtakuColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextSecondary
                )
            }
            androidx.compose.material3.Icon(
                imageVector = com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons.ChevronRight,
                contentDescription = "Open Downloads",
                tint = OtakuColors.TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LibrarySavedSection(
    title: String,
    items: List<SavedAnimeEntry>,
    watchHistory: List<WatchHistoryEntry>,
    showProgress: Boolean,
    onSeeAll: () -> Unit,
    onClickItem: (SavedAnimeEntry) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
        OtakuSectionHeader(
            title = title,
            actionLabel = "See All",
            onAction = onSeeAll,
            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
        ) {
            items(items.take(12), key = { "${title}:${it.id}" }) { entry ->
                val history = if (showProgress) {
                    watchHistory.firstOrNull {
                        it.animeId == entry.id ||
                            (entry.anilistId != null && entry.anilistId > 0 && it.anilistId == entry.anilistId)
                    }
                } else null
                OtakuPosterCard(
                    title = entry.title,
                    posterUrl = entry.thumbnailUrl,
                    subtitle = history?.episodeName ?: entry.sourceName,
                    badge = if (entry.isFavorite) "★" else null,
                    progressFraction = history?.progressFraction?.takeIf { it > 0f },
                    variant = OtakuPosterVariant.STANDARD,
                    onClick = { onClickItem(entry) },
                    modifier = Modifier.width(LibraryCarouselPosterWidth)
                )
            }
        }
    }
}

/** Dedicated See All poster grid for a single Library category (no tab strip). */
@Composable
fun LibraryCategoryScreen(
    category: LibraryCategory,
    state: OtakuAppState,
    onBack: () -> Unit,
    onOpenSaved: (SavedAnimeEntry) -> Unit,
    onOpenHistoryDetails: (WatchHistoryEntry) -> Unit,
    onClearHistory: () -> Unit
) {
    val savedItems = remember(category, state.savedAnime) {
        when (category) {
            LibraryCategory.WATCHING -> state.savedAnime.filter { it.status == LibraryStatus.WATCHING }
            LibraryCategory.PLAN_TO_WATCH -> state.savedAnime.filter { it.status == LibraryStatus.PLAN_TO_WATCH }
            LibraryCategory.COMPLETED -> state.savedAnime.filter { it.status == LibraryStatus.COMPLETED }
            LibraryCategory.ON_HOLD -> state.savedAnime.filter { it.status == LibraryStatus.ON_HOLD }
            LibraryCategory.FAVORITES -> state.savedAnime.filter { it.isFavorite }
            LibraryCategory.DROPPED -> state.savedAnime.filter { it.status == LibraryStatus.DROPPED }
            LibraryCategory.HISTORY -> emptyList()
        }
    }
    val historyItems = if (category == LibraryCategory.HISTORY) state.watchHistory else emptyList()
    val count = if (category == LibraryCategory.HISTORY) historyItems.size else savedItems.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = category.title,
            subtitle = "$count item${if (count == 1) "" else "s"}",
            onBack = onBack,
            trailing = if (category == LibraryCategory.HISTORY && historyItems.isNotEmpty()) {
                {
                    OtakuTextButton(
                        onClick = onClearHistory,
                        label = "Clear",
                        color = OtakuColors.TextSecondary
                    )
                }
            } else null
        )

        if (count == 0) {
            OtakuEmptyState(
                title = "No items in ${category.title}",
                description = "Titles added to ${category.title} will appear here.",
                modifier = Modifier.padding(OtakuMetrics.ScreenHorizontal)
            )
        } else {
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
                if (category == LibraryCategory.HISTORY) {
                    items(historyItems, key = { it.animeId }) { entry ->
                        OtakuPosterCard(
                            title = entry.animeTitle,
                            posterUrl = entry.thumbnailUrl,
                            subtitle = entry.episodeName,
                            progressFraction = entry.progressFraction.takeIf { it > 0f },
                            variant = OtakuPosterVariant.CATALOG_GRID,
                            onClick = { onOpenHistoryDetails(entry) }
                        )
                    }
                } else {
                    items(savedItems, key = { it.id }) { entry ->
                        val hist = if (category == LibraryCategory.WATCHING || category == LibraryCategory.ON_HOLD) {
                            state.watchHistory.firstOrNull {
                                it.animeId == entry.id ||
                                    (entry.anilistId != null && entry.anilistId > 0 && it.anilistId == entry.anilistId)
                            }
                        } else null
                        OtakuPosterCard(
                            title = entry.title,
                            posterUrl = entry.thumbnailUrl,
                            subtitle = hist?.episodeName ?: entry.sourceName,
                            badge = if (entry.isFavorite) "★" else null,
                            progressFraction = hist?.progressFraction?.takeIf { it > 0f },
                            variant = OtakuPosterVariant.CATALOG_GRID,
                            onClick = { onOpenSaved(entry) }
                        )
                    }
                }
            }
        }
    }
}
