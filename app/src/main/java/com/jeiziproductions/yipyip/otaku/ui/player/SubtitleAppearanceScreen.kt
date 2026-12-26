package com.jeiziproductions.yipyip.otaku.ui.player

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleAppearancePrefs
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleBackgroundStyle
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleEdgeStyle
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleFontFamily
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSwitch
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import kotlin.math.abs

private const val PREVIEW_SAMPLE_TEXT = "The quick brown fox jumps over the lazy dog."

/**
 * Full-page landscape Subtitle Appearance overlay rendered above Playback Settings
 * so pressing Back returns cleanly to the Subs tab without recreating ExoPlayer.
 */
@Composable
fun SubtitleAppearanceOverlay(
    visible: Boolean,
    prefs: SubtitleAppearancePrefs,
    onUpdatePrefs: (SubtitleAppearancePrefs) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalConfiguration.current
    val defaults = remember { SubtitleAppearancePrefs() }
    val isDefault = prefs == defaults

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(160)),
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OtakuColors.Background.copy(alpha = 0.98f))
                .displayCutoutPadding()
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            // Compact Header: [Back] Subtitle Appearance       [Reset]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = OtakuIcons.Back,
                            contentDescription = "Back to subtitle settings",
                            tint = OtakuColors.TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Subtitle Appearance",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = OtakuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    color = if (!isDefault) OtakuColors.SurfaceElevated else Color.Transparent,
                    shape = CircleShape,
                    border = BorderStroke(
                        0.7.dp,
                        if (!isDefault) OtakuColors.BorderStrong else OtakuColors.Border.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .heightIn(min = 34.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = "Reset subtitle appearance" }
                        .clickable(enabled = !isDefault, role = Role.Button) {
                            onUpdatePrefs(SubtitleAppearancePrefs())
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = OtakuIcons.Refresh,
                            contentDescription = null,
                            tint = if (!isDefault) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (!isDefault) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = OtakuColors.Border.copy(alpha = 0.6f), thickness = 0.6.dp)

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val useTwoColumn = maxWidth >= 540.dp || config.orientation == Configuration.ORIENTATION_LANDSCAPE
                if (useTwoColumn) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // LEFT COLUMN: Live Subtitle Preview
                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppearanceSectionLabel("LIVE PREVIEW")
                            SubtitlePreviewBox(
                                prefs = prefs,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f, fill = false)
                                    .aspectRatio(16f / 9f)
                            )
                            Text(
                                text = "Applies to soft subtitles (SRT, WebVTT, styled HLS). Hardcoded subtitles cannot be restyled.",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextMuted,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                        }

                        // RIGHT COLUMN: Scrollable Customization Controls
                        LazyColumn(
                            modifier = Modifier
                                .weight(1.05f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item(key = "pos") {
                                PositionControlCard(prefs = prefs, onUpdatePrefs = onUpdatePrefs)
                            }
                            item(key = "text") {
                                TextControlCard(prefs = prefs, onUpdatePrefs = onUpdatePrefs)
                            }
                            item(key = "bg_edge") {
                                BackgroundEdgeCard(prefs = prefs, onUpdatePrefs = onUpdatePrefs)
                            }
                            item(key = "embedded") {
                                EmbeddedStylesCard(prefs = prefs, onUpdatePrefs = onUpdatePrefs)
                            }
                        }
                    }
                } else {
                    // Narrow/portrait stacked scrollable fallback
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "preview") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AppearanceSectionLabel("LIVE PREVIEW")
                                SubtitlePreviewBox(
                                    prefs = prefs,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                )
                                Text(
                                    text = "Applies to soft subtitles (SRT, WebVTT, styled HLS). Hardcoded subtitles cannot be restyled.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted
                                )
                            }
                        }
                        item(key = "pos") {
                            PositionControlCard(prefs = prefs, onUpdatePrefs = onUpdatePrefs)
                        }
                        item(key = "text") {
                            TextControlCard(prefs = prefs, onUpdatePrefs = onUpdatePrefs)
                        }
                        item(key = "bg_edge") {
                            BackgroundEdgeCard(prefs = prefs, onUpdatePrefs = onUpdatePrefs)
                        }
                        item(key = "embedded") {
                            EmbeddedStylesCard(prefs = prefs, onUpdatePrefs = onUpdatePrefs)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SubtitlePreviewBox(
    prefs: SubtitleAppearancePrefs,
    modifier: Modifier = Modifier
) {
    val textColor = Color(prefs.textColorArgb)
    val bgColor = Color(SubtitleAppearanceHelper.resolveBackgroundColorArgb(prefs))
    val fontFamily = when (prefs.fontFamily) {
        SubtitleFontFamily.DEFAULT -> FontFamily.Default
        SubtitleFontFamily.SANS -> FontFamily.SansSerif
        SubtitleFontFamily.SERIF -> FontFamily.Serif
        SubtitleFontFamily.MONO -> FontFamily.Monospace
    }
    val fontWeight = if (prefs.isBold) FontWeight.Bold else FontWeight.Normal
    val fontStyle = if (prefs.isItalic) FontStyle.Italic else FontStyle.Normal

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1F1F24),
                        Color(0xFF141418),
                        Color(0xFF0A0A0D)
                    )
                )
            )
            .border(0.7.dp, OtakuColors.Border, RoundedCornerShape(OtakuMetrics.CardRadius))
    ) {
        // Subtle simulated widescreen frame line
        Box(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(1.dp)
                .align(Alignment.Center)
                .background(Color.White.copy(alpha = 0.05f))
        )

        val previewHeight = maxHeight
        val bottomOffset = (previewHeight * prefs.bottomPaddingFraction.coerceIn(
            SubtitleAppearanceHelper.POSITION_MIN,
            SubtitleAppearanceHelper.POSITION_MAX
        ))
        val previewTextSize = (13.5f * prefs.fontScale.coerceIn(
            SubtitleAppearanceHelper.FONT_SCALE_MIN,
            SubtitleAppearanceHelper.FONT_SCALE_MAX
        )).sp

        val baseStyle = MaterialTheme.typography.bodyMedium.copy(
            fontSize = previewTextSize,
            lineHeight = previewTextSize * 1.28f,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            textAlign = TextAlign.Center
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 14.dp, end = 14.dp, bottom = bottomOffset)
                .clip(RoundedCornerShape(6.dp))
                .background(bgColor)
                .padding(
                    horizontal = if (prefs.backgroundStyle == SubtitleBackgroundStyle.NONE) 2.dp else 8.dp,
                    vertical = if (prefs.backgroundStyle == SubtitleBackgroundStyle.NONE) 0.dp else 4.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            if (prefs.edgeStyle == SubtitleEdgeStyle.OUTLINE) {
                Text(
                    text = PREVIEW_SAMPLE_TEXT,
                    style = baseStyle.copy(
                        color = Color.Black,
                        drawStyle = Stroke(width = 4.5f)
                    )
                )
            }
            Text(
                text = PREVIEW_SAMPLE_TEXT,
                style = baseStyle.copy(
                    color = textColor,
                    shadow = if (prefs.edgeStyle == SubtitleEdgeStyle.SHADOW) {
                        Shadow(color = Color.Black, offset = Offset(2f, 2f), blurRadius = 5f)
                    } else null
                )
            )
        }
    }
}

