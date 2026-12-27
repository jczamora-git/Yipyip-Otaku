package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.jeiziproductions.yipyip.otaku.core.library.SavedAnimeEntry
import com.jeiziproductions.yipyip.otaku.core.reminders.ReminderPreferences
import com.jeiziproductions.yipyip.otaku.core.reminders.WatchlistReminderItem
import com.jeiziproductions.yipyip.otaku.core.reminders.WatchlistReminderSnapshot
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIconButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSelectionRow
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSwitch
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Permanent Watchlist Reminders screen accessed from Yipyip -> Data -> Watchlist Reminders.
 * Remains fully functional even when Android notifications are disabled.
 */
@Composable
fun WatchlistRemindersScreen(
    snapshot: WatchlistReminderSnapshot,
    preferences: ReminderPreferences,
    suppressedCount: Int,
    onBack: () -> Unit,
    onOpenAnime: (SavedAnimeEntry) -> Unit,
    onContinueWatching: (SavedAnimeEntry) -> Unit,
    onSnooze: (animeKey: String, days: Int) -> Unit,
    onUnsnooze: (animeKey: String) -> Unit,
    onDontRemind: (animeKey: String) -> Unit,
    onMarkOnHold: (SavedAnimeEntry) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSetWatchingThreshold: (Int) -> Unit,
    onSetPlanToWatchThreshold: (Int) -> Unit,
    onClearSuppressed: () -> Unit
) {
    var actionTarget by remember { mutableStateOf<WatchlistReminderItem?>(null) }
    var snoozePickerTarget by remember { mutableStateOf<WatchlistReminderItem?>(null) }
    var showThresholdSheet by remember { mutableStateOf(false) }
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    val hasAnyReminder = snapshot.inactiveWatching.isNotEmpty() ||
        snapshot.planToWatch.isNotEmpty() ||
        snapshot.snoozed.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = "Watchlist Reminders",
            subtitle = "Gentle nudges from your local library",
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
            // 1. Preferences summary card
            item(key = "reminder_prefs") {
                Surface(
                    color = OtakuColors.Surface,
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(0.7.dp, OtakuColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleNotifications(!preferences.notificationsEnabled) }
                                .padding(horizontal = OtakuMetrics.CardPadding, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "Watchlist Notifications",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OtakuColors.TextPrimary
                                )
                                Text(
                                    text = "Optional · Max 1 reminder per week",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary
                                )
                            }
                            OtakuSwitch(
                                checked = preferences.notificationsEnabled,
                                onCheckedChange = onToggleNotifications
                            )
                        }
                        HorizontalDivider(
                            color = OtakuColors.Border.copy(alpha = 0.7f),
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showThresholdSheet = true }
                                .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Thresholds",
                                style = MaterialTheme.typography.titleSmall,
                                color = OtakuColors.TextPrimary
                            )
                            Text(
                                text = "Watching ${preferences.watchingThresholdDays}d · Plan ${preferences.planToWatchThresholdDays}d",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextSecondary
                            )
                        }
                        if (suppressedCount > 0) {
                            HorizontalDivider(
                                color = OtakuColors.Border.copy(alpha = 0.7f),
                                thickness = 0.6.dp,
                                modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onClearSuppressed)
                                    .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Muted reminders ($suppressedCount)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OtakuColors.TextSecondary
                                )
                                Text(
                                    text = "Reset",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Inactive Watching
            if (snapshot.inactiveWatching.isNotEmpty()) {
                item(key = "hdr_watching") {
                    ReminderSectionLabel("INACTIVE WATCHING (${snapshot.inactiveWatching.size})")
                }
                items(snapshot.inactiveWatching, key = { "rw:${it.animeKey}" }) { item ->
                    val progressText = buildString {
                        append("${item.daysInactive}d since last watched")
                        if (item.episodesWatched > 0) {
                            append(" · ")
                            append(
                                if (item.knownTotalEpisodes != null && item.knownTotalEpisodes > 0) {
                                    "${item.episodesWatched}/${item.knownTotalEpisodes} eps"
                                } else {
                                    "${item.episodesWatched} ep${if (item.episodesWatched == 1) "" else "s"} watched"
                                }
                            )
                        }
                    }
                    ReminderRowCard(
                        item = item,
                        subtitle = progressText,
                        onOpen = { onOpenAnime(item.entry) },
                        onMenu = { actionTarget = item }
                    )
                }
            }

            // 3. Plan to Watch
            if (snapshot.planToWatch.isNotEmpty()) {
                item(key = "hdr_ptw") {
                    ReminderSectionLabel("PLAN TO WATCH (${snapshot.planToWatch.size})")
                }
                items(snapshot.planToWatch, key = { "rp:${it.animeKey}" }) { item ->
                    ReminderRowCard(
                        item = item,
                        subtitle = "Saved ${item.daysInactive}d ago · Not started",
                        onOpen = { onOpenAnime(item.entry) },
                        onMenu = { actionTarget = item }
                    )
                }
            }

            // 4. Snoozed
            if (snapshot.snoozed.isNotEmpty()) {
                item(key = "hdr_snoozed") {
                    ReminderSectionLabel("SNOOZED (${snapshot.snoozed.size})")
                }
                items(snapshot.snoozed, key = { "rs:${it.animeKey}" }) { item ->
                    val untilLabel = item.snoozedUntilMs?.let { dateFmt.format(Date(it)) } ?: "later"
                    ReminderRowCard(
                        item = item,
                        subtitle = "Snoozed until $untilLabel",
                        onOpen = { onOpenAnime(item.entry) },
                        onMenu = { actionTarget = item }
                    )
                }
            }

            if (!hasAnyReminder) {
                item(key = "rem_empty") {
                    OtakuEmptyState(
                        title = "All caught up",
                        description = "Saved anime that stay inactive past your thresholds will appear here. Completed, Dropped, and On Hold titles are excluded.",
                        icon = OtakuIcons.Clock
                    )
                }
            }

            item { Spacer(Modifier.height(OtakuMetrics.Space12)) }
        }
    }

    actionTarget?.let { target ->
        OtakuAdaptiveModal(
            title = target.entry.title,
            subtitle = target.category.label,
            onDismiss = { actionTarget = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = OtakuMetrics.ScreenHorizontal,
                        end = OtakuMetrics.ScreenHorizontal,
                        bottom = OtakuMetrics.Space16
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OtakuSelectionRow(
                    title = "Open Anime",
                    selected = false,
                    onClick = {
                        actionTarget = null
                        onOpenAnime(target.entry)
                    }
                )
                OtakuSelectionRow(
                    title = "Continue Watching",
                    selected = false,
                    onClick = {
                        actionTarget = null
                        onContinueWatching(target.entry)
                    }
                )
                if (target.isSnoozed) {
                    OtakuSelectionRow(
                        title = "Unsnooze",
                        subtitle = "Return this reminder to the active list",
                        selected = false,
                        onClick = {
                            onUnsnooze(target.animeKey)
                            actionTarget = null
                        }
                    )
                } else {
                    OtakuSelectionRow(
                        title = "Snooze",
                        subtitle = "Remind me again in 7, 30, or 60 days",
                        selected = false,
                        onClick = {
                            val item = target
                            actionTarget = null
                            snoozePickerTarget = item
                        }
                    )
                }
                OtakuSelectionRow(
                    title = "Mark On Hold",
                    subtitle = "Moves status to On Hold and stops reminders",
                    selected = false,
                    onClick = {
                        onMarkOnHold(target.entry)
                        actionTarget = null
                    }
                )
                OtakuSelectionRow(
                    title = "Don't Remind Me",
                    subtitle = "Permanently mute reminders for this title",
                    selected = false,
                    onClick = {
                        onDontRemind(target.animeKey)
                        actionTarget = null
                    }
                )
            }
        }
    }

    snoozePickerTarget?.let { target ->
        OtakuAdaptiveModal(
            title = "Snooze Reminder",
            subtitle = target.entry.title,
            onDismiss = { snoozePickerTarget = null }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = OtakuMetrics.ScreenHorizontal,
                        end = OtakuMetrics.ScreenHorizontal,
                        bottom = OtakuMetrics.Space16
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderPreferences.SNOOZE_DAY_OPTIONS.forEach { days ->
                    OtakuSelectionRow(
                        title = "$days days",
                        selected = false,
                        onClick = {
                            onSnooze(target.animeKey, days)
                            snoozePickerTarget = null
                        }
                    )
                }
            }
        }
    }

    if (showThresholdSheet) {
        OtakuAdaptiveModal(
            title = "Reminder Thresholds",
            subtitle = "Customize inactivity windows",
            onDismiss = { showThresholdSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = OtakuMetrics.ScreenHorizontal,
                        end = OtakuMetrics.ScreenHorizontal,
                        bottom = OtakuMetrics.Space16
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderSectionLabel("WATCHING INACTIVITY")
                ReminderPreferences.WATCHING_THRESHOLD_OPTIONS.forEach { days ->
                    OtakuSelectionRow(
                        title = if (days == ReminderPreferences.DEFAULT_WATCHING_THRESHOLD_DAYS) "$days days (Default)" else "$days days",
                        selected = preferences.watchingThresholdDays == days,
                        onClick = { onSetWatchingThreshold(days) }
                    )
                }
                Spacer(Modifier.height(4.dp))
                ReminderSectionLabel("PLAN TO WATCH INACTIVITY")
                ReminderPreferences.PLAN_TO_WATCH_THRESHOLD_OPTIONS.forEach { days ->
                    OtakuSelectionRow(
                        title = if (days == ReminderPreferences.DEFAULT_PLAN_TO_WATCH_THRESHOLD_DAYS) "$days days (Default)" else "$days days",
                        selected = preferences.planToWatchThresholdDays == days,
                        onClick = { onSetPlanToWatchThreshold(days) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderSectionLabel(text: String) {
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
private fun ReminderRowCard(
    item: WatchlistReminderItem,
    subtitle: String,
    onOpen: () -> Unit,
    onMenu: () -> Unit
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
            .clickable(onClick = onOpen)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = OtakuColors.SurfaceElevated,
                modifier = Modifier
                    .width(46.dp)
                    .aspectRatio(2f / 3f)
            ) {
                if (!item.entry.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.entry.thumbnailUrl,
                        contentDescription = item.entry.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextPrimary,
                    maxLines = 2,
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
            OtakuIconButton(
                onClick = onMenu,
                icon = OtakuIcons.MoreVertical,
                contentDescription = "Reminder actions for ${item.entry.title}",
                tint = OtakuColors.TextSecondary,
                visualSize = 34.dp,
                touchTargetSize = 40.dp,
                iconSize = 18.dp
            )
        }
    }
}
