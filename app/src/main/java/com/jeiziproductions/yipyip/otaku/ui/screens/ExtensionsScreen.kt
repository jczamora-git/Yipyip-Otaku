package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginEntry
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginLoadState
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamRepo
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamRepositoryManager
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuEmptyState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIconButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPageHeader
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSegmentedControl
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

private data class RecommendedSpec(
    val displayName: String,
    val aliases: List<String>,
    val isTopPick: Boolean = false
)

private val CURATED_RECOMMENDATIONS = listOf(
    RecommendedSpec("GoTaku", listOf("gotaku"), isTopPick = true),
    RecommendedSpec("AniKotoAnime", listOf("anikotoanime", "anikoto")),
    RecommendedSpec("AniChan", listOf("anichan")),
    RecommendedSpec("RaghavAnime", listOf("raghavanime")),
    RecommendedSpec("ReAnime", listOf("reanime"))
)

private data class ResolvedRecommendation(
    val spec: RecommendedSpec,
    val plugin: CloudStreamPluginEntry?
)

private data class PendingTrustApproval(
    val plugin: CloudStreamPluginEntry,
    val isUpdate: Boolean
)

@Composable
fun ExtensionsScreen(
    state: OtakuAppState,
    onRepoUrlChange: (String) -> Unit,
    onAddRepo: () -> Unit,
    onRefreshRepo: (String) -> Unit,
    onDownload: (String) -> Unit,
    onApproveAndLoad: (String) -> Unit,
    onUnload: (String) -> Unit,
    onRemove: (String) -> Unit,
    onInstallAndLoad: (String) -> Unit = onApproveAndLoad,
    onBack: (() -> Unit)? = null
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var filterQuery by remember { mutableStateOf("") }
    var showHelper by remember { mutableStateOf(true) }
    var pendingApproval by remember { mutableStateOf<PendingTrustApproval?>(null) }
    var pendingRemove by remember { mutableStateOf<CloudStreamPluginEntry?>(null) }

    val tabs = listOf("Installed", "Available", "Repositories")

    // Accurate counts: Active = installed AND actually has at least one registered provider.
    val installedAll = remember(state.plugins) { state.plugins.filter { it.isDownloaded } }
    val activeCount = remember(installedAll, state.animeSources) {
        installedAll.count { plugin ->
            state.animeSources.any { it.extensionPackage == "cloudstream.${plugin.stableKey}" }
        }
    }

    // Resolve curated recommendations strictly once against dynamic repository/installed plugins.
    val resolvedRecommendations = remember(state.plugins) {
        resolveRecommendations(state.plugins)
    }
    val recommendedKeys = remember(resolvedRecommendations) {
        resolvedRecommendations.mapNotNull { it.plugin?.stableKey }.toSet()
    }

    val installedRecommended = remember(resolvedRecommendations, filterQuery) {
        resolvedRecommendations.filter { rec ->
            val p = rec.plugin ?: return@filter false
            p.isDownloaded && matchesPluginFilter(p, filterQuery)
        }
    }
    val otherInstalled = remember(installedAll, recommendedKeys, filterQuery) {
        installedAll.filter { it.stableKey !in recommendedKeys && matchesPluginFilter(it, filterQuery) }
    }

    val availableRecommended = remember(resolvedRecommendations, filterQuery) {
        val q = filterQuery.trim()
        resolvedRecommendations.filter { rec ->
            val p = rec.plugin
            if (p != null) {
                !p.isDownloaded && matchesPluginFilter(p, filterQuery)
            } else {
                q.isEmpty() || rec.spec.displayName.contains(q, ignoreCase = true)
            }
        }
    }
    val otherAvailable = remember(state.plugins, recommendedKeys, filterQuery) {
        state.plugins.filter {
            !it.isDownloaded && it.stableKey !in recommendedKeys && matchesPluginFilter(it, filterQuery)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
    ) {
        OtakuPageHeader(
            title = "Extensions",
            subtitle = "${installedAll.size} installed · $activeCount active",
            onBack = onBack,
            trailing = {
                OtakuIconButton(
                    onClick = {
                        state.repositories.firstOrNull()?.let { onRefreshRepo(it.url) }
                    },
                    enabled = !state.isExtensionsBusy && state.repositories.isNotEmpty(),
                    icon = OtakuIcons.Refresh,
                    contentDescription = "Refresh repositories",
                    containerColor = OtakuColors.Surface,
                    borderColor = OtakuColors.Border,
                    visualSize = 38.dp,
                    iconSize = OtakuMetrics.IconAction
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = OtakuMetrics.ScreenHorizontal,
                    end = OtakuMetrics.ScreenHorizontal,
                    top = OtakuMetrics.Space8,
                    bottom = OtakuMetrics.Space8
                ),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
        ) {
            if (state.isExtensionsBusy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = OtakuColors.Accent,
                    trackColor = OtakuColors.Border
                )
            }

            if (showHelper && selectedTab != 2) {
                ExtensionsHelperBanner(onDismiss = { showHelper = false })
            }

            OtakuSegmentedControl(
                options = tabs,
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it }
            )

            if (selectedTab != 2) {
                OtakuSearchField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = "Search extensions..."
                )
            }
        }

        when (selectedTab) {
            0 -> {
                if (installedRecommended.isEmpty() && otherInstalled.isEmpty()) {
                    OtakuEmptyState(
                        title = if (filterQuery.isNotBlank()) "No matching extensions" else "No extensions installed",
                        description = if (filterQuery.isNotBlank()) {
                            "No installed extensions matched \"${filterQuery.trim()}\"."
                        } else {
                            "Install and load an extension from Available to start watching."
                        },
                        actionLabel = if (filterQuery.isBlank()) "Browse Available" else null,
                        onAction = if (filterQuery.isBlank()) {
                            { selectedTab = 1 }
                        } else null,
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            horizontal = OtakuMetrics.ScreenHorizontal,
                            vertical = OtakuMetrics.Space4
                        ),
                        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (installedRecommended.isNotEmpty()) {
                            item(key = "inst_rec_hdr") {
                                ExtensionSectionHeader(title = "Recommended", subtitle = "Yipyip Picks")
                            }
                            items(installedRecommended, key = { "inst_rec:${it.spec.displayName}" }) { rec ->
                                val plugin = rec.plugin ?: return@items
                                val srcCount = state.animeSources.count {
                                    it.extensionPackage == "cloudstream.${plugin.stableKey}"
                                }
                                ExtensionPluginCard(
                                    plugin = plugin,
                                    sourceCount = srcCount,
                                    busy = state.isExtensionsBusy,
                                    recommendationBadge = if (rec.spec.isTopPick) "Top Pick" else "Recommended",
                                    onInstallAndLoad = {
                                        pendingApproval = PendingTrustApproval(plugin, isUpdate = false)
                                    },
                                    onUpdate = {
                                        pendingApproval = PendingTrustApproval(plugin, isUpdate = true)
                                    },
                                    onApproveAndLoad = { onApproveAndLoad(plugin.stableKey) },
                                    onUnload = { onUnload(plugin.stableKey) },
                                    onRemove = { pendingRemove = plugin }
                                )
                            }
                        }

                        if (otherInstalled.isNotEmpty()) {
                            if (installedRecommended.isNotEmpty()) {
                                item(key = "inst_other_hdr") {
                                    ExtensionSectionHeader(
                                        title = "Other Installed",
                                        modifier = Modifier.padding(top = OtakuMetrics.Space8)
                                    )
                                }
                            }
                            items(otherInstalled, key = { it.stableKey }) { plugin ->
                                val srcCount = state.animeSources.count {
                                    it.extensionPackage == "cloudstream.${plugin.stableKey}"
                                }
                                ExtensionPluginCard(
                                    plugin = plugin,
                                    sourceCount = srcCount,
                                    busy = state.isExtensionsBusy,
                                    recommendationBadge = null,
                                    onInstallAndLoad = {
                                        pendingApproval = PendingTrustApproval(plugin, isUpdate = false)
                                    },
                                    onUpdate = {
                                        pendingApproval = PendingTrustApproval(plugin, isUpdate = true)
                                    },
                                    onApproveAndLoad = { onApproveAndLoad(plugin.stableKey) },
                                    onUnload = { onUnload(plugin.stableKey) },
                                    onRemove = { pendingRemove = plugin }
                                )
                            }
                        }

                        item { Spacer(Modifier.height(OtakuMetrics.Space24)) }
                    }
                }
            }
            1 -> {
                if (availableRecommended.isEmpty() && otherAvailable.isEmpty()) {
                    OtakuEmptyState(
                        title = if (state.repositories.isEmpty()) "No repository configured" else "No available extensions",
                        description = if (state.repositories.isEmpty()) {
                            "Check your connection or refresh the default repository."
                        } else {
                            "All matching extensions are already installed, or the catalog is refreshing."
                        },
                        actionLabel = "View Repositories",
                        onAction = { selectedTab = 2 },
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            horizontal = OtakuMetrics.ScreenHorizontal,
                            vertical = OtakuMetrics.Space4
                        ),
                        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (availableRecommended.isNotEmpty()) {
                            item(key = "avail_rec_hdr") {
                                ExtensionSectionHeader(title = "Recommended", subtitle = "Yipyip Picks")
                            }
                            items(availableRecommended, key = { "avail_rec:${it.spec.displayName}" }) { rec ->
                                val plugin = rec.plugin
                                val badge = if (rec.spec.isTopPick) "Top Pick" else "Recommended"
                                if (plugin != null) {
                                    ExtensionPluginCard(
                                        plugin = plugin,
                                        sourceCount = 0,
                                        busy = state.isExtensionsBusy,
                                        recommendationBadge = badge,
                                        onInstallAndLoad = {
                                            pendingApproval = PendingTrustApproval(plugin, isUpdate = false)
                                        },
                                        onUpdate = {
                                            pendingApproval = PendingTrustApproval(plugin, isUpdate = true)
                                        },
                                        onApproveAndLoad = { onApproveAndLoad(plugin.stableKey) },
                                        onUnload = { onUnload(plugin.stableKey) },
                                        onRemove = { pendingRemove = plugin }
                                    )
                                } else {
                                    UnavailableRecommendationCard(
                                        spec = rec.spec,
                                        recommendationBadge = badge
                                    )
                                }
                            }
                        }

                        if (otherAvailable.isNotEmpty()) {
                            if (availableRecommended.isNotEmpty()) {
                                item(key = "avail_other_hdr") {
                                    ExtensionSectionHeader(
                                        title = "More Extensions",
                                        modifier = Modifier.padding(top = OtakuMetrics.Space8)
                                    )
                                }
                            }
                            items(otherAvailable, key = { it.stableKey }) { plugin ->
                                ExtensionPluginCard(
                                    plugin = plugin,
                                    sourceCount = 0,
                                    busy = state.isExtensionsBusy,
                                    recommendationBadge = null,
                                    onInstallAndLoad = {
                                        pendingApproval = PendingTrustApproval(plugin, isUpdate = false)
                                    },
                                    onUpdate = {
                                        pendingApproval = PendingTrustApproval(plugin, isUpdate = true)
                                    },
                                    onApproveAndLoad = { onApproveAndLoad(plugin.stableKey) },
                                    onUnload = { onUnload(plugin.stableKey) },
                                    onRemove = { pendingRemove = plugin }
                                )
                            }
                        }

                        item { Spacer(Modifier.height(OtakuMetrics.Space24)) }
                    }
                }
            }
            2 -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        horizontal = OtakuMetrics.ScreenHorizontal,
                        vertical = OtakuMetrics.Space4
                    ),
                    verticalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Surface(
                            color = OtakuColors.Surface,
                            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                            border = BorderStroke(0.7.dp, OtakuColors.Border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(OtakuMetrics.CardPadding),
                                verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
                            ) {
                                Text(
                                    text = "Add Repository",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OtakuColors.TextPrimary
                                )
                                OtakuSearchField(
                                    value = state.repoUrlInput,
                                    onValueChange = onRepoUrlChange,
                                    placeholder = "https://.../repo.json",
                                    leadingIcon = null,
                                    imeAction = ImeAction.Done,
                                    onSubmit = {
                                        if (!state.isExtensionsBusy && state.repoUrlInput.isNotBlank()) {
                                            onAddRepo()
                                        }
                                    }
                                )
                                OtakuPrimaryButton(
                                    onClick = onAddRepo,
                                    enabled = !state.isExtensionsBusy && state.repoUrlInput.isNotBlank(),
                                    loading = state.isExtensionsBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Add Repo", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    items(state.repositories, key = { it.url }) { repo ->
                        RepositoryItemCard(
                            repo = repo,
                            isDefault = repo.url == CloudStreamRepositoryManager.DEFAULT_RAGHAV_REPO_URL,
                            busy = state.isExtensionsBusy,
                            onRefresh = { onRefreshRepo(repo.url) }
                        )
                    }
                    item { Spacer(Modifier.height(OtakuMetrics.Space24)) }
                }
            }
        }
    }

    // Explicit trust approval sheet before downloading + loading or updating an extension.
    pendingApproval?.let { req ->
        val plugin = req.plugin
        val actionTitle = if (req.isUpdate) "Update & Load ${plugin.name}?" else "Install & Load ${plugin.name}?"
        val actionLabel = if (req.isUpdate) "Update & Load" else "Install & Load"
        OtakuAdaptiveModal(
            title = actionTitle,
            subtitle = "v${plugin.version}${plugin.language?.let { " • $it" }.orEmpty()}",
            onDismiss = { pendingApproval = null },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OtakuOutlinedButton(
                        onClick = { pendingApproval = null },
                        compact = true
                    ) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = {
                            pendingApproval = null
                            onInstallAndLoad(plugin.stableKey)
                        },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(actionLabel, maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Extensions run external provider code inside Yipyip Otaku. The archive will be verified (SHA-256 when provided) and checked for compatibility before loading.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextSecondary
                )
                if (!plugin.expectedFileHash.isNullOrBlank()) {
                    Text(
                        text = "Integrity check: SHA-256 provided",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.StatusSuccess
                    )
                }
                Text(
                    text = "Source: ${plugin.repoUrl}",
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    // Confirmation dialog before deleting a downloaded plugin.
    pendingRemove?.let { plugin ->
        OtakuAdaptiveModal(
            title = "Remove ${plugin.name}?",
            subtitle = "Deletes the downloaded plugin file",
            onDismiss = { pendingRemove = null },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OtakuOutlinedButton(
                        onClick = { pendingRemove = null },
                        compact = true
                    ) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = {
                            pendingRemove = null
                            onRemove(plugin.stableKey)
                        },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Remove", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Text(
                text = "Your library entries, watch history, and AniList metadata will be preserved. You can reinstall this extension anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = OtakuColors.TextSecondary,
                modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8)
            )
        }
    }
}

