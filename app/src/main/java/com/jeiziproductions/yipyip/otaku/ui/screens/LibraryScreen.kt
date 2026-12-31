package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollection
import com.jeiziproductions.yipyip.otaku.core.library.LibraryFilterLogic
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.SavedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.library.WatchHistoryEntry
import com.jeiziproductions.yipyip.otaku.core.library.WatchlistFilter
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactDropdown
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIconButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSectionHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMotion
import kotlinx.coroutines.launch

enum class LibraryCategory(val title: String) {
    ALL_WATCHLIST("All Watchlist"),
    WATCHING("Watching"),
    PLAN_TO_WATCH("Plan to Watch"),
    COMPLETED("Completed"),
    ON_HOLD("On Hold"),
    FAVORITES("Favorites"),
    DROPPED("Dropped"),
    HISTORY("Watch History");

    fun isWatchlistCategory(): Boolean = when (this) {
        ALL_WATCHLIST, WATCHING, PLAN_TO_WATCH, COMPLETED, ON_HOLD, DROPPED -> true
        FAVORITES, HISTORY -> false
    }

    fun toWatchlistFilter(): WatchlistFilter? = when (this) {
        ALL_WATCHLIST -> WatchlistFilter.ALL
        WATCHING -> WatchlistFilter.WATCHING
        PLAN_TO_WATCH -> WatchlistFilter.PLAN_TO_WATCH
        COMPLETED -> WatchlistFilter.COMPLETED
        ON_HOLD -> WatchlistFilter.ON_HOLD
        DROPPED -> WatchlistFilter.DROPPED
        FAVORITES, HISTORY -> null
    }
}

private fun WatchlistFilter.toLibraryCategory(): LibraryCategory = when (this) {
    WatchlistFilter.ALL -> LibraryCategory.ALL_WATCHLIST
    WatchlistFilter.WATCHING -> LibraryCategory.WATCHING
    WatchlistFilter.PLAN_TO_WATCH -> LibraryCategory.PLAN_TO_WATCH
    WatchlistFilter.COMPLETED -> LibraryCategory.COMPLETED
    WatchlistFilter.ON_HOLD -> LibraryCategory.ON_HOLD
    WatchlistFilter.DROPPED -> LibraryCategory.DROPPED
}

private val LibraryCarouselPosterWidth = 124.dp
private val LibraryCollectionCardWidth = 132.dp

/**
 * Discovery-style sectioned Library screen:
 * - Watchlist (with compact status dropdown, default Watching) + See All
 * - My Collections (horizontal folder cards + New Collection) + See All
 * - Favorites (horizontal poster carousel) + See All
 * - Downloads (compact offline summary card)
 *
 * Intentionally excludes Continue Watching and Watch History (kept on Home / Data).
 */
