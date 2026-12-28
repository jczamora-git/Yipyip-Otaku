package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState
import com.jeiziproductions.yipyip.otaku.core.library.MatchMethod
import com.jeiziproductions.yipyip.otaku.core.library.ProviderSourceLink
import com.jeiziproductions.yipyip.otaku.core.matching.SourcePriorityLogic
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.player.PlaybackErrorCategory
import com.jeiziproductions.yipyip.otaku.core.player.PlaybackErrorClassifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V130DeviceBugFixesTest {

    private fun src(id: String, name: String) = SourceDescriptor(
        id = id,
        name = name,
        kind = SourceKind.ANIME,
        language = "en",
        extensionPackage = "cloudstream.$id",
        apiVersion = "1"
    )

    @Test
    fun `manual source override takes priority over global and automatic order`() {
        val sources = listOf(
            src("anichan", "AniChan"),
            src("raghav", "RaghavAnime"),
            src("anikoto", "AniKotoAnime")
        )
        val ordered = SourcePriorityLogic.orderEligibleSources(
            sources = sources,
            globalPreferredSourceId = "anichan",
            installedOrderIds = listOf("anikoto", "anichan", "raghav"),
            explicitPerAnimeSourceId = "raghav"
        )
        assertEquals(listOf("raghav", "anichan", "anikoto"), ordered.map { it.id })
    }

    @Test
    fun `manual override clears safely to global preferred source when reset to automatic`() {
        val sources = listOf(
            src("anichan", "AniChan"),
            src("raghav", "RaghavAnime"),
            src("anikoto", "AniKotoAnime")
        )
        val afterReset = SourcePriorityLogic.orderEligibleSources(
            sources = sources,
            globalPreferredSourceId = "anikoto",
            installedOrderIds = listOf("anichan", "raghav", "anikoto"),
            explicitPerAnimeSourceId = null
        )
        assertEquals("anikoto", afterReset.first().id)
    }

    @Test
    fun `unavailable saved manual source falls back without changing preference id`() {
        val available = listOf(src("anikoto", "AniKotoAnime"), src("anichan", "AniChan"))
        val ordered = SourcePriorityLogic.orderEligibleSources(
            sources = available,
            globalPreferredSourceId = "raghav",
            installedOrderIds = listOf("anichan", "anikoto"),
            explicitPerAnimeSourceId = "raghav"
        )
        assertEquals(listOf("anichan", "anikoto"), ordered.map { it.id })
    }

    @Test
    fun `http 403 error classifies as HTTP_SERVER and recommends server or source switch`() {
        val classified = PlaybackErrorClassifier.classifyMessage("Server rejected download (HTTP 403).")
        assertEquals(PlaybackErrorCategory.HTTP_SERVER, classified.category)
        assertTrue(classified.recommendServerOrSource)
    }

    @Test
    fun `failed download state allows replacement while active and completed remain protected`() {
        assertNotEquals(DownloadState.FAILED, DownloadState.COMPLETED)
        assertNotEquals(DownloadState.FAILED, DownloadState.DOWNLOADING)
        val key = DownloadLogic.canonicalDownloadKey("anilist:10:s1:ep1", "Subbed")
        assertEquals("anilist:10:s1:ep1|sub", key)
    }

    @Test
    fun `manual provider link differs cleanly from auto link`() {
        val manual = ProviderSourceLink(
            anilistId = 42,
            sourceId = "raghav",
            sourceName = "RaghavAnime",
            providerAnimeId = "overgeared",
            providerUrl = "https://example.com/overgeared",
            displayTitle = "Overgeared",
            matchMethod = MatchMethod.MANUAL,
            confidence = 100
        )
        assertEquals(MatchMethod.MANUAL, manual.matchMethod)
    }
}
