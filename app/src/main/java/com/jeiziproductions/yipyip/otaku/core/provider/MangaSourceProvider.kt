package com.jeiziproductions.yipyip.otaku.core.provider

import com.jeiziproductions.yipyip.otaku.core.model.MangaChapter
import com.jeiziproductions.yipyip.otaku.core.model.MangaDetails
import com.jeiziproductions.yipyip.otaku.core.model.MangaPage
import com.jeiziproductions.yipyip.otaku.core.model.MangaSummary
import com.jeiziproductions.yipyip.otaku.core.model.MediaPage
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor

/**
 * Independent manga provider contract used by [com.jeiziproductions.yipyip.otaku.core.routing.SourceRouter].
 */
interface MangaSourceProvider {
    val descriptor: SourceDescriptor

    suspend fun searchManga(query: String, page: Int = 1): MediaPage<MangaSummary>

    suspend fun getPopularManga(page: Int = 1): MediaPage<MangaSummary> {
        throw UnsupportedOperationException("${descriptor.name} does not support popular listings")
    }

    suspend fun getLatestManga(page: Int = 1): MediaPage<MangaSummary> {
        throw UnsupportedOperationException("${descriptor.name} does not support latest listings")
    }

    suspend fun getMangaDetails(manga: MangaSummary): MangaDetails

    suspend fun getChapters(manga: MangaSummary): List<MangaChapter>

    suspend fun getChapterPages(chapter: MangaChapter): List<MangaPage>
}
