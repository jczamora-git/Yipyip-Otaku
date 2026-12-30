package com.jeiziproductions.yipyip.otaku.ui.share

import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.jeiziproductions.yipyip.otaku.core.library.CustomCollection
import com.jeiziproductions.yipyip.otaku.core.share.ShareAnimeItem
import com.jeiziproductions.yipyip.otaku.core.share.ShareCardFormat
import com.jeiziproductions.yipyip.otaku.core.share.ShareCardLogic
import com.jeiziproductions.yipyip.otaku.core.share.ShelfShareCardRequest
import com.jeiziproductions.yipyip.otaku.core.share.ShelfSourceType
import com.jeiziproductions.yipyip.otaku.core.share.ShelfTemplate
import com.jeiziproductions.yipyip.otaku.core.share.SingleAnimeTemplate
import com.jeiziproductions.yipyip.otaku.core.share.SingleShareCardRequest
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuFilterPill
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSegmentedControl
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

/**
 * Phase 1: Single-anime Recommendation Share Card preview & export sheet.
 * Renders the exact same 1080x1920 / 1080x1350 bitmap used for Save Image and Share.
 */
@Composable
fun SingleAnimeShareSheet(
    anime: ShareAnimeItem,
    okHttpClient: OkHttpClient,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var template by remember { mutableStateOf(SingleAnimeTemplate.SPOTLIGHT) }
    var format by remember { mutableStateOf(ShareCardFormat.STORY) }
    var recommendationText by remember { mutableStateOf(ShareCardLogic.RECOMMENDATION_PRESETS.first()) }
    var posterBitmap by remember(anime.posterUrl) { mutableStateOf<Bitmap?>(null) }
    var isLoadingPoster by remember(anime.posterUrl) { mutableStateOf(!anime.posterUrl.isNullOrBlank()) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var pendingLegacyBytes by remember { mutableStateOf<ByteArray?>(null) }

    val legacySaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bytes = pendingLegacyBytes
        pendingLegacyBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                            ?: error("Could not write image file.")
                    }
                }
                Toast.makeText(
                    context,
                    if (res.isSuccess) "Saved image" else "Failed to save image",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LaunchedEffect(anime.posterUrl) {
        if (anime.posterUrl.isNullOrBlank()) {
            isLoadingPoster = false
            posterBitmap = null
        } else {
            isLoadingPoster = true
            posterBitmap = ShareCardExporter.loadPosterBitmap(okHttpClient, anime.posterUrl)
            isLoadingPoster = false
        }
    }

    LaunchedEffect(anime, template, format, recommendationText, posterBitmap, isLoadingPoster) {
        if (isLoadingPoster) return@LaunchedEffect
        val req = SingleShareCardRequest(
            anime = anime,
            template = template,
            format = format,
            recommendationText = recommendationText
        )
        previewBitmap = withContext(Dispatchers.Default) {
            ShareCardRenderer.renderSingle(context, req, posterBitmap)
        }
    }

    OtakuAdaptiveModal(
        title = "Share Anime",
        subtitle = anime.title,
        onDismiss = onDismiss,
        footer = {
            ShareExportFooter(
                enabled = previewBitmap != null && !isLoadingPoster && !isExporting,
                isExporting = isExporting,
                onSave = {
                    val bmp = previewBitmap ?: return@ShareExportFooter
                    if (isExporting) return@ShareExportFooter
                    isExporting = true
                    scope.launch {
                        try {
                            val bytes = ShareCardExporter.encodePng(bmp)
                            val fileName = ShareCardLogic.buildExportFileName(isShelf = false)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                val res = ShareCardExporter.saveToGalleryMediaStore(context, bytes, fileName)
                                Toast.makeText(
                                    context,
                                    if (res.isSuccess) "Saved to Gallery" else (res.exceptionOrNull()?.message ?: "Save failed"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                pendingLegacyBytes = bytes
                                legacySaveLauncher.launch(fileName)
                            }
                        } finally {
                            isExporting = false
                        }
                    }
                },
                onShare = {
                    val bmp = previewBitmap ?: return@ShareExportFooter
                    if (isExporting) return@ShareExportFooter
                    isExporting = true
                    scope.launch {
                        try {
                            val bytes = ShareCardExporter.encodePng(bmp)
                            val fileName = ShareCardLogic.buildExportFileName(isShelf = false)
                            val res = ShareCardExporter.shareViaSharesheet(context, bytes, fileName)
                            if (res.isFailure) {
                                Toast.makeText(context, "Could not open share sheet", Toast.LENGTH_SHORT).show()
                            }
                        } finally {
                            isExporting = false
                        }
                    }
                }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
        ) {
            ShareCardPreviewBox(
                bitmap = previewBitmap,
                format = format,
                isLoading = isLoadingPoster || previewBitmap == null
            )

            // Template selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
            ) {
                SingleAnimeTemplate.entries.forEach { t ->
                    OtakuFilterPill(
                        label = t.label,
                        selected = template == t,
                        onClick = { template = t }
                    )
                }
            }

            // Format selector (Story 9:16 / Post 4:5)
            OtakuSegmentedControl(
                options = ShareCardFormat.entries.map { "${it.label} (${it.aspectLabel})" },
                selectedIndex = ShareCardFormat.entries.indexOf(format),
                onSelect = { idx -> format = ShareCardFormat.entries[idx] },
                scrollableWhenTight = false
            )

            // Optional recommendation text + quick presets
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recommendation (optional)",
                        style = MaterialTheme.typography.labelMedium,
                        color = OtakuColors.TextSecondary
                    )
                    Text(
                        text = "${recommendationText.length}/${ShareCardLogic.MAX_RECOMMENDATION_LENGTH}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted
                    )
                }
                OtakuSearchField(
                    value = recommendationText,
                    onValueChange = { raw ->
                        recommendationText = raw.take(ShareCardLogic.MAX_RECOMMENDATION_LENGTH)
                    },
                    placeholder = "Write a short recommendation...",
                    leadingIcon = null
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShareCardLogic.RECOMMENDATION_PRESETS.forEach { preset ->
                        OtakuFilterPill(
                            label = preset,
                            selected = recommendationText == preset,
                            onClick = { recommendationText = preset }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Phase 2: My Anime Shelf multi-anime showcase sheet (Favorites, Watchlist, or Custom Collection).
 * Step 0 = Select up to 6 anime in order.
 * Step 1 = Live high-res preview, templates, Story/Post format, custom heading, Save & Share.
 */
@Composable
fun MyAnimeShelfSheet(
    favorites: List<ShareAnimeItem>,
    watchlist: List<ShareAnimeItem>,
    collections: List<CustomCollection>,
    okHttpClient: OkHttpClient,
    initialSource: ShelfSourceType = ShelfSourceType.FAVORITES,
    initialCollectionId: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) }
    var sourceType by remember { mutableStateOf(initialSource) }
    var activeCollectionId by remember {
        mutableStateOf(initialCollectionId ?: collections.firstOrNull()?.id)
    }
    var selectedItems by remember { mutableStateOf<List<ShareAnimeItem>>(emptyList()) }
    var template by remember { mutableStateOf(ShelfTemplate.MY_TOP_PICKS) }
    var format by remember { mutableStateOf(ShareCardFormat.STORY) }
    var headingText by remember { mutableStateOf(ShareCardLogic.DEFAULT_SHELF_HEADING) }

    val activeCollection = remember(collections, activeCollectionId) {
        collections.firstOrNull { it.id == activeCollectionId } ?: collections.firstOrNull()
    }
    val sourceItems = remember(sourceType, favorites, watchlist, activeCollection) {
        ShareCardLogic.deduplicate(
            when (sourceType) {
                ShelfSourceType.FAVORITES -> favorites
                ShelfSourceType.WATCHLIST -> watchlist
                ShelfSourceType.COLLECTION -> activeCollection?.items.orEmpty().map { colItem ->
                    ShareAnimeItem(
                        canonicalKey = colItem.animeKey,
                        anilistId = colItem.anilistId,
                        title = colItem.title,
                        posterUrl = colItem.thumbnailUrl
                    )
                }
            }
        )
    }
    val sourceLabel = when (sourceType) {
        ShelfSourceType.FAVORITES -> "Favorites"
        ShelfSourceType.WATCHLIST -> "Watchlist"
        ShelfSourceType.COLLECTION -> activeCollection?.name ?: "Collection"
    }

    var posterBitmaps by remember { mutableStateOf<Map<String, Bitmap?>>(emptyMap()) }
    var isLoadingPosters by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var pendingLegacyBytes by remember { mutableStateOf<ByteArray?>(null) }

    val legacySaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bytes = pendingLegacyBytes
        pendingLegacyBytes = null
        if (uri != null && bytes != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                            ?: error("Could not write image file.")
                    }
                }
                Toast.makeText(
                    context,
                    if (res.isSuccess) "Saved image" else "Failed to save image",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Load posters when entering preview step
    LaunchedEffect(step, selectedItems) {
        if (step != 1) return@LaunchedEffect
        isLoadingPosters = true
        val loaded = LinkedHashMap<String, Bitmap?>(selectedItems.size)
        selectedItems.forEach { item ->
            loaded[item.canonicalKey] = posterBitmaps[item.canonicalKey]
                ?: ShareCardExporter.loadPosterBitmap(okHttpClient, item.posterUrl)
        }
        posterBitmaps = loaded
        isLoadingPosters = false
    }

    LaunchedEffect(step, selectedItems, template, format, headingText, sourceLabel, posterBitmaps, isLoadingPosters) {
        if (step != 1 || isLoadingPosters || selectedItems.isEmpty()) return@LaunchedEffect
        val req = ShelfShareCardRequest(
            items = selectedItems,
            template = template,
            format = format,
            heading = headingText,
            sourceLabel = sourceLabel
        )
        previewBitmap = withContext(Dispatchers.Default) {
            ShareCardRenderer.renderShelf(context, req, posterBitmaps)
        }
    }

    OtakuAdaptiveModal(
        title = if (step == 0) "My Anime Shelf" else "Preview Shelf",
        subtitle = if (step == 0) {
            "Select up to ${ShareCardLogic.MAX_SHELF_ITEMS} anime (${selectedItems.size}/${ShareCardLogic.MAX_SHELF_ITEMS})"
        } else {
            sourceLabel
        },
        onDismiss = onDismiss,
        footer = {
            if (step == 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OtakuOutlinedButton(onClick = onDismiss, compact = true) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = { step = 1 },
                        enabled = selectedItems.isNotEmpty(),
                        compact = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Preview (${selectedItems.size})", maxLines = 1, softWrap = false)
                    }
                }
            } else {
                ShareExportFooter(
                    enabled = previewBitmap != null && !isLoadingPosters && !isExporting,
                    isExporting = isExporting,
                    leadingAction = {
                        OtakuTextButton(
                            onClick = { step = 0 },
                            label = "Edit",
                            color = OtakuColors.TextSecondary
                        )
                    },
                    onSave = {
                        val bmp = previewBitmap ?: return@ShareExportFooter
                        if (isExporting) return@ShareExportFooter
                        isExporting = true
                        scope.launch {
                            try {
                                val bytes = ShareCardExporter.encodePng(bmp)
                                val fileName = ShareCardLogic.buildExportFileName(isShelf = true)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    val res = ShareCardExporter.saveToGalleryMediaStore(context, bytes, fileName)
                                    Toast.makeText(
                                        context,
                                        if (res.isSuccess) "Saved to Gallery" else (res.exceptionOrNull()?.message ?: "Save failed"),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    pendingLegacyBytes = bytes
                                    legacySaveLauncher.launch(fileName)
                                }
                            } finally {
                                isExporting = false
                            }
                        }
                    },
                    onShare = {
                        val bmp = previewBitmap ?: return@ShareExportFooter
                        if (isExporting) return@ShareExportFooter
                        isExporting = true
                        scope.launch {
                            try {
                                val bytes = ShareCardExporter.encodePng(bmp)
                                val fileName = ShareCardLogic.buildExportFileName(isShelf = true)
                                val res = ShareCardExporter.shareViaSharesheet(context, bytes, fileName)
                                if (res.isFailure) {
                                    Toast.makeText(context, "Could not open share sheet", Toast.LENGTH_SHORT).show()
                                }
                            } finally {
                                isExporting = false
                            }
                        }
                    }
                )
            }
        }
    ) {
        if (step == 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal),
                verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
            ) {
                OtakuSegmentedControl(
                    options = ShelfSourceType.entries.map { it.label },
                    selectedIndex = ShelfSourceType.entries.indexOf(sourceType),
                    onSelect = { idx ->
                        val next = ShelfSourceType.entries[idx]
                        if (next != sourceType) {
                            sourceType = next
                            selectedItems = emptyList()
                        }
                    },
                    scrollableWhenTight = false
                )

                if (sourceType == ShelfSourceType.COLLECTION && collections.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        collections.forEach { col ->
                            OtakuFilterPill(
                                label = col.name,
                                selected = activeCollection?.id == col.id,
                                onClick = {
                                    if (activeCollection?.id != col.id) {
                                        activeCollectionId = col.id
                                        selectedItems = emptyList()
                                    }
                                }
                            )
                        }
                    }
                }

                if (sourceItems.isEmpty()) {
                    OtakuEmptyState(
                        title = "No anime in $sourceLabel",
                        description = "Add anime to $sourceLabel first, or choose another source above.",
                        icon = OtakuIcons.LibraryShelf,
                        modifier = Modifier.padding(vertical = OtakuMetrics.Space12)
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 96.dp),
                        contentPadding = PaddingValues(vertical = OtakuMetrics.Space8),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                    ) {
                        items(sourceItems, key = { "sh:${it.canonicalKey}" }) { item ->
                            val orderIndex = selectedItems.indexOfFirst { it.canonicalKey == item.canonicalKey }
                            val isSelected = orderIndex >= 0
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val next = ShareCardLogic.toggleShelfSelection(selectedItems, item)
                                        if (next.size == selectedItems.size && !isSelected) {
                                            Toast.makeText(
                                                context,
                                                "Maximum ${ShareCardLogic.MAX_SHELF_ITEMS} anime per card",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        selectedItems = next
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(OtakuColors.SurfaceElevated)
                                        .then(
                                            if (isSelected) {
                                                Modifier.background(OtakuColors.SelectedControl.copy(alpha = 0.08f))
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    if (!item.posterUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = item.posterUrl,
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.35f))
                                        )
                                        Surface(
                                            color = OtakuColors.SelectedControl,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = "${orderIndex + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = OtakuColors.SelectedControlText
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) OtakuColors.TextPrimary else OtakuColors.TextSecondary,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
                verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
            ) {
                ShareCardPreviewBox(
                    bitmap = previewBitmap,
                    format = format,
                    isLoading = isLoadingPosters || previewBitmap == null
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                ) {
                    ShelfTemplate.entries.forEach { t ->
                        OtakuFilterPill(
                            label = t.label,
                            selected = template == t,
                            onClick = { template = t }
                        )
                    }
                }

                OtakuSegmentedControl(
                    options = ShareCardFormat.entries.map { "${it.label} (${it.aspectLabel})" },
                    selectedIndex = ShareCardFormat.entries.indexOf(format),
                    onSelect = { idx -> format = ShareCardFormat.entries[idx] },
                    scrollableWhenTight = false
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Card Title",
                        style = MaterialTheme.typography.labelMedium,
                        color = OtakuColors.TextSecondary
                    )
                    OtakuSearchField(
                        value = headingText,
                        onValueChange = { headingText = it.take(ShareCardLogic.MAX_HEADING_LENGTH) },
                        placeholder = ShareCardLogic.DEFAULT_SHELF_HEADING,
                        leadingIcon = null
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShareCardLogic.SHELF_HEADING_PRESETS.forEach { preset ->
                            OtakuFilterPill(
                                label = preset,
                                selected = headingText == preset,
                                onClick = { headingText = preset }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareCardPreviewBox(
    bitmap: Bitmap?,
    format: ShareCardFormat,
    isLoading: Boolean
) {
    val ratio = format.widthPx.toFloat() / format.heightPx.toFloat()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 320.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = OtakuColors.Background,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.8.dp, OtakuColors.BorderStrong),
            modifier = Modifier
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(16.dp))
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                if (bitmap != null && !isLoading) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Share card preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CircularProgressIndicator(
                        color = OtakuColors.TextPrimary,
                        strokeWidth = 2.2.dp,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareExportFooter(
    enabled: Boolean,
    isExporting: Boolean,
    onSave: () -> Unit,
    onShare: () -> Unit,
    leadingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingAction != null) {
            leadingAction()
        }
        OtakuOutlinedButton(
            onClick = onSave,
            enabled = enabled,
            compact = true
        ) {
            Text("Save Image", maxLines = 1, softWrap = false)
        }
        OtakuPrimaryButton(
            onClick = onShare,
            enabled = enabled,
            loading = isExporting,
            compact = true,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = OtakuIcons.Share,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.size(6.dp))
            Text("Share", maxLines = 1, softWrap = false)
        }
    }
}
