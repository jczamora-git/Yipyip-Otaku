package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.ViewingStats
import com.jeiziproductions.yipyip.otaku.core.library.WatchHistoryEntry
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSectionHeader
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Local-first Data Dashboard accessed via Yipyip -> Data.
 * Displays real Phase 1 ViewingStats, Recently Watched, Last Watched Episode,
 * Watching Activity, Watchlist Overview, and permanent navigation entries.
 */
@Composable
fun DataDashboardScreen(
    state: OtakuAppState,
    stats: ViewingStats,
    onBack: () -> Unit,
    onOpenRecommendations: () -> Unit,
    onOpenWatchlistReminders: () -> Unit,
    onOpenWatchHistory: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenHistoryEntry: (WatchHistoryEntry) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    val lastWatched = state.watchHistory.firstOrNull()
    val hasAnyActivity = stats.uniqueEpisodesWatched > 0 || state.watchHistory.isNotEmpty() || state.savedAnime.isNotEmpty()

    val statusCounts = remember(state.savedAnime) {
        mapOf(
            LibraryStatus.WATCHING to state.savedAnime.count { it.status == LibraryStatus.WATCHING },
            LibraryStatus.PLAN_TO_WATCH to state.savedAnime.count { it.status == LibraryStatus.PLAN_TO_WATCH },
            LibraryStatus.COMPLETED to state.savedAnime.count { it.status == LibraryStatus.COMPLETED },
            LibraryStatus.ON_HOLD to state.savedAnime.count { it.status == LibraryStatus.ON_HOLD },
            LibraryStatus.DROPPED to state.savedAnime.count { it.status == LibraryStatus.DROPPED }
        )
    }
    val favoritesCount = remember(state.savedAnime) { state.savedAnime.count { it.isFavorite } }
    val trackedDaysCount = remember(state.episodeProgress) {
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        state.episodeProgress.values
            .filter { it.updatedAtMs > 0L }
            .map { dayFmt.format(Date(it.updatedAtMs)) }
            .toSet()
            .size
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = "Data",
            subtitle = "Your local viewing activity",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                start = OtakuMetrics.ScreenHorizontal,
                end = OtakuMetrics.ScreenHorizontal,
                top = OtakuMetrics.Space12,
                bottom = OtakuMetrics.Space32
            ),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space20)
        ) {
            // 1. Primary 2x2 Viewing Stats Grid (real Phase 1 stats only)
            item(key = "stats_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                    ) {
                        StatCard(
                            label = "Episodes Watched",
                            value = stats.uniqueEpisodesWatched.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Anime Completed",
                            value = stats.completedAnimeCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                    ) {
                        StatCard(
                            label = "Currently Watching",
                            value = stats.currentlyWatchingCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Total Watch Time",
                            value = formatWatchTime(stats.totalWatchTimeMs),
                            hint = if (stats.totalWatchTimeMs == 0L && hasAnyActivity) "Tracked from new playback" else null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. Permanent Feature Navigation Entries
            item(key = "data_navigation") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DataSectionLabel("EXPLORE & MANAGE")
                    Surface(
                        color = OtakuColors.Surface,
                        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                        border = BorderStroke(0.7.dp, OtakuColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            DataNavRow(
                                icon = OtakuIcons.Sparkle,
                                title = "Recommendations",
                                subtitle = "Personalized picks from your activity",
                                onClick = onOpenRecommendations
                            )
                            DataInsetDivider()
                            DataNavRow(
                                icon = OtakuIcons.Bell,
                                title = "Watchlist Reminders",
                                subtitle = "Saved anime waiting to continue",
                                onClick = onOpenWatchlistReminders
                            )
                            DataInsetDivider()
                            DataNavRow(
                                icon = OtakuIcons.History,
                                title = "Watch History",
                                subtitle = "${state.watchHistory.size} recent title${if (state.watchHistory.size == 1) "" else "s"}",
                                onClick = onOpenWatchHistory
                            )
                            DataInsetDivider()
                            DataNavRow(
                                icon = OtakuIcons.LibraryShelf,
                                title = "Library / Watchlist",
                                subtitle = "${state.savedAnime.size} saved title${if (state.savedAnime.size == 1) "" else "s"}",
                                onClick = onOpenLibrary
                            )
                        }
                    }
                }
            }

            // 3. Last Watched Episode
            if (lastWatched != null) {
                item(key = "last_watched") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DataSectionLabel("LAST WATCHED EPISODE")
                        Surface(
                            color = OtakuColors.Surface,
                            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                            border = BorderStroke(0.7.dp, OtakuColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
                                .clickable { onOpenHistoryEntry(lastWatched) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(OtakuMetrics.CardPadding),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(OtakuColors.SurfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = OtakuIcons.Play,
                                        contentDescription = null,
                                        tint = OtakuColors.TextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = lastWatched.animeTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OtakuColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(lastWatched.episodeName)
                                            if (lastWatched.updatedAtMs > 0L) {
                                                append(" • ")
                                                append(dateFmt.format(Date(lastWatched.updatedAtMs)))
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
                                    contentDescription = null,
                                    tint = OtakuColors.TextMuted,
                                    modifier = Modifier.size(OtakuMetrics.IconInline)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Recently Watched strip
            if (state.watchHistory.isNotEmpty()) {
                item(key = "recently_watched") {
                    Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.SectionContentGap)) {
                        OtakuSectionHeader(
                            title = "Recently Watched",
                            actionLabel = "See All",
                            onAction = onOpenWatchHistory
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                        ) {
                            items(state.watchHistory.take(10), key = { "data_hist:${it.animeId}" }) { entry ->
                                OtakuPosterCard(
                                    title = entry.animeTitle,
                                    posterUrl = entry.thumbnailUrl,
                                    subtitle = entry.episodeName,
                                    progressFraction = entry.progressFraction.takeIf { it > 0f },
                                    variant = OtakuPosterVariant.STANDARD,
                                    onClick = { onOpenHistoryEntry(entry) },
                                    modifier = Modifier.width(114.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Watching Activity summary
            item(key = "watching_activity") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DataSectionLabel("WATCHING ACTIVITY")
                    Surface(
                        color = OtakuColors.Surface,
                        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                        border = BorderStroke(0.7.dp, OtakuColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(OtakuMetrics.CardPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ActivityRow(
                                label = "Last playback",
                                value = if (stats.lastPlaybackActivityMs > 0L) {
                                    dateFmt.format(Date(stats.lastPlaybackActivityMs))
                                } else {
                                    "No activity yet"
                                }
                            )
                            ActivityRow(
                                label = "Active days recorded",
                                value = if (trackedDaysCount > 0) "$trackedDaysCount" else "0"
                            )
                            ActivityRow(
                                label = "Unique anime tracked",
                                value = stats.perAnime.size.toString()
                            )
                        }
                    }
                }
            }

            // 6. Watchlist Overview
            item(key = "watchlist_overview") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DataSectionLabel("WATCHLIST OVERVIEW")
                    if (state.savedAnime.isEmpty()) {
                        OtakuEmptyState(
                            title = "No saved anime yet",
                            description = "Add titles to your library to see your watchlist breakdown here.",
                            icon = OtakuIcons.LibraryShelf,
                            actionLabel = "Open Library",
                            onAction = onOpenLibrary
                        )
                    } else {
                        Surface(
                            color = OtakuColors.Surface,
                            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                            border = BorderStroke(0.7.dp, OtakuColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(OtakuMetrics.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LibraryStatus.entries.forEach { st ->
                                    ActivityRow(
                                        label = st.label,
                                        value = (statusCounts[st] ?: 0).toString()
                                    )
                                }
                                HorizontalDivider(
                                    color = OtakuColors.Border.copy(alpha = 0.7f),
                                    thickness = 0.6.dp
                                )
                                ActivityRow(
                                    label = "Favorites",
                                    value = favoritesCount.toString()
                                )
                            }
                        }
                    }
                }
            }

            if (!hasAnyActivity) {
                item(key = "data_empty_hint") {
                    OtakuEmptyState(
                        title = "Start watching to build your stats",
                        description = "Episodes watched, completion counts, and watch time are tracked locally on this device.",
                        icon = OtakuIcons.DataStats
                    )
                }
            }

            item { Spacer(Modifier.height(OtakuMetrics.Space12)) }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    hint: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadiusLarge),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = OtakuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = OtakuColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!hint.isNullOrBlank()) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = OtakuColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DataSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            letterSpacing = 0.8.sp
        ),
        fontWeight = FontWeight.SemiBold,
        color = OtakuColors.TextMuted,
        modifier = Modifier.padding(horizontal = OtakuMetrics.Space4)
    )
}

@Composable
private fun DataNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(OtakuColors.SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = OtakuColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!badge.isNullOrBlank()) {
                OtakuBadge(
                    label = badge,
                    color = OtakuColors.TextSecondary,
                    background = OtakuColors.SurfaceElevated
                )
            }
            Icon(
                imageVector = OtakuIcons.ChevronRight,
                contentDescription = null,
                tint = OtakuColors.TextMuted,
                modifier = Modifier.size(OtakuMetrics.IconInline)
            )
        }
    }
}

@Composable
private fun DataInsetDivider() {
    HorizontalDivider(
        color = OtakuColors.Border.copy(alpha = 0.7f),
        thickness = 0.6.dp,
        modifier = Modifier.padding(start = 60.dp, end = OtakuMetrics.CardPadding)
    )
}

@Composable
private fun ActivityRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = OtakuColors.TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = OtakuColors.TextPrimary
        )
    }
}

fun formatWatchTime(totalMs: Long): String {
    if (totalMs <= 0L) return "0m"
    val totalMinutes = totalMs / 60_000L
    if (totalMinutes < 1L) return "<1m"
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours == 0L -> "${minutes}m"
        minutes == 0L -> "${hours}h"
        else -> "${hours}h ${minutes}m"
    }
}
