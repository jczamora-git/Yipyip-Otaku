package com.jeiziproductions.yipyip.otaku.core.routing

import com.jeiziproductions.yipyip.otaku.core.error.SourceResult
import com.jeiziproductions.yipyip.otaku.core.model.AnimeDetails
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.DiagnosticRecord
import com.jeiziproductions.yipyip.otaku.core.model.MangaChapter
import com.jeiziproductions.yipyip.otaku.core.model.MangaDetails
import com.jeiziproductions.yipyip.otaku.core.model.MangaPage
import com.jeiziproductions.yipyip.otaku.core.model.MangaSummary
import com.jeiziproductions.yipyip.otaku.core.model.MediaPage
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Routes typed anime and manga requests to the selected provider in [SourceRegistry].
 * Keeps failures isolated per provider and records structured [DiagnosticRecord] history.
 */
class SourceRouter(
    val registry: SourceRegistry,
    private val requestHandler: SourceRequestHandler = SourceRequestHandler()
) {
    private val _selectedSourceId = MutableStateFlow<String?>(null)
    val selectedSourceId: StateFlow<String?> = _selectedSourceId.asStateFlow()

    private val _diagnostics = MutableStateFlow<List<DiagnosticRecord>>(emptyList())
    val diagnostics: StateFlow<List<DiagnosticRecord>> = _diagnostics.asStateFlow()

    val registrySnapshot: StateFlow<SourceRegistry.Snapshot> = registry.snapshot

    fun selectSource(sourceId: String?) {
        _selectedSourceId.value = sourceId
    }

    suspend fun getSelectedDescriptor(): SourceDescriptor? {
        val id = _selectedSourceId.value ?: return null
        return registry.findDescriptor(id)
    }

    fun recordExternalDiagnostic(record: DiagnosticRecord) {
        appendDiagnostic(record)
    }

    fun clearDiagnostics() {
        _diagnostics.value = emptyList()
    }

    // Anime routing

    suspend fun searchAnime(sourceId: String, query: String, page: Int = 1): SourceResult<MediaPage<AnimeSummary>> {
        val provider = registry.getAnimeProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "searchAnime", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "searchAnime",
            resultCountOf = { it.items.size },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.searchAnime(query, page)
        }
    }

    suspend fun quickSearchAnime(sourceId: String, query: String): SourceResult<List<AnimeSummary>> {
        val provider = registry.getAnimeProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "quickSearchAnime", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "quickSearchAnime",
            resultCountOf = { it.size },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.quickSearchAnime(query)
        }
    }

    suspend fun getPopularAnime(sourceId: String, page: Int = 1): SourceResult<MediaPage<AnimeSummary>> {
        val provider = registry.getAnimeProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "getPopularAnime", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "getPopularAnime",
            resultCountOf = { it.items.size },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.getPopularAnime(page)
        }
    }

    suspend fun getLatestAnime(sourceId: String, page: Int = 1): SourceResult<MediaPage<AnimeSummary>> {
        val provider = registry.getAnimeProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "getLatestAnime", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "getLatestAnime",
            resultCountOf = { it.items.size },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.getLatestAnime(page)
        }
    }

    suspend fun getAnimeDetails(sourceId: String, anime: AnimeSummary): SourceResult<AnimeDetails> {
        val provider = registry.getAnimeProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "getAnimeDetails", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "getAnimeDetails",
            resultCountOf = { 1 },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.getAnimeDetails(anime)
        }
    }

    suspend fun getEpisodes(sourceId: String, anime: AnimeSummary): SourceResult<List<AnimeEpisode>> {
        val provider = registry.getAnimeProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "getEpisodes", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "getEpisodes",
            resultCountOf = { it.size },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.getEpisodes(anime)
        }
    }

    suspend fun resolveStreams(sourceId: String, episode: AnimeEpisode): SourceResult<List<StreamCandidate>> {
        val provider = registry.getAnimeProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "resolveStreams", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "resolveStreams",
            resultCountOf = { it.size },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.resolveStreams(episode)
        }
    }

    // Manga routing

    suspend fun searchManga(sourceId: String, query: String, page: Int = 1): SourceResult<MediaPage<MangaSummary>> {
        val provider = registry.getMangaProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "searchManga", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "searchManga",
            resultCountOf = { it.items.size },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.searchManga(query, page)
        }
    }

    suspend fun getPopularManga(sourceId: String, page: Int = 1): SourceResult<MediaPage<MangaSummary>> {
        val provider = registry.getMangaProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "getPopularManga", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "getPopularManga",
            resultCountOf = { it.items.size },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.getPopularManga(page)
        }
    }

    suspend fun getLatestManga(sourceId: String, page: Int = 1): SourceResult<MediaPage<MangaSummary>> {
        val provider = registry.getMangaProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "getLatestManga", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "getLatestManga",
            resultCountOf = { it.items.size },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.getLatestManga(page)
        }
    }

    suspend fun getMangaDetails(sourceId: String, manga: MangaSummary): SourceResult<MangaDetails> {
        val provider = registry.getMangaProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "getMangaDetails", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "getMangaDetails",
            resultCountOf = { 1 },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.getMangaDetails(manga)
        }
    }

    suspend fun getChapters(sourceId: String, manga: MangaSummary): SourceResult<List<MangaChapter>> {
        val provider = registry.getMangaProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "getChapters", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "getChapters",
            resultCountOf = { it.size },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.getChapters(manga)
        }
    }

    suspend fun getChapterPages(sourceId: String, chapter: MangaChapter): SourceResult<List<MangaPage>> {
        val provider = registry.getMangaProvider(sourceId)
            ?: return requestHandler.missingSourceFailure(sourceId, "getChapterPages", ::appendDiagnostic)
        return requestHandler.execute(
            descriptor = provider.descriptor,
            operation = "getChapterPages",
            resultCountOf = { it.size },
            onDiagnostic = ::appendDiagnostic
        ) {
            provider.getChapterPages(chapter)
        }
    }

    private fun appendDiagnostic(record: DiagnosticRecord) {
        _diagnostics.update { existing ->
            (listOf(record) + existing).take(MAX_DIAGNOSTICS)
        }
    }

    companion object {
        private const val MAX_DIAGNOSTICS = 100
    }
}
