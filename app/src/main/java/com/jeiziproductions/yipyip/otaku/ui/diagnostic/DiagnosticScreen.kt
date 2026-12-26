package com.jeiziproductions.yipyip.otaku.ui.diagnostic

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.jeiziproductions.yipyip.otaku.core.model.Capability
import com.jeiziproductions.yipyip.otaku.core.model.CapabilityStatus
import com.jeiziproductions.yipyip.otaku.core.model.ExtensionLoadStatus
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.player.MinimalMedia3Player
import okhttp3.OkHttpClient

/**
 * Minimal backend diagnostic UI for Phase 1 testing through Kodok.
 * Deliberately unpolished — validates discovery, loading, routing, resolution, Media3 playback,
 * and manga page rendering without any fake/placeholder data.
 */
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
    onOpenAnime: (com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary) -> Unit,
    onLoadEpisodes: () -> Unit,
    onResolveEpisode: (com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode) -> Unit,
    onPlayStream: (com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate) -> Unit,
    onMedia3State: (String, String?) -> Unit,
    onOpenManga: (com.jeiziproductions.yipyip.otaku.core.model.MangaSummary) -> Unit,
    onLoadChapters: () -> Unit,
    onLoadPages: (com.jeiziproductions.yipyip.otaku.core.model.MangaChapter) -> Unit,
    onMangaImageState: (Boolean, String?) -> Unit,
    onClearDiagnostics: () -> Unit
) {
    Scaffold { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Yipyip Otaku v0.1.0 — Backend Diagnostics",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (state.isBusy || state.isScanning) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                }
                state.lastStatusMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
                }
                state.lastErrorMessage?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            // ANIME EXTENSIONS (CloudStream)
            item {
                SectionHeader("ANIME EXTENSIONS (CloudStream Repositories)")
                if (state.isCloudStreamBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp))
                }
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    val es = state.cloudStreamEngineStatus
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Engine Status", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "ENGINE: runtime=${if (es.hostRuntimeAvailable) "PASS" else "FAIL"} | " +
                                "kotlin-reflect=${if (es.kotlinReflectionFunctional) "PASS" else "FAIL"} | " +
                                "loader=${if (es.pluginLoaderInitialized) "PASS" else "FAIL"} | " +
                                "MainAPIKt=${if (es.mainApiInitialized) "PASS" else "FAIL"} | " +
                                "providers=${es.registeredProviders}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "REPOSITORY: repos=${state.cloudStreamRepos.size} | " +
                                "discovered=${state.cloudStreamPlugins.size} | " +
                                "downloaded=${state.cloudStreamPlugins.count { it.isDownloaded }} | " +
                                "compatible=${state.cloudStreamPlugins.count { it.compatibility?.isCompatible == true }}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (es.missingComponents.isNotEmpty()) {
                            Text(
                                "Missing: ${es.missingComponents.joinToString(", ")}",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        es.diagnosticHint?.let { hint ->
                            Text(hint, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Text(
                    text = "CloudStream stores plugins privately inside its own app sandbox. " +
                        "Enter a repository JSON URL below to inspect metadata and validate .cs3 compatibility independently.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = state.cloudStreamRepoUrlInput,
                    onValueChange = onCloudStreamRepoUrlChange,
                    label = { Text("CloudStream repo.json URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Button(
                        onClick = onAddCloudStreamRepo,
                        enabled = !state.isCloudStreamBusy && state.cloudStreamRepoUrlInput.isNotBlank()
                    ) {
                        Text("Add & Fetch Repo")
                    }
                }
            }

            items(state.cloudStreamRepos, key = { it.url }) { repo ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Repo: ${repo.name} (${repo.pluginCount} plugins)", fontWeight = FontWeight.SemiBold)
                        Text("URL: ${repo.url}", style = MaterialTheme.typography.bodySmall)
                        repo.lastError?.let {
                            Text("Error: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            items(state.cloudStreamPlugins, key = { "${it.repoUrl}:${it.internalName}" }) { plugin ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${plugin.name} (v${plugin.version}, API ${plugin.apiVersion})", fontWeight = FontWeight.SemiBold)
                        Text("Internal: ${plugin.internalName} | Lang: ${plugin.language ?: "-"} | Types: ${plugin.tvTypes.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        Text("State: ${plugin.loadState} | Downloaded in Yipyip Otaku: ${plugin.isDownloaded} | SHA-256: ${when (plugin.hashVerified) { true -> "PASS"; false -> "FAIL"; null -> if (plugin.actualSha256 != null) "COMPUTED" else "NOT_TESTED" }}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Stages: download=${plugin.stages.downloadSuccessful} | " +
                                "validated=${plugin.stages.fileValidated} | " +
                                "runtime=${plugin.stages.runtimeAvailable} | " +
                                "init=${plugin.stages.pluginInitialized} | " +
                                "registered=${plugin.stages.providerRegistered}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                        plugin.compatibility?.let { compat ->
                            Text("Compatibility: ${compat.status}", style = MaterialTheme.typography.bodySmall)
                            if (compat.referencedLibraries.isNotEmpty()) {
                                Text(
                                    "DEX libs: ${compat.referencedLibraries.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (compat.referencedRuntimeSymbols.isNotEmpty()) {
                                Text(
                                    "DEX symbols: ${compat.referencedRuntimeSymbols.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        plugin.lastError?.let { err ->
                            Text("Error: $err", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            when {
                                plugin.loadState == com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginLoadState.LOADED -> {
                                    OutlinedButton(onClick = { onUnloadCloudStreamPlugin(plugin.internalName) }) {
                                        Text("Unload")
                                    }
                                }
                                plugin.isDownloaded && plugin.compatibility?.isCompatible == true -> {
                                    Button(
                                        onClick = { onApproveAndLoadCloudStreamPlugin(plugin.internalName) },
                                        enabled = !state.isCloudStreamBusy
                                    ) {
                                        Text("Approve & Load")
                                    }
                                    OutlinedButton(onClick = { onRemoveCloudStreamPlugin(plugin.internalName) }) {
                                        Text("Remove")
                                    }
                                }
                                plugin.isDownloaded -> {
                                    OutlinedButton(onClick = { onRemoveCloudStreamPlugin(plugin.internalName) }) {
                                        Text("Remove")
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = { onDownloadCloudStreamPlugin(plugin.internalName) },
                                        enabled = !state.isCloudStreamBusy && plugin.downloadUrl.isNotBlank()
                                    ) {
                                        Text("Download & Inspect .cs3")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // MANGA EXTENSIONS (Mihon / Installed APKs)
            item {
                HorizontalDivider()
                SectionHeader("MANGA EXTENSIONS (Mihon / Installed APKs)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onScanExtensions, enabled = !state.isScanning) {
                        Text("Scan Installed Extensions")
                    }
                }
                Text(
                    text = "Scanned: ${state.scanSummary.totalPackagesScanned} | " +
                        "Detected: ${state.scanSummary.detectedPackages} | " +
                        "Compatible: ${state.scanSummary.compatibleExtensions} | " +
                        "Loaded: ${state.scanSummary.loadedExtensions} | " +
                        "Registered sources: ${state.scanSummary.registeredSources}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp)
                )
                state.scanSummary.packageVisibilityNote?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (state.extensions.isEmpty()) {
                    Text(
                        text = "No shared Aniyomi/Anikku or Mihon/Tachiyomi extension APKs detected.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            items(state.extensions, key = { it.packageName }) { ext ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${ext.appName} (${ext.extensionType})", fontWeight = FontWeight.SemiBold)
                        Text("Package: ${ext.packageName}", style = MaterialTheme.typography.bodySmall)
                        Text("Detected via: ${ext.detectionBasis} | Scope: ${ext.installScope}", style = MaterialTheme.typography.bodySmall)
                        if (ext.factoryClassNames.isNotEmpty()) {
                            Text("Factories: ${ext.factoryClassNames.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Version: ${ext.versionName} (code ${ext.versionCode}) | API: ${ext.compatibility.parsedLibVersion ?: "n/a"} [supported: ${ext.compatibility.supportedVersionRange}]", style = MaterialTheme.typography.bodySmall)
                        Text("Compatibility: ${ext.compatibility.status}", style = MaterialTheme.typography.bodySmall)
                        Text("Load status: ${ext.loadStatus}", style = MaterialTheme.typography.bodySmall)
                        Text("Cert SHA-256: ${ext.signingCertSha256?.take(23)?.plus("...") ?: "unverified"}", style = MaterialTheme.typography.bodySmall)
                        if (ext.loadedSourceNames.isNotEmpty()) {
                            Text("Sources: ${ext.loadedSourceNames.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        }
                        ext.lastError?.let {
                            Text("Error: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            if (ext.loadStatus == ExtensionLoadStatus.LOADED) {
                                OutlinedButton(onClick = { onUnload(ext.packageName) }) {
                                    Text("Unload")
                                }
                            } else if (ext.compatibility.isCompatible) {
                                Button(onClick = { onApproveAndLoad(ext.packageName) }) {
                                    Text("Approve & Load")
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 2: SOURCE TESTING
            item {
                HorizontalDivider()
                SectionHeader("SECTION 2: SOURCE TESTING")
                if (state.sources.isEmpty()) {
                    Text("No registered sources yet. Load a compatible approved extension above.", style = MaterialTheme.typography.bodySmall)
                } else {
                    state.sources.forEach { src ->
                        val selected = state.selectedSource?.id == src.id
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            OutlinedButton(
                                onClick = { onSelectSource(src.id) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${if (selected) "● " else ""}[${src.kind}] ${src.name} (${src.language}) — API ${src.apiVersion}")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = { Text("Search query") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    Button(onClick = onSearch, enabled = state.selectedSource != null && !state.isBusy) {
                        Text("Search")
                    }
                    val hasPopular = state.selectedSource?.supportsPopular == true
                    val hasMainPage = state.selectedSource?.supportsMainPage == true
                    OutlinedButton(
                        onClick = onLoadPopular,
                        enabled = (hasPopular || hasMainPage) && !state.isBusy
                    ) {
                        Text(if (!hasPopular && hasMainPage) "Main Page" else "Popular")
                    }
                    OutlinedButton(
                        onClick = onLoadLatest,
                        enabled = state.selectedSource?.supportsLatest == true && !state.isBusy
                    ) {
                        Text("Latest")
                    }
                }
            }

            // SECTION 3: ANIME TEST
            if (state.selectedSource?.kind == SourceKind.ANIME) {
                item {
                    HorizontalDivider()
                    SectionHeader("SECTION 3: ANIME TEST")
                    CapabilityMatrix(state.animeCapabilities)
                }
                items(state.animeResults, key = { it.id }) { anime ->
                    OutlinedButton(onClick = { onOpenAnime(anime) }, modifier = Modifier.fillMaxWidth()) {
                        Text(anime.title)
                    }
                }
                state.animeDetails?.let { details ->
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Title: ${details.title}", fontWeight = FontWeight.SemiBold)
                                Text("Source: ${state.selectedSource.name}", style = MaterialTheme.typography.bodySmall)
                                details.description?.let { Text(it.take(240), style = MaterialTheme.typography.bodySmall) }
                                Button(onClick = onLoadEpisodes, enabled = !state.isBusy) {
                                    Text("Load Episodes")
                                }
                            }
                        }
                    }
                }
                items(state.episodes, key = { it.id }) { ep ->
                    OutlinedButton(onClick = { onResolveEpisode(ep) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Episode: ${ep.name}")
                    }
                }
                if (state.streamCandidates.isNotEmpty()) {
                    item {
                        Text("Resolved streams (${state.streamCandidates.size}):", fontWeight = FontWeight.SemiBold)
                    }
                    items(state.streamCandidates) { stream ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Quality: ${stream.quality} | Type: ${stream.streamType}", style = MaterialTheme.typography.bodySmall)
                                Text("Subtitles: ${stream.subtitles.size} | Audio: ${stream.audioTracks.size}", style = MaterialTheme.typography.bodySmall)
                                Button(onClick = { onPlayStream(stream) }) {
                                    Text("Play with Media3")
                                }
                            }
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

            // SECTION 4: MANGA TEST
            if (state.selectedSource?.kind == SourceKind.MANGA) {
                item {
                    HorizontalDivider()
                    SectionHeader("SECTION 4: MANGA TEST")
                    CapabilityMatrix(state.mangaCapabilities)
                }
                items(state.mangaResults, key = { it.id }) { manga ->
                    OutlinedButton(onClick = { onOpenManga(manga) }, modifier = Modifier.fillMaxWidth()) {
                        Text(manga.title)
                    }
                }
                state.mangaDetails?.let { details ->
                    item {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Title: ${details.title}", fontWeight = FontWeight.SemiBold)
                                Text("Source: ${state.selectedSource.name}", style = MaterialTheme.typography.bodySmall)
                                details.description?.let { Text(it.take(240), style = MaterialTheme.typography.bodySmall) }
                                Button(onClick = onLoadChapters, enabled = !state.isBusy) {
                                    Text("Load Chapters")
                                }
                            }
                        }
                    }
                }
                items(state.chapters, key = { it.id }) { chapter ->
                    OutlinedButton(onClick = { onLoadPages(chapter) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Chapter: ${chapter.name}")
                    }
                }
                if (state.pages.isNotEmpty()) {
                    item {
                        Text("Chapter pages loaded: ${state.pages.size}", fontWeight = FontWeight.SemiBold)
                        state.mangaPageRenderStatus?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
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
                                contentDescription = "First manga page preview",
                                contentScale = ContentScale.FillWidth,
                                onSuccess = { onMangaImageState(true, null) },
                                onError = { err -> onMangaImageState(false, err.result.throwable.message) },
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                            )
                        }
                    }
                }
            }

            // SECTION 5: DIAGNOSTICS
            item {
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SectionHeader("SECTION 5: DIAGNOSTICS")
                    OutlinedButton(onClick = onClearDiagnostics) {
                        Text("Clear")
                    }
                }
                Text("Selected source: ${state.selectedSource?.name ?: "none"} (${state.selectedSource?.extensionPackage ?: "n/a"})", style = MaterialTheme.typography.bodySmall)
                if (state.diagnostics.isEmpty()) {
                    Text("No diagnostic records yet.", style = MaterialTheme.typography.bodySmall)
                }
            }

            items(state.diagnostics.take(30)) { rec ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "${if (rec.succeeded) "OK" else "FAIL"} ${rec.operation} (${rec.durationMs}ms)",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "pkg=${rec.extensionPackage ?: "-"} api=${rec.apiVersion ?: "-"} count=${rec.resultCount ?: "-"} http=${rec.httpStatus ?: "-"} err=${rec.errorCategory ?: "-"}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                        rec.failureReason?.let {
                            Text(
                                text = it,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun CapabilityMatrix(capabilities: Map<Capability, CapabilityStatus>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(bottom = 6.dp)) {
        capabilities.forEach { (cap, status) ->
            Text(
                text = "${cap.name}: $status",
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
