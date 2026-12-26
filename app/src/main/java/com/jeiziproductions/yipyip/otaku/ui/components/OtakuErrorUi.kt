package com.jeiziproductions.yipyip.otaku.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.error.SourceError
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorCategory
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

data class FriendlySourceErrorCopy(
    val title: String,
    val description: String,
    val categoryLabel: String,
    val isMissingProvider: Boolean,
    val isCompatibilityError: Boolean,
    val troubleshootingSteps: List<String>
)

fun classifySourceError(error: SourceError, extensionName: String? = null): FriendlySourceErrorCopy {
    val ext = extensionName?.takeIf { it.isNotBlank() } ?: "the extension"
    return when (error.category) {
        SourceErrorCategory.NOT_FOUND -> FriendlySourceErrorCopy(
            title = "Streaming source unavailable",
            description = "This anime was linked to an extension that isn't currently loaded.",
            categoryLabel = "Source Not Loaded",
            isMissingProvider = true,
            isCompatibilityError = false,
            troubleshootingSteps = listOf(
                "Open Extensions.",
                "Find $ext previously used for this anime.",
                "Load or update the extension if needed.",
                "Return to this anime and tap Retry.",
                "If unavailable, tap Change Source and select another matching provider."
            )
        )
        SourceErrorCategory.RUNTIME_LINKAGE,
        SourceErrorCategory.INCOMPATIBLE_EXTENSION -> FriendlySourceErrorCopy(
            title = "Extension compatibility issue",
            description = "This extension could not start because a required runtime component is unavailable.",
            categoryLabel = "Compatibility Issue",
            isMissingProvider = false,
            isCompatibilityError = true,
            troubleshootingSteps = listOf(
                "Check Extensions for an update to $ext.",
                "Unload and reload $ext, then tap Retry.",
                "If the issue persists, tap Change Source to use another working provider.",
                "Copy the technical report to inspect full details in Developer Diagnostics."
            )
        )
        SourceErrorCategory.NETWORK,
        SourceErrorCategory.TIMEOUT -> FriendlySourceErrorCopy(
            title = "Connection problem",
            description = "Couldn't reach $ext right now. Check your connection and try again.",
            categoryLabel = if (error.category == SourceErrorCategory.TIMEOUT) "Timeout" else "Network Error",
            isMissingProvider = false,
            isCompatibilityError = false,
            troubleshootingSteps = listOf(
                "Verify your internet connection is active.",
                "Tap Retry to try loading from $ext again.",
                "If the site is down or blocked, tap Change Source to pick another provider."
            )
        )
        SourceErrorCategory.HTTP -> FriendlySourceErrorCopy(
            title = "Source returned an error",
            description = "${ext.replaceFirstChar { it.uppercase() }} couldn't fulfill this request right now${error.httpStatus?.let { " (HTTP $it)" }.orEmpty()}.",
            categoryLabel = "HTTP Error",
            isMissingProvider = false,
            isCompatibilityError = false,
            troubleshootingSteps = listOf(
                "Tap Retry in a moment.",
                "Check Extensions to see if $ext has an update.",
                "Tap Change Source to watch from another provider."
            )
        )
        else -> FriendlySourceErrorCopy(
            title = "Unable to load from source",
            description = "Something went wrong while fetching from $ext. Your saved library and watch history are safe.",
            categoryLabel = "Provider Error",
            isMissingProvider = false,
            isCompatibilityError = false,
            troubleshootingSteps = listOf(
                "Tap Retry to reload episodes.",
                "Check Extensions to update or reload $ext.",
                "Use Change Source to select a different working provider."
            )
        )
    }
}

