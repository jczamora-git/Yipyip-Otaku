package com.jeiziproductions.yipyip.otaku.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.jeiziproductions.yipyip.otaku.R
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMotion
import com.jeiziproductions.yipyip.otaku.ui.theme.rememberReducedMotionEnabled

enum class OtakuTab(val label: String, val icon: ImageVector) {
    HOME("Home", OtakuIcons.Home),
    SEARCH("Search", OtakuIcons.Search),
    LIBRARY("Library", OtakuIcons.LibraryShelf),
    YIPYIP("Yipyip", OtakuIcons.Settings)
}

enum class OtakuPosterVariant {
    STANDARD,
    COMPACT,
    CONTINUE_WATCHING,
    CATALOG_GRID,
    SEARCH_RESULT
}

@Composable
fun OtakuBrandMark(
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, lineHeight = 34.sp),
    hideLogo: Boolean = false,
    onLogoBoundsInRoot: ((Rect) -> Unit)? = null
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_yipyip_otaku),
            contentDescription = "Yipyip Otaku logo",
            modifier = Modifier
                .size(28.dp)
                .alpha(if (hideLogo) 0f else 1f)
                .then(
                    if (onLogoBoundsInRoot != null) {
                        Modifier.onGloballyPositioned { coords ->
                            onLogoBoundsInRoot(coords.boundsInRoot())
                        }
                    } else {
                        Modifier
                    }
                )
        )
        Text(
            text = "Yipyip Otaku",
            style = titleStyle,
            color = OtakuColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Unified page header:
 * - Top-level: confident 32sp Bold title with compact vertical rhythm.
 * - Nested: leading back button + 20sp SemiBold title + optional subtitle + trailing action.
 */
@Composable
fun OtakuPageHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    backContentDescription: String = "Back",
    showSurfaceBackground: Boolean = onBack != null,
    applyStatusBarsPadding: Boolean = true,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val isNested = onBack != null
    val bgColor = if (showSurfaceBackground) OtakuColors.Surface else Color.Transparent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor)
            .then(if (applyStatusBarsPadding) Modifier.statusBarsPadding() else Modifier)
            .padding(
                start = if (isNested) OtakuMetrics.Space8 else OtakuMetrics.ScreenHorizontal,
                end = if (isNested) OtakuMetrics.Space12 else OtakuMetrics.ScreenHorizontal,
                top = if (isNested) 6.dp else OtakuMetrics.Space12,
                bottom = if (isNested) 6.dp else OtakuMetrics.Space4
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isNested) OtakuMetrics.Space4 else OtakuMetrics.Space12)
    ) {
        if (onBack != null) {
            OtakuIconButton(
                onClick = onBack,
                icon = OtakuIcons.Back,
                contentDescription = backContentDescription,
                containerColor = Color.Transparent,
                visualSize = 40.dp,
                iconSize = OtakuMetrics.IconMedium
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = if (isNested) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                color = OtakuColors.TextPrimary,
                maxLines = if (isNested) 1 else 2,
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
        if (trailing != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                content = trailing
            )
        }
    }
}

@Composable
fun OtakuPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = if (compact) 14.dp else 18.dp,
        vertical = if (compact) 6.dp else 10.dp
    ),
    content: @Composable RowScope.() -> Unit
) {
    val minHeight = if (compact) OtakuMetrics.CompactButtonHeight else OtakuMetrics.PrimaryButtonHeight
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(OtakuMetrics.ButtonRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = OtakuColors.PrimaryButton,
            contentColor = OtakuColors.PrimaryButtonText,
            disabledContainerColor = OtakuColors.DisabledContainer,
            disabledContentColor = OtakuColors.DisabledContent
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = contentPadding,
        modifier = modifier.heightIn(min = minHeight),
        content = {
            if (loading) {
                CircularProgressIndicator(
                    color = OtakuColors.DisabledContent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                content()
            }
        }
    )
}

@Composable
fun OtakuSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    compact: Boolean = false,
    containerColor: Color = OtakuColors.SurfaceElevated,
    contentColor: Color = OtakuColors.TextPrimary,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = if (compact) 14.dp else 16.dp,
        vertical = if (compact) 6.dp else 8.dp
    ),
    content: @Composable RowScope.() -> Unit
) {
    val minHeight = if (compact) OtakuMetrics.CompactButtonHeight else OtakuMetrics.ButtonHeight
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(OtakuMetrics.ButtonRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = OtakuColors.DisabledContainer,
            disabledContentColor = OtakuColors.DisabledContent
        ),
        border = BorderStroke(0.7.dp, if (enabled) OtakuColors.Border else OtakuColors.Border.copy(alpha = 0.5f)),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = contentPadding,
        modifier = modifier.heightIn(min = minHeight),
        content = {
            if (loading) {
                CircularProgressIndicator(
                    color = OtakuColors.DisabledContent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(15.dp)
                )
            } else {
                content()
            }
        }
    )
}

