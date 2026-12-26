package com.jeiziproductions.yipyip.otaku.ui.diagnostic

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSearchField
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuSegmentedControl
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamEngineStatus
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginEntry
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginLoadState
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamRepo
import com.jeiziproductions.yipyip.otaku.core.cloudstream.EngineHealth
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.Capability
import com.jeiziproductions.yipyip.otaku.core.model.CapabilityStatus
import com.jeiziproductions.yipyip.otaku.core.model.DiagnosticRecord
import com.jeiziproductions.yipyip.otaku.core.model.ExtensionLoadStatus
import com.jeiziproductions.yipyip.otaku.core.model.MangaChapter
import com.jeiziproductions.yipyip.otaku.core.model.MangaSummary
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.player.MinimalMedia3Player
import okhttp3.OkHttpClient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BgDark = OtakuColors.Background
private val SurfaceDark = OtakuColors.Surface
private val SurfaceElevated = OtakuColors.SurfaceElevated
private val BorderSubtle = OtakuColors.Border
private val TextPrimary = OtakuColors.TextPrimary
private val TextMuted = OtakuColors.TextMuted
private val StatusPass = OtakuColors.StatusSuccess
private val StatusWarn = OtakuColors.StatusWarning
private val StatusFail = OtakuColors.StatusError

@Composable
fun DiagnosticScreen(
    state: DiagnosticUiState,
    okHttpClient: OkHttpClient,
    onScanExtensions: () -> Unit,
    onApproveAndLoad: (String) -> Unit,
    onUnload: (String) -> Unit,
    onCloudStreamRepoUrlChange: (String) -> Unit,
    onAddCloudStreamRepo: () -> Unit,
    onDownloadCloudStreamPlugin: (String) -> Unit,
    onApproveAndLoadCloudStreamPlugin: (String) -> Unit,
    onUnloadCloudStreamPlugin: (String) -> Unit,
    onRemoveCloudStreamPlugin: (String) -> Unit,
    onSelectSource: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onLoadPopular: () -> Unit,
    onLoadLatest: () -> Unit,
    onOpenAnime: (AnimeSummary) -> Unit,
    onLoadEpisodes: () -> Unit,
    onResolveEpisode: (AnimeEpisode) -> Unit,
    onPlayStream: (StreamCandidate) -> Unit,
    onMedia3State: (String, String?) -> Unit,
    onOpenManga: (MangaSummary) -> Unit,
    onLoadChapters: () -> Unit,
    onLoadPages: (MangaChapter) -> Unit,
    onMangaImageState: (Boolean, String?) -> Unit,
    onClearDiagnostics: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Extensions", "Testing", "Logs")

    Scaffold(containerColor = BgDark) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Compact Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Yipyip Otaku",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Backend Diagnostics • v0.1.0",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    StatusPill(label = state.cloudStreamEngineStatus.health.name, color = healthColor(state.cloudStreamEngineStatus.health))
                }
                if (state.isBusy || state.isScanning || state.isCloudStreamBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        color = TextPrimary,
                        trackColor = BorderSubtle
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark)
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8)
            ) {
                OtakuSegmentedControl(
                    options = tabs,
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }

            when (selectedTab) {
                0 -> OverviewTab(state = state)
                1 -> ExtensionsTab(
                    state = state,
                    onCloudStreamRepoUrlChange = onCloudStreamRepoUrlChange,
                    onAddCloudStreamRepo = onAddCloudStreamRepo,
                    onDownloadCloudStreamPlugin = onDownloadCloudStreamPlugin,
                    onApproveAndLoadCloudStreamPlugin = onApproveAndLoadCloudStreamPlugin,
                    onUnloadCloudStreamPlugin = onUnloadCloudStreamPlugin,
                    onRemoveCloudStreamPlugin = onRemoveCloudStreamPlugin,
                    onScanExtensions = onScanExtensions,
                    onApproveAndLoad = onApproveAndLoad,
                    onUnload = onUnload
                )
                2 -> TestingTab(
                    state = state,
                    okHttpClient = okHttpClient,
                    onSelectSource = onSelectSource,
                    onSearchQueryChange = onSearchQueryChange,
                    onSearch = onSearch,
                    onLoadPopular = onLoadPopular,
                    onLoadLatest = onLoadLatest,
                    onOpenAnime = onOpenAnime,
                    onLoadEpisodes = onLoadEpisodes,
                    onResolveEpisode = onResolveEpisode,
                    onPlayStream = onPlayStream,
                    onMedia3State = onMedia3State,
                    onOpenManga = onOpenManga,
                    onLoadChapters = onLoadChapters,
                    onLoadPages = onLoadPages,
                    onMangaImageState = onMangaImageState
                )
                3 -> LogsTab(
                    state = state,
                    onClearDiagnostics = onClearDiagnostics,
                    onCopy = { label, text -> copyToClipboard(context, label, text) }
                )
            }
        }
    }
}

