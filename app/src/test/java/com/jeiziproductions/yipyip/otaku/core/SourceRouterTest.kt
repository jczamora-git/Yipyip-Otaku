package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorCategory
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorMapper
import com.jeiziproductions.yipyip.otaku.core.error.SourceResult
import com.jeiziproductions.yipyip.otaku.core.model.AnimeDetails
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.MangaChapter
import com.jeiziproductions.yipyip.otaku.core.model.MangaDetails
import com.jeiziproductions.yipyip.otaku.core.model.MangaPage
import com.jeiziproductions.yipyip.otaku.core.model.MangaSummary
import com.jeiziproductions.yipyip.otaku.core.model.MediaPage
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.provider.AnimeSourceProvider
import com.jeiziproductions.yipyip.otaku.core.provider.MangaSourceProvider
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRegistry
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRequestHandler
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRouter
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceRouterTest {

    @Test
    fun registryPreventsDuplicatesAndSeparatesKinds() = runTest {
        val registry = SourceRegistry()
        val anime = stubAnime("anime:test:1", "Test Anime")
        val manga = stubManga("manga:test:1", "Test Manga")

        assertTrue(registry.registerAnime(anime))
        assertFalse(registry.registerAnime(anime))
        assertTrue(registry.registerManga(manga))
        assertFalse(registry.registerManga(stubManga("anime:test:1", "Collision")))

        assertEquals(1, registry.listByKind(SourceKind.ANIME).size)
        assertEquals(1, registry.listByKind(SourceKind.MANGA).size)
    }

    @Test
    fun routerIsolatesCrashingProviderAndRecordsDiagnostic() = runTest {
        val registry = SourceRegistry()
        val router = SourceRouter(registry)
        registry.registerAnime(
            stubAnime("anime:crash:1", "CrashSource") {
                throw IllegalStateException("HTTP 503 token=supersecret123")
            }
        )

        val result = router.searchAnime("anime:crash:1", "naruto")
        assertTrue(result is SourceResult.Failure)
        val failure = result as SourceResult.Failure
        assertEquals(SourceErrorCategory.HTTP, failure.error.category)
        assertEquals(503, failure.error.httpStatus)
        assertFalse(failure.error.message.contains("supersecret123"))
        assertTrue(router.diagnostics.value.isNotEmpty())
        assertFalse(router.diagnostics.value.first().succeeded)
    }

    @Test
    fun routerEnforcesTimeout() = runTest {
        val registry = SourceRegistry()
        val handler = SourceRequestHandler(defaultTimeoutMs = 50L)
        val router = SourceRouter(registry, handler)
        registry.registerManga(
            stubManga("manga:slow:1", "SlowSource") {
                delay(500L)
                MediaPage(emptyList())
            }
        )

        val result = router.searchManga("manga:slow:1", "one piece")
        assertTrue(result is SourceResult.Failure)
        assertEquals(SourceErrorCategory.TIMEOUT, (result as SourceResult.Failure).error.category)
    }

    @Test
    fun errorMapperRedactsSecrets() {
        val cleaned = SourceErrorMapper.sanitize("Authorization: Bearer abc.def.ghi failed Cookie=xyz123")
        assertFalse(cleaned.contains("abc.def.ghi"))
        assertFalse(cleaned.contains("xyz123"))
        assertTrue(cleaned.contains("[REDACTED]"))
    }

    private fun stubAnime(
        id: String,
        name: String,
        onSearch: suspend () -> MediaPage<AnimeSummary> = { MediaPage(emptyList()) }
    ): AnimeSourceProvider = object : AnimeSourceProvider {
        override val descriptor = SourceDescriptor(
            id = id,
            name = name,
            kind = SourceKind.ANIME,
            language = "en",
            extensionPackage = "test.anime.pkg",
            apiVersion = "16"
        )
        override suspend fun searchAnime(query: String, page: Int) = onSearch()
        override suspend fun getAnimeDetails(anime: AnimeSummary) = AnimeDetails(anime.id, anime.url, anime.title, sourceId = id)
        override suspend fun getEpisodes(anime: AnimeSummary) = emptyList<AnimeEpisode>()
        override suspend fun resolveStreams(episode: AnimeEpisode) = emptyList<StreamCandidate>()
    }

    private fun stubManga(
        id: String,
        name: String,
        onSearch: suspend () -> MediaPage<MangaSummary> = { MediaPage(emptyList()) }
    ): MangaSourceProvider = object : MangaSourceProvider {
        override val descriptor = SourceDescriptor(
            id = id,
            name = name,
            kind = SourceKind.MANGA,
            language = "en",
            extensionPackage = "test.manga.pkg",
            apiVersion = "1.4"
        )
        override suspend fun searchManga(query: String, page: Int) = onSearch()
        override suspend fun getMangaDetails(manga: MangaSummary) = MangaDetails(manga.id, manga.url, manga.title, sourceId = id)
        override suspend fun getChapters(manga: MangaSummary) = emptyList<MangaChapter>()
        override suspend fun getChapterPages(chapter: MangaChapter) = emptyList<MangaPage>()
    }
}
