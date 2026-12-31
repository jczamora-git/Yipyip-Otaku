package com.jeiziproductions.yipyip.otaku.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMotion
import com.jeiziproductions.yipyip.otaku.ui.theme.rememberReducedMotionEnabled

/**
 * Mochy-inspired compact anchored floating dropdown menu for short sort/filter/selection lists.
 */
@Composable
fun <T> OtakuCompactDropdown(
    selectedLabel: String,
    options: List<T>,
    selectedOption: T,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    maxMenuHeight: Dp? = null,
    showScrollIndicators: Boolean = false
) {
    var expanded by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val effectiveMaxHeight = remember(maxMenuHeight, screenHeightDp) {
        maxMenuHeight?.let { cap ->
            minOf(cap, (screenHeightDp * 0.35f).dp).coerceAtLeast(96.dp)
        }
    }
    LaunchedEffect(expanded) {
        if (expanded && effectiveMaxHeight != null) {
            val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
            val itemPx = with(density) { 48.dp.toPx() }
            val targetPx = if (selectedIndex <= 0) {
                0
            } else {
                ((selectedIndex - 1) * itemPx).toInt().coerceAtLeast(0)
            }
            scrollState.scrollTo(targetPx)
        }
    }
    val canScrollUp by remember { derivedStateOf { scrollState.canScrollBackward } }
    val canScrollDown by remember { derivedStateOf { scrollState.canScrollForward } }
    val positionProvider = remember(density) {
        val gapPx = with(density) { 6.dp.roundToPx() }
        val edgeMarginPx = with(density) { 12.dp.roundToPx() }
        val bottomInsetPx = with(density) { 24.dp.roundToPx() }
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val maxX = (windowSize.width - popupContentSize.width - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                val x = anchorBounds.left.coerceIn(edgeMarginPx, maxX)
                val belowY = anchorBounds.bottom + gapPx
                val availableBelow = windowSize.height - belowY - bottomInsetPx
                val fitsBelow = popupContentSize.height <= availableBelow
                val y = if (fitsBelow) {
                    belowY
                } else {
                    val aboveY = anchorBounds.top - gapPx - popupContentSize.height
                    val maxY = (windowSize.height - popupContentSize.height - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                    if (aboveY >= edgeMarginPx) aboveY else belowY.coerceIn(edgeMarginPx, maxY)
                }
                return IntOffset(x, y)
            }
        }
    }
    val reducedMotion = rememberReducedMotionEnabled()
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            tween(durationMillis = OtakuMotion.FastMs, easing = OtakuMotion.StandardEasing)
        },
        label = "dropdown_chevron"
    )

    Box(modifier = modifier) {
        Surface(
            color = OtakuColors.SurfaceElevated,
            shape = CircleShape,
            border = BorderStroke(0.6.dp, OtakuColors.Border),
            modifier = Modifier
                .clip(CircleShape)
                .clickable { expanded = true }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.5.sp),
                    fontWeight = FontWeight.Medium,
                    color = OtakuColors.TextPrimary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = OtakuIcons.ChevronDown,
                    contentDescription = "Expand options",
                    tint = OtakuColors.TextSecondary,
                    modifier = Modifier
                        .size(14.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }
        }

        if (expanded && effectiveMaxHeight != null && showScrollIndicators) {
            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = { expanded = false },
                properties = PopupProperties(
                    focusable = true,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true
                )
            ) {
                Surface(
                    color = OtakuColors.SurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.7.dp, OtakuColors.Border),
                    shadowElevation = 6.dp,
                    modifier = Modifier.widthIn(min = 148.dp, max = 188.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (canScrollUp) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = OtakuIcons.ChevronUp,
                                    contentDescription = "More options above",
                                    tint = OtakuColors.TextMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = effectiveMaxHeight)
                                .verticalScroll(scrollState)
                        ) {
                            options.forEach { option ->
                                val isSelected = option == selectedOption
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            expanded = false
                                            onSelect(option)
                                        }
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = optionLabel(option),
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) OtakuColors.TextPrimary else OtakuColors.TextSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = OtakuIcons.Check,
                                            contentDescription = "Selected",
                                            tint = OtakuColors.TextPrimary,
                                            modifier = Modifier
                                                .padding(start = 8.dp)
                                                .size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (canScrollDown) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = OtakuIcons.ChevronDown,
                                    contentDescription = "More options below",
                                    tint = OtakuColors.TextMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                scrollState = scrollState,
                containerColor = OtakuColors.SurfaceElevated,
                shape = RoundedCornerShape(14.dp),
                modifier = if (effectiveMaxHeight != null) {
                    Modifier.heightIn(max = effectiveMaxHeight)
                } else {
                    Modifier
                }
            ) {
                options.forEach { option ->
                    val isSelected = option == selectedOption
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = optionLabel(option),
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) OtakuColors.TextPrimary else OtakuColors.TextSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = OtakuIcons.Check,
                                        contentDescription = "Selected",
                                        tint = OtakuColors.TextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        onClick = {
                            expanded = false
                            onSelect(option)
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                }
            }
        }
    }
}

/**
 * Mochy-inspired monochrome pill-shaped primary Play / Resume button (icon + label).
 * Never used inside the fullscreen video player center controls.
 */
@Composable
fun OtakuPrimaryPlayButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: androidx.compose.ui.graphics.vector.ImageVector = OtakuIcons.Play
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = OtakuColors.SelectedControl,
            contentColor = OtakuColors.SelectedControlText,
            disabledContainerColor = OtakuColors.SurfaceHighlight,
            disabledContentColor = OtakuColors.TextMuted
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        modifier = modifier.height(OtakuMetrics.PrimaryButtonHeight)
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = OtakuColors.SelectedControlText,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(OtakuMetrics.IconInline)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
