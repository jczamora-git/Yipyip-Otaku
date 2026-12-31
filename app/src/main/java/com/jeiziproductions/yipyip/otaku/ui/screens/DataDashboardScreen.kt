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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiziproductions.yipyip.otaku.core.library.DataDashboardLogic
import com.jeiziproductions.yipyip.otaku.core.library.LibraryStatus
import com.jeiziproductions.yipyip.otaku.core.library.ViewingStats
import com.jeiziproductions.yipyip.otaku.core.library.WatchHistoryEntry
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DataManageAction {
    CLEAR_SEARCH_HISTORY,
    CLEAR_WATCH_HISTORY,
    CLEAR_METADATA_CACHE
}

private val STATUS_COLORS = mapOf(
    LibraryStatus.WATCHING to Color(0xFFFFFFFF),
    LibraryStatus.COMPLETED to Color(0xFFB8B8BE),
    LibraryStatus.PLAN_TO_WATCH to Color(0xFF7D7D86),
    LibraryStatus.ON_HOLD to Color(0xFF525259),
    LibraryStatus.DROPPED to Color(0xFF323238)
)

/**
 * Focused Viewing Statistics & Activity Dashboard accessed via Yipyip -> Data.
 * Uses only real locally recorded playback time, canonical episode counts, and timestamps.
 */
