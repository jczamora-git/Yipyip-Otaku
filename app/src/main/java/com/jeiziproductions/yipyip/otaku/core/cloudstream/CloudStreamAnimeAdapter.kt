package com.jeiziproductions.yipyip.otaku.core.cloudstream

import com.jeiziproductions.yipyip.otaku.core.model.AnimeDetails
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.MediaPage
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import com.jeiziproductions.yipyip.otaku.core.model.SubtitleTrack
import com.jeiziproductions.yipyip.otaku.core.provider.AnimeSourceProvider
import java.lang.reflect.InvocationTargetException
import kotlin.coroutines.Continuation
import kotlin.coroutines.suspendCoroutine

/**
 * Clean-room adapter bridging a CloudStream `MainAPI` provider instance into Yipyip Otaku's
 * independent [AnimeSourceProvider] contract.
 *
 * Uses upstream CloudStream `MainAPI` contracts:
 * - Paginated `search(query: String, page: Int): SearchResponseList?` (preferred)
 *   with fallback to legacy 1-arg `search(query: String): List<SearchResponse>?`
 * - `getMainPage(page: Int, request: MainPageRequest): HomePageResponse?` when `hasMainPage == true`
 * - `load(url: String): LoadResponse?` (supports both series `episodes` and movie `dataUrl`)
 * - `loadLinks(data, isCasting, subtitleCallback, callback)`
 */