@Composable
private fun ExtensionsHelperBanner(
    onDismiss: () -> Unit
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.6.dp, OtakuColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = OtakuIcons.Info,
                contentDescription = null,
                tint = OtakuColors.TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "How extensions work",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextPrimary
                )
                Text(
                    text = "Install an extension, then load it to start watching. Unload to disable it without deleting it.",
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextSecondary
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .semantics { contentDescription = "Dismiss tip" }
                    .clickable(role = Role.Button, onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = OtakuIcons.Close,
                    contentDescription = null,
                    tint = OtakuColors.TextMuted,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun ExtensionSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = OtakuColors.TextPrimary
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = OtakuColors.TextMuted
            )
        }
    }
}

@Composable
private fun UnavailableRecommendationCard(
    spec: RecommendedSpec,
    recommendationBadge: String
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.6.dp, OtakuColors.Border.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = OtakuMetrics.CardPadding,
                vertical = OtakuMetrics.CardPaddingCompact
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = spec.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = OtakuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    OtakuBadge(
                        label = recommendationBadge,
                        color = OtakuColors.TextMuted,
                        background = OtakuColors.SurfaceElevated
                    )
                }
                OtakuBadge(label = "Unavailable", color = OtakuColors.TextMuted)
            }
            Text(
                text = "Not found in your configured repositories.",
                style = MaterialTheme.typography.labelSmall,
                color = OtakuColors.TextMuted
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtensionPluginCard(
    plugin: CloudStreamPluginEntry,
    sourceCount: Int,
    busy: Boolean,
    recommendationBadge: String?,
    onInstallAndLoad: () -> Unit,
    onUpdate: () -> Unit,
    onApproveAndLoad: () -> Unit,
    onUnload: () -> Unit,
    onRemove: () -> Unit
) {
    var expanded by remember(plugin.stableKey) { mutableStateOf(false) }
    // A plugin is only truly Loaded/Active when at least one provider is registered.
    val isActive = plugin.isDownloaded && sourceCount > 0
    val isFailed = plugin.loadState == CloudStreamPluginLoadState.FAILED ||
        plugin.loadState == CloudStreamPluginLoadState.INCOMPATIBLE ||
        (plugin.isDownloaded && !isActive && !plugin.lastError.isNullOrBlank())

    val (badgeLabel, badgeColor) = when {
        isActive && plugin.hasUpdate -> "Update Available" to OtakuColors.StatusWarning
        isActive -> "Loaded" to OtakuColors.StatusSuccess
        isFailed -> "Failed" to OtakuColors.StatusError
        plugin.isDownloaded && plugin.hasUpdate -> "Update Available" to OtakuColors.StatusWarning
        plugin.isDownloaded -> "Downloaded" to OtakuColors.TextSecondary
        else -> "Available" to OtakuColors.TextSecondary
    }

    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = OtakuMetrics.CardPadding,
                vertical = OtakuMetrics.CardPaddingCompact
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = OtakuMetrics.Space8)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = plugin.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = OtakuColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!recommendationBadge.isNullOrBlank()) {
                            val isTop = recommendationBadge == "Top Pick"
                            OtakuBadge(
                                label = recommendationBadge,
                                color = if (isTop) OtakuColors.SelectedControlText else OtakuColors.TextSecondary,
                                background = if (isTop) OtakuColors.SelectedControl else OtakuColors.SurfaceElevated
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append("v${plugin.version}")
                            plugin.language?.let { append(" • $it") }
                            if (sourceCount > 0) append(" • $sourceCount active")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (plugin.hasUpdate) OtakuColors.StatusWarning else OtakuColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OtakuBadge(label = badgeLabel, color = badgeColor)
            }

            if (!plugin.description.isNullOrBlank()) {
                Text(
                    text = plugin.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!plugin.lastError.isNullOrBlank()) {
                Surface(
                    color = OtakuColors.SurfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.6.dp, OtakuColors.StatusError.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "Unable to load extension",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = OtakuColors.StatusError
                        )
                        Text(
                            text = humanizeExtensionError(plugin.lastError),
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    isActive -> {
                        OtakuCompactButton(
                            label = "Unload",
                            onClick = onUnload,
                            enabled = !busy
                        )
                        if (plugin.hasUpdate && plugin.downloadUrl.isNotBlank()) {
                            OtakuCompactButton(
                                label = "Update",
                                onClick = onUpdate,
                                primary = true,
                                enabled = !busy
                            )
                        }
                        OtakuTextButton(
                            onClick = onRemove,
                            label = "Remove",
                            color = OtakuColors.TextMuted
                        )
                    }
                    plugin.isDownloaded && plugin.compatibility?.isCompatible == true -> {
                        OtakuCompactButton(
                            label = if (isFailed) "Retry" else "Load",
                            onClick = onApproveAndLoad,
                            primary = true,
                            enabled = !busy
                        )
                        if (plugin.hasUpdate && plugin.downloadUrl.isNotBlank()) {
                            OtakuCompactButton(
                                label = "Update",
                                onClick = onUpdate,
                                enabled = !busy
                            )
                        }
                        OtakuCompactButton(
                            label = "Remove",
                            onClick = onRemove,
                            enabled = !busy
                        )
                    }
                    plugin.isDownloaded -> {
                        OtakuCompactButton(
                            label = "Remove",
                            onClick = onRemove,
                            enabled = !busy
                        )
                    }
                    else -> {
                        OtakuCompactButton(
                            label = "Install & Load",
                            onClick = onInstallAndLoad,
                            primary = true,
                            enabled = !busy && plugin.downloadUrl.isNotBlank(),
                            leadingIcon = OtakuIcons.Download
                        )
                    }
                }
                OtakuTextButton(
                    onClick = { expanded = !expanded },
                    label = if (expanded) "Hide" else "Details",
                    color = OtakuColors.TextMuted
                )
            }

            if (expanded) {
                HorizontalDivider(color = OtakuColors.Border, thickness = 0.6.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "API v${plugin.apiVersion} • ${plugin.internalName}",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted
                    )
                    Text(
                        text = "SHA-256: ${when (plugin.hashVerified) { true -> "Verified"; false -> "Mismatch"; null -> "Not provided" }}",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted
                    )
                    plugin.compatibility?.reason?.let {
                        Text(
                            text = it,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextMuted
                        )
                    }
                    plugin.lastError?.let {
                        Text(
                            text = "Error: $it",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.StatusError
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RepositoryItemCard(
    repo: CloudStreamRepo,
    isDefault: Boolean,
    busy: Boolean,
    onRefresh: () -> Unit
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(OtakuMetrics.CardPadding),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = repo.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = OtakuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isDefault) {
                        OtakuBadge(label = "Default", color = OtakuColors.TextPrimary)
                    }
                }
                OtakuTextButton(
                    onClick = onRefresh,
                    label = "Refresh",
                    enabled = !busy,
                    color = OtakuColors.TextPrimary
                )
            }
            Text(
                text = repo.url,
                style = MaterialTheme.typography.labelSmall,
                color = OtakuColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${repo.pluginCount} plugin(s)",
                style = MaterialTheme.typography.bodySmall,
                color = OtakuColors.TextSecondary
            )
            repo.lastError?.let {
                Text(
                    text = humanizeExtensionError(it),
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.StatusWarning
                )
            }
        }
    }
}