@Composable
private fun OverviewTab(state: DiagnosticUiState) {
    val es = state.cloudStreamEngineStatus
    val downloadedCount = state.cloudStreamPlugins.count { it.isDownloaded }
    val loadedCount = state.cloudStreamPlugins.count {
        it.loadState == CloudStreamPluginLoadState.LOADED || it.loadState == CloudStreamPluginLoadState.FUNCTIONAL
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        item {
            EngineStatusCard(status = es)
        }

        item {
            BackendSummaryCard(
                repos = state.cloudStreamRepos.size,
                downloaded = downloadedCount,
                loaded = loadedCount,
                sources = state.sources.size
            )
        }

        val primaryError = state.lastErrorMessage ?: es.diagnosticHint
        if (!primaryError.isNullOrBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                    border = BorderStroke(1.dp, StatusFail.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Actionable Issue", fontWeight = FontWeight.SemiBold, color = StatusFail, style = MaterialTheme.typography.labelLarge)
                        Text(humanizeError(primaryError), color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Test Results Checklist", fontWeight = FontWeight.SemiBold, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                    HorizontalDivider(color = BorderSubtle)
                    TestResultRow("Repository Fetch", if (state.cloudStreamRepos.any { it.lastError == null && it.pluginCount > 0 }) "PASS" else "NOT TESTED")
                    TestResultRow("Plugin Download", if (downloadedCount > 0) "PASS" else "NOT TESTED")
                    TestResultRow("Integrity Verification", if (state.cloudStreamPlugins.any { it.hashVerified == true }) "PASS" else "NOT TESTED")
                    TestResultRow("Plugin Initialization", if (loadedCount > 0) "PASS" else if (!es.mainApiInitialized) "BLOCKED" else "NOT TESTED")
                    TestResultRow("Source Registration", if (state.sources.isNotEmpty()) "PASS" else "NOT TESTED")
                    val activeCaps = if (state.selectedSource?.kind == SourceKind.MANGA) state.mangaCapabilities else state.animeCapabilities
                    TestResultRow("Search", (activeCaps[Capability.SEARCH] ?: CapabilityStatus.NOT_TESTED).name)
                    TestResultRow("Details", (activeCaps[Capability.DETAILS] ?: CapabilityStatus.NOT_TESTED).name)
                    TestResultRow("Episodes / Chapters", (activeCaps[Capability.EPISODES_OR_CHAPTERS] ?: CapabilityStatus.NOT_TESTED).name)
                    TestResultRow("Stream / Page Resolution", (activeCaps[Capability.CONTENT_RESOLUTION] ?: CapabilityStatus.NOT_TESTED).name)
                    TestResultRow("Media Playback / Render", (activeCaps[Capability.CONTENT_RENDERING] ?: CapabilityStatus.NOT_TESTED).name)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun EngineStatusCard(status: CloudStreamEngineStatus) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("CloudStream Engine", fontWeight = FontWeight.SemiBold, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                StatusPill(status.health.name, healthColor(status.health))
            }
            HorizontalDivider(color = BorderSubtle)
            TestResultRow("Host Runtime", if (status.hostRuntimeAvailable) "PASS" else "BLOCKED")
            TestResultRow("Kotlin Runtime", if (status.kotlinRuntimeClassesPresent) "PASS" else "BLOCKED")
            TestResultRow("Crypto Dependency", if (status.cryptographyDependencyAvailable) "PASS" else "BLOCKED")
            TestResultRow("Crypto Provider", if (status.cryptographyProviderRegistered) "PASS" else "BLOCKED")
            TestResultRow("Crypto Self-Test", if (status.cryptographySelfTestPassed) "PASS" else "FAIL")
            TestResultRow("Kotlin Reflection", if (status.kotlinReflectionFunctional) "PASS" else "BLOCKED")
            TestResultRow("Plugin Loader", if (status.pluginLoaderInitialized) "PASS" else "BLOCKED")
            TestResultRow("MainAPIKt Init", if (status.mainApiInitialized) "PASS" else "BLOCKED")
            TestResultRow("Extractor Registry", if (status.extractorRegistryInitialized) "PASS (${status.registeredExtractors})" else "BLOCKED")
            Text(
                text = "Build: ${status.buildType.ifBlank { "unknown" }}${if (status.isDebugBuild) " (debug)" else " (release)"}",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            Text(
                text = "ClassLoader: ${status.classLoaderChain.ifBlank { status.classLoaderName.ifBlank { "unknown" } }}" +
                    if (status.isInMemoryFastDeploy) " (fast-deploy)" else "",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun BackendSummaryCard(repos: Int, downloaded: Int, loaded: Int, sources: Int) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricTile("Repos", repos.toString(), Modifier.weight(1f))
        MetricTile("Downloaded", downloaded.toString(), Modifier.weight(1f))
        MetricTile("Loaded", loaded.toString(), Modifier.weight(1f))
        MetricTile("Sources", sources.toString(), Modifier.weight(1f))
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        }
    }
}

@Composable
private fun ExtensionsTab(
    state: DiagnosticUiState,
    onCloudStreamRepoUrlChange: (String) -> Unit,
    onAddCloudStreamRepo: () -> Unit,
    onDownloadCloudStreamPlugin: (String) -> Unit,
    onApproveAndLoadCloudStreamPlugin: (String) -> Unit,
    onUnloadCloudStreamPlugin: (String) -> Unit,
    onRemoveCloudStreamPlugin: (String) -> Unit,
    onScanExtensions: () -> Unit,
    onApproveAndLoad: (String) -> Unit,
    onUnload: (String) -> Unit
) {
    var expandedRepoUrl by remember { mutableStateOf<String?>(null) }
    var showMangaSection by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(OtakuMetrics.CardPadding), verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)) {
                    Text("Add CloudStream Repository", fontWeight = FontWeight.SemiBold, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                    OtakuSearchField(
                        value = state.cloudStreamRepoUrlInput,
                        onValueChange = onCloudStreamRepoUrlChange,
                        placeholder = "https://.../repo.json",
                        leadingIcon = null
                    )
                    OtakuPrimaryButton(
                        onClick = onAddCloudStreamRepo,
                        enabled = !state.isCloudStreamBusy && state.cloudStreamRepoUrlInput.isNotBlank(),
                        loading = state.isCloudStreamBusy,
                        compact = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add Repo", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        if (state.cloudStreamRepos.isEmpty()) {
            item {
                Text(
                    "No repositories configured yet. Add a CloudStream repo.json URL above.",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }

        items(state.cloudStreamRepos, key = { it.url }) { repo ->
            val repoPlugins = state.cloudStreamPlugins.filter { it.repoUrl == repo.url }
            val isExpanded = expandedRepoUrl == repo.url || state.cloudStreamRepos.size == 1
            RepositoryCard(
                repo = repo,
                downloadedCount = repoPlugins.count { it.isDownloaded },
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedRepoUrl = if (expandedRepoUrl == repo.url) null else repo.url
                },
                onRefresh = {
                    onCloudStreamRepoUrlChange(repo.url)
                    onAddCloudStreamRepo()
                }
            )
            if (isExpanded) {
                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    repoPlugins.forEach { plugin ->
                        PluginCard(
                            plugin = plugin,
                            busy = state.isCloudStreamBusy,
                            onDownload = { onDownloadCloudStreamPlugin(plugin.stableKey) },
                            onLoad = { onApproveAndLoadCloudStreamPlugin(plugin.stableKey) },
                            onUnload = { onUnloadCloudStreamPlugin(plugin.stableKey) },
                            onRemove = { onRemoveCloudStreamPlugin(plugin.stableKey) }
                        )
                    }
                }
            }
        }

        // Collapsible Manga APKs section (Mihon)
        item {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = BorderSubtle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showMangaSection = !showMangaSection }
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Manga Extensions (Mihon APKs: ${state.scanSummary.detectedPackages})",
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(if (showMangaSection) "Hide" else "Show", color = TextMuted, style = MaterialTheme.typography.labelSmall)
            }
            if (showMangaSection) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OtakuCompactButton(
                        label = "Scan Installed APKs",
                        onClick = onScanExtensions,
                        enabled = !state.isScanning
                    )
                    Text(
                        "Scanned: ${state.scanSummary.totalPackagesScanned} • Detected: ${state.scanSummary.detectedPackages} • Compatible: ${state.scanSummary.compatibleExtensions} • Loaded: ${state.scanSummary.loadedExtensions}",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    state.scanSummary.packageVisibilityNote?.let {
                        Text(it, color = StatusWarn, style = MaterialTheme.typography.bodySmall)
                    }
                    state.extensions.forEach { ext ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("${ext.appName} v${ext.versionName}", color = TextPrimary, fontWeight = FontWeight.Medium)
                                Text("${ext.extensionType} • ${ext.compatibility.status} • ${ext.loadStatus}", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                                ext.lastError?.let { Text(humanizeError(it), color = StatusFail, style = MaterialTheme.typography.bodySmall) }
                                if (ext.loadStatus == ExtensionLoadStatus.LOADED) {
                                    OtakuTextButton(onClick = { onUnload(ext.packageName) }, label = "Unload", color = TextPrimary)
                                } else if (ext.compatibility.isCompatible) {
                                    OtakuTextButton(onClick = { onApproveAndLoad(ext.packageName) }, label = "Load", color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun RepositoryCard(
    repo: CloudStreamRepo,
    downloadedCount: Int,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onRefresh: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleExpand)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(repo.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                StatusPill(if (repo.lastError == null) "OK" else "ERR", if (repo.lastError == null) StatusPass else StatusFail)
            }
            Text(repo.url, color = TextMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${repo.pluginCount} plugins • $downloadedCount downloaded", color = TextMuted, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OtakuTextButton(onClick = onRefresh, label = "Refresh", color = TextPrimary)
                    OtakuTextButton(
                        onClick = onToggleExpand,
                        label = if (isExpanded) "Collapse" else "Expand",
                        color = TextMuted
                    )
                }
            }
            repo.lastError?.let {
                Text(humanizeError(it), color = StatusFail, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun PluginCard(
    plugin: CloudStreamPluginEntry,
    busy: Boolean,
    onDownload: () -> Unit,
    onLoad: () -> Unit,
    onUnload: () -> Unit,
    onRemove: () -> Unit
) {
    var showDetails by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${plugin.name} v${plugin.version}", color = TextPrimary, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${plugin.language ?: "all"} • ${if (plugin.isDownloaded) "Downloaded" else "Available"} • ${plugin.loadState}" +
                            if (plugin.hasUpdate) " • Update available" else "",
                        color = if (plugin.hasUpdate) StatusWarn else TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                StatusPill(
                    label = when (plugin.loadState) {
                        CloudStreamPluginLoadState.FUNCTIONAL -> "FUNC"
                        CloudStreamPluginLoadState.LOADED -> "LOADED"
                        CloudStreamPluginLoadState.ARCHIVE_VALID, CloudStreamPluginLoadState.DOWNLOADED -> "VALID"
                        CloudStreamPluginLoadState.FAILED, CloudStreamPluginLoadState.INCOMPATIBLE -> "ERROR"
                        else -> "NEW"
                    },
                    color = when (plugin.loadState) {
                        CloudStreamPluginLoadState.LOADED, CloudStreamPluginLoadState.FUNCTIONAL -> StatusPass
                        CloudStreamPluginLoadState.ARCHIVE_VALID, CloudStreamPluginLoadState.DOWNLOADED -> StatusWarn
                        CloudStreamPluginLoadState.FAILED, CloudStreamPluginLoadState.INCOMPATIBLE -> StatusFail
                        else -> TextMuted
                    }
                )
            }

            plugin.lastError?.let {
                Text(humanizeError(it), color = StatusFail, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
                when {
                    plugin.loadState == CloudStreamPluginLoadState.LOADED ||
                        plugin.loadState == CloudStreamPluginLoadState.FUNCTIONAL -> {
                        OtakuCompactButton(label = "Unload", onClick = onUnload)
                    }
                    plugin.isDownloaded && plugin.compatibility?.isCompatible == true -> {
                        OtakuCompactButton(
                            label = "Load",
                            onClick = onLoad,
                            primary = true,
                            enabled = !busy
                        )
                        OtakuCompactButton(label = "Remove", onClick = onRemove)
                    }
                    plugin.isDownloaded -> {
                        OtakuCompactButton(label = "Remove", onClick = onRemove)
                    }
                    else -> {
                        OtakuCompactButton(
                            label = "Download",
                            onClick = onDownload,
                            primary = true,
                            enabled = !busy && plugin.downloadUrl.isNotBlank()
                        )
                    }
                }
                OtakuTextButton(
                    onClick = { showDetails = !showDetails },
                    label = if (showDetails) "Hide" else "Details",
                    color = TextMuted
                )
            }

            if (showDetails) {
                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Key: ${plugin.stableKey}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("Internal: ${plugin.internalName} • API: ${plugin.apiVersion}${plugin.installedVersion?.let { " • Installed: v$it" }.orEmpty()}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("Entry: ${plugin.manifest?.pluginClassName ?: "-"}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("SHA-256: ${when (plugin.hashVerified) { true -> "VERIFIED"; false -> "MISMATCH"; null -> "NOT CHECKED" }} ${plugin.actualSha256?.take(16).orEmpty()}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    plugin.compatibility?.let { c ->
                        if (c.referencedLibraries.isNotEmpty()) {
                            Text("Libs: ${c.referencedLibraries.joinToString(", ")}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        if (c.referencedRuntimeSymbols.isNotEmpty()) {
                            Text("Symbols: ${c.referencedRuntimeSymbols.joinToString(", ")}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                    plugin.lastError?.let {
                        Text("Raw: $it", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = StatusFail)
                    }
                }
            }
        }
    }
}

@Composable
private fun TestingTab(
    state: DiagnosticUiState,
    okHttpClient: OkHttpClient,
    onSelectSource: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onLoadPopular: () -> Unit,
    onLoadLatest: () -> Unit,
    onOpenAnime: (AnimeSummary) -> Unit,
    onLoadEpisodes: () -> Unit,
    onResolveEpisode: (AnimeEpisode) -> Unit,
    onPlayStream: (StreamCandidate) -> Unit,
    onMedia3State: (String, String?) -> Unit,
    onOpenManga: (MangaSummary) -> Unit,
    onLoadChapters: () -> Unit,
    onLoadPages: (MangaChapter) -> Unit,
    onMangaImageState: (Boolean, String?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        item {
            SourceSelector(state = state, onSelectSource = onSelectSource)
        }

        item {
            SourceTestPanel(
                state = state,
                onSearchQueryChange = onSearchQueryChange,
                onSearch = onSearch,
                onLoadPopular = onLoadPopular,
                onLoadLatest = onLoadLatest
            )
        }

        if (state.selectedSource?.kind == SourceKind.ANIME) {
            items(state.animeResults, key = { it.id }) { anime ->
                MediaResultCard(title = anime.title, subtitle = "${state.selectedSource.name} • Anime", posterUrl = anime.thumbnailUrl) {
                    onOpenAnime(anime)
                }
            }
            state.animeDetails?.let { details ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(details.title, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            details.status?.let { Text("Status: $it", color = TextMuted, style = MaterialTheme.typography.labelSmall) }
                            details.description?.let { Text(it.take(260), color = TextMuted, style = MaterialTheme.typography.bodySmall) }
                            OtakuPrimaryButton(
                                onClick = onLoadEpisodes,
                                enabled = !state.isBusy,
                                compact = true
                            ) { Text("Load Episodes", maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
            items(state.episodes, key = { it.id }) { ep ->
                OtakuOutlinedButton(onClick = { onResolveEpisode(ep) }, compact = true, modifier = Modifier.fillMaxWidth()) {
                    Text(ep.name, maxLines = 1, overflow = TextOverflow.Ellipsis, color = TextPrimary)
                }
            }
            items(state.streamCandidates) { stream ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${stream.quality} • ${stream.streamType}", color = TextPrimary, fontWeight = FontWeight.Medium)
                            Text("Subtitles: ${stream.subtitles.size} • Headers: ${stream.headers.size}", color = TextMuted, style = MaterialTheme.typography.labelSmall)
                        }
                        OtakuCompactButton(
                            label = "Play",
                            onClick = { onPlayStream(stream) },
                            primary = true
                        )
                    }
                }
            }
            if (state.showPlayer && state.selectedStream != null) {
                item {
                    MinimalMedia3Player(
                        candidate = state.selectedStream,
                        okHttpClient = okHttpClient,
                        onPlaybackStateChange = onMedia3State
                    )
                }
            }
        }

        if (state.selectedSource?.kind == SourceKind.MANGA) {
            items(state.mangaResults, key = { it.id }) { manga ->
                MediaResultCard(title = manga.title, subtitle = "${state.selectedSource.name} • Manga", posterUrl = manga.thumbnailUrl) {
                    onOpenManga(manga)
                }
            }
            state.mangaDetails?.let { details ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(details.title, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            details.description?.let { Text(it.take(260), color = TextMuted, style = MaterialTheme.typography.bodySmall) }
                            OtakuPrimaryButton(
                                onClick = onLoadChapters,
                                enabled = !state.isBusy,
                                compact = true
                            ) { Text("Load Chapters", maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
            items(state.chapters, key = { it.id }) { ch ->
                OtakuOutlinedButton(onClick = { onLoadPages(ch) }, compact = true, modifier = Modifier.fillMaxWidth()) {
                    Text(ch.name, maxLines = 1, overflow = TextOverflow.Ellipsis, color = TextPrimary)
                }
            }
            if (state.pages.isNotEmpty()) {
                item {
                    Text("Pages loaded: ${state.pages.size} • ${state.mangaPageRenderStatus.orEmpty()}", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    val firstPage = state.pages.firstOrNull { !it.imageUrl.isNullOrBlank() }
                    if (firstPage?.imageUrl != null) {
                        val context = LocalContext.current
                        val request = ImageRequest.Builder(context)
                            .data(firstPage.imageUrl)
                            .apply {
                                if (firstPage.headers.isNotEmpty()) {
                                    val nh = NetworkHeaders.Builder().apply {
                                        firstPage.headers.forEach { (k, v) -> set(k, v) }
                                    }.build()
                                    httpHeaders(nh)
                                }
                            }
                            .build()
                        AsyncImage(
                            model = request,
                            contentDescription = "First manga page",
                            contentScale = ContentScale.FillWidth,
                            onSuccess = { onMangaImageState(true, null) },
                            onError = { err -> onMangaImageState(false, err.result.throwable.message) },
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SourceSelector(state: DiagnosticUiState, onSelectSource: (String) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Selected Source", fontWeight = FontWeight.SemiBold, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
            if (state.sources.isEmpty()) {
                Text("No registered sources yet. Load a compatible extension in the Extensions tab.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
            } else {
                state.sources.forEach { src ->
                    val selected = state.selectedSource?.id == src.id
                    OtakuOutlinedButton(
                        onClick = { onSelectSource(src.id) },
                        compact = true,
                        borderColor = if (selected) TextPrimary else BorderSubtle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "${if (selected) "● " else ""}${src.name} (${src.kind} • ${src.language})",
                            color = if (selected) TextPrimary else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceTestPanel(
    state: DiagnosticUiState,
    onSearchQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onLoadPopular: () -> Unit,
    onLoadLatest: () -> Unit
) {
    val src = state.selectedSource
    val hasPopular = src?.supportsPopular == true
    val hasMainPage = src?.supportsMainPage == true
    val hasLatest = src?.supportsLatest == true

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OtakuSearchField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = "Search query..."
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OtakuCompactButton(
                    label = "Search",
                    onClick = onSearch,
                    primary = true,
                    enabled = src != null && !state.isBusy
                )
                OtakuCompactButton(
                    label = if (!hasPopular && hasMainPage) "Main Page" else "Popular",
                    onClick = onLoadPopular,
                    enabled = (hasPopular || hasMainPage) && !state.isBusy
                )
                OtakuCompactButton(
                    label = "Latest",
                    onClick = onLoadLatest,
                    enabled = hasLatest && !state.isBusy
                )
            }
            if (src != null && !hasPopular && !hasMainPage) {
                Text("Main Page / Popular not declared by ${src.name}.", color = TextMuted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun MediaResultCard(
    title: String,
    subtitle: String,
    posterUrl: String?,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = posterUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp, 62.dp).clip(RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = TextPrimary, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = TextMuted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun LogsTab(
    state: DiagnosticUiState,
    onClearDiagnostics: () -> Unit,
    onCopy: (String, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OtakuCompactButton(label = "Clear Logs", onClick = onClearDiagnostics)
                OtakuCompactButton(
                    label = "Copy Error",
                    onClick = {
                        val firstErr = state.diagnostics.firstOrNull { !it.succeeded }?.failureReason
                            ?: state.lastErrorMessage
                            ?: "No error recorded"
                        onCopy("Error", firstErr)
                    }
                )
                OtakuCompactButton(
                    label = "Copy Report",
                    onClick = {
                        val report = buildDiagnosticReport(state)
                        onCopy("Diagnostic Report", report)
                    }
                )
            }
        }

        if (state.diagnostics.isEmpty()) {
            item {
                Text("No current-process logs recorded yet.", color = TextMuted, style = MaterialTheme.typography.bodySmall)
            }
        } else {
            item {
                Text("Current process session (${state.diagnostics.size} events)", color = TextMuted, style = MaterialTheme.typography.labelSmall)
            }
        }

        items(state.diagnostics.take(40)) { rec ->
            DiagnosticLogItem(rec)
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun DiagnosticLogItem(rec: DiagnosticRecord) {
    var expanded by remember { mutableStateOf(false) }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    Card(
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${timeFmt.format(Date(rec.timestampMs))} • ${rec.operation}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(if (rec.succeeded) "OK" else "FAIL", if (rec.succeeded) StatusPass else StatusFail)
            }
            Text(
                "${rec.extensionPackage ?: rec.sourceName ?: "-"} • ${rec.durationMs}ms • ${rec.errorCategory ?: "OK"}",
                color = TextMuted,
                style = MaterialTheme.typography.labelSmall
            )
            if (expanded) {
                HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    "api=${rec.apiVersion ?: "-"} count=${rec.resultCount ?: "-"} http=${rec.httpStatus ?: "-"}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                rec.failureReason?.let {
                    Text(it, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall, color = StatusFail)
                }
            }
        }
    }
}

@Composable
private fun TestResultRow(label: String, status: String) {
    val color = when {
        status.startsWith("PASS") -> StatusPass
        status.startsWith("BLOCKED") -> StatusWarn
        status.startsWith("FAIL") -> StatusFail
        else -> TextMuted
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = TextPrimary, style = MaterialTheme.typography.bodySmall)
        Text(status, color = color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun StatusPill(label: String, color: Color) {
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
            Text(label, color = color, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        }
    }
}

private fun healthColor(health: EngineHealth): Color = when (health) {
    EngineHealth.READY -> StatusPass
    EngineHealth.DEGRADED -> StatusWarn
    EngineHealth.BLOCKED -> StatusFail
    EngineHealth.NOT_TESTED -> TextMuted
}

private fun humanizeError(raw: String): String = when {
    raw.contains("KotlinReflectionNotSupportedError", ignoreCase = true) ||
        raw.contains("kotlin-reflect.jar", ignoreCase = true) ->
        "Kotlin reflection is unavailable in the current development runtime. Tap Logs for details."
    raw.contains("ClassNotFoundException", ignoreCase = true) ->
        "Plugin initialization failed because a required class could not be loaded. Tap Details for details."
    raw.contains("MainAPIKt", ignoreCase = true) ->
        "CloudStream MainAPIKt failed initialization (often caused by missing kotlin-reflect resources in fast-deploy)."
    raw.contains("SHA-256 mismatch", ignoreCase = true) ->
        "Downloaded plugin failed SHA-256 integrity verification and was rejected."
    else -> raw.take(220)
}

private fun buildDiagnosticReport(state: DiagnosticUiState): String = buildString {
    val es = state.cloudStreamEngineStatus
    appendLine("Yipyip Otaku v0.1.0 Diagnostic Report")
    appendLine("Build: type=${es.buildType} debug=${es.isDebugBuild} fastDeploy=${es.isInMemoryFastDeploy}")
    appendLine("Engine: health=${es.health} runtime=${es.hostRuntimeAvailable} kotlin=${es.kotlinRuntimeClassesPresent} crypto=${es.cryptographyProviderRegistered}/${es.cryptographySelfTestPassed} reflect=${es.kotlinReflectionFunctional} loader=${es.pluginLoaderInitialized} mainApi=${es.mainApiInitialized} extractors=${es.extractorRegistryInitialized}")
    appendLine("ClassLoader: ${es.classLoaderChain.ifBlank { es.classLoaderName }}")
    appendLine("Repos=${state.cloudStreamRepos.size} Plugins=${state.cloudStreamPlugins.size} Sources=${state.sources.size}")
    state.diagnostics.take(15).forEach { r ->
        appendLine("[${if (r.succeeded) "OK" else "FAIL"}] ${r.operation} ${r.durationMs}ms pkg=${r.extensionPackage ?: "-"} err=${r.errorCategory ?: "-"} ${r.failureReason?.take(160).orEmpty()}")
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
