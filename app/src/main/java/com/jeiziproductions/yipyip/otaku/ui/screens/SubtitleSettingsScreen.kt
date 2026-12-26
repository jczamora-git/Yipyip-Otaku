package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleAppearancePrefs
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleBackgroundStyle
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleEdgeStyle
import com.jeiziproductions.yipyip.otaku.core.library.SubtitleFontFamily
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSwitch
import com.jeiziproductions.yipyip.otaku.ui.player.AppearanceGroupCard
import com.jeiziproductions.yipyip.otaku.ui.player.AppearancePill
import com.jeiziproductions.yipyip.otaku.ui.player.AppearanceSectionLabel
import com.jeiziproductions.yipyip.otaku.ui.player.LabeledSlider
import com.jeiziproductions.yipyip.otaku.ui.player.SubtitleAppearanceHelper
import com.jeiziproductions.yipyip.otaku.ui.player.SubtitlePreviewBox
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import kotlin.math.abs

/**
 * Standalone global Subtitle Settings page accessible via Settings > Playback > Subtitle Settings.
 * Reuses the exact same `SubtitleAppearancePrefs` and preview/control components as the
 * in-player landscape `SubtitleAppearanceOverlay` — zero duplicated state or rendering logic.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubtitleSettingsScreen(
    prefs: SubtitleAppearancePrefs,
    onUpdatePrefs: (SubtitleAppearancePrefs) -> Unit,
    onBack: () -> Unit
) {
    var showResetConfirm by remember { mutableStateOf(false) }
    val defaults = remember { SubtitleAppearancePrefs() }
    val isDefault = prefs == defaults

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = "Subtitle Settings",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                horizontal = OtakuMetrics.ScreenHorizontal,
                vertical = OtakuMetrics.Space12
            ),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16)
        ) {
            // Compact responsive Live Preview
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
                        text = "Applies globally to soft subtitles (SRT, WebVTT, styled HLS). Per-anime language and delay stay untouched.",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }

            // GROUP 1: POSITION
            item(key = "position") {
                AppearanceGroupCard(title = "POSITION") {
                    Text(
                        text = "Subtitle Position",
                        style = MaterialTheme.typography.titleSmall,
                        color = OtakuColors.TextPrimary
                    )
                    Spacer(Modifier.height(8.dp))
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
                            AppearancePill(
                                label = label,
                                selected = abs(prefs.bottomPaddingFraction - value) < 0.008f,
                                onClick = { onUpdatePrefs(prefs.copy(bottomPaddingFraction = value)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LabeledSlider(
                        label = "Vertical position: ${SubtitleAppearanceHelper.positionPercent(prefs.bottomPaddingFraction)}%",
                        valueLabel = "",
                        value = prefs.bottomPaddingFraction,
                        valueRange = SubtitleAppearanceHelper.POSITION_MIN..SubtitleAppearanceHelper.POSITION_MAX,
                        onValueChange = { onUpdatePrefs(prefs.copy(bottomPaddingFraction = it)) }
                    )
                    Text(
                        text = "Move subtitles higher or lower on the screen.",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted
                    )
                }
            }

            // GROUP 2: TEXT
            item(key = "text") {
                AppearanceGroupCard(title = "TEXT") {
                    LabeledSlider(
                        label = "Font Size",
                        valueLabel = "${SubtitleAppearanceHelper.fontSizePercent(prefs.fontScale)}%",
                        value = prefs.fontScale,
                        valueRange = SubtitleAppearanceHelper.FONT_SCALE_MIN..SubtitleAppearanceHelper.FONT_SCALE_MAX,
                        onValueChange = { onUpdatePrefs(prefs.copy(fontScale = it)) }
                    )

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Font Style",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AppearancePill(
                            label = "Normal",
                            selected = !prefs.isBold && !prefs.isItalic,
                            onClick = { onUpdatePrefs(prefs.copy(isBold = false, isItalic = false)) },
                            modifier = Modifier.weight(1f)
                        )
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

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Font Color",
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
                                    .size(36.dp)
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

            // GROUP 3: READABILITY / BACKGROUND
            item(key = "bg_edges") {
                AppearanceGroupCard(title = "READABILITY / BACKGROUND") {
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
                        listOf(
                            SubtitleBackgroundStyle.NONE to "None",
                            SubtitleBackgroundStyle.DARK to "Transparent",
                            SubtitleBackgroundStyle.SEMI_BLACK to "Dark"
                        ).forEach { (style, label) ->
                            AppearancePill(
                                label = label,
                                selected = prefs.backgroundStyle == style,
                                onClick = { onUpdatePrefs(prefs.copy(backgroundStyle = style)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    LabeledSlider(
                        label = "Background Opacity",
                        valueLabel = if (prefs.backgroundStyle == SubtitleBackgroundStyle.NONE) "Off" else "${SubtitleAppearanceHelper.opacityPercent(prefs.backgroundOpacity)}%",
                        value = prefs.backgroundOpacity,
                        valueRange = SubtitleAppearanceHelper.OPACITY_MIN..SubtitleAppearanceHelper.OPACITY_MAX,
                        enabled = prefs.backgroundStyle != SubtitleBackgroundStyle.NONE,
                        onValueChange = { onUpdatePrefs(prefs.copy(backgroundOpacity = it)) }
                    )

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Edge",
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

            // Override embedded styles toggle
            item(key = "embedded") {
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
                            .padding(horizontal = OtakuMetrics.CardPadding, vertical = 10.dp),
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

            // GROUP 4: RESET
            item(key = "reset") {
                OtakuOutlinedButton(
                    onClick = { showResetConfirm = true },
                    enabled = !isDefault,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Reset Subtitle Appearance",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            item { Spacer(Modifier.height(OtakuMetrics.Space16)) }
        }
    }

    if (showResetConfirm) {
        OtakuAdaptiveModal(
            title = "Reset Subtitle Appearance?",
            subtitle = "Restores position, size, colors, background, and edge defaults.",
            onDismiss = { showResetConfirm = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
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
                            onUpdatePrefs(SubtitleAppearancePrefs())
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
                text = "Your per-anime subtitle language and timing delays will not be changed.",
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
