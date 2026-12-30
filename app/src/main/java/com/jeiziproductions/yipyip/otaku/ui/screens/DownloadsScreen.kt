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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadRecord
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageStats
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

data class DownloadedAnimeGroup(
    val canonicalAnimeKey: String,
    val title: String,
    val thumbnailUrl: String?,
    val completedCount: Int,
    val totalBytes: Long,
    val latestActivityMs: Long,
    val records: List<DownloadRecord>
)

/**
 * Groups completed (non-missing) downloads by canonical anime identity so multiple
 * streaming providers or Subbed/Dubbed variants always appear under one anime card.
 */
fun groupCompletedDownloadsByAnime(records: List<DownloadRecord>): List<DownloadedAnimeGroup> {
    val eligible = records.filter { it.state == DownloadState.COMPLETED && !it.isFileMissing }
    if (eligible.isEmpty()) return emptyList()
    return eligible
        .groupBy { it.canonicalAnimeKey.ifBlank { "source:${it.sourceId}:${it.animeId}" } }
        .map { (key, list) ->
            val sorted = list.sortedWith(
                compareBy({ it.season ?: 1 }, { it.episodeNumber ?: Float.MAX_VALUE }, { it.episodeName.lowercase() })
            )
            val latest = list.maxOf { it.completedAtMs ?: it.updatedAtMs }
            val thumb = list.firstNotNullOfOrNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } }
            val title = list.firstOrNull { it.animeTitle.isNotBlank() }?.animeTitle ?: "Untitled"
            DownloadedAnimeGroup(
                canonicalAnimeKey = key,
                title = title,
                thumbnailUrl = thumb,
                completedCount = list.size,
                totalBytes = list.sumOf { it.bytesDownloaded.coerceAtLeast(0L) },
                latestActivityMs = latest,
                records = sorted
            )
        }
        .sortedByDescending { it.latestActivityMs }
}

private val REDUNDANT_DUB_PREFIX = Regex("^\\s*[\\[\\(](sub|subbed|dub|dubbed)[\\]\\)]\\s*[-·:]?\\s*", RegexOption.IGNORE_CASE)

/**
 * Removes redundant leading `[Subbed]` / `[Dubbed]` prefixes for display only when
 * the same information is already rendered as a badge. Never mutates stored records.
 */
fun formatOfflineEpisodeTitle(rawTitle: String, dubStatus: String?): String {
    val trimmed = rawTitle.trim()
    if (trimmed.isEmpty()) return "Episode"
    if (dubStatus.isNullOrBlank()) return trimmed
    val cleaned = REDUNDANT_DUB_PREFIX.replace(trimmed, "").trim()
    return cleaned.ifEmpty { trimmed }
}

fun formatEpisodeNumberLabel(episodeNumber: Float?): String? {
    if (episodeNumber == null || episodeNumber <= 0f) return null
    val asInt = episodeNumber.toInt()
    return if (episodeNumber == asInt.toFloat()) "$asInt" else episodeNumber.toString()
}