class CloudStreamAnimeAdapter(
    private val delegate: Any,
    private val pluginInternalName: String,
    private val apiVersion: Int
) : AnimeSourceProvider {

    private val delegateClass = delegate::class.java

    override val descriptor: SourceDescriptor by lazy {
        val name = invokeNoArg(delegate, "getName")?.toString() ?: pluginInternalName
        val lang = invokeNoArg(delegate, "getLang")?.toString() ?: "en"
        val hasMainPage = (invokeNoArg(delegate, "getHasMainPage") as? Boolean) ?: false
        SourceDescriptor(
            id = "cloudstream:$pluginInternalName:$name",
            name = name,
            kind = SourceKind.ANIME,
            language = lang,
            extensionPackage = "cloudstream.$pluginInternalName",
            apiVersion = apiVersion.toString(),
            isAvailable = true,
            supportsPopular = false,
            supportsLatest = false,
            supportsMainPage = hasMainPage
        )
    }

    override suspend fun searchAnime(query: String, page: Int): MediaPage<AnimeSummary> {
        val safePage = page.coerceAtLeast(1)

        // Prefer paginated CloudStream contract: search(query: String, page: Int): SearchResponseList?
        val paginatedMethod = findSuspendMethod("search", arrayOf(String::class.java, Int::class.javaPrimitiveType!!))
        if (paginatedMethod != null) {
            try {
                val result = invokeSuspendMethod(paginatedMethod, arrayOf(query, safePage))
                    ?: return MediaPage(emptyList(), hasNextPage = false)
                return mapSearchResponseList(result)
            } catch (_: NotImplementedError) {
                // Fall back to legacy 1-arg search(query: String) below
            }
        }

        // Legacy fallback: search(query: String): List<SearchResponse>?
        val legacyMethod = findSuspendMethod("search", arrayOf(String::class.java))
            ?: throw NotImplementedError("${descriptor.name} does not implement search()")
        val result = invokeSuspendMethod(legacyMethod, arrayOf(query)) as? List<*>
            ?: return MediaPage(emptyList(), hasNextPage = false)
        return MediaPage(
            items = mapSearchResponses(result),
            hasNextPage = false
        )
    }

    override suspend fun getPopularAnime(page: Int): MediaPage<AnimeSummary> {
        if (!descriptor.supportsMainPage) {
            throw UnsupportedOperationException("${descriptor.name} does not support Popular or Main Page listings")
        }
        return getMainPage(page)
    }

    suspend fun getMainPage(page: Int = 1): MediaPage<AnimeSummary> {
        if (!descriptor.supportsMainPage) {
            throw UnsupportedOperationException("${descriptor.name} does not declare hasMainPage = true")
        }
        val mainPageMethod = findSuspendMethod("getMainPage", arrayOf(Int::class.javaPrimitiveType!!, null))
            ?: throw NotImplementedError("${descriptor.name} does not implement getMainPage(page, request)")

        val requestObj = buildMainPageRequest()
        val response = invokeSuspendMethod(mainPageMethod, arrayOf(page.coerceAtLeast(1), requestObj))
            ?: return MediaPage(emptyList(), hasNextPage = false)

        val sections = invokeNoArg(response, "getItems") as? List<*> ?: emptyList<Any>()
        val hasNext = (invokeNoArg(response, "getHasNext") as? Boolean) ?: false
        val allItems = sections.filterNotNull().flatMap { section ->
            val sectionList = invokeNoArg(section, "getList") as? List<*> ?: emptyList<Any>()
            mapSearchResponses(sectionList)
        }
        return MediaPage(items = allItems, hasNextPage = hasNext)
    }

    override suspend fun getAnimeDetails(anime: AnimeSummary): AnimeDetails {
        val loaded = invokeSuspend("load", arrayOf(anime.url))
            ?: return AnimeDetails(
                id = anime.id,
                url = anime.url,
                title = anime.title,
                thumbnailUrl = anime.thumbnailUrl,
                sourceId = descriptor.id
            )
        val tags = (invokeNoArg(loaded, "getTags") as? List<*>)?.mapNotNull { it?.toString() }.orEmpty()
        return AnimeDetails(
            id = anime.id,
            url = getStringProp(loaded, "getUrl") ?: anime.url,
            title = getStringProp(loaded, "getName") ?: anime.title,
            description = getStringProp(loaded, "getPlot"),
            genres = tags,
            thumbnailUrl = getStringProp(loaded, "getPosterUrl") ?: anime.thumbnailUrl,
            sourceId = descriptor.id
        )
    }

    override suspend fun getEpisodes(anime: AnimeSummary): List<AnimeEpisode> {
        val loaded = invokeSuspend("load", arrayOf(anime.url)) ?: return emptyList()
        val rawEpisodes = invokeNoArg(loaded, "getEpisodes") as? List<*>
        if (!rawEpisodes.isNullOrEmpty()) {
            return rawEpisodes.filterNotNull().mapIndexed { index, ep ->
                val data = getStringProp(ep, "getData") ?: return@mapIndexed null
                val num = (invokeNoArg(ep, "getEpisode") as? Number)?.toFloat()
                val name = getStringProp(ep, "getName") ?: "Episode ${num?.toInt() ?: (index + 1)}"
                AnimeEpisode(
                    id = "${descriptor.id}:$data",
                    url = data,
                    name = name,
                    episodeNumber = num
                )
            }.filterNotNull()
        }
        // Fallback for MovieLoadResponse (e.g. single-item entries in InternetArchiveProvider)
        val movieData = getStringProp(loaded, "getDataUrl") ?: return emptyList()
        val title = getStringProp(loaded, "getName") ?: anime.title
        return listOf(
            AnimeEpisode(
                id = "${descriptor.id}:$movieData",
                url = movieData,
                name = title,
                episodeNumber = 1f
            )
        )
    }

    override suspend fun resolveStreams(episode: AnimeEpisode): List<StreamCandidate> {
        val collected = mutableListOf<StreamCandidate>()
        val collectedSubtitles = mutableListOf<SubtitleTrack>()
        val subtitleCallback: (Any?) -> Unit = { sub ->
            if (sub != null) {
                val url = getStringProp(sub, "getUrl")
                val lang = getStringProp(sub, "getLang") ?: "und"
                if (!url.isNullOrBlank()) {
                    collectedSubtitles += SubtitleTrack(url = url, language = lang)
                }
            }
        }
        val linkCallback: (Any?) -> Unit = { link ->
            if (link != null) {
                val url = getStringProp(link, "getUrl")
                if (!url.isNullOrBlank()) {
                    val quality = invokeNoArg(link, "getQuality")?.toString() ?: "Unknown"
                    val isM3u8 = (invokeNoArg(link, "isM3u8") as? Boolean) ?: false
                    val typeName = invokeNoArg(link, "getType")?.toString().orEmpty().uppercase()
                    val type = when {
                        isM3u8 || typeName == "M3U8" || url.lowercase().contains(".m3u8") -> StreamType.HLS
                        typeName == "DASH" || url.lowercase().contains(".mpd") -> StreamType.DASH
                        typeName == "VIDEO" || url.lowercase().contains(".mp4") -> StreamType.PROGRESSIVE
                        else -> StreamType.UNKNOWN
                    }
                    val headers = buildMap<String, String> {
                        val rawHeaders = invokeNoArg(link, "getHeaders") as? Map<*, *>
                        rawHeaders?.forEach { (k, v) ->
                            if (k != null && v != null) put(k.toString(), v.toString())
                        }
                        val referer = getStringProp(link, "getReferer")
                        if (!referer.isNullOrBlank() && !containsKey("Referer")) {
                            put("Referer", referer)
                        }
                    }
                    collected += StreamCandidate(
                        url = url,
                        quality = quality,
                        streamType = type,
                        headers = headers,
                        subtitles = collectedSubtitles.toList(),
                        language = descriptor.language
                    )
                }
            }
        }
        invokeSuspend("loadLinks", arrayOf(episode.url, false, subtitleCallback, linkCallback))
        return if (collectedSubtitles.isNotEmpty()) {
            collected.map { it.copy(subtitles = collectedSubtitles.toList()) }
        } else {
            collected
        }
    }

    private fun mapSearchResponseList(listObj: Any): MediaPage<AnimeSummary> {
        val rawItems = (invokeNoArg(listObj, "getItems") as? List<*>)
            ?: (listObj as? List<*>)
            ?: emptyList<Any>()
        val hasNext = (invokeNoArg(listObj, "getHasNext") as? Boolean) ?: false
        return MediaPage(items = mapSearchResponses(rawItems), hasNextPage = hasNext)
    }

    private fun mapSearchResponses(raw: List<*>): List<AnimeSummary> {
        return raw.filterNotNull().mapNotNull { item ->
            val url = getStringProp(item, "getUrl") ?: return@mapNotNull null
            AnimeSummary(
                id = "${descriptor.id}:$url",
                url = url,
                title = getStringProp(item, "getName") ?: "Untitled",
                thumbnailUrl = getStringProp(item, "getPosterUrl"),
                sourceId = descriptor.id
            )
        }
    }

    private fun buildMainPageRequest(): Any {
        val existingMainPage = invokeNoArg(delegate, "getMainPage") as? List<*>
        val first = existingMainPage?.firstOrNull()
        val firstName = first?.let { getStringProp(it, "getName") } ?: "Featured"
        val firstData = first?.let { getStringProp(it, "getData") } ?: ""
        val horizontal = first?.let { invokeNoArg(it, "getHorizontalImages") as? Boolean } ?: false

        val cls = Class.forName(
            "com.lagradost.cloudstream3.MainPageRequest",
            false,
            delegateClass.classLoader
        )
        val ctor = cls.constructors.firstOrNull { it.parameterCount == 3 }
            ?: throw NoSuchMethodException("MainPageRequest(name, data, horizontalImages) constructor not found")
        return ctor.newInstance(firstName, firstData, horizontal)
    }

    private fun invokeNoArg(target: Any, methodName: String): Any? = try {
        target::class.java.methods.firstOrNull { it.name == methodName && it.parameterCount == 0 }?.invoke(target)
    } catch (_: Throwable) {
        null
    }

    private fun getStringProp(target: Any, getter: String): String? = invokeNoArg(target, getter)?.toString()

    private fun findSuspendMethod(methodName: String, paramTypes: Array<Class<*>?>): java.lang.reflect.Method? {
        return delegateClass.methods.firstOrNull { method ->
            if (method.name != methodName || method.parameterCount != paramTypes.size + 1) return@firstOrNull false
            if (method.parameterTypes.last() != Continuation::class.java) return@firstOrNull false
            paramTypes.indices.all { i ->
                val expected = paramTypes[i]
                expected == null || method.parameterTypes[i] == expected
            }
        }
    }

    private suspend fun invokeSuspend(methodName: String, args: Array<Any?>): Any? {
        val method = delegateClass.methods.firstOrNull {
            it.name == methodName && it.parameterCount == args.size + 1 &&
                it.parameterTypes.last() == Continuation::class.java
        } ?: throw UnsupportedOperationException("Method '$methodName' (suspend) not found on ${delegateClass.name}")
        return invokeSuspendMethod(method, args)
    }

    private suspend fun invokeSuspendMethod(method: java.lang.reflect.Method, args: Array<Any?>): Any? {
        return suspendCoroutine { cont ->
            try {
                val result = method.invoke(delegate, *(args + cont))
                if (result !== kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED) {
                    cont.resumeWith(Result.success(result))
                }
            } catch (e: InvocationTargetException) {
                cont.resumeWith(Result.failure(e.targetException ?: e))
            } catch (t: Throwable) {
                cont.resumeWith(Result.failure(t))
            }
        }
    }
}
