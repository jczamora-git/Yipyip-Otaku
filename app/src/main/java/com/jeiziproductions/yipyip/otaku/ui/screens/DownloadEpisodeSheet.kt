package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadOptionGrouping
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadPreferences
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

/**
 * Simplified CloudStream-style Download Episode sheet:
 * - Default flow: Select Quality -> Download Episode (automatic server selection & fallback).
 * - Advanced "Choose server manually" section stays collapsed unless explicitly expanded.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DownloadEpisodeSheet(
    episode: AnimeEpisode,
    sourceId: String,
    candidates: List<StreamCandidate>,
    isLoading: Boolean,
    errorMessage: String?,
    downloadPrefs: DownloadPreferences,
    serverSuccessCounts: Map<String, Int> = emptyMap(),
    failedUrls: Set<String> = emptySet(),
    onConfirmDownload: (primary: StreamCandidate, fallbacks: List<StreamCandidate>) -> Unit,
    onDismiss: () -> Unit
) {
    val groups = remember(candidates) { DownloadOptionGrouping.groupCandidates(candidates) }
    var selectedQuality by remember(episode.id, groups) { mutableStateOf<String?>(null) }
    var manualServerId by remember(episode.id, groups) { mutableStateOf<String?>(null) }
    var showAdvancedServers by remember(episode.id) { mutableStateOf(false) }

    LaunchedEffect(groups) {
        if (groups.isNotEmpty() && selectedQuality == null) {
            selectedQuality = groups.first().qualityLabel
        }
    }

    val activeGroup = groups.firstOrNull { it.qualityLabel == selectedQuality } ?: groups.firstOrNull()
    val rankedServers = remember(activeGroup, sourceId, serverSuccessCounts, failedUrls) {
        val list = activeGroup?.servers.orEmpty()
        DownloadOptionGrouping.rankCandidatesForAutoSelection(
            sourceId = sourceId,
            servers = list,
            successCounts = serverSuccessCounts,
            failedUrls = failedUrls
        )
    }
    val chosenServer = if (showAdvancedServers && manualServerId != null) {
        rankedServers.firstOrNull { it.id == manualServerId } ?: rankedServers.firstOrNull()
    } else {
        rankedServers.firstOrNull()
    }
    val fallbackCandidates = remember(chosenServer, rankedServers) {
        if (chosenServer == null) emptyList()
        else rankedServers.filterNot { it.id == chosenServer.id }.map { it.candidate }
    }
    val subtitleText = buildString {
        append(episode.name)
        if (!episode.dubStatus.isNullOrBlank()) {
            append(" · ")
            append(episode.dubStatus)
        }
    }

    OtakuAdaptiveModal(
        title = "Download Episode",
        subtitle = subtitleText,
        onDismiss = onDismiss,
        footer = {
            if (!isLoading && errorMessage == null && chosenServer != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OtakuOutlinedButton(onClick = onDismiss, compact = true) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = { onConfirmDownload(chosenServer.candidate, fallbackCandidates) },
                        compact = true
                    ) {
                        Text("Download Episode", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OtakuMetrics.ScreenHorizontal)
                .padding(bottom = OtakuMetrics.Space12),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                isLoading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = OtakuColors.Accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Finding downloadable qualities…",
                            style = MaterialTheme.typography.bodySmall,
                            color = OtakuColors.TextSecondary
                        )
                    }
                }
                errorMessage != null || groups.isEmpty() -> {
                    Text(
                        text = errorMessage ?: "No downloadable streams were returned for this episode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                else -> {
                    // 1. Video Quality Chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "VIDEO QUALITY",
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextMuted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            groups.forEach { group ->
                                val isSelected = group.qualityLabel == activeGroup?.qualityLabel
                                Surface(
                                    color = if (isSelected) OtakuColors.SelectedControl else OtakuColors.SurfaceElevated,
                                    shape = CircleShape,
                                    border = if (isSelected) null else BorderStroke(0.7.dp, OtakuColors.Border),
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            selectedQuality = group.qualityLabel
                                            manualServerId = null
                                        }
                                ) {
                                    Text(
                                        text = group.qualityLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) OtakuColors.SelectedControlText else OtakuColors.TextPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 2. Automatic Server Selection status (default)
                    Surface(
                        color = OtakuColors.SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.6.dp, OtakuColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (showAdvancedServers && chosenServer != null) {
                                    "Manual server: ${chosenServer.label}"
                                } else {
                                    "Automatic Server Selection"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = OtakuColors.TextPrimary
                            )
                            Text(
                                text = if (rankedServers.size > 1) {
                                    "Checks up to ${rankedServers.size} compatible ${activeGroup?.qualityLabel.orEmpty()} servers automatically if one fails."
                                } else {
                                    "Uses the available ${activeGroup?.qualityLabel.orEmpty()} download stream automatically."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextSecondary
                            )
                        }
                    }

                    // 3. Optional collapsed advanced server override for troubleshooting
                    if (rankedServers.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OtakuTextButton(
                                onClick = { showAdvancedServers = !showAdvancedServers },
                                label = if (showAdvancedServers) "Use automatic selection" else "Choose Server",
                                color = OtakuColors.TextSecondary
                            )
                        }
                    }

                    if (showAdvancedServers && rankedServers.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 180.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            items(rankedServers, key = { it.id }) { server ->
                                val isSelected = server.id == chosenServer?.id
                                Surface(
                                    color = if (isSelected) OtakuColors.SurfaceHighlight else OtakuColors.SurfaceElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.dp else 0.6.dp,
                                        color = if (isSelected) OtakuColors.SelectedControl.copy(alpha = 0.8f) else OtakuColors.Border
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { manualServerId = server.id }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(18.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isSelected) OtakuIcons.CheckCircle else OtakuIcons.Play,
                                                contentDescription = null,
                                                tint = if (isSelected) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = server.label,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = OtakuColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = server.formatLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OtakuColors.TextSecondary,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Compact save destination footer note
                    if (showAdvancedServers && chosenServer != null) {
                        HorizontalDivider(color = OtakuColors.Border.copy(alpha = 0.5f), thickness = 0.6.dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Save location",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextMuted
                            )
                            Text(
                                text = DownloadOptionGrouping.formatSaveDestination(chosenServer, downloadPrefs),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = OtakuColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