@Composable
fun LibraryScreen(
    state: OtakuAppState,
    onOpenSearch: () -> Unit,
    onOpenCategory: (LibraryCategory) -> Unit,
    onOpenSaved: (SavedAnimeEntry) -> Unit,
    onOpenHistoryDetails: (WatchHistoryEntry) -> Unit = {},
    onOpenCollection: (CustomCollection) -> Unit = {},
    onCreateCollection: (name: String, description: String) -> Unit = { _, _ -> },
    onOpenInterestedAll: () -> Unit = {},
    onOpenAniListAnime: (com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia) -> Unit = {},
    downloadCompletedCount: Int = 0,
    downloadActiveCount: Int = 0,
    downloadTotalBytes: Long = 0L,
    onOpenDownloads: () -> Unit = {},
    onShareLibrary: () -> Unit = {},
    onChangeWatchlistStatus: (SavedAnimeEntry, LibraryStatus) -> Unit = { _, _ -> },
    onRemoveFromWatchlist: (SavedAnimeEntry) -> Unit = {},
    onRestoreWatchlistEntry: (SavedAnimeEntry) -> Unit = {}
) {
    var localQuery by rememberSaveable { mutableStateOf("") }
    var selectedWatchlistFilterName by rememberSaveable { mutableStateOf(WatchlistFilter.DEFAULT.name) }
    val selectedWatchlistFilter = remember(selectedWatchlistFilterName) {
        WatchlistFilter.entries.firstOrNull { it.name == selectedWatchlistFilterName } ?: WatchlistFilter.DEFAULT
    }
    var showCreateCollectionModal by remember { mutableStateOf(false) }
    var showAllCollectionsModal by remember { mutableStateOf(false) }
    var openWatchlistMenuId by remember { mutableStateOf<String?>(null) }
    var statusPickerTarget by remember { mutableStateOf<SavedAnimeEntry?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()
    val q = localQuery.trim()

    val collectionIndex = remember(state.customCollections) {
        LibraryFilterLogic.buildCollectionMembershipIndex(state.customCollections)
    }

    val watchlistItems = remember(state.savedAnime, selectedWatchlistFilter, q, collectionIndex) {
        LibraryFilterLogic.filterWatchlist(
            savedAnime = state.savedAnime,
            filter = selectedWatchlistFilter,
            query = q,
            collectionIndex = collectionIndex
        )
    }

    val collections = remember(state.customCollections, q) {
        LibraryFilterLogic.filterCollections(state.customCollections, q)
    }

    val favorites = remember(state.savedAnime, q, collectionIndex) {
        LibraryFilterLogic.filterFavorites(
            savedAnime = state.savedAnime,
            query = q,
            collectionIndex = collectionIndex
        )
    }

    val showSearchField = state.savedAnime.isNotEmpty() || state.customCollections.isNotEmpty()
    val hasNoSearchHits = q.isNotEmpty() &&
        watchlistItems.isEmpty() && collections.isEmpty() && favorites.isEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = OtakuMetrics.Space32),
        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space24)
    ) {
        item(key = "library_header") {
            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)) {
                OtakuPageHeader(
                    title = "Library",
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OtakuIconButton(
                                onClick = onShareLibrary,
                                icon = OtakuIcons.Share,
                                contentDescription = "Share anime shelf",
                                tint = OtakuColors.TextPrimary,
                                containerColor = OtakuColors.SurfaceElevated,
                                borderColor = OtakuColors.Border,
                                visualSize = 36.dp,
                                touchTargetSize = 48.dp,
                                iconSize = 18.dp
                            )
                            LibraryDownloadsHeaderButton(
                                completedCount = downloadCompletedCount,
                                activeCount = downloadActiveCount,
                                onClick = onOpenDownloads
                            )
                        }
                    }
                )
                if (showSearchField) {
                    OtakuSearchField(
                        value = localQuery,
                        onValueChange = { localQuery = it },
                        placeholder = "Search your library...",
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    )
                }
            }
        }

        if (hasNoSearchHits) {
            item(key = "library_no_hits") {
                OtakuEmptyState(
                    title = "No matches in library",
                    description = "No watchlist titles, favorites, or collections matched \"$q\".",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                )
            }
        } else {
            // 1. Watchlist section with inline status dropdown + See All
            item(key = "sec_watchlist") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap),
                    modifier = Modifier.animateContentSize(
                        animationSpec = tween(
                            durationMillis = OtakuMotion.FastMs,
                            easing = OtakuMotion.StandardEasing
                        )
                    )
                ) {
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
                                text = "Watchlist",
                                style = MaterialTheme.typography.titleLarge,
                                color = OtakuColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            OtakuCompactDropdown(
                                selectedLabel = selectedWatchlistFilter.label,
                                options = WatchlistFilter.entries,
                                selectedOption = selectedWatchlistFilter,
                                optionLabel = { it.label },
                                onSelect = { selectedWatchlistFilterName = it.name }
                            )
                        }
                        OtakuTextButton(
                            onClick = { onOpenCategory(selectedWatchlistFilter.toLibraryCategory()) },
                            label = "See All",
                            color = OtakuColors.TextSecondary,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (watchlistItems.isEmpty()) {
                        LibrarySectionEmptyCard(
                            title = if (q.isNotEmpty()) {
                                "No ${selectedWatchlistFilter.label.lowercase()} matches"
                            } else {
                                "Nothing in ${selectedWatchlistFilter.label}"
                            },
                            description = if (state.savedAnime.isEmpty()) {
                                "Discover anime and add titles to your watchlist."
                            } else {
                                "Switch the filter or update an anime's status to see it here."
                            },
                            actionLabel = if (state.savedAnime.isEmpty()) "Search Anime" else null,
                            onAction = if (state.savedAnime.isEmpty()) onOpenSearch else null,
                            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                        )
                    } else {
                        val showProgress = selectedWatchlistFilter == WatchlistFilter.WATCHING ||
                            selectedWatchlistFilter == WatchlistFilter.ON_HOLD ||
                            selectedWatchlistFilter == WatchlistFilter.ALL
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                        ) {
                            items(watchlistItems.take(16), key = { "wl:${it.id}" }) { entry ->
                                val history = if (showProgress) {
                                    state.watchHistory.firstOrNull {
                                        it.animeId == entry.id ||
                                            (entry.anilistId != null && entry.anilistId > 0 && it.anilistId == entry.anilistId)
                                    }
                                } else null
                                val menuExpanded = openWatchlistMenuId == entry.id
                                Box {
                                    OtakuPosterCard(
                                        title = entry.title,
                                        posterUrl = entry.thumbnailUrl,
                                        subtitle = history?.episodeName ?: entry.status?.label ?: entry.sourceName,
                                        progressFraction = history?.progressFraction?.takeIf { it > 0f },
                                        variant = OtakuPosterVariant.STANDARD,
                                        onClick = { onOpenSaved(entry) },
                                        onLongClick = { openWatchlistMenuId = entry.id },
                                        onLongClickLabel = "Manage Watchlist item",
                                        modifier = Modifier.width(LibraryCarouselPosterWidth)
                                    )
                                    WatchlistCardContextMenu(
                                        expanded = menuExpanded,
                                        onDismiss = { openWatchlistMenuId = null },
                                        onChangeStatus = {
                                            openWatchlistMenuId = null
                                            statusPickerTarget = entry
                                        },
                                        onRemove = {
                                            openWatchlistMenuId = null
                                            val snapshot = entry
                                            onRemoveFromWatchlist(snapshot)
                                            snackbarScope.launch {
                                                snackbarHostState.currentSnackbarData?.dismiss()
                                                val res = snackbarHostState.showSnackbar(
                                                    message = "Removed from Watchlist",
                                                    actionLabel = "Undo",
                                                    duration = SnackbarDuration.Short
                                                )
                                                if (res == SnackbarResult.ActionPerformed) {
                                                    onRestoreWatchlistEntry(snapshot)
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

            // 2. My Collections (horizontal folder cards + New Collection) + See All
            if (q.isEmpty() || collections.isNotEmpty()) {
                item(key = "sec_collections") {
                    Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                        OtakuSectionHeader(
                            title = "My Collections",
                            actionLabel = "See All",
                            onAction = { showAllCollectionsModal = true },
                            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                        )
                        if (collections.isEmpty()) {
                            LibrarySectionEmptyCard(
                                title = "No collections yet",
                                description = "Organize anime by genre, mood, or rewatch list.",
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
                                        modifier = Modifier.width(LibraryCollectionCardWidth)
                                    )
                                }
                                if (q.isEmpty()) {
                                    item(key = "col_new_card") {
                                        NewCollectionCard(
                                            onClick = { showCreateCollectionModal = true },
                                            modifier = Modifier.width(LibraryCollectionCardWidth)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Favorites (horizontal poster carousel) + See All
            if (q.isEmpty() || favorites.isNotEmpty()) {
                item(key = "sec_favorites") {
                    Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                        OtakuSectionHeader(
                            title = "Favorites",
                            actionLabel = "See All",
                            onAction = { onOpenCategory(LibraryCategory.FAVORITES) },
                            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                        )
                        if (favorites.isEmpty()) {
                            LibrarySectionEmptyCard(
                                title = "No favorites yet",
                                description = "Bookmark anime from Details to keep them close here.",
                                modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                            )
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                            ) {
                                items(favorites.take(16), key = { "fav:${it.id}" }) { entry ->
                                    OtakuPosterCard(
                                        title = entry.title,
                                        posterUrl = entry.thumbnailUrl,
                                        subtitle = entry.status?.label ?: entry.sourceName,
                                        variant = OtakuPosterVariant.STANDARD,
                                        onClick = { onOpenSaved(entry) },
                                        modifier = Modifier.width(LibraryCarouselPosterWidth)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Interested (conditional — strictly independent of Favorites & Watchlist)
            val interestedList = state.interestedRecommendations.values
                .sortedByDescending { it.savedAtMs }
                .filter { q.isEmpty() || it.title.contains(q, ignoreCase = true) }
            if (interestedList.isNotEmpty()) {
                item(key = "sec_interested") {
                    Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                        OtakuSectionHeader(
                            title = "Interested",
                            actionLabel = "See All",
                            onAction = onOpenInterestedAll,
                            modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                        ) {
                            items(interestedList.take(16), key = { "int_lib:${it.anilistId}" }) { snap ->
                                val media = remember(snap) { snap.toAniListMedia() }
                                OtakuPosterCard(
                                    title = media.displayTitle,
                                    posterUrl = media.coverImageUrl,
                                    subtitle = media.genres.take(2).joinToString(" · ").ifBlank { media.format },
                                    variant = OtakuPosterVariant.STANDARD,
                                    onClick = { onOpenAniListAnime(media) },
                                    modifier = Modifier.width(LibraryCarouselPosterWidth)
                                )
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
            .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space16)
    )
    }

    statusPickerTarget?.let { target ->
        WatchlistStatusPickerModal(
            title = target.title,
            currentStatus = target.status,
            onSelect = { newStatus ->
                onChangeWatchlistStatus(target, newStatus)
                statusPickerTarget = null
            },
            onDismiss = { statusPickerTarget = null }
        )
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

    if (showAllCollectionsModal) {
        AllCollectionsModal(
            collections = state.customCollections,
            onOpenCollection = { col ->
                showAllCollectionsModal = false
                onOpenCollection(col)
            },
            onNewCollection = {
                showAllCollectionsModal = false
                showCreateCollectionModal = true
            },
            onDismiss = { showAllCollectionsModal = false }
        )
    }
}

@Composable
private fun LibrarySectionEmptyCard(
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.6.dp, OtakuColors.Border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = OtakuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (actionLabel != null && onAction != null) {
                OtakuTextButton(
                    onClick = onAction,
                    label = actionLabel,
                    color = OtakuColors.TextPrimary
                )
            }
        }
    }
}

@Composable
private fun NewCollectionCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(OtakuMetrics.PosterRadius))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            color = OtakuColors.Surface,
            shape = RoundedCornerShape(OtakuMetrics.PosterRadius),
            border = BorderStroke(0.8.dp, OtakuColors.BorderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = OtakuIcons.Plus,
                    contentDescription = "New Collection",
                    tint = OtakuColors.TextSecondary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Text(
            text = "New Collection",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = OtakuColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LibraryDownloadsHeaderButton(
    completedCount: Int,
    activeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val description = buildString {
        append("Downloads, $completedCount completed episode")
        if (completedCount != 1) append("s")
        if (activeCount > 0) append(", $activeCount active")
    }
    Box(
        modifier = modifier
            .size(width = if (completedCount > 0) 64.dp else 48.dp, height = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = OtakuColors.SurfaceElevated,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(0.6.dp, OtakuColors.Border)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box {
                    Icon(
                        imageVector = OtakuIcons.Download,
                        contentDescription = null,
                        tint = OtakuColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    if (activeCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(OtakuColors.Accent)
                        )
                    }
                }
                if (completedCount > 0) {
                    Text(
                        text = completedCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun AllCollectionsModal(
    collections: List<CustomCollection>,
    onOpenCollection: (CustomCollection) -> Unit,
    onNewCollection: () -> Unit,
    onDismiss: () -> Unit
) {
    OtakuAdaptiveModal(
        title = "My Collections",
        subtitle = "${collections.size} collection${if (collections.size == 1) "" else "s"}",
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OtakuTextButton(
                    onClick = onDismiss,
                    label = "Close",
                    color = OtakuColors.TextSecondary
                )
                OtakuTextButton(
                    onClick = onNewCollection,
                    label = "+ New Collection",
                    color = OtakuColors.TextPrimary
                )
            }
        }
    ) {
        if (collections.isEmpty()) {
            OtakuEmptyState(
                title = "No collections yet",
                description = "Create a collection to organize your favorite anime.",
                modifier = Modifier.padding(
                    horizontal = OtakuMetrics.ScreenHorizontal,
                    vertical = OtakuMetrics.Space16
                )
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    horizontal = OtakuMetrics.ScreenHorizontal,
                    vertical = OtakuMetrics.Space8
                ),
                verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(collections, key = { "modal_col:${it.id}" }) { col ->
                    Surface(
                        color = OtakuColors.SurfaceElevated,
                        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                        border = BorderStroke(0.6.dp, OtakuColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenCollection(col) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CollectionCoverArt(
                                coverUrls = col.coverArtworkUrls,
                                contentDescription = col.name,
                                modifier = Modifier.size(48.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = col.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append("${col.count} anime")
                                        if (col.description.isNotBlank()) {
                                            append(" · ")
                                            append(col.description)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = OtakuIcons.ChevronRight,
                                contentDescription = "Open collection",
                                tint = OtakuColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Dedicated See All poster grid for a single Library category (supports switching Watchlist filter inline). */
@Composable
fun LibraryCategoryScreen(
    category: LibraryCategory,
    state: OtakuAppState,
    onBack: () -> Unit,
    onSelectCategory: (LibraryCategory) -> Unit = {},
    onOpenSaved: (SavedAnimeEntry) -> Unit,
    onOpenHistoryDetails: (WatchHistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
    onRemoveHistoryEntry: (WatchHistoryEntry) -> Unit = {},
    onRestoreHistoryEntry: (WatchHistoryEntry) -> Unit = {},
    onChangeWatchlistStatus: (SavedAnimeEntry, LibraryStatus) -> Unit = { _, _ -> },
    onRemoveFromWatchlist: (SavedAnimeEntry) -> Unit = {},
    onRestoreWatchlistEntry: (SavedAnimeEntry) -> Unit = {}
) {
    val activeWatchlistFilter = category.toWatchlistFilter()
    val savedItems = remember(category, state.savedAnime) {
        when {
            activeWatchlistFilter != null -> LibraryFilterLogic.filterWatchlist(
                savedAnime = state.savedAnime,
                filter = activeWatchlistFilter
            )
            category == LibraryCategory.FAVORITES -> LibraryFilterLogic.filterFavorites(state.savedAnime)
            else -> emptyList()
        }
    }
    val historyItems = if (category == LibraryCategory.HISTORY) state.watchHistory else emptyList()
    val count = if (category == LibraryCategory.HISTORY) historyItems.size else savedItems.size
    var openHistoryMenuKey by remember { mutableStateOf<String?>(null) }
    var openWatchlistMenuId by remember { mutableStateOf<String?>(null) }
    var statusPickerTarget by remember { mutableStateOf<SavedAnimeEntry?>(null) }
    var clearEpoch by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        OtakuPageHeader(
            title = if (activeWatchlistFilter != null) "Watchlist" else category.title,
            subtitle = "$count item${if (count == 1) "" else "s"}",
            onBack = onBack,
            trailing = when {
                activeWatchlistFilter != null -> {
                    {
                        OtakuCompactDropdown(
                            selectedLabel = activeWatchlistFilter.label,
                            options = WatchlistFilter.entries,
                            selectedOption = activeWatchlistFilter,
                            optionLabel = { it.label },
                            onSelect = { onSelectCategory(it.toLibraryCategory()) }
                        )
                    }
                }
                category == LibraryCategory.HISTORY && historyItems.isNotEmpty() -> {
                    {
                        OtakuTextButton(
                            onClick = {
                                clearEpoch += 1
                                snackbarHostState.currentSnackbarData?.dismiss()
                                openHistoryMenuKey = null
                                onClearHistory()
                            },
                            label = "Clear",
                            color = OtakuColors.TextSecondary
                        )
                    }
                }
                else -> null
            }
        )

        if (count == 0) {
            OtakuEmptyState(
                title = "No items in ${activeWatchlistFilter?.label ?: category.title}",
                description = "Titles added to ${activeWatchlistFilter?.label ?: category.title} will appear here.",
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
                        val menuExpanded = openHistoryMenuKey == entry.animeId
                        Box {
                            OtakuPosterCard(
                                title = entry.animeTitle,
                                posterUrl = entry.thumbnailUrl,
                                subtitle = entry.episodeName,
                                progressFraction = entry.progressFraction.takeIf { it > 0f },
                                variant = OtakuPosterVariant.CATALOG_GRID,
                                onClick = { onOpenHistoryDetails(entry) },
                                onLongClick = { openHistoryMenuKey = entry.animeId },
                                onLongClickLabel = "Remove from Watch History"
                            )
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { openHistoryMenuKey = null },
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
                                            text = "Remove from Watch History",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = OtakuColors.TextPrimary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    onClick = {
                                        val epochAtRemove = clearEpoch
                                        openHistoryMenuKey = null
                                        onRemoveHistoryEntry(entry)
                                        snackbarScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            val res = snackbarHostState.showSnackbar(
                                                message = "Removed from Watch History",
                                                actionLabel = "Undo",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (res == SnackbarResult.ActionPerformed && clearEpoch == epochAtRemove) {
                                                onRestoreHistoryEntry(entry)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                } else {
                    items(savedItems, key = { it.id }) { entry ->
                        val hist = if (category == LibraryCategory.WATCHING || category == LibraryCategory.ON_HOLD || category == LibraryCategory.ALL_WATCHLIST) {
                            state.watchHistory.firstOrNull {
                                it.animeId == entry.id ||
                                    (entry.anilistId != null && entry.anilistId > 0 && it.anilistId == entry.anilistId)
                            }
                        } else null
                        val isWatchlistGrid = activeWatchlistFilter != null
                        val menuExpanded = isWatchlistGrid && openWatchlistMenuId == entry.id
                        Box {
                            OtakuPosterCard(
                                title = entry.title,
                                posterUrl = entry.thumbnailUrl,
                                subtitle = hist?.episodeName ?: entry.status?.label ?: entry.sourceName,
                                progressFraction = hist?.progressFraction?.takeIf { it > 0f },
                                variant = OtakuPosterVariant.CATALOG_GRID,
                                onClick = { onOpenSaved(entry) },
                                onLongClick = if (isWatchlistGrid) { { openWatchlistMenuId = entry.id } } else null,
                                onLongClickLabel = if (isWatchlistGrid) "Manage Watchlist item" else null
                            )
                            if (isWatchlistGrid) {
                                WatchlistCardContextMenu(
                                    expanded = menuExpanded,
                                    onDismiss = { openWatchlistMenuId = null },
                                    onChangeStatus = {
                                        openWatchlistMenuId = null
                                        statusPickerTarget = entry
                                    },
                                    onRemove = {
                                        openWatchlistMenuId = null
                                        val snapshot = entry
                                        onRemoveFromWatchlist(snapshot)
                                        snackbarScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            val res = snackbarHostState.showSnackbar(
                                                message = "Removed from Watchlist",
                                                actionLabel = "Undo",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (res == SnackbarResult.ActionPerformed) {
                                                onRestoreWatchlistEntry(snapshot)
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
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space16)
    )
    }

    statusPickerTarget?.let { target ->
        WatchlistStatusPickerModal(
            title = target.title,
            currentStatus = target.status,
            onSelect = { newStatus ->
                onChangeWatchlistStatus(target, newStatus)
                statusPickerTarget = null
            },
            onDismiss = { statusPickerTarget = null }
        )
    }
}

@Composable
private fun WatchlistCardContextMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onChangeStatus: () -> Unit,
    onRemove: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = OtakuColors.SurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.7.dp, OtakuColors.Border)
    ) {
        DropdownMenuItem(
            leadingIcon = {
                Icon(
                    imageVector = OtakuIcons.ChevronRight,
                    contentDescription = null,
                    tint = OtakuColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            },
            text = {
                Text(
                    text = "Change Status",
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            },
            onClick = onChangeStatus
        )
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
                    text = "Remove from Watchlist",
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            },
            onClick = onRemove
        )
    }
}

@Composable
private fun WatchlistStatusPickerModal(
    title: String,
    currentStatus: LibraryStatus?,
    onSelect: (LibraryStatus) -> Unit,
    onDismiss: () -> Unit
) {
    OtakuAdaptiveModal(
        title = "Change Watchlist Status",
        subtitle = title,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryStatus.entries.forEach { status ->
                val selected = status == currentStatus
                Surface(
                    color = if (selected) OtakuColors.SurfaceHighlight else OtakuColors.SurfaceElevated,
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(
                        if (selected) 1.dp else 0.6.dp,
                        if (selected) OtakuColors.BorderStrong else OtakuColors.Border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
                        .clickable { onSelect(status) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = OtakuColors.TextPrimary
                        )
                        if (selected) {
                            Icon(
                                imageVector = OtakuIcons.Check,
                                contentDescription = "Selected",
                                tint = OtakuColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(OtakuMetrics.Space8))
        }
    }
}
