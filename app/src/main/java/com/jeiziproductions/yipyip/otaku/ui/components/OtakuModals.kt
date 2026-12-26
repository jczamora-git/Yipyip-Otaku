package com.jeiziproductions.yipyip.otaku.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

/**
 * Responsive modal container:
 * - Portrait: rounded `ModalBottomSheet` (28dp top radius) capped at ~86% height with drag handle,
 *   safe nav bar inset, and keyboard-aware IME padding.
 * - Landscape: centered wide rounded `Dialog` (24dp radius) constrained cleanly to screen height/width.
 * Keeps header and footer fixed while body content scrolls independently.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtakuAdaptiveModal(
    title: String,
    subtitle: String? = null,
    onDismiss: () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
    val screenHeightDp = config.screenHeightDp.dp

    if (isLandscape) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = OtakuColors.Surface,
                contentColor = OtakuColors.TextPrimary,
                shape = RoundedCornerShape(OtakuMetrics.DialogRadius),
                border = BorderStroke(0.8.dp, OtakuColors.BorderStrong),
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .widthIn(max = 560.dp)
                    .heightIn(max = screenHeightDp * 0.88f)
                    .imePadding()
                    .padding(vertical = OtakuMetrics.Space12)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OtakuModalHeader(title = title, subtitle = subtitle)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        content = content
                    )
                    if (footer != null) {
                        HorizontalDivider(color = OtakuColors.Border, thickness = 0.6.dp)
                        footer()
                    }
                }
            }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = OtakuColors.Surface,
            contentColor = OtakuColors.TextPrimary,
            scrimColor = OtakuColors.Scrim,
            shape = RoundedCornerShape(topStart = OtakuMetrics.SheetRadius, topEnd = OtakuMetrics.SheetRadius)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = screenHeightDp * 0.88f)
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                OtakuModalHeader(title = title, subtitle = subtitle)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    content = content
                )
                if (footer != null) {
                    HorizontalDivider(color = OtakuColors.Border, thickness = 0.6.dp)
                    footer()
                }
            }
        }
    }
}

@Composable
fun OtakuModalHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = OtakuMetrics.ScreenHorizontal,
                end = OtakuMetrics.ScreenHorizontal,
                top = OtakuMetrics.Space4,
                bottom = OtakuMetrics.Space8
            ),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = OtakuColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = OtakuColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun OtakuSelectionRow(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    badgeLabel: String? = null,
    showCheckmark: Boolean = badgeLabel.isNullOrBlank(),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) OtakuColors.SurfaceHighlight else OtakuColors.SurfaceElevated,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(
            width = if (selected) 1.1.dp else 0.7.dp,
            color = if (selected) OtakuColors.SelectedControl else OtakuColors.Border
        ),
        modifier = modifier
            .fillMaxWidth()
            .semantics { this.selected = selected }
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OtakuMetrics.CardPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = OtakuColors.TextPrimary,
                    maxLines = 2,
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
            if (!badgeLabel.isNullOrBlank()) {
                Spacer(Modifier.width(OtakuMetrics.Space12))
                OtakuBadge(
                    label = badgeLabel,
                    color = if (selected) OtakuColors.SelectedControlText else OtakuColors.TextSecondary,
                    background = if (selected) OtakuColors.SelectedControl else OtakuColors.Surface
                )
            } else if (selected && showCheckmark) {
                Spacer(Modifier.width(OtakuMetrics.Space12))
                Icon(
                    imageVector = OtakuIcons.Check,
                    contentDescription = "Selected",
                    tint = OtakuColors.TextPrimary,
                    modifier = Modifier.size(OtakuMetrics.IconAction)
                )
            }
        }
    }
}
