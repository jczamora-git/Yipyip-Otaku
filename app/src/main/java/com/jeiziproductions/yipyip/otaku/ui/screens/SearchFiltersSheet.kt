package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListMediaStatus
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListSearchFilters
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListSeason
import com.jeiziproductions.yipyip.otaku.core.anilist.AniListTag
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuFilterPill
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

private const val COLLAPSED_GENRE_COUNT = 10
private const val SUGGESTED_TAG_BATCH_SIZE = 12
private const val MAX_SEARCH_TAG_RESULTS = 24

/**
 * Compact monochrome AMOLED bottom sheet for advanced AniList discovery filters.
 * Maintains draft state locally so chip taps, decade expansion, and tag shuffling
 * never trigger network requests until "Show Results" is pressed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchFiltersSheet(
    appliedFilters: AniListSearchFilters,
    availableGenres: List<String>,
    availableTags: List<AniListTag>,
    isLoadingMetadata: Boolean,
    onApply: (AniListSearchFilters) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(appliedFilters) { mutableStateOf(appliedFilters) }
    var genresExpanded by remember { mutableStateOf(false) }
    var yearPickerExpanded by remember { mutableStateOf(false) }
    var selectedDecadeStart by remember(appliedFilters.year) {
        mutableStateOf(appliedFilters.year?.let { (it / 10) * 10 })
    }
    var tagQuery by remember { mutableStateOf("") }
    var suggestedTags by remember { mutableStateOf<List<AniListTag>>(emptyList()) }

    val decades = remember { AniListSearchFilters.buildYearDecades() }
    val activeDecade = remember(decades, selectedDecadeStart) {
        decades.firstOrNull { it.startYear == selectedDecadeStart } ?: decades.firstOrNull()
    }

    // Preserve selected genres visibly even when the full list is collapsed
    val visibleGenres = remember(availableGenres, genresExpanded, draft.genres) {
        if (genresExpanded || availableGenres.size <= COLLAPSED_GENRE_COUNT) {
            availableGenres
        } else {
            val base = availableGenres.take(COLLAPSED_GENRE_COUNT)
            val extraSelected = availableGenres.filter { it in draft.genres && it !in base }
            base + extraSelected
        }
    }

    // Initialize the suggested random tag batch once metadata is available
    LaunchedEffect(availableTags) {
        if (suggestedTags.isEmpty() && availableTags.isNotEmpty()) {
            suggestedTags = AniListSearchFilters.pickShuffledTagBatch(
                tags = availableTags,
                limit = SUGGESTED_TAG_BATCH_SIZE
            )
        }
    }

    val matchingTags = remember(availableTags, tagQuery) {
        if (tagQuery.isBlank()) emptyList()
        else AniListSearchFilters.filterSafeTags(availableTags, query = tagQuery).take(MAX_SEARCH_TAG_RESULTS)
    }

    OtakuAdaptiveModal(
        title = "Filter Anime",
        subtitle = if (draft.activeFilterCount > 0) {
            "${draft.activeFilterCount} filter${if (draft.activeFilterCount == 1) "" else "s"} selected"
        } else "AniList catalog filters",
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OtakuOutlinedButton(
                    onClick = { draft = AniListSearchFilters() },
                    enabled = !draft.isEmpty
                ) {
                    Text("Reset", maxLines = 1, softWrap = false)
                }
                OtakuPrimaryButton(
                    onClick = { onApply(draft) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Show Results", maxLines = 1, softWrap = false)
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space4),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
        ) {
            // Release Status (compact single-select chips)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Release Status",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OtakuFilterPill(
                        label = "Any",
                        selected = draft.status == null,
                        onClick = { draft = draft.copy(status = null) }
                    )
                    AniListMediaStatus.entries.forEach { st ->
                        OtakuFilterPill(
                            label = st.label,
                            selected = draft.status == st,
                            onClick = { draft = draft.copy(status = if (draft.status == st) null else st) }
                        )
                    }
                }
            }

            // Season (compact single-select chips)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Season",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OtakuFilterPill(
                        label = "Any",
                        selected = draft.season == null,
                        onClick = { draft = draft.copy(season = null) }
                    )
                    AniListSeason.entries.forEach { se ->
                        OtakuFilterPill(
                            label = se.label,
                            selected = draft.season == se,
                            onClick = { draft = draft.copy(season = if (draft.season == se) null else se) }
                        )
                    }
                }
            }

            // Year (compact inline collapsible decade picker)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Year",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary
                    )
                    if (draft.year != null) {
                        OtakuTextButton(
                            onClick = {
                                draft = draft.copy(year = null)
                                yearPickerExpanded = false
                            },
                            label = "Any year",
                            color = OtakuColors.TextMuted
                        )
                    }
                }

                Surface(
                    color = if (draft.year != null) OtakuColors.SelectedControl else OtakuColors.SurfaceElevated,
                    shape = CircleShape,
                    border = BorderStroke(0.7.dp, if (draft.year != null) OtakuColors.SelectedControl else OtakuColors.Border),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(CircleShape)
                        .clickable {
                            if (selectedDecadeStart == null) {
                                selectedDecadeStart = (draft.year ?: decades.firstOrNull()?.startYear ?: 2020) / 10 * 10
                            }
                            yearPickerExpanded = !yearPickerExpanded
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = draft.year?.toString() ?: "Any year",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = if (draft.year != null) OtakuColors.SelectedControlText else OtakuColors.TextPrimary
                        )
                        Icon(
                            imageVector = if (yearPickerExpanded) OtakuIcons.ChevronUp else OtakuIcons.ChevronDown,
                            contentDescription = if (yearPickerExpanded) "Collapse years" else "Expand years",
                            tint = if (draft.year != null) OtakuColors.SelectedControlText else OtakuColors.TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                if (yearPickerExpanded) {
                    Surface(
                        color = OtakuColors.Surface,
                        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                        border = BorderStroke(0.7.dp, OtakuColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OtakuFilterPill(
                                    label = "Any",
                                    selected = draft.year == null,
                                    onClick = {
                                        draft = draft.copy(year = null)
                                        yearPickerExpanded = false
                                    }
                                )
                                decades.forEach { decade ->
                                    OtakuFilterPill(
                                        label = decade.label,
                                        selected = activeDecade?.startYear == decade.startYear,
                                        onClick = { selectedDecadeStart = decade.startYear }
                                    )
                                }
                            }
                            activeDecade?.let { decade ->
                                HorizontalDivider(color = OtakuColors.Border.copy(alpha = 0.6f), thickness = 0.6.dp)
                                decade.years.chunked(4).forEach { rowYears ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowYears.forEach { yr ->
                                            val isSelected = draft.year == yr
                                            Surface(
                                                color = if (isSelected) OtakuColors.SelectedControl else OtakuColors.SurfaceElevated,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(0.6.dp, if (isSelected) OtakuColors.SelectedControl else OtakuColors.Border),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 36.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        draft = draft.copy(year = yr)
                                                        yearPickerExpanded = false
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = yr.toString(),
                                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = if (isSelected) OtakuColors.SelectedControlText else OtakuColors.TextPrimary,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                        repeat(4 - rowYears.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = OtakuColors.Border.copy(alpha = 0.6f), thickness = 0.6.dp)

            // Genres (compact multi-select)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (draft.genres.isNotEmpty()) "Genres (${draft.genres.size})" else "Genres",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (draft.genres.isNotEmpty()) {
                            OtakuTextButton(
                                onClick = { draft = draft.copy(genres = emptySet()) },
                                label = "Clear",
                                color = OtakuColors.TextMuted
                            )
                        }
                        if (availableGenres.size > COLLAPSED_GENRE_COUNT) {
                            OtakuTextButton(
                                onClick = { genresExpanded = !genresExpanded },
                                label = if (genresExpanded) "Less" else "More",
                                color = OtakuColors.TextSecondary
                            )
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    visibleGenres.forEach { genre ->
                        val selected = genre in draft.genres
                        OtakuFilterPill(
                            label = genre,
                            selected = selected,
                            onClick = {
                                draft = draft.copy(
                                    genres = if (selected) draft.genres - genre else draft.genres + genre
                                )
                            }
                        )
                    }
                }
            }

            HorizontalDivider(color = OtakuColors.Border.copy(alpha = 0.6f), thickness = 0.6.dp)

            // Tags (searchable full catalog + shuffled 12 suggestions)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (draft.tags.isNotEmpty()) "Tags (${draft.tags.size})" else "Tags",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (draft.tags.isNotEmpty()) {
                            OtakuTextButton(
                                onClick = { draft = draft.copy(tags = emptySet()) },
                                label = "Clear",
                                color = OtakuColors.TextMuted
                            )
                        }
                        if (availableTags.isNotEmpty() && tagQuery.isBlank()) {
                            IconButton(
                                onClick = {
                                    suggestedTags = AniListSearchFilters.pickShuffledTagBatch(
                                        tags = availableTags,
                                        previousBatchNames = suggestedTags.map { it.name }.toSet(),
                                        limit = SUGGESTED_TAG_BATCH_SIZE
                                    )
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = OtakuIcons.Shuffle,
                                    contentDescription = "Shuffle suggested tags",
                                    tint = OtakuColors.TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Selected tags always remain visible regardless of shuffle or search query
                if (draft.tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        draft.tags.sorted().forEach { tag ->
                            RemovableFilterChip(
                                label = tag,
                                onRemove = { draft = draft.copy(tags = draft.tags - tag) }
                            )
                        }
                    }
                }

                OtakuSearchField(
                    value = tagQuery,
                    onValueChange = { tagQuery = it },
                    placeholder = "Search tags..."
                )

                val displayTags = if (tagQuery.isNotBlank()) matchingTags else suggestedTags
                when {
                    isLoadingMetadata && availableTags.isEmpty() -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            CircularProgressIndicator(
                                color = OtakuColors.Accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Loading tags from AniList...",
                                style = MaterialTheme.typography.bodySmall,
                                color = OtakuColors.TextSecondary
                            )
                        }
                    }
                    displayTags.isEmpty() -> {
                        Text(
                            text = if (tagQuery.isNotBlank()) "No tags match \"$tagQuery\"." else "Tags are unavailable right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OtakuColors.TextMuted
                        )
                    }
                    else -> {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            displayTags.forEach { tag ->
                                val selected = tag.name in draft.tags
                                OtakuFilterPill(
                                    label = tag.name,
                                    selected = selected,
                                    onClick = {
                                        draft = draft.copy(
                                            tags = if (selected) draft.tags - tag.name else draft.tags + tag.name
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(OtakuMetrics.Space4))
        }
    }
}

@Composable
fun RemovableFilterChip(
    label: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.SurfaceElevated,
        shape = CircleShape,
        border = BorderStroke(0.7.dp, OtakuColors.BorderStrong),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .heightIn(min = 32.dp)
                .clickable(onClick = onRemove)
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = OtakuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = OtakuIcons.Close,
                contentDescription = "Remove $label",
                tint = OtakuColors.TextSecondary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