/**
 * Monochrome user-facing source/extension error recovery card with subtle muted accents,
 * adaptive wrapped actions, and optional expandable technical details.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OtakuSourceErrorCard(
    error: SourceError,
    extensionName: String? = null,
    onRetry: (() -> Unit)? = null,
    onLoadExtension: (() -> Unit)? = null,
    onChangeSource: (() -> Unit)? = null,
    onHowToFix: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val copy = remember(error, extensionName) { classifySourceError(error, extensionName) }
    var showDetails by remember(error) { mutableStateOf(false) }
    var copied by remember(error) { mutableStateOf(false) }
    val accent = if (copy.isCompatibilityError || copy.isMissingProvider) OtakuColors.StatusWarning else OtakuColors.StatusError

    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.38f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(OtakuMetrics.CardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(OtakuColors.SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = OtakuIcons.Server,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = copy.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary
                    )
                    Text(
                        text = copy.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (copy.isMissingProvider && onLoadExtension != null) {
                    OtakuCompactButton(
                        label = "Load Extension",
                        onClick = onLoadExtension,
                        primary = true
                    )
                }
                if (onRetry != null) {
                    OtakuCompactButton(
                        label = "Retry",
                        onClick = onRetry,
                        primary = !copy.isMissingProvider
                    )
                }
                if (onChangeSource != null) {
                    OtakuCompactButton(
                        label = "Change Source",
                        onClick = onChangeSource
                    )
                }
                if (copy.isMissingProvider && onHowToFix != null) {
                    OtakuTextButton(
                        onClick = onHowToFix,
                        label = "How to fix",
                        color = OtakuColors.TextSecondary
                    )
                }
                OtakuTextButton(
                    onClick = { showDetails = !showDetails },
                    label = if (showDetails) "Hide details" else "Details",
                    color = OtakuColors.TextMuted
                )
            }

            AnimatedVisibility(visible = showDetails) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OtakuColors.SurfaceElevated)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Extension: ${extensionName ?: "Unknown"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextPrimary
                    )
                    Text(
                        text = "Category: ${copy.categoryLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextSecondary
                    )
                    HorizontalDivider(color = OtakuColors.Border, thickness = 0.6.dp)
                    copy.troubleshootingSteps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextSecondary
                        )
                    }
                    HorizontalDivider(color = OtakuColors.Border, thickness = 0.6.dp)
                    Text(
                        text = error.causeClass?.let { "$it: ${error.message}" } ?: error.message,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted
                    )
                    OtakuCompactButton(
                        label = if (copied) "Copied" else "Copy Technical Report",
                        onClick = {
                            val report = buildString {
                                appendLine("Extension: ${extensionName ?: "Unknown"}")
                                appendLine("Category: ${error.category.name}")
                                error.httpStatus?.let { appendLine("HTTP Status: $it") }
                                error.causeClass?.let { appendLine("Cause: $it") }
                                appendLine("Details: ${error.message}")
                            }
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Yipyip Otaku Error Report", report))
                            copied = true
                        }
                    )
                }
            }
        }
    }
}

/**
 * Reusable troubleshooting guide sheet explaining how to restore an unloaded extension.
 */
@Composable
fun OtakuTroubleshootingSheet(
    extensionName: String?,
    onOpenExtensions: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = extensionName?.takeIf { it.isNotBlank() } ?: "the extension"
    val steps = listOf(
        "Open Extensions.",
        "Find $ext previously used for this anime.",
        "Load or update the extension if needed.",
        "Return to the anime and tap Retry.",
        "If the extension is unavailable, tap Change Source and select another matching provider."
    )

    OtakuAdaptiveModal(
        title = "How to restore source",
        subtitle = extensionName ?: "Missing extension",
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OtakuOutlinedButton(onClick = onRetry, compact = true) {
                    Text("Retry", maxLines = 1, softWrap = false)
                }
                OtakuPrimaryButton(
                    onClick = {
                        onDismiss()
                        onOpenExtensions()
                    },
                    compact = true,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Open Extensions", maxLines = 1, softWrap = false)
                }
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            steps.forEachIndexed { idx, step ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(OtakuColors.SurfaceHighlight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = OtakuColors.TextPrimary
                        )
                    }
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