private fun normalizeExtName(raw: String): String =
    raw.lowercase().replace(Regex("[^a-z0-9]"), "")

private fun resolveRecommendations(plugins: List<CloudStreamPluginEntry>): List<ResolvedRecommendation> {
    val usedKeys = mutableSetOf<String>()
    return CURATED_RECOMMENDATIONS.map { spec ->
        val normalizedAliases = (spec.aliases + spec.displayName).map(::normalizeExtName).toSet()
        // Pass 1: exact normalized name / internalName match
        val exact = plugins.firstOrNull { p ->
            p.stableKey !in usedKeys && (
                normalizeExtName(p.name) in normalizedAliases ||
                    normalizeExtName(p.internalName) in normalizedAliases
                )
        }
        // Pass 2: safe fallback for names like "Re:ANIME Provider" or "GoTakuAnime"
        val match = exact ?: plugins.firstOrNull { p ->
            if (p.stableKey in usedKeys) return@firstOrNull false
            val nName = normalizeExtName(p.name)
            val nInternal = normalizeExtName(p.internalName)
            normalizedAliases.any { alias ->
                alias.length >= 5 && (nName == alias || nInternal == alias || nName.startsWith(alias) || nInternal.startsWith(alias))
            }
        }
        if (match != null) usedKeys += match.stableKey
        ResolvedRecommendation(spec = spec, plugin = match)
    }
}

