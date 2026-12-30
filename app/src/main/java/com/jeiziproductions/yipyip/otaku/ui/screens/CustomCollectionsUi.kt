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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollection
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollectionItem
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollectionLogic
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIconButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterCard
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPosterVariant
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSelectionRow
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

/**
 * Derived monochrome cover artwork for a custom collection:
 * - 4+ distinct posters: clean 2x2 mosaic collage
 * - 1..3 posters: full single cover
 * - 0 posters: subtle monochrome icon placeholder
 */
@Composable
fun CollectionCoverArt(
    coverUrls: List<String>,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.SurfaceElevated,
        shape = RoundedCornerShape(OtakuMetrics.PosterRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier.clip(RoundedCornerShape(OtakuMetrics.PosterRadius))
    ) {
        when {
            coverUrls.size >= 4 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AsyncImage(
                            model = coverUrls[0],
                            contentDescription = contentDescription,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        AsyncImage(
                            model = coverUrls[1],
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AsyncImage(
                            model = coverUrls[2],
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        AsyncImage(
                            model = coverUrls[3],
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }
            coverUrls.isNotEmpty() -> {
                AsyncImage(
                    model = coverUrls.first(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(OtakuColors.SurfaceHighlight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = OtakuIcons.LibraryShelf,
                        contentDescription = null,
                        tint = OtakuColors.TextMuted,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact monochrome collection card used in Library's "My Collections" carousel.
 */
@Composable
fun CollectionCard(
    collection: CustomCollection,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(OtakuMetrics.PosterRadius))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CollectionCoverArt(
            coverUrls = collection.coverArtworkUrls,
            contentDescription = collection.name,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = collection.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = OtakuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${collection.count} anime",
                style = MaterialTheme.typography.labelSmall,
                color = OtakuColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Dedicated screen showing a single user-created collection, its anime grid,
 * and rename / delete menu actions.
 */
@Composable
fun CollectionDetailsScreen(
    collection: CustomCollection,
    onBack: () -> Unit,
    onOpenAnime: (CustomCollectionItem) -> Unit,
    onRemoveAnime: (animeKey: String) -> Unit,
    onRename: (name: String, description: String) -> Unit,
    onDelete: () -> Unit,
    onShareCollection: () -> Unit = {}
) {
    var showMenuSheet by remember { mutableStateOf(false) }
    var showRenameModal by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var itemActionTarget by remember { mutableStateOf<CustomCollectionItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = collection.name,
            subtitle = buildString {
                append("${collection.count} anime")
                if (collection.description.isNotBlank()) {
                    append(" · ")
                    append(collection.description)
                }
            },
            onBack = onBack,
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (collection.items.isNotEmpty()) {
                        OtakuIconButton(
                            onClick = onShareCollection,
                            icon = OtakuIcons.Share,
                            contentDescription = "Share collection",
                            tint = OtakuColors.TextPrimary,
                            visualSize = 36.dp,
                            touchTargetSize = 44.dp,
                            iconSize = 19.dp
                        )
                    }
                    OtakuIconButton(
                        onClick = { showMenuSheet = true },
                        icon = OtakuIcons.MoreVertical,
                        contentDescription = "Collection options",
                        tint = OtakuColors.TextPrimary,
                        visualSize = 36.dp,
                        touchTargetSize = 44.dp,
                        iconSize = 20.dp
                    )
                }
            }
        )

        if (collection.items.isEmpty()) {
            OtakuEmptyState(
                title = "No anime in this collection",
                description = "Open any anime's details page and tap Add to Collection to start building this list.",
                icon = OtakuIcons.LibraryShelf,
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
                items(collection.items, key = { it.animeKey }) { item ->
                    Box {
                        OtakuPosterCard(
                            title = item.title,
                            posterUrl = item.thumbnailUrl,
                            subtitle = item.sourceName,
                            variant = OtakuPosterVariant.CATALOG_GRID,
                            onClick = { onOpenAnime(item) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OtakuIconButton(
                            onClick = { itemActionTarget = item },
                            icon = OtakuIcons.MoreVertical,
                            contentDescription = "Options for ${item.title}",
                            tint = OtakuColors.TextPrimary,
                            containerColor = OtakuColors.Background.copy(alpha = 0.78f),
                            borderColor = OtakuColors.BorderStrong,
                            visualSize = 28.dp,
                            touchTargetSize = 36.dp,
                            iconSize = 15.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                        )
                    }
                }
            }
        }
    }

    if (showMenuSheet) {
        OtakuAdaptiveModal(
            title = collection.name,
            subtitle = "Collection options",
            onDismiss = { showMenuSheet = false }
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
                    title = "Rename Collection",
                    subtitle = "Edit collection name and description",
                    selected = false,
                    onClick = {
                        showMenuSheet = false
                        showRenameModal = true
                    }
                )
                OtakuSelectionRow(
                    title = "Delete Collection",
                    subtitle = "Keeps all anime in your Library and Watch History",
                    selected = false,
                    onClick = {
                        showMenuSheet = false
                        showDeleteConfirm = true
                    }
                )
            }
        }
    }

    if (showRenameModal) {
        CreateEditCollectionModal(
            title = "Rename Collection",
            initialName = collection.name,
            initialDescription = collection.description,
            confirmLabel = "Save",
            onConfirm = { newName, newDesc ->
                onRename(newName, newDesc)
                showRenameModal = false
            },
            onDismiss = { showRenameModal = false }
        )
    }

    if (showDeleteConfirm) {
        OtakuAdaptiveModal(
            title = "Delete Collection?",
            subtitle = collection.name,
            onDismiss = { showDeleteConfirm = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = OtakuMetrics.ScreenHorizontal,
                            vertical = OtakuMetrics.Space12
                        ),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                ) {
                    OtakuOutlinedButton(
                        onClick = { showDeleteConfirm = false },
                        compact = true
                    ) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = {
                            showDeleteConfirm = false
                            onDelete()
                        },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Delete", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Text(
                text = "This removes the collection only. None of the anime inside will be deleted from your Library or Watch History.",
                style = MaterialTheme.typography.bodySmall,
                color = OtakuColors.TextSecondary,
                modifier = Modifier.padding(
                    horizontal = OtakuMetrics.ScreenHorizontal,
                    vertical = OtakuMetrics.Space8
                )
            )
        }
    }

    itemActionTarget?.let { target ->
        OtakuAdaptiveModal(
            title = target.title,
            subtitle = collection.name,
            onDismiss = { itemActionTarget = null }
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
                        itemActionTarget = null
                        onOpenAnime(target)
                    }
                )
                OtakuSelectionRow(
                    title = "Remove from Collection",
                    subtitle = "Keeps anime in your Library and Watch History",
                    selected = false,
                    onClick = {
                        onRemoveAnime(target.animeKey)
                        itemActionTarget = null
                    }
                )
            }
        }
    }
}

/**
 * Compact monochrome modal to create or rename a Custom Collection.
 */
@Composable
fun CreateEditCollectionModal(
    title: String = "New Collection",
    initialName: String = "",
    initialDescription: String = "",
    confirmLabel: String = "Create",
    onConfirm: (name: String, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    val canSave = name.trim().isNotEmpty()

    OtakuAdaptiveModal(
        title = title,
        subtitle = "Organize anime into your own custom list",
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = OtakuMetrics.ScreenHorizontal,
                        vertical = OtakuMetrics.Space12
                    ),
                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
            ) {
                OtakuOutlinedButton(onClick = onDismiss, compact = true) {
                    Text("Cancel", maxLines = 1, softWrap = false)
                }
                OtakuPrimaryButton(
                    onClick = { onConfirm(name, description) },
                    enabled = canSave,
                    compact = true,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(confirmLabel, maxLines = 1, softWrap = false)
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CollectionTextField(
                label = "Name",
                value = name,
                placeholder = "e.g., Action Favorites",
                maxLength = CustomCollectionLogic.MAX_NAME_LENGTH,
                singleLine = true,
                onValueChange = { name = it }
            )
            CollectionTextField(
                label = "Description (optional)",
                value = description,
                placeholder = "Short note about this collection",
                maxLength = CustomCollectionLogic.MAX_DESCRIPTION_LENGTH,
                singleLine = false,
                onValueChange = { description = it }
            )
        }
    }
}

@Composable
private fun CollectionTextField(
    label: String,
    value: String,
    placeholder: String,
    maxLength: Int,
    singleLine: Boolean,
    onValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OtakuColors.TextSecondary
        )
        Surface(
            color = OtakuColors.SurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(0.8.dp, OtakuColors.BorderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OtakuColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = { if (it.length <= maxLength) onValueChange(it) },
                    singleLine = singleLine,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = OtakuColors.TextPrimary),
                    cursorBrush = SolidColor(OtakuColors.TextPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * Compact bottom sheet opened from Anime Details ("Add to Collection").
 * Membership changes persist immediately and are independent of watchlist status.
 */
@Composable
fun AddToCollectionSheet(
    animeTitle: String,
    animeKey: String,
    collections: List<CustomCollection>,
    onToggleCollection: (collectionId: String) -> Unit,
    onCreateCollection: (name: String, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    var showCreateModal by remember { mutableStateOf(false) }

    OtakuAdaptiveModal(
        title = "Add to Collection",
        subtitle = animeTitle,
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = OtakuMetrics.ScreenHorizontal,
                        vertical = OtakuMetrics.Space12
                    ),
                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
            ) {
                OtakuCompactButton(
                    label = "New Collection",
                    leadingIcon = OtakuIcons.Plus,
                    onClick = { showCreateModal = true }
                )
                Spacer(Modifier.weight(1f))
                OtakuPrimaryButton(
                    onClick = onDismiss,
                    compact = true
                ) {
                    Text("Done", maxLines = 1, softWrap = false)
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (collections.isEmpty()) {
                OtakuEmptyState(
                    title = "No collections yet",
                    description = "Create a custom collection to organize anime by genre, mood, or favorites.",
                    icon = OtakuIcons.LibraryShelf,
                    actionLabel = "Create Collection",
                    onAction = { showCreateModal = true }
                )
            } else {
                collections.forEach { col ->
                    val included = CustomCollectionLogic.containsItem(col, animeKey)
                    Surface(
                        color = if (included) OtakuColors.SurfaceHighlight else OtakuColors.SurfaceElevated,
                        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                        border = BorderStroke(
                            width = if (included) 1.1.dp else 0.7.dp,
                            color = if (included) OtakuColors.SelectedControl else OtakuColors.Border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
                            .clickable { onToggleCollection(col.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CollectionCoverArt(
                                coverUrls = col.coverArtworkUrls,
                                contentDescription = col.name,
                                modifier = Modifier.size(44.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = col.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (included) FontWeight.SemiBold else FontWeight.Medium,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${col.count} anime",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = if (included) OtakuIcons.CheckCircle else OtakuIcons.CircleOutline,
                                contentDescription = if (included) "Remove from ${col.name}" else "Add to ${col.name}",
                                tint = if (included) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateModal) {
        CreateEditCollectionModal(
            title = "New Collection",
            confirmLabel = "Create & Add",
            onConfirm = { name, desc ->
                onCreateCollection(name, desc)
                showCreateModal = false
            },
            onDismiss = { showCreateModal = false }
        )
    }
}
