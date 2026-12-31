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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMedia
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuErrorBanner
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuFilterPill
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class CalendarDayBucket(
    val dayKey: String,
    val shortLabel: String,
    val fullLabel: String
)

/**
 * Swipeable daily Airing Calendar backed by the cached 7-day AniList schedule window.
 * Never refetches on horizontal swipe; uses device local timezone boundaries.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiringCalendarScreen(
    state: OtakuAppState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenAniListAnime: (AniListMedia) -> Unit
) {
    val scope = rememberCoroutineScope()
    val dayKeyFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val shortDayFmt = remember { SimpleDateFormat("EEE d", Locale.getDefault()) }
    val fullDayFmt = remember { SimpleDateFormat("EEEE, MMM d", Locale.getDefault()) }
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    val days = remember {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        List(7) { offset ->
            val d = cal.time
            val bucket = CalendarDayBucket(
                dayKey = dayKeyFmt.format(d),
                shortLabel = if (offset == 0) "Today" else shortDayFmt.format(d),
                fullLabel = fullDayFmt.format(d)
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
            bucket
        }
    }

    val entriesByDay = remember(state.airingSchedule) {
        state.airingSchedule
            .sortedBy { it.airingAtUnixSeconds }
            .groupBy { dayKeyFmt.format(Date(it.airingAtUnixSeconds * 1000L)) }
    }

    val initialPage = remember(state.initialCalendarDayKey, days) {
        val key = state.initialCalendarDayKey
        when {
            key == null || key == "today" || key == "next_7_days" -> 0
            key == "tomorrow" -> if (days.size > 1) 1 else 0
            key.startsWith("date:") -> {
                val target = key.removePrefix("date:")
                days.indexOfFirst { it.dayKey == target }.coerceAtLeast(0)
            }
            else -> 0
        }
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { days.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = "Airing Calendar",
            subtitle = days[pagerState.currentPage].fullLabel,
            onBack = onBack,
            trailing = if (pagerState.currentPage != 0) {
                {
                    OtakuTextButton(
                        onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                        label = "Today",
                        color = OtakuColors.TextPrimary
                    )
                }
            } else null
        )

        // Compact pill date selector synchronized with HorizontalPager
        LazyRow(
            contentPadding = PaddingValues(
                horizontal = OtakuMetrics.ScreenHorizontal,
                vertical = OtakuMetrics.Space8
            ),
            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
            modifier = Modifier
                .fillMaxWidth()
                .background(OtakuColors.Surface)
        ) {
            items(days.size) { idx ->
                val day = days[idx]
                OtakuFilterPill(
                    label = day.shortLabel,
                    selected = pagerState.currentPage == idx,
                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } }
                )
            }
        }

        if (state.isLoadingAiring) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = OtakuColors.Accent,
                trackColor = OtakuColors.Border
            )
        }

        PullToRefreshBox(
            isRefreshing = state.isLoadingAiring,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val day = days[pageIndex]
                val dayEntries = entriesByDay[day.dayKey].orEmpty()

                LazyColumn(
                    contentPadding = PaddingValues(
                        horizontal = OtakuMetrics.ScreenHorizontal,
                        vertical = OtakuMetrics.Space16
                    ),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Text(
                            text = "Broadcast times in local timezone.",
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextMuted
                        )
                    }

                    state.airingError?.let { err ->
                        item {
                            OtakuErrorBanner(
                                message = err,
                                actionLabel = "Retry",
                                onAction = onRefresh
                            )
                        }
                    }

                    if (dayEntries.isEmpty() && !state.isLoadingAiring && state.airingError == null) {
                        item {
                            OtakuEmptyState(
                                title = "No scheduled episodes",
                                description = "No AniList broadcasts are scheduled for ${day.fullLabel}."
                            )
                        }
                    }

                    items(dayEntries, key = { it.id }) { entry ->
                        val localTime = timeFmt.format(Date(entry.airingAtUnixSeconds * 1000L))
                        Surface(
                            color = OtakuColors.Surface,
                            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                            border = BorderStroke(0.7.dp, OtakuColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAniListAnime(entry.media) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(48.dp)
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(OtakuColors.SurfaceElevated)
                                ) {
                                    if (!entry.media.coverImageUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = entry.media.coverImageUrl,
                                            contentDescription = entry.media.displayTitle,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space4)
                                ) {
                                    Text(
                                        text = entry.media.displayTitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = OtakuColors.TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$localTime • Episode ${entry.episode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OtakuColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OtakuBadge(
                                    label = "EP ${entry.episode}",
                                    color = OtakuColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
