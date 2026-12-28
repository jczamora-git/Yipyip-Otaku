package com.jeiziproductions.yipyip.otaku.core.cloudstream

import com.jeiziproductions.yipyip.otaku.core.model.AnimeActor
import com.jeiziproductions.yipyip.otaku.core.model.AnimeDetails
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeNextAiring
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.AnimeTrailer
import com.jeiziproductions.yipyip.otaku.core.model.AudioTrack
import com.jeiziproductions.yipyip.otaku.core.model.MediaPage
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import com.jeiziproductions.yipyip.otaku.core.model.SubtitleTrack
import com.jeiziproductions.yipyip.otaku.core.provider.AnimeSourceProvider
import com.lagradost.cloudstream3.AnimeLoadResponse
import com.lagradost.cloudstream3.Episode
import com.lagradost.cloudstream3.EpisodeResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.Score
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.TvSeriesLoadResponse
import com.lagradost.cloudstream3.utils.ExtractorLinkType

/**
 * Direct, typed adapter bridging a CloudStream [MainAPI] provider into Yipyip Otaku's
 * independent [AnimeSourceProvider] contract (no Java reflection for source operations).
 *
 * Correctly maps:
 * - Paginated `search(query, page)` with fallback to 1-arg `search(query)` on `NotImplementedError`
 * - `getMainPage(page, request)` when `hasMainPage == true`
 * - `AnimeLoadResponse` (`Map<DubStatus, List<Episode>>`), preserving Sub/Dub variants & seasons
 * - `TvSeriesLoadResponse` (`List<Episode>`)
 * - `MovieLoadResponse` (single-item `dataUrl`)
 * - `ExtractorLink` (URL, quality, type, headers, referer) and `SubtitleFile` tracks
 */
