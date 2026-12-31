package com.jeiziproductions.yipyip.otaku.ui.screens

import android.content.res.Configuration
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionId
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionOrdering
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIconButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

/**
 * Distinct monochrome icon mapping for every Home section.
 */
private fun HomeSectionId.icon(): ImageVector = when (this) {
    HomeSectionId.PINNED -> OtakuIcons.Pin
    HomeSectionId.CONTINUE_WATCHING -> OtakuIcons.History
    HomeSectionId.RECENTLY_AIRED -> OtakuIcons.Calendar
    HomeSectionId.FOR_YOU -> OtakuIcons.Sparkle
    HomeSectionId.BECAUSE_YOU_WATCHED -> OtakuIcons.Clapperboard
    HomeSectionId.TRENDING -> OtakuIcons.Flame
    HomeSectionId.SEASONAL -> OtakuIcons.Calendar
    HomeSectionId.TOP_RATED -> OtakuIcons.Star
    HomeSectionId.GENRES -> OtakuIcons.Compass
    HomeSectionId.CALENDAR -> OtakuIcons.Calendar
    else -> OtakuIcons.Compass
}

/**
 * Mochy-inspired Edit Home sheet using a bottom-anchored Dialog in portrait
 * (and centered Dialog in landscape) so dragging handles or swiping rows left
 * never conflicts with a parent ModalBottomSheet drag gesture.
 *
 * Uses exact start-index + total-finger-delta math inside a keyed LazyColumn with
 * `animateItem()` so:
 * - The dragged card tracks the user's finger accurately without drift or jumping.
 * - Surrounding cards smoothly animate into their swapped positions with no blank gaps.
 * - Drag offset is clamped within the active list bounds (never overlaps header/footer).
 * - Scrolling is locked only while a drag is active and resets cleanly on release/cancel.
 */
