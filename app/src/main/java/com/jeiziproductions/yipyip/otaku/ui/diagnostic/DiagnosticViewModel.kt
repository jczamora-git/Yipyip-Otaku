package com.jeiziproductions.yipyip.otaku.ui.diagnostic

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamEngineStatus
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginEntry
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamRepo
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamRepositoryManager
import com.jeiziproductions.yipyip.otaku.core.error.SourceResult
import com.jeiziproductions.yipyip.otaku.core.extension.ExtensionManager
import com.jeiziproductions.yipyip.otaku.core.model.AnimeDetails
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.Capability
import com.jeiziproductions.yipyip.otaku.core.model.CapabilityStatus
import com.jeiziproductions.yipyip.otaku.core.model.DiagnosticRecord
import com.jeiziproductions.yipyip.otaku.core.model.DiscoveredExtension
import com.jeiziproductions.yipyip.otaku.core.model.ExtensionScanSummary
import com.jeiziproductions.yipyip.otaku.core.model.MangaChapter
import com.jeiziproductions.yipyip.otaku.core.model.MangaDetails
import com.jeiziproductions.yipyip.otaku.core.model.MangaPage
import com.jeiziproductions.yipyip.otaku.core.model.MangaSummary
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRouter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiagnosticUiState(
    val extensions: List<DiscoveredExtension> = emptyList(),
    val scanSummary: ExtensionScanSummary = ExtensionScanSummary(),
    val isScanning: Boolean = false,
    // CloudStream anime repository layer
    val cloudStreamRepoUrlInput: String = "",
    val cloudStreamRepos: List<CloudStreamRepo> = emptyList(),
    val cloudStreamPlugins: List<CloudStreamPluginEntry> = emptyList(),
    val cloudStreamEngineStatus: CloudStreamEngineStatus = CloudStreamEngineStatus(),
    val isCloudStreamBusy: Boolean = false,
    val sources: List<SourceDescriptor> = emptyList(),
    val selectedSource: SourceDescriptor? = null,
    val searchQuery: String = "",
    val isBusy: Boolean = false,
    val lastStatusMessage: String? = null,
    val lastErrorMessage: String? = null,

    // Anime test state
    val animeResults: List<AnimeSummary> = emptyList(),
    val selectedAnime: AnimeSummary? = null,
    val animeDetails: AnimeDetails? = null,
    val episodes: List<AnimeEpisode> = emptyList(),
    val selectedEpisode: AnimeEpisode? = null,
    val streamCandidates: List<StreamCandidate> = emptyList(),
    val selectedStream: StreamCandidate? = null,
    val showPlayer: Boolean = false,
    val animeCapabilities: Map<Capability, CapabilityStatus> = defaultCapabilityMap(),

    // Manga test state
    val mangaResults: List<MangaSummary> = emptyList(),
    val selectedManga: MangaSummary? = null,
    val mangaDetails: MangaDetails? = null,
    val chapters: List<MangaChapter> = emptyList(),
    val selectedChapter: MangaChapter? = null,
    val pages: List<MangaPage> = emptyList(),
    val mangaPageRenderStatus: String? = null,
    val mangaCapabilities: Map<Capability, CapabilityStatus> = defaultCapabilityMap(),

    val diagnostics: List<DiagnosticRecord> = emptyList()
)

private fun defaultCapabilityMap(): Map<Capability, CapabilityStatus> =
    Capability.entries.associateWith { CapabilityStatus.NOT_TESTED }

