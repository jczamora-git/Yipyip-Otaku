package com.jeiziproductions.yipyip.otaku.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.BuildConfig
import com.jeiziproductions.yipyip.otaku.core.update.GitHubReleaseInfo
import com.jeiziproductions.yipyip.otaku.core.update.UpdateRepository
import com.jeiziproductions.yipyip.otaku.core.update.UpdateState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UpdateBottomSheet(
    state: UpdateState,
    lastCheckMs: Long,
    onCheckAgain: () -> Unit,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallUpdate: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onRecheckPermission: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    val title = when (state) {
        is UpdateState.Idle,
        is UpdateState.Checking -> "Checking for updates"
        is UpdateState.UpToDate -> "You're up to date"
        is UpdateState.NoPublishedUpdates -> "No stable releases"
        is UpdateState.CheckFailed -> "Update check failed"
        is UpdateState.UpdateAvailable -> "Update available"
        is UpdateState.Downloading -> "Downloading update"
        is UpdateState.DownloadFailed -> "Download failed"
        is UpdateState.Downloaded -> "Verifying update"
        is UpdateState.ValidationFailed -> "Unable to install update"
        is UpdateState.ReadyToInstall -> "Ready to install"
        is UpdateState.InstallPermissionRequired -> "Permission required"
    }

    val subtitle = when (state) {
        is UpdateState.UpdateAvailable -> "${state.currentVersion} → ${state.release.version}"
        is UpdateState.Downloading -> "${state.release.version}"
        is UpdateState.ReadyToInstall -> "${state.release.version}"
        else -> "Yipyip Otaku · v${BuildConfig.VERSION_NAME}"
    }

    OtakuAdaptiveModal(
        title = title,
        subtitle = subtitle,
        onDismiss = {
            if (state !is UpdateState.Downloading) onDismiss()
        },
        footer = {
            UpdateSheetFooter(
                state = state,
                onCheckAgain = onCheckAgain,
                onStartDownload = onStartDownload,
                onCancelDownload = onCancelDownload,
                onInstallUpdate = onInstallUpdate,
                onOpenUnknownSourcesSettings = onOpenUnknownSourcesSettings,
                onRecheckPermission = onRecheckPermission,
                onOpenUrl = ::openUrl,
                onDismiss = onDismiss
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
        ) {
            when (state) {
                is UpdateState.Idle,
                is UpdateState.Checking -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = OtakuMetrics.Space16),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                    ) {
                        CircularProgressIndicator(
                            color = OtakuColors.TextPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Checking official GitHub Releases...",
                            style = MaterialTheme.typography.bodySmall,
                            color = OtakuColors.TextSecondary
                        )
                    }
                }

                is UpdateState.UpToDate -> {
                    UpdateMetaCard(
                        rows = listOfNotNull(
                            "Installed version" to state.currentVersion,
                            formatTimestamp(state.checkedAtMs.takeIf { it > 0L } ?: lastCheckMs)?.let {
                                "Last checked" to it
                            }
                        )
                    )
                    Text(
                        text = "You are running the latest published stable release of Yipyip Otaku.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary
                    )
                }

                is UpdateState.NoPublishedUpdates -> {
                    UpdateMetaCard(
                        rows = listOfNotNull(
                            "Installed version" to state.currentVersion,
                            formatTimestamp(state.checkedAtMs.takeIf { it > 0L } ?: lastCheckMs)?.let {
                                "Last checked" to it
                            }
                        )
                    )
                    Text(
                        text = "No stable releases available yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary
                    )
                }

                is UpdateState.CheckFailed -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary
                    )
                }

                is UpdateState.UpdateAvailable -> {
                    val release = state.release
                    UpdateMetaCard(
                        rows = listOfNotNull(
                            "Current version" to state.currentVersion,
                            "New version" to release.version.toString(),
                            formatReleaseDate(release.publishedAt)?.let { "Released" to it },
                            release.asset?.takeIf { it.sizeBytes > 0L }?.let {
                                "Download size" to formatBytes(it.sizeBytes)
                            }
                        )
                    )
                    if (release.asset == null) {
                        Text(
                            text = "No compatible universal APK was attached to this release. You can download it from the official GitHub release page.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OtakuColors.TextSecondary
                        )
                    } else if (release.asset.sha256Digest == null) {
                        Text(
                            text = "No SHA-256 digest was provided with this release asset. You can download it directly from GitHub for manual verification.",
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextMuted
                        )
                    }
                    ReleaseNotesSection(release = release)
                }

                is UpdateState.Downloading -> {
                    val progress = state.progressFraction
                    LinearProgressIndicator(
                        progress = { progress },
                        color = OtakuColors.TextPrimary,
                        trackColor = OtakuColors.SurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp))
                    )
                    val progressLabel = if (state.totalBytes > 0L) {
                        "${formatBytes(state.bytesDownloaded)} / ${formatBytes(state.totalBytes)}"
                    } else {
                        formatBytes(state.bytesDownloaded)
                    }
                    Text(
                        text = progressLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = OtakuColors.TextSecondary
                    )
                }

                is UpdateState.Downloaded -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = OtakuMetrics.Space12),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                    ) {
                        CircularProgressIndicator(
                            color = OtakuColors.TextPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Verifying APK integrity and signature...",
                            style = MaterialTheme.typography.bodySmall,
                            color = OtakuColors.TextSecondary
                        )
                    }
                }

                is UpdateState.DownloadFailed -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary
                    )
                }

                is UpdateState.ValidationFailed -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary
                    )
                    if (state.isSignatureMismatch) {
                        Text(
                            text = "Debug and release builds signed with different keys cannot be updated in-place without uninstalling first.",
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextMuted
                        )
                    }
                }

                is UpdateState.ReadyToInstall -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OtakuBadge(
                            label = if (state.checksumVerified) "SHA-256 verified" else "Unverified checksum",
                            color = if (state.checksumVerified) OtakuColors.StatusSuccess else OtakuColors.TextSecondary,
                            background = OtakuColors.SurfaceElevated
                        )
                        OtakuBadge(
                            label = "Signature matched",
                            color = OtakuColors.TextSecondary,
                            background = OtakuColors.SurfaceElevated
                        )
                    }
                    Text(
                        text = if (state.checksumVerified) {
                            "The downloaded APK passed integrity, package ID, version, and signing checks. Your library, watch history, extensions, and preferences will be preserved."
                        } else {
                            "The APK passed package ID, version, and signing checks, but GitHub did not include a SHA-256 digest. For full verification, you can open the official GitHub release page."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary
                    )
                }

                is UpdateState.InstallPermissionRequired -> {
                    Text(
                        text = "Android requires permission to install updates from Yipyip Otaku. Enable \"Install unknown apps\" in system settings, then return here to continue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdateSheetFooter(
    state: UpdateState,
    onCheckAgain: () -> Unit,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallUpdate: () -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onRecheckPermission: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (state) {
            is UpdateState.Idle,
            is UpdateState.Checking,
            is UpdateState.Downloaded -> {
                OtakuOutlinedButton(onClick = onDismiss, compact = true) {
                    Text("Close", maxLines = 1, softWrap = false)
                }
            }

            is UpdateState.UpToDate,
            is UpdateState.NoPublishedUpdates -> {
                OtakuOutlinedButton(onClick = onDismiss, compact = true) {
                    Text("Close", maxLines = 1, softWrap = false)
                }
                OtakuPrimaryButton(onClick = onCheckAgain, compact = true) {
                    Text("Check Again", maxLines = 1, softWrap = false)
                }
            }

            is UpdateState.CheckFailed -> {
                OtakuOutlinedButton(
                    onClick = { onOpenUrl(UpdateRepository.RELEASES_PAGE_URL) },
                    compact = true
                ) {
                    Text("GitHub", maxLines = 1, softWrap = false)
                }
                OtakuPrimaryButton(onClick = onCheckAgain, compact = true) {
                    Text("Retry", maxLines = 1, softWrap = false)
                }
            }

            is UpdateState.UpdateAvailable -> {
                OtakuOutlinedButton(onClick = onDismiss, compact = true) {
                    Text("Later", maxLines = 1, softWrap = false)
                }
                if (state.release.asset != null) {
                    OtakuPrimaryButton(onClick = onStartDownload, compact = true) {
                        Text("Update", maxLines = 1, softWrap = false)
                    }
                } else {
                    OtakuPrimaryButton(
                        onClick = { onOpenUrl(state.release.htmlUrl) },
                        compact = true
                    ) {
                        Text("Open GitHub Release", maxLines = 1, softWrap = false)
                    }
                }
            }

            is UpdateState.Downloading -> {
                OtakuOutlinedButton(onClick = onCancelDownload, compact = true) {
                    Text("Cancel", maxLines = 1, softWrap = false)
                }
            }

            is UpdateState.DownloadFailed -> {
                OtakuOutlinedButton(
                    onClick = { onOpenUrl(state.release.htmlUrl) },
                    compact = true
                ) {
                    Text("Open GitHub", maxLines = 1, softWrap = false)
                }
                OtakuPrimaryButton(onClick = onStartDownload, compact = true) {
                    Text("Retry", maxLines = 1, softWrap = false)
                }
            }

            is UpdateState.ValidationFailed -> {
                OtakuOutlinedButton(onClick = onDismiss, compact = true) {
                    Text("Close", maxLines = 1, softWrap = false)
                }
                OtakuPrimaryButton(
                    onClick = { onOpenUrl(state.release.htmlUrl) },
                    compact = true
                ) {
                    Text("Open GitHub Release", maxLines = 1, softWrap = false)
                }
            }

            is UpdateState.ReadyToInstall -> {
                OtakuOutlinedButton(
                    onClick = { onOpenUrl(state.release.htmlUrl) },
                    compact = true
                ) {
                    Text("GitHub", maxLines = 1, softWrap = false)
                }
                if (state.checksumVerified) {
                    OtakuPrimaryButton(onClick = onInstallUpdate, compact = true) {
                        Text("Install Update", maxLines = 1, softWrap = false)
                    }
                } else {
                    OtakuPrimaryButton(
                        onClick = { onOpenUrl(state.release.htmlUrl) },
                        compact = true
                    ) {
                        Text("Open GitHub Release", maxLines = 1, softWrap = false)
                    }
                }
            }

            is UpdateState.InstallPermissionRequired -> {
                OtakuOutlinedButton(onClick = onRecheckPermission, compact = true) {
                    Text("Continue", maxLines = 1, softWrap = false)
                }
                OtakuPrimaryButton(onClick = onOpenUnknownSourcesSettings, compact = true) {
                    Text("Open Settings", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun UpdateMetaCard(rows: List<Pair<String, String>>) {
    if (rows.isEmpty()) return
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            rows.forEach { (label, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = OtakuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ReleaseNotesSection(release: GitHubReleaseInfo) {
    val cleanNotes = formatReleaseNotesPlainText(release.body)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "WHAT'S NEW",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = OtakuColors.TextMuted
        )
        Surface(
            color = OtakuColors.Surface,
            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
            border = BorderStroke(0.7.dp, OtakuColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 200.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = cleanNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextSecondary
                )
            }
        }
    }
}

private fun formatReleaseNotesPlainText(raw: String): String {
    if (raw.isBlank()) return "No release notes provided for this version."
    return raw
        .replace(Regex("<[^>]*>"), "")
        .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
        .replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
        .replace(Regex("`([^`]+)`"), "$1")
        .trim()
        .ifBlank { "No release notes provided for this version." }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.1f MB", mb)
    } else {
        val kb = bytes.toDouble() / 1024.0
        String.format(Locale.US, "%.0f KB", kb)
    }
}

private fun formatReleaseDate(iso: String?): String? {
    val raw = iso?.trim().orEmpty()
    if (raw.length < 10) return null
    val datePart = raw.substring(0, 10)
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(datePart) ?: return null
        SimpleDateFormat("MMM d, yyyy", Locale.US).format(parsed)
    }.getOrNull() ?: datePart
}

private fun formatTimestamp(ms: Long): String? {
    if (ms <= 0L) return null
    return runCatching {
        SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.US).format(Date(ms))
    }.getOrNull()
}