@Composable
fun EditHomeSheet(
    currentOrder: List<HomeSectionId>,
    currentHidden: Set<HomeSectionId>,
    onSave: (order: List<HomeSectionId>, hidden: Set<HomeSectionId>) -> Unit,
    onDismiss: () -> Unit
) {
    var draftOrder by remember(currentOrder) { mutableStateOf(currentOrder) }
    var draftHidden by remember(currentHidden) { mutableStateOf(currentHidden) }
    var draggingId by remember { mutableStateOf<HomeSectionId?>(null) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var totalDragY by remember { mutableFloatStateOf(0f) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val activeSections = remember(draftOrder, draftHidden) {
        draftOrder.filterNot { it == HomeSectionId.PINNED || it in draftHidden }
    }
    val hiddenSections = remember(draftOrder, draftHidden) {
        draftOrder.filter { it != HomeSectionId.PINNED && it in draftHidden }
    }
    val canHideMore = activeSections.size > 1

    val latestDraftOrder by rememberUpdatedState(draftOrder)
    val latestDraftHidden by rememberUpdatedState(draftHidden)

    val rowHeightDp = 76.dp
    val rowSpacingDp = 10.dp
    val density = LocalDensity.current
    val stepPx = with(density) { (rowHeightDp + rowSpacingDp).toPx() }
    val swipeHideThresholdPx = with(density) { 88.dp.toPx() }

    val listState = rememberLazyListState()

    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
    val screenHeightDp = config.screenHeightDp.dp

    fun resetDragState() {
        draggingId = null
        dragStartIndex = -1
        totalDragY = 0f
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OtakuColors.Scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = if (isLandscape) Alignment.Center else Alignment.BottomCenter
        ) {
            Surface(
                color = OtakuColors.Surface,
                contentColor = OtakuColors.TextPrimary,
                shape = if (isLandscape) {
                    RoundedCornerShape(OtakuMetrics.DialogRadius)
                } else {
                    RoundedCornerShape(
                        topStart = OtakuMetrics.SheetRadius,
                        topEnd = OtakuMetrics.SheetRadius
                    )
                },
                border = BorderStroke(0.8.dp, OtakuColors.BorderStrong),
                modifier = Modifier
                    .then(
                        if (isLandscape) {
                            Modifier
                                .fillMaxWidth(0.76f)
                                .widthIn(max = 560.dp)
                                .padding(vertical = OtakuMetrics.Space12)
                        } else {
                            Modifier.fillMaxWidth()
                        }
                    )
                    .heightIn(max = screenHeightDp * 0.88f)
                    .imePadding()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {} // Consume taps inside sheet so scrim doesn't dismiss
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    // Subtle monochrome sheet handle (portrait only)
                    if (!isLandscape) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 4.dp)
                                    .clip(CircleShape)
                                    .background(OtakuColors.BorderStrong)
                            )
                        }
                    }

                    // Fixed Header: Title / Subtitle + Reset button upper-right
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = OtakuMetrics.ScreenHorizontal,
                                end = OtakuMetrics.ScreenHorizontal,
                                top = if (isLandscape) 16.dp else 6.dp,
                                bottom = 12.dp
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Edit Home",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = OtakuColors.TextPrimary
                            )
                            Text(
                                text = "Drag to reorder, swipe left to remove.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OtakuColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OtakuCompactButton(
                            label = "Reset",
                            leadingIcon = OtakuIcons.Refresh,
                            enabled = !HomeSectionOrdering.isDefaultLayout(draftOrder, draftHidden),
                            onClick = { showResetConfirm = true }
                        )
                    }

                    // Fixed-priority Pinned notice (always first when populated)
                    Surface(
                        color = OtakuColors.SurfaceElevated,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.7.dp, OtakuColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = OtakuIcons.PinFilled,
                                contentDescription = null,
                                tint = OtakuColors.TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Pinned",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = OtakuColors.TextPrimary
                            )
                            Text(
                                text = "Always first when populated",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Scrollable keyed LazyColumn for smooth placement & rock-solid drag tracking
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = draggingId == null,
                        contentPadding = PaddingValues(
                            horizontal = OtakuMetrics.ScreenHorizontal,
                            vertical = 6.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(rowSpacingDp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                    ) {
                        items(
                            items = activeSections,
                            key = { it.stableId }
                        ) { section ->
                            val isDragging = draggingId == section
                            val currentIdx = activeSections.indexOf(section)
                            val elevation by animateDpAsState(
                                targetValue = if (isDragging) 8.dp else 0.dp,
                                animationSpec = tween(durationMillis = 120),
                                label = "home_row_elevation"
                            )
                            val scale by animateFloatAsState(
                                targetValue = if (isDragging) 1.018f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "home_row_scale"
                            )

                            // Compute exact finger-tracking offset relative to current swapped slot.
                            val rawTranslationY = if (isDragging && dragStartIndex >= 0 && currentIdx >= 0) {
                                totalDragY - (currentIdx - dragStartIndex) * stepPx
                            } else {
                                0f
                            }
                            val clampedTranslationY = rawTranslationY.coerceIn(-stepPx * 0.75f, stepPx * 0.75f)

                            var swipeOffsetPx by remember(section) { mutableFloatStateOf(0f) }
                            val animatedSwipePx by animateFloatAsState(
                                targetValue = swipeOffsetPx,
                                animationSpec = tween(durationMillis = if (swipeOffsetPx == 0f) 180 else 0),
                                label = "home_row_swipe"
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(rowHeightDp)
                                    .then(
                                        if (isDragging) Modifier else Modifier.animateItem(
                                            fadeInSpec = null,
                                            fadeOutSpec = null,
                                            placementSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )
                                    )
                                    .zIndex(if (isDragging) 2f else 0f)
                                    .graphicsLayer {
                                        translationY = if (isDragging) clampedTranslationY else 0f
                                        scaleX = scale
                                        scaleY = scale
                                    }
                            ) {
                                // Subtle monochrome backdrop revealed only while swiping left
                                if (animatedSwipePx < -4f && canHideMore && !isDragging) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(OtakuColors.SurfaceHighlight),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(end = 20.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = OtakuIcons.EyeOff,
                                                contentDescription = null,
                                                tint = OtakuColors.TextPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Hide",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = OtakuColors.TextPrimary
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    color = if (isDragging) OtakuColors.SurfaceHighlight else OtakuColors.SurfaceElevated,
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(
                                        width = if (isDragging) 1.1.dp else 0.7.dp,
                                        color = if (isDragging) OtakuColors.SelectedControl else OtakuColors.Border
                                    ),
                                    shadowElevation = elevation,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            translationX = if (isDragging) 0f else animatedSwipePx
                                        }
                                        .pointerInput(section, canHideMore, isDragging) {
                                            if (!canHideMore || isDragging) {
                                                swipeOffsetPx = 0f
                                                return@pointerInput
                                            }
                                            detectHorizontalDragGestures(
                                                onDragEnd = {
                                                    if (swipeOffsetPx <= -swipeHideThresholdPx) {
                                                        draftHidden = HomeSectionOrdering.hideSection(
                                                            latestDraftHidden,
                                                            section,
                                                            latestDraftOrder
                                                        )
                                                    }
                                                    swipeOffsetPx = 0f
                                                },
                                                onDragCancel = {
                                                    swipeOffsetPx = 0f
                                                },
                                                onHorizontalDrag = { change, dragAmount ->
                                                    val next = (swipeOffsetPx + dragAmount).coerceIn(-stepPx * 1.3f, 0f)
                                                    if (next < 0f || swipeOffsetPx < 0f) {
                                                        change.consume()
                                                        swipeOffsetPx = next
                                                    }
                                                }
                                            )
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 14.dp, end = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // Leading rounded monochrome icon container
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(OtakuColors.SurfaceHighlight),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = section.icon(),
                                                contentDescription = null,
                                                tint = OtakuColors.TextPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        // Title & muted description
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = section.title,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = OtakuColors.TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = section.subtitle,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 12.sp
                                                ),
                                                color = OtakuColors.TextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        // Hide / remove icon control
                                        OtakuIconButton(
                                            onClick = {
                                                draftHidden = HomeSectionOrdering.hideSection(
                                                    draftHidden,
                                                    section,
                                                    draftOrder
                                                )
                                            },
                                            icon = OtakuIcons.EyeOff,
                                            contentDescription = "Hide ${section.title}",
                                            enabled = canHideMore && draggingId == null,
                                            tint = if (canHideMore) OtakuColors.TextSecondary else OtakuColors.TextMuted,
                                            containerColor = Color.Transparent,
                                            visualSize = 34.dp,
                                            touchTargetSize = 44.dp,
                                            iconSize = 18.dp
                                        )

                                        // Dedicated three-horizontal-line drag handle
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .semantics {
                                                    contentDescription = "Drag to reorder ${section.title}"
                                                }
                                                .pointerInput(section) {
                                                    detectDragGestures(
                                                        onDragStart = {
                                                            val activeNow = latestDraftOrder.filterNot { it == HomeSectionId.PINNED || it in latestDraftHidden }
                                                            dragStartIndex = activeNow.indexOf(section)
                                                            totalDragY = 0f
                                                            swipeOffsetPx = 0f
                                                            draggingId = section
                                                        },
                                                        onDragCancel = {
                                                            resetDragState()
                                                        },
                                                        onDragEnd = {
                                                            resetDragState()
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            if (dragStartIndex < 0) return@detectDragGestures
                                                            val activeNow = latestDraftOrder.filterNot { it == HomeSectionId.PINNED || it in latestDraftHidden }
                                                            val currentActiveIdx = activeNow.indexOf(section)
                                                            if (currentActiveIdx < 0) return@detectDragGestures

                                                            // Clamp totalDragY to valid range [first..last] so card cannot leave list bounds
                                                            val minTotalY = -dragStartIndex * stepPx
                                                            val maxTotalY = (activeNow.lastIndex - dragStartIndex) * stepPx
                                                            totalDragY = (totalDragY + dragAmount.y).coerceIn(minTotalY, maxTotalY)

                                                            val desiredActiveIdx = (dragStartIndex + Math.round(totalDragY / stepPx))
                                                                .coerceIn(0, activeNow.lastIndex)

                                                            if (desiredActiveIdx != currentActiveIdx) {
                                                                val swapTarget = activeNow[desiredActiveIdx]
                                                                val fromFull = latestDraftOrder.indexOf(section)
                                                                val toFull = latestDraftOrder.indexOf(swapTarget)
                                                                if (fromFull >= 0 && toFull >= 0) {
                                                                    draftOrder = HomeSectionOrdering.moveItem(
                                                                        latestDraftOrder,
                                                                        fromFull,
                                                                        toFull
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    )
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = OtakuIcons.ReorderList,
                                                contentDescription = null,
                                                tint = if (isDragging) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Hidden Sections group (restore anytime without losing order)
                        if (hiddenSections.isNotEmpty()) {
                            item(key = "hidden_sections_header") {
                                Text(
                                    text = "HIDDEN SECTIONS (${hiddenSections.size})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        letterSpacing = 0.8.sp
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextMuted,
                                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 2.dp)
                                )
                            }
                            items(
                                items = hiddenSections,
                                key = { "hidden:${it.stableId}" }
                            ) { section ->
                                Surface(
                                    color = OtakuColors.Background,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(0.7.dp, OtakuColors.Border.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(OtakuColors.Surface),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = section.icon(),
                                                contentDescription = null,
                                                tint = OtakuColors.TextMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                text = section.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = OtakuColors.TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Hidden from Home",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OtakuColors.TextMuted,
                                                maxLines = 1
                                            )
                                        }
                                        OtakuCompactButton(
                                            label = "Show",
                                            leadingIcon = OtakuIcons.Eye,
                                            onClick = {
                                                draftHidden = HomeSectionOrdering.showSection(draftHidden, section)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "edit_home_bottom_spacer") {
                            Spacer(Modifier.height(4.dp))
                        }
                    }

                    // Fixed Footer: Cancel + Save
                    HorizontalDivider(color = OtakuColors.Border, thickness = 0.6.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = OtakuMetrics.ScreenHorizontal,
                                vertical = OtakuMetrics.Space12
                            ),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OtakuOutlinedButton(
                            onClick = onDismiss,
                            compact = true,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                        ) {
                            Text("Cancel", maxLines = 1, softWrap = false)
                        }
                        OtakuPrimaryButton(
                            onClick = { onSave(draftOrder, draftHidden) },
                            compact = true,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        OtakuAdaptiveModal(
            title = "Reset Home Layout?",
            subtitle = "Restore default section order and visibility",
            onDismiss = { showResetConfirm = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = OtakuMetrics.ScreenHorizontal,
                            vertical = OtakuMetrics.Space12
                        ),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OtakuOutlinedButton(
                        onClick = { showResetConfirm = false },
                        compact = true
                    ) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = {
                            resetDragState()
                            draftOrder = HomeSectionId.DEFAULT_ORDER
                            draftHidden = emptySet()
                            showResetConfirm = false
                        },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Text(
                text = "This restores all homepage sections to their original order and makes any hidden sections visible again. Your watch history, library, playback progress, recommendations, and other preferences will not be changed.",
                style = MaterialTheme.typography.bodySmall,
                color = OtakuColors.TextSecondary,
                modifier = Modifier.padding(
                    horizontal = OtakuMetrics.ScreenHorizontal,
                    vertical = OtakuMetrics.Space8
                )
            )
        }
    }
}