@Composable
private fun PositionControlCard(
    prefs: SubtitleAppearancePrefs,
    onUpdatePrefs: (SubtitleAppearancePrefs) -> Unit
) {
    AppearanceGroupCard(title = "POSITION") {
        val presets = listOf(
            "Low" to SubtitleAppearanceHelper.POSITION_LOW,
            "Default" to SubtitleAppearanceHelper.POSITION_DEFAULT,
            "High" to SubtitleAppearanceHelper.POSITION_HIGH
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { (label, value) ->
                val selected = abs(prefs.bottomPaddingFraction - value) < 0.008f
                AppearancePill(
                    label = label,
                    selected = selected,
                    onClick = { onUpdatePrefs(prefs.copy(bottomPaddingFraction = value)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        LabeledSlider(
            label = "Vertical Position",
            valueLabel = "${SubtitleAppearanceHelper.positionPercent(prefs.bottomPaddingFraction)}%",
            value = prefs.bottomPaddingFraction,
            valueRange = SubtitleAppearanceHelper.POSITION_MIN..SubtitleAppearanceHelper.POSITION_MAX,
            onValueChange = { onUpdatePrefs(prefs.copy(bottomPaddingFraction = it)) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TextControlCard(
    prefs: SubtitleAppearancePrefs,
    onUpdatePrefs: (SubtitleAppearancePrefs) -> Unit
) {
    AppearanceGroupCard(title = "TEXT") {
        LabeledSlider(
            label = "Font Size",
            valueLabel = "${SubtitleAppearanceHelper.fontSizePercent(prefs.fontScale)}%",
            value = prefs.fontScale,
            valueRange = SubtitleAppearanceHelper.FONT_SCALE_MIN..SubtitleAppearanceHelper.FONT_SCALE_MAX,
            onValueChange = { onUpdatePrefs(prefs.copy(fontScale = it)) }
        )

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Color",
            style = MaterialTheme.typography.labelSmall,
            color = OtakuColors.TextSecondary
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SubtitleAppearanceHelper.COLOR_PRESETS.forEach { preset ->
                val isSelected = prefs.textColorArgb == preset.argb
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) OtakuColors.SurfaceHighlight else Color.Transparent)
                        .border(
                            width = if (isSelected) 1.5.dp else 0.7.dp,
                            color = if (isSelected) OtakuColors.TextPrimary else OtakuColors.BorderStrong,
                            shape = CircleShape
                        )
                        .semantics {
                            contentDescription = "Subtitle color ${preset.label}"
                            selected = isSelected
                        }
                        .clickable(role = Role.Tab) {
                            onUpdatePrefs(prefs.copy(textColorArgb = preset.argb))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(preset.argb))
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppearancePill(
                label = "Bold",
                selected = prefs.isBold,
                onClick = { onUpdatePrefs(prefs.copy(isBold = !prefs.isBold)) },
                modifier = Modifier.weight(1f)
            )
            AppearancePill(
                label = "Italic",
                selected = prefs.isItalic,
                onClick = { onUpdatePrefs(prefs.copy(isItalic = !prefs.isItalic)) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Font Family",
            style = MaterialTheme.typography.labelSmall,
            color = OtakuColors.TextSecondary
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SubtitleFontFamily.entries.forEach { family ->
                AppearancePill(
                    label = family.label,
                    selected = prefs.fontFamily == family,
                    onClick = { onUpdatePrefs(prefs.copy(fontFamily = family)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BackgroundEdgeCard(
    prefs: SubtitleAppearancePrefs,
    onUpdatePrefs: (SubtitleAppearancePrefs) -> Unit
) {
    AppearanceGroupCard(title = "BACKGROUND & EDGE") {
        Text(
            text = "Background",
            style = MaterialTheme.typography.labelSmall,
            color = OtakuColors.TextSecondary
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SubtitleBackgroundStyle.entries.forEach { style ->
                AppearancePill(
                    label = style.label,
                    selected = prefs.backgroundStyle == style,
                    onClick = { onUpdatePrefs(prefs.copy(backgroundStyle = style)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        LabeledSlider(
            label = "Background Opacity",
            valueLabel = if (prefs.backgroundStyle == SubtitleBackgroundStyle.NONE) "Off" else "${SubtitleAppearanceHelper.opacityPercent(prefs.backgroundOpacity)}%",
            value = prefs.backgroundOpacity,
            valueRange = SubtitleAppearanceHelper.OPACITY_MIN..SubtitleAppearanceHelper.OPACITY_MAX,
            enabled = prefs.backgroundStyle != SubtitleBackgroundStyle.NONE,
            onValueChange = { onUpdatePrefs(prefs.copy(backgroundOpacity = it)) }
        )

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Edge Style",
            style = MaterialTheme.typography.labelSmall,
            color = OtakuColors.TextSecondary
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SubtitleEdgeStyle.entries.forEach { edge ->
                AppearancePill(
                    label = edge.label,
                    selected = prefs.edgeStyle == edge,
                    onClick = { onUpdatePrefs(prefs.copy(edgeStyle = edge)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EmbeddedStylesCard(
    prefs: SubtitleAppearancePrefs,
    onUpdatePrefs: (SubtitleAppearancePrefs) -> Unit
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onUpdatePrefs(prefs.copy(overrideEmbeddedStyles = !prefs.overrideEmbeddedStyles)) }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "Override embedded styles",
                    style = MaterialTheme.typography.titleSmall,
                    color = OtakuColors.TextPrimary
                )
                Text(
                    text = "Off respects source formatting where supported",
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextMuted
                )
            }
            OtakuSwitch(
                checked = prefs.overrideEmbeddedStyles,
                onCheckedChange = { onUpdatePrefs(prefs.copy(overrideEmbeddedStyles = it)) },
                contentDescription = "Override embedded subtitle styles"
            )
        }
    }
}

@Composable
fun AppearanceGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AppearanceSectionLabel(title)
        Surface(
            color = OtakuColors.Surface,
            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
            border = BorderStroke(0.7.dp, OtakuColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                content()
            }
        }
    }
}

@Composable
fun AppearanceSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            letterSpacing = 0.6.sp
        ),
        color = OtakuColors.TextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
fun AppearancePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) OtakuColors.SelectedControl else OtakuColors.SurfaceElevated,
        shape = CircleShape,
        border = if (selected) null else BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(CircleShape)
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) OtakuColors.SelectedControlText else OtakuColors.TextSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    enabled: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (enabled) OtakuColors.TextSecondary else OtakuColors.TextMuted
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = if (enabled) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = OtakuColors.TextPrimary,
                activeTrackColor = OtakuColors.TextPrimary,
                inactiveTrackColor = OtakuColors.SurfaceHighlight,
                disabledThumbColor = OtakuColors.TextMuted,
                disabledActiveTrackColor = OtakuColors.Border,
                disabledInactiveTrackColor = OtakuColors.SurfaceElevated
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        )
    }
}