@Composable
fun DownloadsOverviewScreen(
    records: List<DownloadRecord>,
    stats: DownloadStorageStats,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAnimeDetails: (canonicalAnimeKey: String) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    onRemove: (String) -> Unit,
    onChooseAnother: (DownloadRecord) -> Unit = {},
    onDiscoverAnime: (() -> Unit)? = null
) {
    val animeGroups = remember(records) { groupCompletedDownloadsByAnime(records) }
    val queueItems = remember(records) {
        records
            .filter {
                it.state == DownloadState.DOWNLOADING ||
                    it.state == DownloadState.PREPARING ||
                    it.state == DownloadState.QUEUED ||
                    it.state == DownloadState.PAUSED ||
                    it.state == DownloadState.FAILED
            }
            .sortedWith(
                compareBy<DownloadRecord> {
                    when (it.state) {
                        DownloadState.DOWNLOADING -> 0
                        DownloadState.PREPARING -> 1
                        DownloadState.QUEUED -> 2
                        DownloadState.PAUSED -> 3
                        DownloadState.FAILED -> 4
                        else -> 5
                    }
                }.thenByDescending { it.updatedAtMs }
            )
    }

    val hasAny = animeGroups.isNotEmpty() || queueItems.isNotEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = OtakuMetrics.Space32),
        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16)
    ) {
        // Header
        item(key = "dl_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = OtakuIcons.Back,
                        contentDescription = "Back",
                        tint = OtakuColors.TextPrimary
                    )
                }
                Text(
                    text = "Downloads",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = OtakuColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = OtakuIcons.Settings,
                        contentDescription = "Download settings",
                        tint = OtakuColors.TextPrimary
                    )
                }
            }
        }

        // Compact Storage Summary card (shown only when downloads/queue exist)
        if (hasAny) {
            item(key = "dl_storage") {
                Surface(
                    color = OtakuColors.Surface,
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(0.7.dp, OtakuColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${stats.completedCount} offline episode${if (stats.completedCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = OtakuColors.TextPrimary
                            )
                            Text(
                                text = buildString {
                                    append(DownloadLogic.formatBytes(stats.totalDownloadedBytes))
                                    append(" used")
                                    if (stats.activeCount > 0) {
                                        append(" · ${stats.activeCount} active")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextSecondary
                            )
                        }
                        if (stats.availableDeviceBytes > 0L) {
                            Text(
                                text = "${DownloadLogic.formatBytes(stats.availableDeviceBytes)} free",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextMuted
                            )
                        }
                    }
                }
            }
        }

        if (!hasAny) {
            item(key = "dl_empty") {
                OtakuEmptyState(
                    title = "No downloads yet",
                    description = "Downloaded episodes will appear here for offline viewing.",
                    actionLabel = if (onDiscoverAnime != null) "Discover Anime" else null,
                    onAction = onDiscoverAnime,
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = 24.dp)
                )
            }
        } else {
            // Conditional Download Queue (hidden when no queued/active/paused/failed jobs)
            if (queueItems.isNotEmpty()) {
                item(key = "dl_queue_header") {
                    Text(
                        text = "DOWNLOAD QUEUE",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted,
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    )
                }
                items(queueItems, key = { "q_${it.downloadId}" }) { record ->
                    DownloadQueueRow(
                        record = record,
                        onPause = { onPause(record.downloadId) },
                        onResume = { onResume(record.downloadId) },
                        onCancel = { onCancel(record.downloadId) },
                        onRetry = { onRetry(record.downloadId) },
                        onRemove = { onRemove(record.downloadId) },
                        onChooseAnother = { onChooseAnother(record) },
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    )
                }
            }

            // Downloaded Anime
            if (animeGroups.isNotEmpty()) {
                item(key = "dl_anime_header") {
                    Text(
                        text = "DOWNLOADED ANIME",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted,
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    )
                }
                items(animeGroups, key = { "grp_${it.canonicalAnimeKey}" }) { group ->
                    Surface(
                        color = OtakuColors.Surface,
                        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                        border = BorderStroke(0.7.dp, OtakuColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = OtakuMetrics.ScreenHorizontal)
                            .clickable { onOpenAnimeDetails(group.canonicalAnimeKey) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(OtakuColors.SurfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!group.thumbnailUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = group.thumbnailUrl,
                                        contentDescription = group.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = OtakuIcons.Download,
                                        contentDescription = null,
                                        tint = OtakuColors.TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = group.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${group.completedCount} downloaded episode${if (group.completedCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OtakuColors.TextSecondary
                                )
                                Text(
                                    text = DownloadLogic.formatBytes(group.totalBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted
                                )
                            }
                            Icon(
                                imageVector = OtakuIcons.ChevronRight,
                                contentDescription = "View downloaded episodes",
                                tint = OtakuColors.TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadQueueRow(
    record: DownloadRecord,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    onChooseAnother: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.SurfaceElevated,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = record.animeTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${record.episodeName} · ${record.quality}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = OtakuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                when (record.state) {
                    DownloadState.DOWNLOADING, DownloadState.PREPARING -> {
                        IconButton(onClick = onPause, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = OtakuIcons.Pause,
                                contentDescription = "Pause download",
                                tint = OtakuColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DownloadState.QUEUED -> {
                        IconButton(onClick = onCancel, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = OtakuIcons.Close,
                                contentDescription = "Cancel queued download",
                                tint = OtakuColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DownloadState.PAUSED -> {
                        IconButton(onClick = onResume, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = OtakuIcons.Play,
                                contentDescription = "Resume download",
                                tint = OtakuColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onCancel, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = OtakuIcons.Close,
                                contentDescription = "Cancel download",
                                tint = OtakuColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DownloadState.FAILED -> {
                        IconButton(onClick = onChooseAnother, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = OtakuIcons.Download,
                                contentDescription = "Choose another download",
                                tint = OtakuColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onRetry, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = OtakuIcons.Refresh,
                                contentDescription = "Retry download",
                                tint = OtakuColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onRemove, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = OtakuIcons.Trash,
                                contentDescription = "Remove failed download",
                                tint = OtakuColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    else -> Unit
                }
            }

            if (record.state == DownloadState.DOWNLOADING || record.state == DownloadState.PAUSED) {
                if (record.hasKnownProgress) {
                    LinearProgressIndicator(
                        progress = { record.progressFraction },
                        color = if (record.state == DownloadState.PAUSED) OtakuColors.TextMuted else OtakuColors.Accent,
                        trackColor = OtakuColors.SurfaceHighlight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                } else if (record.state == DownloadState.DOWNLOADING) {
                    LinearProgressIndicator(
                        color = OtakuColors.Accent,
                        trackColor = OtakuColors.SurfaceHighlight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                }
            }

            val statusText = when (record.state) {
                DownloadState.QUEUED -> "Queued"
                DownloadState.PREPARING -> record.errorMessage?.takeIf { it.isNotBlank() } ?: "Preparing…"
                DownloadState.DOWNLOADING -> {
                    val pct = if (record.hasKnownProgress) " · ${(record.progressFraction * 100).toInt()}%" else ""
                    val size = if (record.totalBytes > 0L) {
                        " · ${DownloadLogic.formatBytes(record.bytesDownloaded)} / ${DownloadLogic.formatBytes(record.totalBytes)}"
                    } else if (record.bytesDownloaded > 0L) {
                        " · ${DownloadLogic.formatBytes(record.bytesDownloaded)}"
                    } else ""
                    val speed = if (record.speedBytesPerSec > 1024L) {
                        " · ${DownloadLogic.formatBytes(record.speedBytesPerSec)}/s"
                    } else ""
                    "Downloading$pct$size$speed"
                }
                DownloadState.PAUSED -> {
                    val pct = if (record.hasKnownProgress) " ${(record.progressFraction * 100).toInt()}%" else ""
                    "Paused$pct · ${DownloadLogic.formatBytes(record.bytesDownloaded)} saved"
                }
                DownloadState.FAILED -> record.errorMessage?.takeIf { it.isNotBlank() } ?: "Download couldn't be completed."
                else -> record.state.label
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = OtakuColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AnimeDownloadDetailsScreen(
    canonicalAnimeKey: String,
    records: List<DownloadRecord>,
    onBack: () -> Unit,
    onPlayOffline: (DownloadRecord) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onDeleteAll: (List<String>) -> Unit,
    onRetry: (String) -> Unit
) {
    val animeRecords = remember(records, canonicalAnimeKey) {
        records
            .filter {
                val key = it.canonicalAnimeKey.ifBlank { "source:${it.sourceId}:${it.animeId}" }
                key == canonicalAnimeKey && it.state != DownloadState.CANCELLED
            }
            .sortedWith(
                compareBy({ it.season ?: 1 }, { it.episodeNumber ?: Float.MAX_VALUE }, { it.episodeName.lowercase() })
            )
    }
    val completed = remember(animeRecords) {
        animeRecords.filter { it.state == DownloadState.COMPLETED && !it.isFileMissing }
    }
    val totalBytes = remember(completed) { completed.sumOf { it.bytesDownloaded.coerceAtLeast(0L) } }
    val title = animeRecords.firstOrNull { it.animeTitle.isNotBlank() }?.animeTitle ?: "Downloaded Anime"
    val poster = animeRecords.firstNotNullOfOrNull { it.thumbnailUrl?.takeIf { u -> u.isNotBlank() } }

    var pendingDeleteSingle by remember { mutableStateOf<DownloadRecord?>(null) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var detailsTarget by remember { mutableStateOf<DownloadRecord?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = OtakuMetrics.Space32),
        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
    ) {
        item(key = "add_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = OtakuIcons.Back,
                        contentDescription = "Back",
                        tint = OtakuColors.TextPrimary
                    )
                }
                Text(
                    text = "Offline Episodes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = OtakuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (animeRecords.isNotEmpty()) {
                    Box {
                        IconButton(onClick = { showHeaderMenu = true }, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = OtakuIcons.MoreVertical,
                                contentDescription = "More options",
                                tint = OtakuColors.TextPrimary
                            )
                        }
                        DropdownMenu(
                            expanded = showHeaderMenu,
                            onDismissRequest = { showHeaderMenu = false },
                            containerColor = OtakuColors.SurfaceElevated
                        ) {
                            DropdownMenuItem(
                                text = { Text("Delete All Downloads", color = OtakuColors.TextPrimary) },
                                onClick = {
                                    showHeaderMenu = false
                                    showDeleteAllConfirm = true
                                }
                            )
                        }
                    }
                }
            }
        }

        // Compact anime summary card
        item(key = "add_hero") {
            Surface(
                color = OtakuColors.Surface,
                shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                border = BorderStroke(0.7.dp, OtakuColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(OtakuColors.SurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!poster.isNullOrBlank()) {
                            AsyncImage(
                                model = poster,
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = OtakuIcons.Download,
                                contentDescription = null,
                                tint = OtakuColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = OtakuColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${completed.size} episode${if (completed.size == 1) "" else "s"} · ${DownloadLogic.formatBytes(totalBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextSecondary
                        )
                    }
                }
            }
        }

        if (animeRecords.isEmpty()) {
            item(key = "add_empty") {
                OtakuEmptyState(
                    title = "No downloaded episodes",
                    description = "Episodes downloaded for this anime will appear here.",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = 20.dp)
                )
            }
        } else {
            items(animeRecords, key = { it.downloadId }) { record ->
                var menuOpen by remember { mutableStateOf(false) }
                val isPlayable = record.state == DownloadState.COMPLETED && !record.isFileMissing
                val displayTitle = formatOfflineEpisodeTitle(record.episodeName, record.dubStatus)
                val episodeNumLabel = formatEpisodeNumberLabel(record.episodeNumber)
                Surface(
                    color = OtakuColors.SurfaceElevated,
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(0.7.dp, OtakuColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal)
                        .clickable(enabled = isPlayable) { onPlayOffline(record) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (episodeNumLabel != null) {
                            Surface(
                                color = OtakuColors.Surface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.6.dp, OtakuColors.Border),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = episodeNumLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = OtakuColors.TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = OtakuColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val meta = if (record.isFileMissing) {
                                    "File unavailable on device"
                                } else {
                                    listOfNotNull(
                                        record.quality,
                                        DownloadLogic.formatBytes(record.bytesDownloaded),
                                        if (record.state != DownloadState.COMPLETED) record.state.label else null
                                    ).joinToString(" · ")
                                }
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (!record.dubStatus.isNullOrBlank()) {
                                    OtakuBadge(
                                        label = record.dubStatus,
                                        color = OtakuColors.TextPrimary,
                                        background = OtakuColors.SurfaceHighlight
                                    )
                                }
                            }
                        }
                        if (isPlayable) {
                            IconButton(onClick = { onPlayOffline(record) }, modifier = Modifier.size(44.dp)) {
                                Icon(
                                    imageVector = OtakuIcons.Play,
                                    contentDescription = "Play offline",
                                    tint = OtakuColors.TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else if (record.state == DownloadState.FAILED) {
                            IconButton(onClick = { onRetry(record.downloadId) }, modifier = Modifier.size(44.dp)) {
                                Icon(
                                    imageVector = OtakuIcons.Refresh,
                                    contentDescription = "Retry download",
                                    tint = OtakuColors.TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(44.dp)) {
                                Icon(
                                    imageVector = OtakuIcons.MoreVertical,
                                    contentDescription = "Episode download options",
                                    tint = OtakuColors.TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false },
                                containerColor = OtakuColors.SurfaceElevated
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Download Details", color = OtakuColors.TextPrimary) },
                                    onClick = {
                                        menuOpen = false
                                        detailsTarget = record
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Download", color = OtakuColors.TextSecondary) },
                                    onClick = {
                                        menuOpen = false
                                        pendingDeleteSingle = record
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteSingle?.let { rec ->
        OtakuAdaptiveModal(
            title = "Delete Download?",
            subtitle = "This removes only the downloaded file. Your watch history, progress, and library entries will remain safe.",
            onDismiss = { pendingDeleteSingle = null },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    OtakuOutlinedButton(onClick = { pendingDeleteSingle = null }, compact = true) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = {
                            onDeleteDownload(rec.downloadId)
                            pendingDeleteSingle = null
                        },
                        compact = true
                    ) {
                        Text("Delete", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Text(
                text = "${rec.episodeName} (${DownloadLogic.formatBytes(rec.bytesDownloaded)})",
                style = MaterialTheme.typography.bodySmall,
                color = OtakuColors.TextPrimary,
                modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = 8.dp)
            )
        }
    }

    if (showDeleteAllConfirm) {
        OtakuAdaptiveModal(
            title = "Delete All Downloads?",
            subtitle = "Remove ${animeRecords.size} downloaded episode${if (animeRecords.size == 1) "" else "s"} for $title? Library entries and watch history will be preserved.",
            onDismiss = { showDeleteAllConfirm = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    OtakuOutlinedButton(onClick = { showDeleteAllConfirm = false }, compact = true) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = {
                            onDeleteAll(animeRecords.map { it.downloadId })
                            showDeleteAllConfirm = false
                        },
                        compact = true
                    ) {
                        Text("Delete All", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Spacer(Modifier.height(4.dp))
        }
    }

    detailsTarget?.let { rec ->
        OtakuAdaptiveModal(
            title = "Download Details",
            subtitle = rec.episodeName,
            onDismiss = { detailsTarget = null },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.End
                ) {
                    OtakuOutlinedButton(onClick = { detailsTarget = null }, compact = true) {
                        Text("Close", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Format: ${rec.format.label}", style = MaterialTheme.typography.bodySmall, color = OtakuColors.TextPrimary)
                Text("Quality: ${rec.quality}", style = MaterialTheme.typography.bodySmall, color = OtakuColors.TextPrimary)
                Text("Size: ${DownloadLogic.formatBytes(rec.bytesDownloaded)}", style = MaterialTheme.typography.bodySmall, color = OtakuColors.TextPrimary)
                Text("Storage: ${rec.storageLocation.label}", style = MaterialTheme.typography.bodySmall, color = OtakuColors.TextPrimary)
                rec.relativePath?.let {
                    Text("Path: $it", style = MaterialTheme.typography.labelSmall, color = OtakuColors.TextSecondary)
                }
                Text("Source: ${rec.sourceName}", style = MaterialTheme.typography.labelSmall, color = OtakuColors.TextSecondary)
            }
        }
    }
}