@Composable
fun DataDashboardScreen(
    state: OtakuAppState,
    stats: ViewingStats,
    onBack: () -> Unit,
    onOpenRecommendations: () -> Unit = {},
    onOpenWatchlistReminders: () -> Unit = {},
    onOpenWatchHistory: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenHistoryEntry: (WatchHistoryEntry) -> Unit,
    onClearSearchHistory: () -> Unit = {},
    onClearWatchHistory: () -> Unit = {},
    onClearMetadataCache: () -> Unit = {}
) {
    val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    val hasAnyActivity = stats.uniqueEpisodesWatched > 0 || state.watchHistory.isNotEmpty() || state.savedAnime.isNotEmpty()
    val breakdown = remember(state.savedAnime) { DataDashboardLogic.computeWatchlistBreakdown(state.savedAnime) }
    val streak = remember(state.dailyWatchTimeMs) { DataDashboardLogic.computeWatchingStreak(state.dailyWatchTimeMs) }
    val activeDaysCount = remember(state.episodeProgress) { DataDashboardLogic.computeActiveDaysCount(state.episodeProgress) }
    val recentEntries = remember(state.watchHistory) { DataDashboardLogic.deduplicateRecentActivity(state.watchHistory, limit = 5) }

    var menuOpen by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<DataManageAction?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = "Data",
            subtitle = "Your local viewing activity",
            onBack = onBack,
            trailing = {
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = OtakuIcons.MoreVertical,
                            contentDescription = "Manage data",
                            tint = OtakuColors.TextPrimary
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = OtakuColors.SurfaceElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text("Manage Library", color = OtakuColors.TextPrimary) },
                            onClick = {
                                menuOpen = false
                                onOpenLibrary()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear Search History", color = OtakuColors.TextPrimary) },
                            onClick = {
                                menuOpen = false
                                pendingAction = DataManageAction.CLEAR_SEARCH_HISTORY
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear Watch History", color = OtakuColors.TextPrimary) },
                            onClick = {
                                menuOpen = false
                                pendingAction = DataManageAction.CLEAR_WATCH_HISTORY
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Clear Metadata Cache", color = OtakuColors.TextSecondary) },
                            onClick = {
                                menuOpen = false
                                pendingAction = DataManageAction.CLEAR_METADATA_CACHE
                            }
                        )
                    }
                }
            }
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
            // 1. Primary 2x2 Metrics Grid
            item(key = "stats_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                    ) {
                        StatCard(
                            label = "Watch Time",
                            value = formatWatchTime(stats.totalWatchTimeMs),
                            hint = if (stats.totalWatchTimeMs > 0L) "Recorded playback" else if (hasAnyActivity) "Tracks new playback" else null,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Episodes Watched",
                            value = stats.uniqueEpisodesWatched.toString(),
                            hint = "Includes marked",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                    ) {
                        StatCard(
                            label = "Watching",
                            value = stats.currentlyWatchingCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Anime Completed",
                            value = stats.completedAnimeCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. Viewing Activity + integrated Watching Streak (single unified 7-day monochrome chart)
            item(key = "viewing_activity") {
                val maxDayMs = streak.lastSevenDays.maxOfOrNull { it.watchTimeMs } ?: 0L
                val anyWeeklyActivity = streak.lastSevenDays.any { it.watchTimeMs > 0L }
                val streakSubtitle = when {
                    streak.isActiveToday -> "Streak extended today."
                    streak.isInYesterdayGrace -> "Watch 5 min today to keep your streak going."
                    else -> "Watch 5 min in a day to start a streak."
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DataSectionLabel("VIEWING ACTIVITY")
                    Surface(
                        color = OtakuColors.Surface,
                        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                        border = BorderStroke(0.7.dp, OtakuColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(OtakuMetrics.CardPadding),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(OtakuColors.SurfaceElevated),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = OtakuIcons.Flame,
                                            contentDescription = "Watching Streak",
                                            tint = if (streak.currentStreakDays > 0) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = "Watching Streak",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = OtakuColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = streakSubtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OtakuColors.TextMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${streak.currentStreakDays} ${if (streak.currentStreakDays == 1) "day" else "days"}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = OtakuColors.TextPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "Best: ${streak.longestStreakDays} ${if (streak.longestStreakDays == 1) "day" else "days"}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = OtakuColors.TextMuted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                streak.lastSevenDays.forEach { day ->
                                    val fraction = when {
                                        maxDayMs > 0L && day.watchTimeMs > 0L ->
                                            (day.watchTimeMs.toFloat() / maxDayMs.toFloat()).coerceIn(0.14f, 1f)
                                        else -> 0.05f
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(18.dp)
                                                    .fillMaxHeight(fraction)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(
                                                        when {
                                                            day.isQualifying -> OtakuColors.TextPrimary
                                                            day.watchTimeMs > 0L -> OtakuColors.TextMuted.copy(alpha = 0.55f)
                                                            else -> OtakuColors.SurfaceHighlight
                                                        }
                                                    )
                                            )
                                        }
                                        Text(
                                            text = day.dayLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                day.isQualifying || day.isToday -> OtakuColors.TextPrimary
                                                else -> OtakuColors.TextMuted
                                            },
                                            maxLines = 1
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (day.isToday) OtakuColors.TextPrimary else Color.Transparent
                                                )
                                        )
                                    }
                                }
                            }

                            if (!anyWeeklyActivity) {
                                Text(
                                    text = "No playback duration recorded in the last 7 days.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted
                                )
                            }

                            HorizontalDivider(
                                color = OtakuColors.Border.copy(alpha = 0.7f),
                                thickness = 0.6.dp
                            )
                            ActivityRow(
                                label = "Last playback",
                                value = if (stats.lastPlaybackActivityMs > 0L) {
                                    dateFmt.format(Date(stats.lastPlaybackActivityMs))
                                } else "No activity yet"
                            )
                            ActivityRow(
                                label = "Active days",
                                value = activeDaysCount.toString()
                            )
                            ActivityRow(
                                label = "Unique anime tracked",
                                value = stats.perAnime.size.toString()
                            )
                        }
                    }
                }
            }

            // 3. Watchlist Breakdown (compact segmented bar + independent Favorites)
            item(key = "watchlist_breakdown") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DataSectionLabel("WATCHLIST BREAKDOWN")
                    if (breakdown.totalListed == 0 && breakdown.favoritesCount == 0) {
                        OtakuEmptyState(
                            title = "No saved anime yet",
                            description = "Add titles to your library to see your watchlist distribution.",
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
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (breakdown.totalListed > 0) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(OtakuColors.SurfaceHighlight)
                                    ) {
                                        LibraryStatus.entries.forEach { st ->
                                            val count = breakdown.counts[st] ?: 0
                                            if (count > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(count.toFloat())
                                                        .fillMaxHeight()
                                                        .background(STATUS_COLORS[st] ?: OtakuColors.TextMuted)
                                                )
                                            }
                                        }
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    LibraryStatus.entries.forEach { st ->
                                        val count = breakdown.counts[st] ?: 0
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(STATUS_COLORS[st] ?: OtakuColors.TextMuted)
                                                )
                                                Text(
                                                    text = st.label,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = OtakuColors.TextSecondary
                                                )
                                            }
                                            Text(
                                                text = count.toString(),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.SemiBold,
                                                color = OtakuColors.TextPrimary
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    color = OtakuColors.Border.copy(alpha = 0.7f),
                                    thickness = 0.6.dp
                                )
                                ActivityRow(
                                    label = "Favorites",
                                    value = breakdown.favoritesCount.toString()
                                )
                            }
                        }
                    }
                }
            }

            // 4. Consolidated Recent Activity + View Watch History
            item(key = "recent_activity") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DataSectionLabel("RECENT ACTIVITY")
                        if (recentEntries.isNotEmpty()) {
                            OtakuTextButton(
                                onClick = onOpenWatchHistory,
                                label = "View Watch History",
                                color = OtakuColors.TextSecondary
                            )
                        }
                    }
                    if (recentEntries.isEmpty()) {
                        OtakuEmptyState(
                            title = "No recent activity",
                            description = "Episodes you watch will appear here automatically.",
                            icon = OtakuIcons.History
                        )
                    } else {
                        Surface(
                            color = OtakuColors.Surface,
                            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                            border = BorderStroke(0.7.dp, OtakuColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                recentEntries.forEachIndexed { idx, entry ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = OtakuColors.Border.copy(alpha = 0.7f),
                                            thickness = 0.6.dp,
                                            modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenHistoryEntry(entry) }
                                            .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                Text(
                                                    text = entry.animeTitle,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = OtakuColors.TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = buildString {
                                                        append(entry.episodeName)
                                                        val ts = if (entry.lastWatchedAtMs > 0L) entry.lastWatchedAtMs else entry.updatedAtMs
                                                        if (ts > 0L) {
                                                            append(" · ")
                                                            append(dateFmt.format(Date(ts)))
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
                                        if (entry.durationMs > 0L && entry.progressFraction > 0f) {
                                            LinearProgressIndicator(
                                                progress = { entry.progressFraction },
                                                color = OtakuColors.TextPrimary,
                                                trackColor = OtakuColors.SurfaceHighlight,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(2.5.dp)
                                                    .clip(CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(OtakuMetrics.Space12)) }
        }
    }

    pendingAction?.let { action ->
        val (title, subtitle, confirmLabel) = when (action) {
            DataManageAction.CLEAR_SEARCH_HISTORY -> Triple(
                "Clear Search History?",
                "Removes recent search queries. Your library and watch history remain safe.",
                "Clear"
            )
            DataManageAction.CLEAR_WATCH_HISTORY -> Triple(
                "Clear Watch History?",
                "Removes local watched history records. Saved anime, favorites, and collections stay safe.",
                "Clear History"
            )
            DataManageAction.CLEAR_METADATA_CACHE -> Triple(
                "Clear Metadata Cache?",
                "Refreshes cached AniList responses without removing library entries.",
                "Clear Cache"
            )
        }
        OtakuAdaptiveModal(
            title = title,
            subtitle = subtitle,
            onDismiss = { pendingAction = null },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    OtakuOutlinedButton(onClick = { pendingAction = null }, compact = true) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = {
                            when (action) {
                                DataManageAction.CLEAR_SEARCH_HISTORY -> onClearSearchHistory()
                                DataManageAction.CLEAR_WATCH_HISTORY -> onClearWatchHistory()
                                DataManageAction.CLEAR_METADATA_CACHE -> onClearMetadataCache()
                            }
                            pendingAction = null
                        },
                        compact = true
                    ) {
                        Text(confirmLabel, maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Spacer(Modifier.height(4.dp))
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
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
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