class DiagnosticViewModel(
    private val extensionManager: ExtensionManager,
    private val cloudStreamManager: CloudStreamRepositoryManager,
    private val router: SourceRouter
) : ViewModel() {

    private val localState = MutableStateFlow(DiagnosticUiState())

    val uiState: StateFlow<DiagnosticUiState> = combine(
        combine(localState, extensionManager.extensions, extensionManager.scanSummary) { local, extensions, summary ->
            Triple(local, extensions, summary)
        },
        combine(cloudStreamManager.repositories, cloudStreamManager.plugins, cloudStreamManager.isBusy) { repos, plugins, csBusy ->
            Triple(repos, plugins, csBusy)
        },
        cloudStreamManager.engineStatus,
        extensionManager.isScanning,
        router.registrySnapshot,
        router.diagnostics
    ) { values ->
        val localTuple = values[0] as Triple<DiagnosticUiState, List<DiscoveredExtension>, ExtensionScanSummary>
        val csTuple = values[1] as Triple<List<CloudStreamRepo>, List<CloudStreamPluginEntry>, Boolean>
        val csStatus = values[2] as CloudStreamEngineStatus
        val scanning = values[3] as Boolean
        val registrySnapshot = values[4] as com.jeiziproductions.yipyip.otaku.core.routing.SourceRegistry.Snapshot
        val diagnostics = values[5] as List<DiagnosticRecord>
        val (local, extensions, summary) = localTuple
        val (repos, plugins, csBusy) = csTuple
        val allSources = registrySnapshot.allDescriptors
        val selected = allSources.firstOrNull { it.id == router.selectedSourceId.value }
        local.copy(
            extensions = extensions,
            scanSummary = summary.copy(registeredSources = allSources.size),
            cloudStreamRepos = repos,
            cloudStreamPlugins = plugins,
            cloudStreamEngineStatus = csStatus,
            isCloudStreamBusy = csBusy,
            isScanning = scanning,
            sources = allSources,
            selectedSource = selected,
            diagnostics = diagnostics
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DiagnosticUiState()
    )

    init {
        viewModelScope.launch {
            cloudStreamManager.restorePersistedState()
        }
        scanExtensions()
    }

    fun scanExtensions() {
        viewModelScope.launch {
            extensionManager.discoverInstalledExtensions()
            val exts = extensionManager.extensions.value
            val hasAnime = exts.any { it.extensionType.name == "ANIME" }
            val hasManga = exts.any { it.extensionType.name == "MANGA" }
            localState.update { state ->
                state.copy(
                    animeCapabilities = state.animeCapabilities.toMutableMap().apply {
                        if (hasAnime) put(Capability.DISCOVERY, CapabilityStatus.PASS)
                    },
                    mangaCapabilities = state.mangaCapabilities.toMutableMap().apply {
                        if (hasManga) put(Capability.DISCOVERY, CapabilityStatus.PASS)
                    }
                )
            }
        }
    }

    fun approveAndLoadExtension(packageName: String) {
        viewModelScope.launch {
            extensionManager.approveAndLoad(packageName)
            val ext = extensionManager.extensions.value.firstOrNull { it.packageName == packageName }
            if (ext != null) {
                val status = when {
                    ext.loadStatus.name == "LOADED" -> CapabilityStatus.PASS
                    ext.loadStatus.name == "INCOMPATIBLE" -> CapabilityStatus.BLOCKED
                    else -> CapabilityStatus.FAIL
                }
                localState.update { state ->
                    if (ext.extensionType.name == "ANIME") {
                        state.copy(animeCapabilities = state.animeCapabilities + (Capability.LOADING to status))
                    } else if (ext.extensionType.name == "MANGA") {
                        state.copy(mangaCapabilities = state.mangaCapabilities + (Capability.LOADING to status))
                    } else state
                }
            }
        }
    }

    fun unloadExtension(packageName: String) {
        viewModelScope.launch {
            extensionManager.unload(packageName)
        }
    }

    fun selectSource(sourceId: String) {
        router.selectSource(sourceId)
        localState.update {
            it.copy(
                lastStatusMessage = "Selected source: $sourceId",
                lastErrorMessage = null,
                animeResults = emptyList(),
                selectedAnime = null,
                animeDetails = null,
                episodes = emptyList(),
                selectedEpisode = null,
                streamCandidates = emptyList(),
                selectedStream = null,
                showPlayer = false,
                mangaResults = emptyList(),
                selectedManga = null,
                mangaDetails = null,
                chapters = emptyList(),
                selectedChapter = null,
                pages = emptyList(),
                mangaPageRenderStatus = null
            )
        }
    }

    fun updateSearchQuery(query: String) {
        localState.update { it.copy(searchQuery = query) }
    }

    fun runSearch() {
        val source = uiState.value.selectedSource ?: return
        val query = localState.value.searchQuery.trim()
        if (query.isEmpty()) return

        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, lastErrorMessage = null) }
            when (source.kind) {
                SourceKind.ANIME -> {
                    when (val res = router.searchAnime(source.id, query)) {
                        is SourceResult.Success -> {
                            if (res.data.items.isNotEmpty()) {
                                cloudStreamManager.markSourceFunctional(source.id)
                            }
                            localState.update {
                                it.copy(
                                    isBusy = false,
                                    animeResults = res.data.items,
                                    lastStatusMessage = "Anime search returned ${res.data.items.size} items",
                                    animeCapabilities = it.animeCapabilities + (Capability.SEARCH to if (res.data.items.isNotEmpty()) CapabilityStatus.PASS else CapabilityStatus.FAIL)
                                )
                            }
                        }
                        is SourceResult.Failure -> localState.update {
                            it.copy(
                                isBusy = false,
                                lastErrorMessage = "[${res.error.category}] ${res.error.message}",
                                animeCapabilities = it.animeCapabilities + (Capability.SEARCH to CapabilityStatus.FAIL)
                            )
                        }
                    }
                }
                SourceKind.MANGA -> {
                    when (val res = router.searchManga(source.id, query)) {
                        is SourceResult.Success -> localState.update {
                            it.copy(
                                isBusy = false,
                                mangaResults = res.data.items,
                                lastStatusMessage = "Manga search returned ${res.data.items.size} items",
                                mangaCapabilities = it.mangaCapabilities + (Capability.SEARCH to if (res.data.items.isNotEmpty()) CapabilityStatus.PASS else CapabilityStatus.FAIL)
                            )
                        }
                        is SourceResult.Failure -> localState.update {
                            it.copy(
                                isBusy = false,
                                lastErrorMessage = "[${res.error.category}] ${res.error.message}",
                                mangaCapabilities = it.mangaCapabilities + (Capability.SEARCH to CapabilityStatus.FAIL)
                            )
                        }
                    }
                }
            }
        }
    }

    fun loadPopular() {
        val source = uiState.value.selectedSource ?: return
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, lastErrorMessage = null) }
            when (source.kind) {
                SourceKind.ANIME -> {
                    when (val res = router.getPopularAnime(source.id)) {
                        is SourceResult.Success -> localState.update {
                            it.copy(isBusy = false, animeResults = res.data.items, lastStatusMessage = "Popular anime: ${res.data.items.size}")
                        }
                        is SourceResult.Failure -> localState.update {
                            it.copy(isBusy = false, lastErrorMessage = "[${res.error.category}] ${res.error.message}")
                        }
                    }
                }
                SourceKind.MANGA -> {
                    when (val res = router.getPopularManga(source.id)) {
                        is SourceResult.Success -> localState.update {
                            it.copy(isBusy = false, mangaResults = res.data.items, lastStatusMessage = "Popular manga: ${res.data.items.size}")
                        }
                        is SourceResult.Failure -> localState.update {
                            it.copy(isBusy = false, lastErrorMessage = "[${res.error.category}] ${res.error.message}")
                        }
                    }
                }
            }
        }
    }

    fun loadLatest() {
        val source = uiState.value.selectedSource ?: return
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, lastErrorMessage = null) }
            when (source.kind) {
                SourceKind.ANIME -> {
                    when (val res = router.getLatestAnime(source.id)) {
                        is SourceResult.Success -> localState.update {
                            it.copy(isBusy = false, animeResults = res.data.items, lastStatusMessage = "Latest anime: ${res.data.items.size}")
                        }
                        is SourceResult.Failure -> localState.update {
                            it.copy(isBusy = false, lastErrorMessage = "[${res.error.category}] ${res.error.message}")
                        }
                    }
                }
                SourceKind.MANGA -> {
                    when (val res = router.getLatestManga(source.id)) {
                        is SourceResult.Success -> localState.update {
                            it.copy(isBusy = false, mangaResults = res.data.items, lastStatusMessage = "Latest manga: ${res.data.items.size}")
                        }
                        is SourceResult.Failure -> localState.update {
                            it.copy(isBusy = false, lastErrorMessage = "[${res.error.category}] ${res.error.message}")
                        }
                    }
                }
            }
        }
    }

    fun openAnime(anime: AnimeSummary) {
        val source = uiState.value.selectedSource ?: return
        viewModelScope.launch {
            localState.update {
                it.copy(
                    isBusy = true,
                    selectedAnime = anime,
                    animeDetails = null,
                    episodes = emptyList(),
                    selectedEpisode = null,
                    streamCandidates = emptyList(),
                    selectedStream = null,
                    showPlayer = false,
                    lastErrorMessage = null
                )
            }
            when (val res = router.getAnimeDetails(source.id, anime)) {
                is SourceResult.Success -> {
                    cloudStreamManager.markSourceFunctional(source.id)
                    localState.update {
                        it.copy(
                            isBusy = false,
                            animeDetails = res.data,
                            lastStatusMessage = "Loaded details: ${res.data.title}",
                            animeCapabilities = it.animeCapabilities + (Capability.DETAILS to CapabilityStatus.PASS)
                        )
                    }
                }
                is SourceResult.Failure -> localState.update {
                    it.copy(
                        isBusy = false,
                        lastErrorMessage = "[${res.error.category}] ${res.error.message}",
                        animeCapabilities = it.animeCapabilities + (Capability.DETAILS to CapabilityStatus.FAIL)
                    )
                }
            }
        }
    }

    fun loadEpisodes() {
        val source = uiState.value.selectedSource ?: return
        val anime = localState.value.selectedAnime ?: return
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, lastErrorMessage = null) }
            when (val res = router.getEpisodes(source.id, anime)) {
                is SourceResult.Success -> {
                    if (res.data.isNotEmpty()) {
                        cloudStreamManager.markSourceFunctional(source.id)
                    }
                    localState.update {
                        it.copy(
                            isBusy = false,
                            episodes = res.data,
                            lastStatusMessage = "Loaded ${res.data.size} episodes",
                            animeCapabilities = it.animeCapabilities + (Capability.EPISODES_OR_CHAPTERS to if (res.data.isNotEmpty()) CapabilityStatus.PASS else CapabilityStatus.FAIL)
                        )
                    }
                }
                is SourceResult.Failure -> localState.update {
                    it.copy(
                        isBusy = false,
                        lastErrorMessage = "[${res.error.category}] ${res.error.message}",
                        animeCapabilities = it.animeCapabilities + (Capability.EPISODES_OR_CHAPTERS to CapabilityStatus.FAIL)
                    )
                }
            }
        }
    }

    fun resolveEpisode(episode: AnimeEpisode) {
        val source = uiState.value.selectedSource ?: return
        viewModelScope.launch {
            localState.update {
                it.copy(
                    isBusy = true,
                    selectedEpisode = episode,
                    streamCandidates = emptyList(),
                    selectedStream = null,
                    showPlayer = false,
                    lastErrorMessage = null
                )
            }
            when (val res = router.resolveStreams(source.id, episode)) {
                is SourceResult.Success -> {
                    if (res.data.isNotEmpty()) {
                        cloudStreamManager.markSourceFunctional(source.id)
                    }
                    localState.update {
                        it.copy(
                            isBusy = false,
                            streamCandidates = res.data,
                            selectedStream = res.data.firstOrNull(),
                            lastStatusMessage = "Resolved ${res.data.size} stream candidate(s)",
                            animeCapabilities = it.animeCapabilities + (Capability.CONTENT_RESOLUTION to if (res.data.isNotEmpty()) CapabilityStatus.PASS else CapabilityStatus.FAIL)
                        )
                    }
                }
                is SourceResult.Failure -> localState.update {
                    it.copy(
                        isBusy = false,
                        lastErrorMessage = "[${res.error.category}] ${res.error.message}",
                        animeCapabilities = it.animeCapabilities + (Capability.CONTENT_RESOLUTION to CapabilityStatus.FAIL)
                    )
                }
            }
        }
    }

    fun togglePlayer(stream: StreamCandidate) {
        localState.update { it.copy(selectedStream = stream, showPlayer = true) }
    }

    fun onMedia3State(status: String, error: String?) {
        val capStatus = when {
            status == "READY" -> CapabilityStatus.PASS
            error != null -> CapabilityStatus.FAIL
            else -> return
        }
        localState.update {
            it.copy(
                animeCapabilities = it.animeCapabilities + (Capability.CONTENT_RENDERING to capStatus),
                lastErrorMessage = error ?: it.lastErrorMessage
            )
        }
    }

    fun openManga(manga: MangaSummary) {
        val source = uiState.value.selectedSource ?: return
        viewModelScope.launch {
            localState.update {
                it.copy(
                    isBusy = true,
                    selectedManga = manga,
                    mangaDetails = null,
                    chapters = emptyList(),
                    selectedChapter = null,
                    pages = emptyList(),
                    mangaPageRenderStatus = null,
                    lastErrorMessage = null
                )
            }
            when (val res = router.getMangaDetails(source.id, manga)) {
                is SourceResult.Success -> localState.update {
                    it.copy(
                        isBusy = false,
                        mangaDetails = res.data,
                        lastStatusMessage = "Loaded manga details: ${res.data.title}",
                        mangaCapabilities = it.mangaCapabilities + (Capability.DETAILS to CapabilityStatus.PASS)
                    )
                }
                is SourceResult.Failure -> localState.update {
                    it.copy(
                        isBusy = false,
                        lastErrorMessage = "[${res.error.category}] ${res.error.message}",
                        mangaCapabilities = it.mangaCapabilities + (Capability.DETAILS to CapabilityStatus.FAIL)
                    )
                }
            }
        }
    }

    fun loadChapters() {
        val source = uiState.value.selectedSource ?: return
        val manga = localState.value.selectedManga ?: return
        viewModelScope.launch {
            localState.update { it.copy(isBusy = true, lastErrorMessage = null) }
            when (val res = router.getChapters(source.id, manga)) {
                is SourceResult.Success -> localState.update {
                    it.copy(
                        isBusy = false,
                        chapters = res.data,
                        lastStatusMessage = "Loaded ${res.data.size} chapters",
                        mangaCapabilities = it.mangaCapabilities + (Capability.EPISODES_OR_CHAPTERS to if (res.data.isNotEmpty()) CapabilityStatus.PASS else CapabilityStatus.FAIL)
                    )
                }
                is SourceResult.Failure -> localState.update {
                    it.copy(
                        isBusy = false,
                        lastErrorMessage = "[${res.error.category}] ${res.error.message}",
                        mangaCapabilities = it.mangaCapabilities + (Capability.EPISODES_OR_CHAPTERS to CapabilityStatus.FAIL)
                    )
                }
            }
        }
    }

    fun loadPages(chapter: MangaChapter) {
        val source = uiState.value.selectedSource ?: return
        viewModelScope.launch {
            localState.update {
                it.copy(
                    isBusy = true,
                    selectedChapter = chapter,
                    pages = emptyList(),
                    mangaPageRenderStatus = null,
                    lastErrorMessage = null
                )
            }
            when (val res = router.getChapterPages(source.id, chapter)) {
                is SourceResult.Success -> localState.update {
                    it.copy(
                        isBusy = false,
                        pages = res.data,
                        lastStatusMessage = "Loaded ${res.data.size} page(s)",
                        mangaCapabilities = it.mangaCapabilities + (Capability.CONTENT_RESOLUTION to if (res.data.isNotEmpty()) CapabilityStatus.PASS else CapabilityStatus.FAIL)
                    )
                }
                is SourceResult.Failure -> localState.update {
                    it.copy(
                        isBusy = false,
                        lastErrorMessage = "[${res.error.category}] ${res.error.message}",
                        mangaCapabilities = it.mangaCapabilities + (Capability.CONTENT_RESOLUTION to CapabilityStatus.FAIL)
                    )
                }
            }
        }
    }

    fun onMangaImageState(success: Boolean, error: String?) {
        localState.update {
            it.copy(
                mangaPageRenderStatus = if (success) "PASS: Page rendered" else "FAIL: ${error ?: "Image load failed"}",
                mangaCapabilities = it.mangaCapabilities + (Capability.CONTENT_RENDERING to if (success) CapabilityStatus.PASS else CapabilityStatus.FAIL)
            )
        }
    }

    fun clearDiagnostics() {
        router.clearDiagnostics()
    }

    fun updateCloudStreamRepoUrl(url: String) {
        localState.update { it.copy(cloudStreamRepoUrlInput = url) }
    }

    fun addCloudStreamRepo() {
        val url = localState.value.cloudStreamRepoUrlInput.trim()
        if (url.isEmpty()) return
        viewModelScope.launch {
            cloudStreamManager.addAndFetchRepository(url)
        }
    }

    fun downloadCloudStreamPlugin(internalName: String) {
        viewModelScope.launch {
            cloudStreamManager.downloadAndInspectPlugin(internalName)
        }
    }

    fun approveAndLoadCloudStreamPlugin(internalName: String) {
        viewModelScope.launch {
            cloudStreamManager.approveAndLoadPlugin(internalName)
        }
    }

    fun unloadCloudStreamPlugin(internalName: String) {
        viewModelScope.launch {
            cloudStreamManager.unloadPlugin(internalName)
        }
    }

    fun removeCloudStreamPlugin(internalName: String) {
        viewModelScope.launch {
            cloudStreamManager.removeDownloadedPlugin(internalName)
        }
    }

    class Factory(
        private val extensionManager: ExtensionManager,
        private val cloudStreamManager: CloudStreamRepositoryManager,
        private val router: SourceRouter
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DiagnosticViewModel(extensionManager, cloudStreamManager, router) as T
        }
    }
}