class CloudStreamAnimeAdapter(
    private val delegate: MainAPI,
    private val pluginInternalName: String,
    private val apiVersion: Int
) : AnimeSourceProvider {

    private data class CachedLoad(
        val url: String,
        val response: LoadResponse,
        val timestampMs: Long
    )

    @Volatile
    private var lastLoaded: CachedLoad? = null

    override val descriptor: SourceDescriptor by lazy {
        SourceDescriptor(
            id = "cloudstream:$pluginInternalName:${delegate.name}",
            name = delegate.name,
            kind = SourceKind.ANIME,
            language = delegate.lang,
            extensionPackage = "cloudstream.$pluginInternalName",
            apiVersion = apiVersion.toString(),
            isAvailable = true,
            supportsPopular = false,
            supportsLatest = false,
            supportsMainPage = delegate.hasMainPage,
            supportsQuickSearch = delegate.hasQuickSearch
        )
    }

    override suspend fun quickSearchAnime(query: String): List<AnimeSummary> {
        if (!delegate.hasQuickSearch) return emptyList()
        val results = try {
            delegate.quickSearch(query) ?: return emptyList()
        } catch (_: NotImplementedError) {
            return emptyList()
        }
        return mapSearchResponses(descriptor.id, results)
    }

    override suspend fun searchAnime(query: String, page: Int): MediaPage<AnimeSummary> {
        val safePage = page.coerceAtLeast(1)
        val paginated = try {
            delegate.search(query, safePage)
        } catch (_: NotImplementedError) {
            val legacy = delegate.search(query) ?: return MediaPage(emptyList(), hasNextPage = false)
            return MediaPage(items = mapSearchResponses(descriptor.id, legacy), hasNextPage = false)
        }
        return if (paginated != null) {
            MediaPage(
                items = mapSearchResponses(descriptor.id, paginated.items),
                hasNextPage = paginated.hasNext
            )
        } else {
            MediaPage(emptyList(), hasNextPage = false)
        }
    }

    override suspend fun getPopularAnime(page: Int): MediaPage<AnimeSummary> {
        if (!delegate.hasMainPage) {
            throw UnsupportedOperationException("${descriptor.name} does not support Popular or Main Page listings")
        }
        return getMainPage(page)
    }

    suspend fun getMainPage(page: Int = 1): MediaPage<AnimeSummary> {
        if (!delegate.hasMainPage) {
            throw UnsupportedOperationException("${descriptor.name} does not declare hasMainPage = true")
        }
        val safePage = page.coerceAtLeast(1)
        val categories = delegate.mainPage
        val requests = if (categories.isNotEmpty()) {
            categories.map { mp ->
                MainPageRequest(
                    name = mp.name,
                    data = mp.data,
                    horizontalImages = mp.horizontalImages
                )
            }
        } else {
            listOf(MainPageRequest(name = "Featured", data = "", horizontalImages = false))
        }

        val aggregated = mutableListOf<AnimeSummary>()
        var anyHasNext = false
        var anySucceeded = false
        var firstError: Throwable? = null

        for (request in requests) {
            try {
                val response = delegate.getMainPage(safePage, request)
                anySucceeded = true
                if (response != null) {
                    if (response.hasNext) anyHasNext = true
                    response.items.forEach { section ->
                        val sectionCategory = section.name.ifBlank { request.name }
                        aggregated += mapSearchResponses(descriptor.id, section.list, category = sectionCategory)
                    }
                }
            } catch (c: kotlinx.coroutines.CancellationException) {
                throw c
            } catch (l: LinkageError) {
                throw l
            } catch (t: Throwable) {
                if (firstError == null) firstError = t
            }
        }

        if (!anySucceeded && firstError != null) {
            throw firstError
        }

        return MediaPage(items = aggregated.distinctBy { it.id }, hasNextPage = anyHasNext)
    }

    override suspend fun getAnimeDetails(anime: AnimeSummary): AnimeDetails {
        val loaded = loadWithCache(anime.url, forceRefresh = true)
            ?: return AnimeDetails(
                id = anime.id,
                url = anime.url,
                title = anime.title,
                thumbnailUrl = anime.thumbnailUrl,
                sourceId = descriptor.id,
                mediaType = anime.mediaType
            )
        return mapLoadResponseToDetails(descriptor.id, anime, loaded)
    }

    override suspend fun getEpisodes(anime: AnimeSummary): List<AnimeEpisode> {
        val loaded = loadWithCache(anime.url, forceRefresh = false) ?: return emptyList()
        return mapLoadResponseToEpisodes(descriptor.id, loaded)
    }

    private suspend fun loadWithCache(url: String, forceRefresh: Boolean): LoadResponse? {
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            val cached = lastLoaded
            if (cached != null && cached.url == url && (now - cached.timestampMs) <= LOAD_CACHE_TTL_MS) {
                return cached.response
            }
        }
        val loaded = delegate.load(url)
        lastLoaded = if (loaded != null) CachedLoad(url, loaded, now) else null
        return loaded
    }

    override suspend fun resolveStreams(episode: AnimeEpisode): List<StreamCandidate> {
        val collected = mutableListOf<StreamCandidate>()
        val collectedSubtitles = mutableListOf<SubtitleTrack>()

        delegate.loadLinks(
            data = episode.url,
            isCasting = false,
            subtitleCallback = { sub ->
                if (sub.url.isNotBlank()) {
                    collectedSubtitles += SubtitleTrack(
                        url = sub.url,
                        language = sub.lang.ifBlank { "und" }
                    )
                }
            },
            callback = { link ->
                if (link.url.isNotBlank()) {
                    val streamType = when (link.type) {
                        ExtractorLinkType.M3U8 -> StreamType.HLS
                        ExtractorLinkType.DASH -> StreamType.DASH
                        ExtractorLinkType.VIDEO -> StreamType.PROGRESSIVE
                        else -> inferStreamType(link.url)
                    }
                    // ExtractorLink.getAllHeaders() (library-android:4.9.1) merges link.headers and link.referer.
                    val headers = link.getAllHeaders()
                    val audioTracks = link.audioTracks
                        .filter { it.url.isNotBlank() }
                        .map { af -> AudioTrack(url = af.url, language = "und") }
                    collected += StreamCandidate(
                        url = link.url,
                        quality = if (link.quality > 0) "${link.quality}p" else link.name,
                        streamType = streamType,
                        headers = headers,
                        subtitles = collectedSubtitles.toList(),
                        audioTracks = audioTracks,
                        language = descriptor.language,
                        serverName = link.name.takeIf { it.isNotBlank() }
                    )
                }
            }
        )

        return if (collectedSubtitles.isNotEmpty()) {
            collected.map { it.copy(subtitles = collectedSubtitles.toList()) }
        } else {
            collected
        }
    }

    companion object {
        private const val LOAD_CACHE_TTL_MS = 60_000L

        private fun scoreToTenScale(score: Score?): Float? {
            if (score == null) return null
            val value = runCatching { score.toFloat(10) }.getOrNull() ?: return null
            return if (value.isFinite() && value > 0f) value.coerceAtMost(10f) else null
        }

        internal fun mapSearchResponses(
            sourceId: String,
            list: List<SearchResponse>,
            category: String? = null
        ): List<AnimeSummary> {
            return list.mapNotNull { item ->
                if (item.url.isBlank()) return@mapNotNull null
                AnimeSummary(
                    id = "$sourceId:${item.url}",
                    url = item.url,
                    title = item.name.ifBlank { "Untitled" },
                    thumbnailUrl = item.posterUrl,
                    sourceId = sourceId,
                    mediaType = item.type?.name,
                    category = category,
                    score = scoreToTenScale(item.score),
                    posterHeaders = item.posterHeaders.orEmpty()
                )
            }
        }

        internal fun mapLoadResponseToDetails(
            sourceId: String,
            anime: AnimeSummary,
            loaded: LoadResponse
        ): AnimeDetails {
            val episodeResp = loaded as? EpisodeResponse
            val showStatus = episodeResp?.showStatus?.name
            val nextAiring = episodeResp?.nextAiring?.let { na ->
                if (na.unixTime > 0L) {
                    AnimeNextAiring(
                        episode = na.episode,
                        unixTimeSeconds = na.unixTime,
                        season = na.season
                    )
                } else null
            }
            val seasonNames = episodeResp?.seasonNames
                .orEmpty()
                .mapNotNull { s ->
                    val name = s.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    s.season to name
                }
                .toMap()
            val altTitles = (loaded as? AnimeLoadResponse)?.synonyms
                .orEmpty()
                .filter { it.isNotBlank() && !it.equals(loaded.name, ignoreCase = true) }
                .distinct()
            val actors = loaded.actors.orEmpty().mapNotNull { ad ->
                val name = ad.actor.name.trim()
                if (name.isEmpty()) return@mapNotNull null
                AnimeActor(
                    name = name,
                    imageUrl = ad.actor.image?.takeIf { it.isNotBlank() },
                    role = ad.role?.name,
                    roleString = ad.roleString?.takeIf { it.isNotBlank() },
                    voiceActorName = ad.voiceActor?.name?.takeIf { it.isNotBlank() },
                    voiceActorImageUrl = ad.voiceActor?.image?.takeIf { it.isNotBlank() }
                )
            }
            val trailers = loaded.trailers.mapNotNull { tr ->
                if (tr.extractorUrl.isBlank()) return@mapNotNull null
                AnimeTrailer(
                    url = tr.extractorUrl,
                    referer = tr.referer?.takeIf { it.isNotBlank() },
                    isRaw = tr.raw,
                    headers = tr.headers
                )
            }
            val recommendations = loaded.recommendations
                ?.let { mapSearchResponses(sourceId, it) }
                .orEmpty()
                .distinctBy { it.id }

            return AnimeDetails(
                id = anime.id,
                url = loaded.url,
                title = loaded.name,
                description = loaded.plot,
                genres = loaded.tags.orEmpty().filter { it.isNotBlank() },
                status = showStatus,
                thumbnailUrl = loaded.posterUrl ?: anime.thumbnailUrl,
                backgroundPosterUrl = loaded.backgroundPosterUrl?.takeIf { it.isNotBlank() },
                logoUrl = loaded.logoUrl?.takeIf { it.isNotBlank() },
                alternativeTitles = altTitles,
                year = loaded.year?.takeIf { it > 0 },
                score = scoreToTenScale(loaded.score),
                contentRating = loaded.contentRating?.takeIf { it.isNotBlank() },
                durationMinutes = loaded.duration?.takeIf { it > 0 },
                comingSoon = loaded.comingSoon,
                posterHeaders = loaded.posterHeaders.orEmpty(),
                actors = actors,
                recommendations = recommendations,
                trailers = trailers,
                nextAiring = nextAiring,
                seasonNames = seasonNames,
                sourceId = sourceId,
                mediaType = loaded.type?.name ?: anime.mediaType
            )
        }

        internal fun mapLoadResponseToEpisodes(
            sourceId: String,
            loaded: LoadResponse
        ): List<AnimeEpisode> {
            return when (loaded) {
                is AnimeLoadResponse -> {
                    // Preserve all DubStatus variants (Sub, Dub, etc.) with deterministic ordering
                    // across DubStatus, season, and episode number regardless of map insertion order.
                    loaded.episodes.entries.flatMap { (dubStatus, list) ->
                        mapEpisodeList(sourceId, list, dubStatus = dubStatus.name)
                    }.sortedWith(
                        compareBy(
                            { it.dubStatus ?: "" },
                            { it.season ?: 0 },
                            { it.episodeNumber ?: Float.MAX_VALUE }
                        )
                    )
                }
                is TvSeriesLoadResponse -> mapEpisodeList(sourceId, loaded.episodes, dubStatus = null)
                is MovieLoadResponse -> {
                    val dataUrl = loaded.dataUrl
                    if (dataUrl.isBlank()) {
                        emptyList()
                    } else {
                        // Do NOT invent fake episode numbers or seasons for MovieLoadResponse.
                        listOf(
                            AnimeEpisode(
                                id = "$sourceId:movie:$dataUrl",
                                url = dataUrl,
                                name = "[Movie] ${loaded.name}",
                                episodeNumber = null,
                                season = null
                            )
                        )
                    }
                }
                else -> emptyList()
            }
        }

        private fun mapEpisodeList(
            sourceId: String,
            episodes: List<Episode>,
            dubStatus: String?
        ): List<AnimeEpisode> {
            return episodes.mapIndexedNotNull { index, ep ->
                if (ep.data.isBlank()) return@mapIndexedNotNull null
                val number = ep.episode?.toFloat()
                val labelPrefix = if (!dubStatus.isNullOrBlank()) "[$dubStatus] " else ""
                val seasonPrefix = if (ep.season != null && ep.season!! > 0) "S${ep.season} " else ""
                val baseName = ep.name?.takeIf { it.isNotBlank() }
                    ?: "Episode ${ep.episode ?: (index + 1)}"
                AnimeEpisode(
                    id = "$sourceId:${dubStatus ?: "default"}:${ep.data}",
                    url = ep.data,
                    name = "$labelPrefix$seasonPrefix$baseName",
                    displayTitle = baseName,
                    episodeNumber = number,
                    season = ep.season,
                    dubStatus = dubStatus,
                    thumbnailUrl = ep.posterUrl?.takeIf { it.isNotBlank() },
                    description = ep.description?.takeIf { it.isNotBlank() },
                    durationMinutes = ep.runTime?.takeIf { it > 0 },
                    score = scoreToTenScale(ep.score),
                    uploadDateEpochMs = ep.date ?: 0L
                )
            }.sortedWith(compareBy({ it.dubStatus ?: "" }, { it.season ?: 0 }, { it.episodeNumber ?: Float.MAX_VALUE }))
        }

        internal fun inferStreamType(url: String): StreamType {
            val lower = url.lowercase().substringBefore('?')
            return when {
                lower.endsWith(".m3u8") || lower.contains(".m3u8") -> StreamType.HLS
                lower.endsWith(".mpd") || lower.contains(".mpd") -> StreamType.DASH
                lower.endsWith(".mp4") || lower.endsWith(".webm") || lower.endsWith(".mkv") -> StreamType.PROGRESSIVE
                else -> StreamType.UNKNOWN
            }
        }
    }
}
