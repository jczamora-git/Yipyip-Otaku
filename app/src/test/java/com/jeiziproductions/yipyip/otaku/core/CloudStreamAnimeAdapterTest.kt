package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamAnimeAdapter
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import com.lagradost.cloudstream3.DubStatus
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.SearchResponseList
import com.lagradost.cloudstream3.ShowStatus
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.newAnimeLoadResponse
import com.lagradost.cloudstream3.newAnimeSearchResponse
import com.lagradost.cloudstream3.newAudioFile
import com.lagradost.cloudstream3.newEpisode
import com.lagradost.cloudstream3.newMovieLoadResponse
import com.lagradost.cloudstream3.newSubtitleFile
import com.lagradost.cloudstream3.newTvSeriesLoadResponse
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.newExtractorLink
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudStreamAnimeAdapterTest {

    private val testApi = object : MainAPI() {
        override var name = "TestAPI"
        override var mainUrl = "https://example.com"
        override var lang = "en"
        override val hasMainPage = false
    }

    @Test
    fun mapsAnimeLoadResponseWithSubAndDubOrdering() = runTest {
        val sub1 = testApi.newEpisode("sub-1") {
            name = "First"
            season = 1
            episode = 1
        }
        val sub2 = testApi.newEpisode("sub-2") {
            name = "Second"
            season = 1
            episode = 2
        }
        val dub1 = testApi.newEpisode("dub-1") {
            name = "First Dub"
            season = 1
            episode = 1
        }

        val loaded = testApi.newAnimeLoadResponse("Test Anime", "https://example.com/anime/1", TvType.Anime) {
            engName = "Test Anime"
            posterUrl = "https://example.com/poster.jpg"
            year = 2026
            episodes = mutableMapOf(
                DubStatus.Subbed to listOf(sub2, sub1),
                DubStatus.Dubbed to listOf(dub1)
            )
            showStatus = ShowStatus.Ongoing
            plot = "Test plot"
            tags = listOf("Action")
        }

        val mapped = CloudStreamAnimeAdapter.mapLoadResponseToEpisodes("cloudstream:repo_test:TestAPI", loaded)
        assertEquals(3, mapped.size)
        // Ordered by dubStatus, season, episodeNumber (newEpisode normalizes relative URLs against mainUrl)
        assertEquals("Dubbed", mapped[0].dubStatus)
        assertEquals("https://example.com/dub-1", mapped[0].url)
        assertEquals("Subbed", mapped[1].dubStatus)
        assertEquals("https://example.com/sub-1", mapped[1].url)
        assertEquals("Subbed", mapped[2].dubStatus)
        assertEquals("https://example.com/sub-2", mapped[2].url)
        assertTrue(mapped[1].name.contains("[Subbed]"))
    }

    @Test
    fun mapsMovieLoadResponseWithoutFakeEpisodeNumbers() = runTest {
        val movie = testApi.newMovieLoadResponse(
            "Test Movie",
            "https://example.com/movie/1",
            TvType.AnimeMovie,
            "movie-data-url"
        )
        val mapped = CloudStreamAnimeAdapter.mapLoadResponseToEpisodes("cloudstream:repo_test:TestAPI", movie)
        assertEquals(1, mapped.size)
        assertEquals("movie-data-url", mapped[0].url)
        assertNull(mapped[0].episodeNumber)
        assertNull(mapped[0].season)
        assertTrue(mapped[0].name.contains("[Movie]"))

        val emptyMovie = testApi.newMovieLoadResponse(
            "Empty Movie",
            "https://example.com/movie/2",
            TvType.Movie,
            ""
        )
        assertTrue(CloudStreamAnimeAdapter.mapLoadResponseToEpisodes("cloudstream:repo_test:TestAPI", emptyMovie).isEmpty())
    }

    @Test
    fun mapsTvSeriesLoadResponseEpisodes() = runTest {
        val s2e1 = testApi.newEpisode("s2e1") {
            name = "S2 Premiere"
            season = 2
            episode = 1
        }
        val s1e1 = testApi.newEpisode("s1e1") {
            name = "Pilot"
            season = 1
            episode = 1
        }
        val tv = testApi.newTvSeriesLoadResponse(
            "Test Series",
            "https://example.com/tv/1",
            TvType.TvSeries,
            listOf(s2e1, s1e1)
        )
        val mapped = CloudStreamAnimeAdapter.mapLoadResponseToEpisodes("cloudstream:repo_test:TestAPI", tv)
        assertEquals(2, mapped.size)
        // MainAPI.newEpisode normalizes relative paths against mainUrl ("https://example.com").
        assertEquals("https://example.com/s1e1", mapped[0].url)
        assertEquals("https://example.com/s2e1", mapped[1].url)
    }

    @Test
    fun mapsSearchResponsesAndSkipsBlankUrls() {
        val items = listOf(
            testApi.newAnimeSearchResponse("Naruto", "https://example.com/naruto", TvType.Anime) {
                posterUrl = "https://example.com/naruto.jpg"
            },
            testApi.newAnimeSearchResponse("Invalid", "", TvType.Anime)
        )
        val mapped = CloudStreamAnimeAdapter.mapSearchResponses("cloudstream:repo_test:TestAPI", items)
        assertEquals(1, mapped.size)
        assertEquals("Naruto", mapped[0].title)
        assertEquals("Anime", mapped[0].mediaType)
    }

    @Test
    fun resolvesStreamsWithHeadersRefererSubtitlesAndAudioTracks() = runTest {
        val fakeApi = object : MainAPI() {
            override var name = "StreamTestAPI"
            override var lang = "en"
            override val hasMainPage = false

            override suspend fun loadLinks(
                data: String,
                isCasting: Boolean,
                subtitleCallback: (SubtitleFile) -> Unit,
                callback: (ExtractorLink) -> Unit
            ): Boolean {
                val audioTrack = newAudioFile("https://cdn.example.com/audio_en.m4a")
                val link = newExtractorLink(
                    "StreamTest",
                    "Server 1",
                    "https://cdn.example.com/master.m3u8",
                    ExtractorLinkType.M3U8
                ) {
                    referer = "https://example.com/"
                    quality = 1080
                    headers = mapOf("Origin" to "https://example.com")
                    audioTracks = listOf(audioTrack)
                }
                callback(link)
                // Emit subtitle AFTER link to verify order independence.
                subtitleCallback(newSubtitleFile(lang = "en", url = "https://cdn.example.com/en.vtt"))
                return true
            }
        }

        val adapter = CloudStreamAnimeAdapter(fakeApi, "repo_stream", 1)
        val candidates = adapter.resolveStreams(
            AnimeEpisode(id = "ep1", url = "ep-data", name = "Episode 1")
        )
        assertEquals(1, candidates.size)
        val c = candidates[0]
        assertEquals(StreamType.HLS, c.streamType)
        assertEquals("1080p", c.quality)
        assertEquals("https://example.com", c.headers["Origin"])
        // ExtractorLink.getAllHeaders() emits lowercase "referer" per HTTP case-insensitivity.
        val referer = c.headers.entries.firstOrNull { it.key.equals("referer", ignoreCase = true) }?.value
        assertEquals("https://example.com/", referer)
        assertEquals(1, c.subtitles.size)
        assertEquals("en", c.subtitles[0].language)
        assertEquals(1, c.audioTracks.size)
        assertEquals("https://cdn.example.com/audio_en.m4a", c.audioTracks[0].url)
    }

    @Test(expected = UnsupportedOperationException::class)
    fun unsupportedMainPageThrowsUnsupportedOperation() = runTest {
        val fakeApi = object : MainAPI() {
            override var name = "NoMainPageAPI"
            override val hasMainPage = false
        }
        val adapter = CloudStreamAnimeAdapter(fakeApi, "repo_test", 1)
        adapter.getPopularAnime(1)
    }

    @Test(expected = NoClassDefFoundError::class)
    fun linkageErrorPropagatesWithoutPlaceholderData() = runTest {
        val fakeApi = object : MainAPI() {
            override var name = "BrokenAPI"
            override suspend fun search(query: String, page: Int): SearchResponseList? {
                throw NoClassDefFoundError("kotlin/collections/SetsKt")
            }
        }
        val adapter = CloudStreamAnimeAdapter(fakeApi, "repo_test", 1)
        adapter.searchAnime("bleach", 1)
    }

    @Test
    fun infersStreamTypesFromUrlsWithoutQueryStringConfusion() {
        assertEquals(StreamType.HLS, CloudStreamAnimeAdapter.inferStreamType("https://cdn.example.com/video.m3u8?token=abc"))
        assertEquals(StreamType.DASH, CloudStreamAnimeAdapter.inferStreamType("https://cdn.example.com/manifest.mpd?sig=1"))
        assertEquals(StreamType.PROGRESSIVE, CloudStreamAnimeAdapter.inferStreamType("https://cdn.example.com/file.mp4?dl=1"))
        assertEquals(StreamType.PROGRESSIVE, CloudStreamAnimeAdapter.inferStreamType("https://cdn.example.com/file.webm"))
        assertEquals(StreamType.UNKNOWN, CloudStreamAnimeAdapter.inferStreamType("https://cdn.example.com/watch?id=123"))
    }
}
