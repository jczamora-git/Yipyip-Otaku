package com.jeiziproductions.yipyip.otaku.ui.components

import android.util.Log
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.jeiziproductions.yipyip.otaku.BuildConfig
import com.jeiziproductions.yipyip.otaku.core.home.Discovery2Logic
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMotion
import com.jeiziproductions.yipyip.otaku.ui.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * Shared compact dimensions for the three-row horizontal carousels
 * (Recently Aired, Top Rated, Genres, Calendar).
 */
object CompactThreeRowMetrics {
    val ThumbnailSize: Dp = 56.dp
    val ThumbnailCornerRadius: Dp = 8.dp
    val RowMinHeight: Dp = 60.dp
    val RowVerticalSpacing: Dp = 6.dp
    val RowContentGap: Dp = 10.dp
    val ColumnWidth: Dp = 248.dp
    val ColumnGap: Dp = 12.dp
}

/**
 * Reusable 3-row horizontally scrolling carousel inspired by editorial "Most Played" lists.
 * Groups [items] into vertical columns of up to [rowsPerColumn] entries inside a single LazyRow
 * so horizontal swipe moves across columns with zero nested vertical scrolling.
 */
@Composable
fun <T> ThreeRowHorizontalCarousel(
    items: List<T>,
    keyPrefix: String,
    itemKey: (T) -> Any,
    modifier: Modifier = Modifier,
    columnWidth: Dp = CompactThreeRowMetrics.ColumnWidth,
    rowsPerColumn: Int = 3,
    rowContent: @Composable (globalIndex: Int, item: T) -> Unit
) {
    val columns = remember(items, rowsPerColumn) {
        Discovery2Logic.groupIntoColumns(items, rowsPerColumn)
    }
    if (columns.isEmpty()) return

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = OtakuMetrics.ScreenHorizontal),
        horizontalArrangement = Arrangement.spacedBy(CompactThreeRowMetrics.ColumnGap)
    ) {
        itemsIndexed(
            items = columns,
            key = { colIndex, _ -> "${keyPrefix}_col_$colIndex" }
        ) { colIndex, columnItems ->
            Column(
                modifier = Modifier.width(columnWidth),
                verticalArrangement = Arrangement.spacedBy(CompactThreeRowMetrics.RowVerticalSpacing)
            ) {
                columnItems.forEachIndexed { rowIndex, entry ->
                    val globalIndex = colIndex * rowsPerColumn + rowIndex
                    Box(modifier = Modifier.fillMaxWidth()) {
                        rowContent(globalIndex, entry)
                    }
                }
            }
        }
    }
}

/**
 * Compact monochrome row item with a 1:1 square thumbnail used inside [ThreeRowHorizontalCarousel]
 * for Recently Aired, Top Rated (with rank numbers), Genres, and Calendar.
 */