private fun matchesPluginFilter(plugin: CloudStreamPluginEntry, query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return true
    val normQ = normalizeExtName(q)
    return plugin.name.lowercase().contains(q) ||
        plugin.internalName.lowercase().contains(q) ||
        (normQ.isNotEmpty() && normalizeExtName(plugin.name).contains(normQ)) ||
        (plugin.description?.lowercase()?.contains(q) == true) ||
        (plugin.language?.lowercase()?.contains(q) == true)
}

private fun humanizeExtensionError(raw: String): String = when {
    raw.contains("SHA-256 mismatch", ignoreCase = true) ->
        "Checksum verification failed. Loading was blocked for safety."
    raw.contains("requiresResources", ignoreCase = true) ->
        "This extension requires Android resources that aren't supported yet."
    raw.contains("NoClassDefFoundError", ignoreCase = true) ||
        raw.contains("ClassNotFoundException", ignoreCase = true) ->
        "A required runtime component is unavailable. Tap Details for more info."
    raw.contains("No providers registered", ignoreCase = true) ->
        "The extension loaded but did not register any streaming sources."
    raw.contains("HTTP", ignoreCase = true) || raw.contains("timeout", ignoreCase = true) ->
        "Network error while contacting the repository. Tap Retry to try again."
    else -> "Could not activate this extension. Tap Details for technical info."
}