@Composable
fun OtakuOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    borderColor: Color = OtakuColors.BorderStrong,
    contentPadding: PaddingValues = PaddingValues(
        horizontal = if (compact) 14.dp else 16.dp,
        vertical = if (compact) 6.dp else 8.dp
    ),
    content: @Composable RowScope.() -> Unit
) {
    val minHeight = if (compact) OtakuMetrics.CompactButtonHeight else OtakuMetrics.ButtonHeight
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(OtakuMetrics.ButtonRadius),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = OtakuColors.Surface,
            contentColor = OtakuColors.TextPrimary,
            disabledContainerColor = OtakuColors.Surface,
            disabledContentColor = OtakuColors.DisabledContent
        ),
        border = BorderStroke(
            width = 0.8.dp,
            color = if (enabled) borderColor else OtakuColors.Border
        ),
        contentPadding = contentPadding,
        modifier = modifier.heightIn(min = minHeight),
        content = content
    )
}

/**
 * Compact contextual pill button (visual height ~36dp, accessible 48dp touch area when standalone).
 */
@Composable
fun OtakuCompactButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    borderColor: Color = if (primary) OtakuColors.PrimaryButton else OtakuColors.Border
) {
    val bg = when {
        !enabled -> OtakuColors.DisabledContainer
        primary -> OtakuColors.PrimaryButton
        else -> OtakuColors.SurfaceElevated
    }
    val fg = when {
        !enabled -> OtakuColors.DisabledContent
        primary -> OtakuColors.PrimaryButtonText
        else -> OtakuColors.TextPrimary
    }

    Box(
        modifier = modifier
            .heightIn(min = OtakuMetrics.MinTouchTarget)
            .clickable(
                enabled = enabled && !loading,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = bg,
            contentColor = fg,
            shape = CircleShape,
            border = if (primary && enabled) null else BorderStroke(0.8.dp, if (enabled) borderColor else OtakuColors.Border.copy(alpha = 0.5f)),
            modifier = Modifier
                .heightIn(min = OtakuMetrics.CompactButtonHeight)
                .clip(CircleShape)
                .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        color = fg,
                        strokeWidth = 1.8.dp,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = fg,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun OtakuIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = OtakuColors.TextPrimary,
    containerColor: Color = OtakuColors.SurfaceElevated,
    borderColor: Color? = null,
    visualSize: Dp = 40.dp,
    touchTargetSize: Dp = OtakuMetrics.MinTouchTarget,
    iconSize: Dp = OtakuMetrics.IconAction
) {
    Box(
        modifier = modifier
            .size(touchTargetSize)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = if (enabled) containerColor else containerColor.copy(alpha = 0.5f),
            shape = CircleShape,
            border = borderColor?.let { BorderStroke(0.7.dp, it) },
            modifier = Modifier
                .size(visualSize)
                .clip(CircleShape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) tint else OtakuColors.DisabledContent,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

@Composable
fun OtakuTextButton(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = OtakuColors.TextSecondary,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(OtakuMetrics.ButtonRadius),
        contentPadding = contentPadding,
        modifier = modifier.heightIn(min = 34.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) color else OtakuColors.DisabledContent,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Compact Mochy-inspired monochrome rounded toggle switch:
 * - ON: crisp light track (#F5F5F5) with dark thumb (#111111).
 * - OFF: subtle dark track with muted border and secondary gray thumb.
 * Wrapped in a 48dp accessible touch target.
 */
@Composable
fun OtakuSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null
) {
    val trackBg by animateColorAsState(
        targetValue = when {
            !enabled -> OtakuColors.DisabledContainer
            checked -> OtakuColors.SwitchTrackOn
            else -> OtakuColors.SwitchTrackOff
        },
        animationSpec = tween(150),
        label = "otaku_switch_track"
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            !enabled -> OtakuColors.DisabledContent
            checked -> OtakuColors.SwitchThumbOn
            else -> OtakuColors.SwitchThumbOff
        },
        animationSpec = tween(150),
        label = "otaku_switch_thumb"
    )
    val borderColor = when {
        !enabled -> OtakuColors.Border.copy(alpha = 0.5f)
        checked -> OtakuColors.SwitchTrackOn
        else -> OtakuColors.SwitchBorderOff
    }

    Box(
        modifier = modifier
            .heightIn(min = OtakuMetrics.MinTouchTarget)
            .widthIn(min = OtakuMetrics.MinTouchTarget)
            .clip(CircleShape)
            .semantics {
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
            }
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 26.dp)
                .clip(CircleShape)
                .background(trackBg)
                .border(1.dp, borderColor, CircleShape)
                .padding(3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}

@Composable
fun OtakuFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showCheck: Boolean = false
) {
    val bg by animateColorAsState(
        targetValue = when {
            !enabled -> OtakuColors.DisabledContainer
            selected -> OtakuColors.SelectedControl
            else -> OtakuColors.SurfaceElevated
        },
        animationSpec = tween(150),
        label = "pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = when {
            !enabled -> OtakuColors.DisabledContent
            selected -> OtakuColors.SelectedControlText
            else -> OtakuColors.TextSecondary
        },
        animationSpec = tween(150),
        label = "pill_fg"
    )
    val borderColor = when {
        !enabled -> OtakuColors.Border.copy(alpha = 0.4f)
        selected -> OtakuColors.SelectedControl
        else -> OtakuColors.Border
    }

    Surface(
        color = bg,
        contentColor = fg,
        shape = CircleShape,
        border = BorderStroke(0.7.dp, borderColor),
        modifier = modifier
            .heightIn(min = OtakuMetrics.ChipHeight)
            .clip(CircleShape)
            .semantics { this.selected = selected }
            .clickable(enabled = enabled, role = Role.Tab, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showCheck && selected) {
                Icon(
                    imageVector = OtakuIcons.Check,
                    contentDescription = "Selected",
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

/**
 * Compact Mochy-inspired rounded segmented control (44dp total height).
 * Automatically scrolls horizontally for 4+ options on narrow widths (< 360dp).
 */
@Composable
fun OtakuSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    scrollableWhenTight: Boolean = true
) {
    Surface(
        color = OtakuColors.Surface,
        shape = CircleShape,
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = OtakuMetrics.SegmentedHeight)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useScrollable = scrollableWhenTight && options.size >= 4 && maxWidth < 360.dp
            val rowModifier = if (useScrollable) {
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(4.dp)
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            }

            Row(
                modifier = rowModifier,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                options.forEachIndexed { index, label ->
                    val isSelected = index == selectedIndex
                    val bg by animateColorAsState(
                        targetValue = when {
                            isSelected && enabled -> OtakuColors.SelectedControl
                            isSelected -> OtakuColors.SurfaceHighlight
                            else -> Color.Transparent
                        },
                        animationSpec = tween(150),
                        label = "seg_bg"
                    )
                    val fg by animateColorAsState(
                        targetValue = when {
                            !enabled -> OtakuColors.DisabledContent
                            isSelected -> OtakuColors.SelectedControlText
                            else -> OtakuColors.TextSecondary
                        },
                        animationSpec = tween(150),
                        label = "seg_fg"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = (if (useScrollable) Modifier.widthIn(min = 82.dp) else Modifier.weight(1f))
                            .heightIn(min = 36.dp)
                            .clip(CircleShape)
                            .background(bg)
                            .semantics { selected = isSelected }
                            .clickable(enabled = enabled, role = Role.Tab) { onSelect(index) }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Definitive compact rounded-pill search field (48dp visual height, 24dp radius,
 * 20dp icon, 15sp text, subtle focus border, zero Material3 OutlinedTextField height bloat).
 */
@Composable
fun OtakuSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    imeAction: ImeAction = ImeAction.Search,
    leadingIcon: ImageVector? = OtakuIcons.Search,
    trailingAction: (@Composable () -> Unit)? = null,
    onSubmit: (() -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> OtakuColors.Border.copy(alpha = 0.45f)
            isFocused -> OtakuColors.BorderStrong
            else -> OtakuColors.Border
        },
        animationSpec = tween(140),
        label = "search_border"
    )

    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.SearchRadius),
        border = BorderStroke(if (isFocused) 1.dp else 0.7.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = OtakuMetrics.SearchHeight)
            .semantics { contentDescription = placeholder }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = OtakuMetrics.Space16, end = if (value.isNotEmpty() || trailingAction != null) 6.dp else OtakuMetrics.Space16)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (isFocused) OtakuColors.TextSecondary else OtakuColors.TextMuted,
                    modifier = Modifier.size(OtakuMetrics.IconSearch)
                )
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = OtakuColors.TextMuted,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    readOnly = readOnly,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = if (enabled) OtakuColors.TextPrimary else OtakuColors.DisabledContent
                    ),
                    cursorBrush = SolidColor(OtakuColors.TextPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = imeAction),
                    keyboardActions = KeyboardActions(
                        onSearch = { onSubmit?.invoke() },
                        onDone = { onSubmit?.invoke() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }
            if (trailingAction != null) {
                trailingAction()
            } else if (value.isNotEmpty() && !readOnly) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onValueChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = OtakuIcons.Close,
                        contentDescription = "Clear search",
                        tint = OtakuColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Clickable search trigger visually identical to `OtakuSearchField` (48dp pill).
 */
@Composable
fun OtakuSearchShortcut(
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.SearchRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = OtakuMetrics.SearchHeight)
            .clip(RoundedCornerShape(OtakuMetrics.SearchRadius))
            .semantics { contentDescription = placeholder }
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OtakuMetrics.Space16, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = OtakuIcons.Search,
                contentDescription = null,
                tint = OtakuColors.TextMuted,
                modifier = Modifier.size(OtakuMetrics.IconSearch)
            )
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyLarge,
                color = OtakuColors.TextMuted,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact icon-only floating rounded navigation dock (58dp height, 22dp icons, no labels).
 * Uses a single sliding pill indicator that smoothly tracks the active destination.
 */
@Composable
fun OtakuBottomNavBar(
    selectedTab: OtakuTab,
    onSelectTab: (OtakuTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val tabs = OtakuTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val indicatorWidth = 60.dp
    val indicatorHeight = 42.dp
    val indicatorDuration = OtakuMotion.durationOrZero(OtakuMotion.NavIndicatorMs, reducedMotion)
    val colorDuration = OtakuMotion.durationOrZero(OtakuMotion.FastMs, reducedMotion)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = OtakuColors.Surface.copy(alpha = 0.96f),
            shape = CircleShape,
            border = BorderStroke(0.7.dp, OtakuColors.Border),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(OtakuMetrics.NavBarHeight)
                    .padding(horizontal = OtakuMetrics.Space8),
                contentAlignment = Alignment.CenterStart
            ) {
                val slotWidth = maxWidth / tabs.size
                val targetOffsetX = (slotWidth * selectedIndex) + ((slotWidth - indicatorWidth) / 2f)
                val indicatorOffsetX by animateDpAsState(
                    targetValue = targetOffsetX.coerceAtLeast(0.dp),
                    animationSpec = if (reducedMotion) {
                        snap()
                    } else {
                        tween(durationMillis = indicatorDuration, easing = OtakuMotion.EmphasizedDecelerate)
                    },
                    label = "nav_indicator_offset"
                )

                // Single sliding monochrome indicator pill anchored behind the icons
                Box(
                    modifier = Modifier
                        .graphicsLayer { translationX = indicatorOffsetX.toPx() }
                        .size(width = indicatorWidth, height = indicatorHeight)
                        .clip(CircleShape)
                        .background(OtakuColors.SurfaceHighlight)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                            animationSpec = tween(durationMillis = colorDuration, easing = OtakuMotion.StandardEasing),
                            label = "nav_tint"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected && !reducedMotion) 1.06f else 1f,
                            animationSpec = if (reducedMotion) {
                                snap()
                            } else {
                                tween(durationMillis = indicatorDuration, easing = OtakuMotion.EmphasizedDecelerate)
                            },
                            label = "nav_scale"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .semantics {
                                    contentDescription = tab.label
                                    selected = isSelected
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab
                                ) { onSelectTab(tab) },
                            contentAlignment = Alignment.Center
                        ) {
                            val iconModifier = Modifier
                                .size(OtakuMetrics.IconNav)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                            if (tab == OtakuTab.YIPYIP) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_yipyip_otaku),
                                    contentDescription = tab.label,
                                    tint = iconTint,
                                    modifier = iconModifier
                                )
                            } else {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = iconTint,
                                    modifier = iconModifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OtakuSectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = OtakuColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null && onAction != null) {
            OtakuTextButton(
                onClick = onAction,
                label = actionLabel,
                color = OtakuColors.TextSecondary,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun OtakuBadge(
    label: String,
    color: Color = OtakuColors.TextSecondary,
    background: Color = OtakuColors.SurfaceElevated,
    modifier: Modifier = Modifier
) {
    Surface(
        color = background,
        shape = CircleShape,
        border = BorderStroke(0.6.dp, color.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun OtakuPosterPlaceholder(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(OtakuMetrics.PosterRadius))
            .background(OtakuColors.Surface)
            .border(0.6.dp, OtakuColors.Border.copy(alpha = 0.5f), RoundedCornerShape(OtakuMetrics.PosterRadius))
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OtakuPosterCard(
    title: String,
    posterUrl: String?,
    subtitle: String? = null,
    badge: String? = null,
    progressFraction: Float? = null,
    variant: OtakuPosterVariant = OtakuPosterVariant.STANDARD,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val cornerRadius = when (variant) {
        OtakuPosterVariant.COMPACT -> 12.dp
        else -> OtakuMetrics.PosterRadius
    }
    val titleStyle = when (variant) {
        OtakuPosterVariant.COMPACT,
        OtakuPosterVariant.CATALOG_GRID -> MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
        else -> MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                        onLongClickLabel = onLongClickLabel
                    )
                } else {
                    Modifier.clickable(onClick = onClick)
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(cornerRadius))
                .background(OtakuColors.SurfaceElevated)
                .border(0.6.dp, OtakuColors.Border, RoundedCornerShape(cornerRadius))
        ) {
            if (!posterUrl.isNullOrBlank()) {
                val context = LocalContext.current
                val reducedMotion = rememberReducedMotionEnabled()
                val imageRequest = remember(context, posterUrl, reducedMotion) {
                    ImageRequest.Builder(context)
                        .data(posterUrl)
                        .crossfade(OtakuMotion.durationOrZero(OtakuMotion.ArtworkMs, reducedMotion))
                        .build()
                }
                AsyncImage(
                    model = imageRequest,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = title.take(2).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = OtakuColors.TextMuted
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                        )
                    )
            )
            if (!badge.isNullOrBlank()) {
                OtakuBadge(
                    label = badge,
                    color = OtakuColors.TextPrimary,
                    background = Color(0xCC000000),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                )
            }
            if (progressFraction != null && progressFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                            .height(3.dp)
                            .background(OtakuColors.Accent)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = titleStyle,
            color = OtakuColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = OtakuColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OtakuEmptyState(
    title: String,
    description: String,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadiusLarge),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = OtakuMetrics.Space16, vertical = OtakuMetrics.Space20),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = OtakuColors.TextMuted,
                    modifier = Modifier.size(OtakuMetrics.IconMedium)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = OtakuColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = OtakuColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(2.dp))
                OtakuCompactButton(
                    label = actionLabel,
                    onClick = onAction,
                    primary = true
                )
            }
        }
    }
}

@Composable
fun OtakuErrorBanner(
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.SurfaceElevated,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.StatusError.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = OtakuMetrics.CardPadding, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = OtakuColors.StatusError,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.width(OtakuMetrics.Space8))
                OtakuTextButton(
                    onClick = onAction,
                    label = actionLabel,
                    color = OtakuColors.TextPrimary
                )
            }
        }
    }
}

/**
 * Non-interactive top gradient scrim for immersive scrollable screens whose artwork
 * extends behind the transparent status bar. Keeps status icons readable without
 * introducing a harsh solid header or expensive real-time blur.
 */
@Composable
fun OtakuTopVignette(
    modifier: Modifier = Modifier,
    extraHeight: Dp = 132.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = 0.94f),
                    0.24f to Color.Black.copy(alpha = 0.82f),
                    0.48f to Color.Black.copy(alpha = 0.56f),
                    0.70f to Color.Black.copy(alpha = 0.28f),
                    0.88f to Color.Black.copy(alpha = 0.08f),
                    1.0f to Color.Transparent
                )
            )
            .statusBarsPadding()
            .height(extraHeight)
    )
}

fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}
