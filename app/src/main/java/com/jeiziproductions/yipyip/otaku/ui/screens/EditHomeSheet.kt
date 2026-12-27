package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionId
import com.jeiziproductions.yipyip.otaku.core.home.HomeSectionOrdering
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIconButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

/**
 * Edit Home bottom sheet with real drag-and-drop section sorting.
 * Header, search bar, and setup banner remain fixed; sections cannot be removed.
 */
@Composable
fun EditHomeSheet(
    currentOrder: List<HomeSectionId>,
    onSave: (List<HomeSectionId>) -> Unit,
    onDismiss: () -> Unit
) {
    var draftOrder by remember(currentOrder) { mutableStateOf(currentOrder) }
    var draggingId by remember { mutableStateOf<HomeSectionId?>(null) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    val itemHeightDp = 62.dp
    val spacingDp = 8.dp
    val stepPx = with(LocalDensity.current) { (itemHeightDp + spacingDp).toPx() }

    OtakuAdaptiveModal(
        title = "Edit Home",
        subtitle = "Drag handles to reorder discovery sections",
        onDismiss = onDismiss,
        footer = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = OtakuMetrics.ScreenHorizontal,
                        vertical = OtakuMetrics.Space12
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OtakuOutlinedButton(
                        onClick = onDismiss,
                        compact = true
                    ) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = { onSave(draftOrder) },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save", maxLines = 1, softWrap = false)
                    }
                }
                if (!HomeSectionOrdering.isDefault(draftOrder)) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        OtakuTextButton(
                            onClick = { draftOrder = HomeSectionId.DEFAULT_ORDER },
                            label = "Reset to Default",
                            color = OtakuColors.TextSecondary
                        )
                    }
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = OtakuMetrics.ScreenHorizontal,
                    vertical = OtakuMetrics.Space8
                ),
            verticalArrangement = Arrangement.spacedBy(spacingDp)
        ) {
            draftOrder.forEachIndexed { index, section ->
                val isDragging = draggingId == section
                val elevation by animateDpAsState(
                    targetValue = if (isDragging) 6.dp else 0.dp,
                    label = "edit_home_elevation"
                )
                Surface(
                    color = if (isDragging) OtakuColors.SurfaceHighlight else OtakuColors.SurfaceElevated,
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(
                        width = if (isDragging) 1.dp else 0.7.dp,
                        color = if (isDragging) OtakuColors.SelectedControl else OtakuColors.Border
                    ),
                    shadowElevation = elevation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeightDp)
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetPx else 0f
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Drag handle
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .pointerInput(section) {
                                    detectDragGestures(
                                        onDragStart = {
                                            draggingId = section
                                            dragOffsetPx = 0f
                                        },
                                        onDragCancel = {
                                            draggingId = null
                                            dragOffsetPx = 0f
                                        },
                                        onDragEnd = {
                                            draggingId = null
                                            dragOffsetPx = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetPx += dragAmount.y
                                            val currentIndex = draftOrder.indexOf(section)
                                            if (currentIndex < 0) return@detectDragGestures
                                            if (dragOffsetPx > stepPx * 0.55f && currentIndex < draftOrder.lastIndex) {
                                                draftOrder = HomeSectionOrdering.moveItem(
                                                    draftOrder,
                                                    currentIndex,
                                                    currentIndex + 1
                                                )
                                                dragOffsetPx -= stepPx
                                            } else if (dragOffsetPx < -stepPx * 0.55f && currentIndex > 0) {
                                                draftOrder = HomeSectionOrdering.moveItem(
                                                    draftOrder,
                                                    currentIndex,
                                                    currentIndex - 1
                                                )
                                                dragOffsetPx += stepPx
                                            }
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = OtakuIcons.DragHandle,
                                contentDescription = "Drag to reorder ${section.title}",
                                tint = if (isDragging) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = OtakuColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = section.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Compact accessibility reorder buttons
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OtakuIconButton(
                                onClick = {
                                    if (index > 0) {
                                        draftOrder = HomeSectionOrdering.moveItem(draftOrder, index, index - 1)
                                    }
                                },
                                icon = OtakuIcons.ChevronUp,
                                contentDescription = "Move ${section.title} up",
                                enabled = index > 0,
                                visualSize = 30.dp,
                                touchTargetSize = 34.dp,
                                iconSize = 15.dp
                            )
                            OtakuIconButton(
                                onClick = {
                                    if (index < draftOrder.lastIndex) {
                                        draftOrder = HomeSectionOrdering.moveItem(draftOrder, index, index + 1)
                                    }
                                },
                                icon = OtakuIcons.ChevronDown,
                                contentDescription = "Move ${section.title} down",
                                enabled = index < draftOrder.lastIndex,
                                visualSize = 30.dp,
                                touchTargetSize = 34.dp,
                                iconSize = 15.dp
                            )
                        }
                    }
                }
            }
        }
    }
}
