package com.jeiziproductions.yipyip.otaku.core.extension

import com.jeiziproductions.yipyip.otaku.core.model.MangaChapter
import com.jeiziproductions.yipyip.otaku.core.model.MangaDetails
import com.jeiziproductions.yipyip.otaku.core.model.MangaPage
import com.jeiziproductions.yipyip.otaku.core.model.MangaSummary
import com.jeiziproductions.yipyip.otaku.core.model.MediaPage
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.provider.MangaSourceProvider
import kotlin.coroutines.Continuation
import kotlin.coroutines.suspendCoroutine

/**
 * Clean-room reflection adapter bridging Mihon/Tachiyomi-compatible manga source objects
 * (`eu.kanade.tachiyomi.source.Source` / `CatalogueSource`) into Yipyip Otaku's
 * [MangaSourceProvider] contract without copying GPL code.
 */
class MihonMangaExtensionAdapter(
    private val delegate: Any,
    private val extensionPackage: String,
    private val apiVersion: String
) : MangaSourceProvider {

    private val delegateClass = delegate::class.java

    override val descriptor: SourceDescriptor by lazy {
        val rawId = invokeNoArg(delegate, "getId")?.toString() ?: delegateClass.name
        val name = invokeNoArg(delegate, "getName")?.toString() ?: delegateClass.simpleName
        val lang = invokeNoArg(delegate, "getLang")?.toString() ?: "all"
        val supportsLatest = (invokeNoArg(delegate, "getSupportsLatest") as? Boolean) ?: false
        SourceDescriptor(
            id = "manga:$extensionPackage:$rawId",
            name = name,
            kind = SourceKind.MANGA,
            language = lang,
            extensionPackage = extensionPackage,
            apiVersion = apiVersion,
            isAvailable = true,
            supportsPopular = hasMethod("getPopularManga"),
            supportsLatest = supportsLatest
        )
    }

    override suspend fun searchManga(query: String, page: Int): MediaPage<MangaSummary> {
        val result = invokeSuspend("getSearchManga", arrayOf(page, query, null))
            ?: return MediaPage(emptyList(), false)
        return mapMangasPage(result)
    }

    override suspend fun getPopularManga(page: Int): MediaPage<MangaSummary> {
        val result = invokeSuspend("getPopularManga", arrayOf(page))
            ?: return MediaPage(emptyList(), false)
        return mapMangasPage(result)
    }

    override suspend fun getLatestManga(page: Int): MediaPage<MangaSummary> {
        val result = invokeSuspend("getLatestUpdates", arrayOf(page))
            ?: return MediaPage(emptyList(), false)
        return mapMangasPage(result)
    }

    override suspend fun getMangaDetails(manga: MangaSummary): MangaDetails {
        val sManga = buildSManga(manga)
        val details = invokeSuspend("getMangaDetails", arrayOf(sManga)) ?: sManga
        return MangaDetails(
            id = manga.id,
            url = getStringProp(details, "getUrl") ?: manga.url,
            title = getStringProp(details, "getTitle") ?: manga.title,
            description = getStringProp(details, "getDescription"),
            artist = getStringProp(details, "getArtist"),
            author = getStringProp(details, "getAuthor"),
            genres = getStringProp(details, "getGenre")?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty(),
            status = invokeNoArg(details, "getStatus")?.toString(),
            thumbnailUrl = getStringProp(details, "getThumbnail_url") ?: manga.thumbnailUrl,
            sourceId = descriptor.id
        )
    }

    override suspend fun getChapters(manga: MangaSummary): List<MangaChapter> {
        val sManga = buildSManga(manga)
        val result = invokeSuspend("getChapterList", arrayOf(sManga)) as? List<*> ?: return emptyList()
        return result.filterNotNull().mapIndexed { index, item ->
            val url = getStringProp(item, "getUrl").orEmpty()
            val name = getStringProp(item, "getName") ?: "Chapter ${index + 1}"
            val num = (invokeNoArg(item, "getChapter_number") as? Number)?.toFloat()
            val date = (invokeNoArg(item, "getDate_upload") as? Number)?.toLong() ?: 0L
            MangaChapter(
                id = "${descriptor.id}:$url",
                url = url,
                name = name,
                chapterNumber = num,
                uploadDateEpochMs = date,
                scanlator = getStringProp(item, "getScanlator")
            )
        }
    }

    override suspend fun getChapterPages(chapter: MangaChapter): List<MangaPage> {
        val sChapter = buildSChapter(chapter)
        val result = invokeSuspend("getPageList", arrayOf(sChapter)) as? List<*> ?: return emptyList()
        val headers = extractHeaders(invokeNoArg(delegate, "getHeaders"))
        return result.filterNotNull().mapIndexed { idx, page ->
            val index = (invokeNoArg(page, "getIndex") as? Int) ?: idx
            val imageUrl = getStringProp(page, "getImageUrl")
            MangaPage(
                index = index,
                imageUrl = imageUrl,
                headers = headers,
                isAvailable = !imageUrl.isNullOrBlank()
            )
        }
    }

    private fun mapMangasPage(pageObj: Any): MediaPage<MangaSummary> {
        val list = invokeNoArg(pageObj, "getMangas") as? List<*> ?: emptyList<Any>()
        val hasNext = (invokeNoArg(pageObj, "getHasNextPage") as? Boolean) ?: false
        val items = list.filterNotNull().map { item ->
            val url = getStringProp(item, "getUrl").orEmpty()
            MangaSummary(
                id = "${descriptor.id}:$url",
                url = url,
                title = getStringProp(item, "getTitle") ?: "Untitled",
                thumbnailUrl = getStringProp(item, "getThumbnail_url"),
                sourceId = descriptor.id
            )
        }
        return MediaPage(items = items, hasNextPage = hasNext)
    }

    private fun buildSManga(summary: MangaSummary): Any {
        val cls = Class.forName("eu.kanade.tachiyomi.source.model.SManga", false, delegateClass.classLoader)
        val companion = cls.getField("Companion").get(null)
        val instance = companion::class.java.getMethod("create").invoke(companion)
        cls.getMethod("setUrl", String::class.java).invoke(instance, summary.url)
        cls.getMethod("setTitle", String::class.java).invoke(instance, summary.title)
        summary.thumbnailUrl?.let { cls.getMethod("setThumbnail_url", String::class.java).invoke(instance, it) }
        return instance
    }

    private fun buildSChapter(chapter: MangaChapter): Any {
        val cls = Class.forName("eu.kanade.tachiyomi.source.model.SChapter", false, delegateClass.classLoader)
        val companion = cls.getField("Companion").get(null)
        val instance = companion::class.java.getMethod("create").invoke(companion)
        cls.getMethod("setUrl", String::class.java).invoke(instance, chapter.url)
        cls.getMethod("setName", String::class.java).invoke(instance, chapter.name)
        chapter.chapterNumber?.let { cls.getMethod("setChapter_number", Float::class.javaPrimitiveType).invoke(instance, it) }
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
}
