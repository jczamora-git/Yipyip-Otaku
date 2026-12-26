package com.jeiziproductions.yipyip.otaku.core.extension

import com.jeiziproductions.yipyip.otaku.core.model.AnimeDetails
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.AudioTrack
import com.jeiziproductions.yipyip.otaku.core.model.MediaPage
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import com.jeiziproductions.yipyip.otaku.core.model.SubtitleTrack
import com.jeiziproductions.yipyip.otaku.core.provider.AnimeSourceProvider
import kotlin.coroutines.Continuation
import kotlin.coroutines.suspendCoroutine

/**
 * Clean-room reflection adapter bridging Anikku/Aniyomi-compatible anime source objects
 * (`eu.kanade.tachiyomi.animesource.AnimeSource` / `AnimeCatalogueSource`) into Yipyip Otaku's
 * [AnimeSourceProvider] contract without copying GPL code.
 */
class AniyomiAnimeExtensionAdapter(
    private val delegate: Any,
    private val extensionPackage: String,
    private val apiVersion: String
) : AnimeSourceProvider {

    private val delegateClass = delegate::class.java

    override val descriptor: SourceDescriptor by lazy {
        val rawId = invokeNoArg(delegate, "getId")?.toString() ?: delegateClass.name
        val name = invokeNoArg(delegate, "getName")?.toString() ?: delegateClass.simpleName
        val lang = invokeNoArg(delegate, "getLang")?.toString() ?: "all"
        val supportsLatest = (invokeNoArg(delegate, "getSupportsLatest") as? Boolean) ?: false
        SourceDescriptor(
            id = "anime:$extensionPackage:$rawId",
            name = name,
            kind = SourceKind.ANIME,
            language = lang,
            extensionPackage = extensionPackage,
            apiVersion = apiVersion,
            isAvailable = true,
            supportsPopular = hasMethod("getPopularAnime"),
            supportsLatest = supportsLatest
        )
    }

    override suspend fun searchAnime(query: String, page: Int): MediaPage<AnimeSummary> {
        val result = invokeSuspend("getSearchAnime", arrayOf(page, query, null))
            ?: return MediaPage(emptyList(), false)
        return mapAnimesPage(result)
    }

    override suspend fun getPopularAnime(page: Int): MediaPage<AnimeSummary> {
        val result = invokeSuspend("getPopularAnime", arrayOf(page))
            ?: return MediaPage(emptyList(), false)
        return mapAnimesPage(result)
    }

    override suspend fun getLatestAnime(page: Int): MediaPage<AnimeSummary> {
        val result = invokeSuspend("getLatestUpdates", arrayOf(page))
            ?: return MediaPage(emptyList(), false)
        return mapAnimesPage(result)
    }

    override suspend fun getAnimeDetails(anime: AnimeSummary): AnimeDetails {
        val sAnime = buildSAnime(anime)
        val details = invokeSuspend("getAnimeDetails", arrayOf(sAnime)) ?: sAnime
        return AnimeDetails(
            id = anime.id,
            url = getStringProp(details, "getUrl") ?: anime.url,
            title = getStringProp(details, "getTitle") ?: anime.title,
            description = getStringProp(details, "getDescription"),
            artist = getStringProp(details, "getArtist"),
            author = getStringProp(details, "getAuthor"),
            genres = getStringProp(details, "getGenre")?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty(),
            status = invokeNoArg(details, "getStatus")?.toString(),
            thumbnailUrl = getStringProp(details, "getThumbnail_url") ?: anime.thumbnailUrl,
            sourceId = descriptor.id
        )
    }

    override suspend fun getEpisodes(anime: AnimeSummary): List<AnimeEpisode> {
        val sAnime = buildSAnime(anime)
        val result = invokeSuspend("getEpisodeList", arrayOf(sAnime)) as? List<*> ?: return emptyList()
        return result.filterNotNull().mapIndexed { index, item ->
            val url = getStringProp(item, "getUrl").orEmpty()
            val name = getStringProp(item, "getName") ?: "Episode ${index + 1}"
            val num = (invokeNoArg(item, "getEpisode_number") as? Number)?.toFloat()
            val date = (invokeNoArg(item, "getDate_upload") as? Number)?.toLong() ?: 0L
            AnimeEpisode(
                id = "${descriptor.id}:$url",
                url = url,
                name = name,
                episodeNumber = num,
                uploadDateEpochMs = date,
                scanlator = getStringProp(item, "getScanlator")
            )
        }
    }

    override suspend fun resolveStreams(episode: AnimeEpisode): List<StreamCandidate> {
        val sEpisode = buildSEpisode(episode)
        val result = invokeSuspend("getVideoList", arrayOf(sEpisode)) as? List<*> ?: return emptyList()
        return result.filterNotNull().mapNotNull { video ->
            val streamUrl = getStringProp(video, "getVideoUrl")
                ?: getStringProp(video, "getUrl")
                ?: return@mapNotNull null
            val quality = getStringProp(video, "getQuality") ?: "Unknown"
            val headers = extractHeaders(invokeNoArg(video, "getHeaders"))
            val subtitles = extractTracks(invokeNoArg(video, "getSubtitleTracks")) { u, l -> SubtitleTrack(u, l) }
            val audioTracks = extractTracks(invokeNoArg(video, "getAudioTracks")) { u, l -> AudioTrack(u, l) }
            StreamCandidate(
                url = streamUrl,
                quality = quality,
                streamType = inferStreamType(streamUrl),
                headers = headers,
                subtitles = subtitles,
                audioTracks = audioTracks,
                language = descriptor.language
            )
        }
    }

    private fun mapAnimesPage(pageObj: Any): MediaPage<AnimeSummary> {
        val list = invokeNoArg(pageObj, "getAnimes") as? List<*> ?: emptyList<Any>()
        val hasNext = (invokeNoArg(pageObj, "getHasNextPage") as? Boolean) ?: false
        val items = list.filterNotNull().map { item ->
            val url = getStringProp(item, "getUrl").orEmpty()
            AnimeSummary(
                id = "${descriptor.id}:$url",
                url = url,
                title = getStringProp(item, "getTitle") ?: "Untitled",
                thumbnailUrl = getStringProp(item, "getThumbnail_url"),
                sourceId = descriptor.id
            )
        }
        return MediaPage(items = items, hasNextPage = hasNext)
    }

    private fun buildSAnime(summary: AnimeSummary): Any {
        val cls = Class.forName("eu.kanade.tachiyomi.animesource.model.SAnime", false, delegateClass.classLoader)
        val companion = cls.getField("Companion").get(null)
        val instance = companion::class.java.getMethod("create").invoke(companion)
        cls.getMethod("setUrl", String::class.java).invoke(instance, summary.url)
        cls.getMethod("setTitle", String::class.java).invoke(instance, summary.title)
        summary.thumbnailUrl?.let { cls.getMethod("setThumbnail_url", String::class.java).invoke(instance, it) }
        return instance
    }

    private fun buildSEpisode(episode: AnimeEpisode): Any {
        val cls = Class.forName("eu.kanade.tachiyomi.animesource.model.SEpisode", false, delegateClass.classLoader)
        val companion = cls.getField("Companion").get(null)
        val instance = companion::class.java.getMethod("create").invoke(companion)
        cls.getMethod("setUrl", String::class.java).invoke(instance, episode.url)
        cls.getMethod("setName", String::class.java).invoke(instance, episode.name)
        episode.episodeNumber?.let { cls.getMethod("setEpisode_number", Float::class.javaPrimitiveType).invoke(instance, it) }
        return instance
    }

    private fun hasMethod(name: String): Boolean = delegateClass.methods.any { it.name == name }

    private fun invokeNoArg(target: Any, methodName: String): Any? {
        return try {
            target::class.java.methods.firstOrNull { it.name == methodName && it.parameterCount == 0 }?.invoke(target)
        } catch (_: Throwable) {
            null
        }
    }

    private fun getStringProp(target: Any, getter: String): String? = invokeNoArg(target, getter)?.toString()

    private suspend fun invokeSuspend(methodName: String, args: Array<Any?>): Any? {
        val method = delegateClass.methods.firstOrNull {
            it.name == methodName && it.parameterCount == args.size + 1 &&
                it.parameterTypes.last() == Continuation::class.java
        } ?: throw UnsupportedOperationException("Method '$methodName' (suspend) not found on ${delegateClass.name}")

        return suspendCoroutine { cont ->
            val callArgs = args + cont
            val result = method.invoke(delegate, *callArgs)
            if (result !== kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED) {
                cont.resumeWith(Result.success(result))
            }
        }
    }

    private fun extractHeaders(headersObj: Any?): Map<String, String> {
        if (headersObj == null) return emptyMap()
        return try {
            val size = (invokeNoArg(headersObj, "size") as? Int) ?: return emptyMap()
            val nameMethod = headersObj::class.java.getMethod("name", Int::class.javaPrimitiveType)
            val valueMethod = headersObj::class.java.getMethod("value", Int::class.javaPrimitiveType)
            buildMap {
                for (i in 0 until size) {
                    val key = nameMethod.invoke(headersObj, i)?.toString() ?: continue
                    val value = valueMethod.invoke(headersObj, i)?.toString() ?: continue
                    put(key, value)
                }
            }
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun <T> extractTracks(tracksObj: Any?, builder: (String, String) -> T): List<T> {
        val list = tracksObj as? List<*> ?: return emptyList()
        return list.filterNotNull().mapNotNull { track ->
            val url = getStringProp(track, "getUrl") ?: return@mapNotNull null
            val lang = getStringProp(track, "getLang") ?: "und"
            builder(url, lang)
        }
    }

    private fun inferStreamType(url: String): StreamType {
        val normalized = url.lowercase()
        return when {
            normalized.contains(".m3u8") -> StreamType.HLS
            normalized.contains(".mpd") -> StreamType.DASH
            normalized.contains(".mp4") || normalized.contains(".webm") || normalized.contains(".mkv") -> StreamType.PROGRESSIVE
            else -> StreamType.UNKNOWN
        }
    }
}
