package com.jeiziproductions.yipyip.otaku.ui.stream

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuErrorBanner
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSelectionRow
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

/**
 * Compact searchable source switcher built on the unified `OtakuAdaptiveModal`
 * and `OtakuSearchField`. Always searches the selected source by title and requires
 * explicit user confirmation of a returned match.
 */
@Composable
fun SourceSwitcherSheet(
    currentTitle: String,
    currentSourceId: String,
    sources: List<SourceDescriptor>,
    targetSource: SourceDescriptor?,
    searchResults: List<AnimeSummary>,
    isSearching: Boolean,
    error: String?,
    onSelectSourceToSearch: (SourceDescriptor) -> Unit,
    onSelectMatch: (AnimeSummary, String) -> Unit,
    onDismiss: () -> Unit
) {
    var sourceFilter by remember { mutableStateOf("") }

    val filteredSources = remember(sources, sourceFilter) {
        val q = sourceFilter.trim().lowercase()
        if (q.isEmpty()) sources
        else sources.filter {
            it.name.lowercase().contains(q) || it.language.lowercase().contains(q)
        }
    }

    OtakuAdaptiveModal(
        title = if (targetSource == null) "Switch Source" else "Matches on ${targetSource.name}",
        subtitle = currentTitle,
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                horizontalArrangement = Arrangement.End
            ) {
                OtakuOutlinedButton(onClick = onDismiss) {
                    Text("Close", maxLines = 1, softWrap = false)
                }
            }
        }
    ) {
        if (targetSource == null) {
            if (sources.size > 4) {
                OtakuSearchField(
                    value = sourceFilter,
                    onValueChange = { sourceFilter = it },
                    placeholder = "Search sources...",
                    modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                )
                Spacer(Modifier.height(OtakuMetrics.Space12))
            }

            if (filteredSources.isEmpty()) {
                OtakuEmptyState(
                    title = "No matching sources",
                    description = "No loaded anime sources match your filter.",
                    modifier = Modifier.padding(
                        horizontal = OtakuMetrics.ScreenHorizontal,
                        vertical = OtakuMetrics.Space12
                    )
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        horizontal = OtakuMetrics.ScreenHorizontal,
                        vertical = OtakuMetrics.Space4
                    ),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                ) {
                    items(filteredSources, key = { it.id }) { source ->
                        val isCurrent = source.id == currentSourceId
                        OtakuSelectionRow(
                            title = source.name,
                            subtitle = source.language.uppercase(),
                            selected = isCurrent,
                            badgeLabel = if (isCurrent) "Current" else null,
                            showCheckmark = false,
                            onClick = { onSelectSourceToSearch(source) }
                        )
                    }
                    item { Spacer(Modifier.height(OtakuMetrics.Space8)) }
                }
            }
        } else {
            when {
                isSearching -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space24),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                    ) {
                        CircularProgressIndicator(
                            color = OtakuColors.Accent,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.2.dp
                        )
                        Text(
                            text = "Searching ${targetSource.name}...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OtakuColors.TextSecondary
                        )
                    }
                }
                error != null -> {
                    OtakuErrorBanner(
                        message = error,
                        modifier = Modifier.padding(
                            horizontal = OtakuMetrics.ScreenHorizontal,
                            vertical = OtakuMetrics.Space12
                        )
                    )
                }
                searchResults.isEmpty() -> {
                    OtakuEmptyState(
                        title = "No matches found",
                        description = "No titles matched \"$currentTitle\" on ${targetSource.name}.",
                        modifier = Modifier.padding(
                            horizontal = OtakuMetrics.ScreenHorizontal,
                            vertical = OtakuMetrics.Space12
                        )
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            horizontal = OtakuMetrics.ScreenHorizontal,
                            vertical = OtakuMetrics.Space4
                        ),
                        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                    ) {
                        items(searchResults, key = { it.id }) { match ->
                            Surface(
                                color = OtakuColors.SurfaceElevated,
                                shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                                border = BorderStroke(0.7.dp, OtakuColors.Border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectMatch(match, targetSource.name) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp, 72.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(OtakuColors.Surface)
                                    ) {
                                        if (!match.thumbnailUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = match.thumbnailUrl,
                                                contentDescription = match.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.matchParentSize()
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = match.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = OtakuColors.TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        match.mediaType?.let {
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OtakuColors.TextMuted
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = OtakuIcons.ChevronRight,
                                        contentDescription = "Select match",
                                        tint = OtakuColors.TextSecondary,
                                        modifier = Modifier.size(OtakuMetrics.IconInline)
                                    )
                                }
                            }
                        }
                        item { Spacer(Modifier.height(OtakuMetrics.Space8)) }
                    }
                }
            }
        }
    }
}