@Composable
fun CompactAnimeListRow(
    title: String,
    subtitle: String,
    posterUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rank: Int? = null
) {
    val context = LocalContext.current
    val imageModel = remember(posterUrl) {
        posterUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(OtakuMotion.FastMs)
                .build()
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CompactThreeRowMetrics.RowMinHeight)
            .clip(RoundedCornerShape(CompactThreeRowMetrics.ThumbnailCornerRadius))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CompactThreeRowMetrics.RowContentGap)
    ) {
        if (rank != null) {
            Text(
                text = rank.toString().padStart(2, '0'),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.SemiBold,
                color = if (rank <= 3) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                modifier = Modifier.width(22.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(CompactThreeRowMetrics.ThumbnailSize)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(CompactThreeRowMetrics.ThumbnailCornerRadius))
                .background(OtakuColors.SurfaceElevated)
        ) {
            if (imageModel != null) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = OtakuColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Wide cinematic featured card used for For You editorial highlight and This Season banner.
 * Safely falls back from banner artwork to cover imagery without stretching portrait posters.
 */
@Composable
fun CinematicFeaturedCard(
    title: String,
    subtitle: String,
    imageUrl: String?,
    eyebrow: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageModel = remember(imageUrl) {
        imageUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(OtakuMotion.FastMs)
                .build()
        }
    }
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadiusLarge),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(OtakuMetrics.CardRadiusLarge))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (imageModel != null) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.42f to Color.Black.copy(alpha = 0.28f),
                            1.0f to Color.Black.copy(alpha = 0.88f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!eyebrow.isNullOrBlank()) {
                    Text(
                        text = eyebrow.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Ranked vertical poster card for Trending Now with subtle oversized monochrome rank numeral.
 */
@Composable
fun RankedPosterCard(
    rank: Int,
    title: String,
    posterUrl: String?,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(132.dp)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OtakuPosterCard(
                title = "",
                posterUrl = posterUrl,
                variant = OtakuPosterVariant.STANDARD,
                onClick = onClick,
                modifier = Modifier.fillMaxWidth()
            )
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
            ) {
                Text(
                    text = rank.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontSize = 12.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = OtakuColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = OtakuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Reusable auto-rotating featured carousel (HorizontalPager) for For You and This Season.
 * - Shows exactly ONE full-width featured card at a time (no peeking neighboring cards).
 * - Advances every [intervalMs] with a smooth [transitionDurationMs] slide animation.
 * - Supports manual left/right swiping; manual interaction cancels in-flight timers and resets countdown.
 * - Pauses automatically when backgrounded, inactive destination, offscreen, dragging, single-item,
 *   or when reduced motion is enabled.
 */
@Composable
fun <T> AutoRotatingFeaturedCarousel(
    items: List<T>,
    modifier: Modifier = Modifier,
    intervalMs: Long = Discovery2Logic.FEATURED_CAROUSEL_INTERVAL_MS,
    transitionDurationMs: Int = Discovery2Logic.FEATURED_CAROUSEL_TRANSITION_MS,
    isVisible: Boolean = true,
    isActiveDestination: Boolean = true,
    debugLabel: String = "Featured",
    itemKey: ((index: Int) -> Any)? = null,
    onActiveIndexChanged: (Int) -> Unit = {},
    pageContent: @Composable (item: T) -> Unit
) {
    if (items.isEmpty()) return
    val reducedMotion = rememberReducedMotionEnabled()
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { items.size })
    val isUserDragging by pagerState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(pagerState.currentPage, items.size) {
        val clamped = pagerState.currentPage.coerceIn(0, items.lastIndex)
        onActiveIndexChanged(clamped)
    }

    // Keyed on manual drag state (NOT pagerState.isScrollInProgress!) so programmatic
    // animateScrollToPage transitions are never cancelled mid-flight by their own scroll state.
    LaunchedEffect(
        isUserDragging,
        isResumed,
        isActiveDestination,
        isVisible,
        items.size,
        reducedMotion,
        intervalMs,
        transitionDurationMs
    ) {
        val shouldRun = items.size > 1 &&
            isResumed &&
            isActiveDestination &&
            isVisible &&
            !isUserDragging &&
            !reducedMotion
        if (BuildConfig.DEBUG) {
            Log.d(
                "OtakuCarousel",
                "[$debugLabel] shouldRun=$shouldRun count=${items.size} page=${pagerState.currentPage} " +
                    "active=$isActiveDestination visible=$isVisible resumed=$isResumed " +
                    "dragging=$isUserDragging reducedMotion=$reducedMotion intervalMs=$intervalMs"
            )
        }
        if (!shouldRun) return@LaunchedEffect

        while (currentCoroutineContext().isActive) {
            delay(intervalMs)
            if (isUserDragging) break
            val current = pagerState.currentPage
            val next = Discovery2Logic.nextCarouselIndex(current, items.size)
            if (BuildConfig.DEBUG) {
                Log.d("OtakuCarousel", "[$debugLabel] advancing $current -> $next")
            }
            pagerState.animateScrollToPage(
                page = next,
                animationSpec = tween(
                    durationMillis = transitionDurationMs,
                    easing = OtakuMotion.EmphasizedDecelerate
                )
            )
            if (BuildConfig.DEBUG) {
                Log.d("OtakuCarousel", "[$debugLabel] landed on page=${pagerState.currentPage}")
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            key = itemKey,
            beyondViewportPageCount = 0,
            contentPadding = PaddingValues(0.dp),
            pageSpacing = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val item = items.getOrNull(page) ?: return@HorizontalPager
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal)
            ) {
                pageContent(item)
            }
        }
        if (items.size > 1) {
            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { idx ->
                    val active = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .width(if (active) 16.dp else 5.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) Color.White.copy(alpha = 0.90f) else Color.White.copy(alpha = 0.28f)
                            )
                    )
                }
            }
        }
    }
}

/**
 * Compact cinematic landscape (16:9) resume card for Continue Watching.
 * Responsive width 190–215dp (~107–121dp height) so ~1.8–2.2 cards are visible on typical phones.
 * Artwork priority: wide banner -> episode thumbnail -> safely cropped poster. Never stretches portraits.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactResumeCard(
    title: String,
    episodeLabel: String,
    posterUrl: String?,
    progressFraction: Float,
    onClick: () -> Unit,
    onResume: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    bannerUrl: String? = null,
    episodeThumbnailUrl: String? = null
) {
    val context = LocalContext.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val cardWidth = remember(screenWidthDp) {
        (screenWidthDp * 0.50f).dp.coerceIn(190.dp, 215.dp)
    }
    val resolvedUrl = bannerUrl?.takeIf { it.isNotBlank() }
        ?: episodeThumbnailUrl?.takeIf { it.isNotBlank() }
        ?: posterUrl?.takeIf { it.isNotBlank() }
    val imageModel = remember(resolvedUrl) {
        resolvedUrl?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(OtakuMotion.FastMs)
                .build()
        }
    }
    val clampedProgress = progressFraction.coerceIn(0f, 1f)
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
            .width(cardWidth)
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp))
            .semantics {
                onLongClick(label = "Remove from Continue Watching") {
                    onLongClick()
                    true
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (imageModel != null) {
                AsyncImage(
                    model = imageModel,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.32f to Color.Black.copy(alpha = 0.22f),
                            1.0f to Color.Black.copy(alpha = 0.90f)
                        )
                    )
            )
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = CircleShape,
                border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.24f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onResume)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = OtakuIcons.Play,
                        contentDescription = "Resume $title",
                        tint = OtakuColors.TextPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = 7.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )
                Text(
                    text = episodeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (clampedProgress > 0f) {
                    Box(
                        modifier = Modifier
                            .padding(top = 3.dp)
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(clampedProgress)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }
                }
            }
        }
    }
}
