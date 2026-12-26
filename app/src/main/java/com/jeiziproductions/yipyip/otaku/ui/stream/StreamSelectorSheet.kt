package com.jeiziproductions.yipyip.otaku.ui.stream

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuErrorBanner
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuFilterPill
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

@Composable
fun StreamSelectorSheet(
    episodeName: String,
    streams: List<StreamCandidate>,
    preferredQuality: String,
    preferredServerHost: String? = null,
    error: String?,
    onSelectStream: (StreamCandidate) -> Unit,
    onSetDefaultServer: ((String?) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val grouped = remember(streams, preferredQuality, preferredServerHost) {
        StreamGrouping.group(streams, preferredQuality, preferredServerHost)
    }

    var selectedFormat by remember(streams) { mutableStateOf<StreamType?>(null) }
    var selectedCandidate by remember(streams, grouped.recommended) {
        mutableStateOf(grouped.recommended?.candidate)
    }
    var expandedServerKey by remember(streams, grouped.serverGroups) {
        mutableStateOf(grouped.serverGroups.firstOrNull()?.serverKey)
    }

    val visibleServers = remember(grouped, selectedFormat) {
        if (selectedFormat == null) grouped.serverGroups
        else grouped.serverGroups.mapNotNull { group ->
            val filteredOpts = group.options.filter { it.candidate.streamType == selectedFormat }
            val filteredAlts = group.alternatives.filter { it.candidate.streamType == selectedFormat }
            val all = filteredOpts + filteredAlts
            if (all.isEmpty()) null else group.copy(
                bestOption = all.first(),
                options = filteredOpts,
                alternatives = filteredAlts
            )
        }
    }

    OtakuAdaptiveModal(
        title = "Choose a Stream",
        subtitle = episodeName,
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OtakuOutlinedButton(onClick = onDismiss) {
                    Text("Cancel", maxLines = 1, softWrap = false)
                }
                if (streams.isNotEmpty()) {
                    OtakuPrimaryButton(
                        onClick = {
                            val chosen = selectedCandidate ?: grouped.recommended?.candidate ?: streams.first()
                            onSelectStream(chosen)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = OtakuIcons.Play,
                            contentDescription = null,
                            modifier = Modifier.size(OtakuMetrics.IconInline)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Play", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    ) {
        when {
            error != null -> {
                Box(
                    modifier = Modifier.padding(
                        horizontal = OtakuMetrics.ScreenHorizontal,
                        vertical = OtakuMetrics.Space16
                    )
                ) {
                    OtakuErrorBanner(message = error)
                }
            }
            streams.isEmpty() -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space24),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                ) {
                    CircularProgressIndicator(
                        color = OtakuColors.Accent,
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.4.dp
                    )
                    Text(
                        text = "Finding available servers and streams...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OtakuColors.TextSecondary
                    )
                }
            }
            else -> {
                if (grouped.availableFormats.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                    ) {
                        item {
                            OtakuFilterPill(
                                label = "All",
                                selected = selectedFormat == null,
                                onClick = { selectedFormat = null }
                            )
                        }
                        items(grouped.availableFormats) { format ->
                            OtakuFilterPill(
                                label = StreamGrouping.formatStreamType(format),
                                selected = selectedFormat == format,
                                onClick = { selectedFormat = format }
                            )
                        }
                    }
                    Spacer(Modifier.height(OtakuMetrics.Space12))
                }

                LazyColumn(
                    contentPadding = PaddingValues(
                        horizontal = OtakuMetrics.ScreenHorizontal,
                        vertical = OtakuMetrics.Space4
                    ),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    grouped.recommended?.let { rec ->
                        if (selectedFormat == null || rec.candidate.streamType == selectedFormat) {
                            item(key = "recommended") {
                                Text(
                                    text = "RECOMMENDED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted,
                                    modifier = Modifier.padding(bottom = OtakuMetrics.Space8)
                                )
                                StreamOptionRow(
                                    option = rec,
                                    selected = selectedCandidate?.url == rec.candidate.url,
                                    isRecommended = true,
                                    onClick = { selectedCandidate = rec.candidate }
                                )
                            }
                        }
                    }

                    if (visibleServers.isNotEmpty()) {
                        item(key = "servers_header") {
                            Text(
                                text = "SERVERS (${visibleServers.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextMuted,
                                modifier = Modifier.padding(top = OtakuMetrics.Space4, bottom = 2.dp)
                            )
                        }
                    }

                    items(visibleServers, key = { it.serverKey }) { group ->
                        val isDefaultServer = preferredServerHost != null &&
                            group.hostHint != null &&
                            group.hostHint.equals(preferredServerHost, ignoreCase = true)
                        ServerAccordionCard(
                            group = group,
                            expanded = expandedServerKey == group.serverKey,
                            isDefaultServer = isDefaultServer,
                            selectedUrl = selectedCandidate?.url,
                            onToggleExpand = {
                                expandedServerKey = if (expandedServerKey == group.serverKey) null else group.serverKey
                            },
                            onSetDefault = if (onSetDefaultServer != null && group.hostHint != null) {
                                {
                                    onSetDefaultServer(if (isDefaultServer) null else group.hostHint)
                                }
                            } else null,
                            onSelectOption = { opt -> selectedCandidate = opt.candidate }
                        )
                    }

                    item { Spacer(Modifier.height(OtakuMetrics.Space8)) }
                }
            }
        }
    }
}

@Composable
private fun ServerAccordionCard(
    group: StreamServerGroup,
    expanded: Boolean,
    isDefaultServer: Boolean,
    selectedUrl: String?,
    onToggleExpand: () -> Unit,
    onSetDefault: (() -> Unit)?,
    onSelectOption: (StreamOptionUi) -> Unit
) {
    var showAlternatives by remember(group.serverKey) { mutableStateOf(false) }
    val containsSelected = (group.options + group.alternatives).any { it.candidate.url == selectedUrl }

    Surface(
        color = OtakuColors.SurfaceElevated,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(
            width = if (containsSelected) 1.dp else 0.7.dp,
            color = if (containsSelected) OtakuColors.SelectedControl.copy(alpha = 0.65f) else OtakuColors.Border
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = OtakuMetrics.CardPadding, vertical = OtakuMetrics.CardPaddingCompact),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
            ) {
                Icon(
                    imageVector = OtakuIcons.Server,
                    contentDescription = null,
                    tint = if (containsSelected) OtakuColors.TextPrimary else OtakuColors.TextSecondary,
                    modifier = Modifier.size(OtakuMetrics.IconAction)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = group.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = OtakuColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isDefaultServer) {
                            OtakuBadge(
                                label = "Default",
                                color = OtakuColors.SelectedControlText,
                                background = OtakuColors.SelectedControl
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append(group.bestOption.qualityLabel)
                            append(" • ")
                            append(group.bestOption.formatLabel)
                            group.hostHint?.let { append(" • $it") }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (expanded && onSetDefault != null) {
                    OtakuTextButton(
                        onClick = onSetDefault,
                        label = if (isDefaultServer) "Unset" else "Set Default",
                        color = if (isDefaultServer) OtakuColors.TextPrimary else OtakuColors.TextSecondary,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) OtakuIcons.ChevronUp else OtakuIcons.ChevronDown,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = OtakuColors.TextSecondary,
                    modifier = Modifier.size(OtakuMetrics.IconAction)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = OtakuMetrics.Space12,
                            end = OtakuMetrics.Space12,
                            bottom = OtakuMetrics.Space12
                        ),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                ) {
                    HorizontalDivider(color = OtakuColors.Border, thickness = 0.6.dp)
                    group.options.forEach { opt ->
                        StreamOptionRow(
                            option = opt,
                            selected = selectedUrl == opt.candidate.url,
                            isRecommended = false,
                            onClick = { onSelectOption(opt) }
                        )
                    }

                    if (group.alternatives.isNotEmpty()) {
                        OtakuTextButton(
                            onClick = { showAlternatives = !showAlternatives },
                            label = if (showAlternatives) {
                                "Hide alternatives"
                            } else {
                                "Show ${group.alternatives.size} alternative link(s)"
                            },
                            color = OtakuColors.TextSecondary,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        )
                        AnimatedVisibility(visible = showAlternatives) {
                            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)) {
                                group.alternatives.forEachIndexed { idx, alt ->
                                    StreamOptionRow(
                                        option = alt.copy(serverLabel = "${group.displayName} • Alt ${idx + 1}"),
                                        selected = selectedUrl == alt.candidate.url,
                                        isRecommended = false,
                                        onClick = { onSelectOption(alt) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamOptionRow(
    option: StreamOptionUi,
    selected: Boolean,
    isRecommended: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) OtakuColors.SurfaceHighlight else OtakuColors.Background.copy(alpha = 0.45f),
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.7.dp,
            color = if (selected) OtakuColors.SelectedControl else OtakuColors.Border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OtakuMetrics.CardPadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = OtakuMetrics.Space8),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${option.qualityLabel} • ${option.formatLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary
                    )
                    if (isRecommended) {
                        OtakuBadge(
                            label = "Best",
                            color = OtakuColors.SelectedControlText,
                            background = OtakuColors.SelectedControl
                        )
                    }
                }
                Text(
                    text = buildString {
                        append(option.serverLabel)
                        if (option.hostLabel != option.serverLabel) {
                            append(" • ${option.hostLabel}")
                        }
                        option.subtitleSummary?.let { append(" • $it") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                OtakuBadge(
                    label = "Selected",
                    color = OtakuColors.SelectedControlText,
                    background = OtakuColors.SelectedControl
                )
            }
        }
    }
}
