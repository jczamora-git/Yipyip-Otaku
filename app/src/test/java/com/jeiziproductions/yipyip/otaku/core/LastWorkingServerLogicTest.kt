package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import com.jeiziproductions.yipyip.otaku.core.player.LastWorkingServerLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LastWorkingServerLogicTest {

    private fun stream(
        url: String,
        quality: String = "1080p",
        type: StreamType = StreamType.HLS,
        serverName: String? = null
    ) = StreamCandidate(
        url = url,
        quality = quality,
        streamType = type,
        serverName = serverName
    )

    @Test
    fun `record never stores raw urls tokens or generic server labels`() {
        val rec = LastWorkingServerLogic.createRecord(
            canonicalAnimeKey = "anilist:1234",
            sourceId = "cloudstream:raghav",
            dubStatus = "Subbed",
            stream = stream(
                url = "https://www.cdn-alpha.example/video/ep1.m3u8?token=secret123&expires=999",
                quality = "1080p",
                type = StreamType.HLS,
                serverName = "Server 1"
            ),
            nowMs = 1_000L
        )
        assertNull(rec.serverName)
        assertEquals("cdn-alpha.example", rec.serverHost)
        assertEquals("1080p", rec.preferredQuality)
        assertEquals("HLS", rec.preferredFormat)
        assertEquals("sub", rec.dubVariant)
    }

    @Test
    fun `preserves non-generic extractor server name and matches across episodes`() {
        val ep1 = stream("https://a1.example/ep1.m3u8", "1080p", StreamType.HLS, serverName = "VidStream Pro")
        val saved = LastWorkingServerLogic.createRecord("anilist:42", "cs:src", "Subbed", ep1, 100L)
        assertEquals("VidStream Pro", saved.serverName)

        val ep2Candidates = listOf(
            stream("https://b1.example/ep2.m3u8", "1080p", StreamType.HLS, serverName = "OtherMirror"),
            stream("https://a2.example/ep2.m3u8?tok=new", "1080p", StreamType.HLS, serverName = "VidStream Pro")
        )
        val chosen = LastWorkingServerLogic.selectBestCandidate(ep2Candidates, savedServer = saved)
        assertNotNull(chosen)
        assertEquals("VidStream Pro", chosen?.serverName)
        assertEquals("https://a2.example/ep2.m3u8?tok=new", chosen?.url)
    }

    @Test
    fun `falls back to sanitized host match when server name is generic`() {
        val ep1 = stream("https://fast-cdn.example/ep1.m3u8?sig=old", "720p", StreamType.HLS, serverName = "Server 2")
        val saved = LastWorkingServerLogic.createRecord("anilist:99", "cs:src", "Subbed", ep1, 100L)

        val ep2Candidates = listOf(
            stream("https://slow-cdn.example/ep2.m3u8", "1080p", StreamType.HLS, serverName = "Server 1"),
            stream("https://fast-cdn.example/ep2.m3u8?sig=fresh", "720p", StreamType.HLS, serverName = "Server 3")
        )
        val chosen = LastWorkingServerLogic.selectBestCandidate(ep2Candidates, savedServer = saved)
        assertEquals("https://fast-cdn.example/ep2.m3u8?sig=fresh", chosen?.url)
    }

    @Test
    fun `keys stay independent across anime sources and sub dub variants`() {
        val k1 = LastWorkingServerLogic.buildKey("anilist:1", "cs:a", "Subbed")
        val k2 = LastWorkingServerLogic.buildKey("anilist:2", "cs:a", "Subbed")
        val k3 = LastWorkingServerLogic.buildKey("anilist:1", "cs:b", "Subbed")
        val k4 = LastWorkingServerLogic.buildKey("anilist:1", "cs:a", "Dubbed")

        assertNotEquals(k1, k2)
        assertNotEquals(k1, k3)
        assertNotEquals(k1, k4)
    }

    @Test
    fun `excluded failed urls are skipped during recovery`() {
        val failed = stream("https://bad.example/ep1.m3u8", "1080p", StreamType.HLS, serverName = "Bad")
        val backup = stream("https://good.example/ep1.m3u8", "720p", StreamType.HLS, serverName = "Good")
        val chosen = LastWorkingServerLogic.selectBestCandidate(
            candidates = listOf(failed, backup),
            excludedUrls = setOf(failed.url)
        )
        assertEquals(backup.url, chosen?.url)
    }

    @Test
    fun `returns null when all candidates have failed`() {
        val only = stream("https://bad.example/ep1.m3u8")
        assertNull(
            LastWorkingServerLogic.selectBestCandidate(
                candidates = listOf(only),
                excludedUrls = setOf(only.url)
            )
        )
    }

    @Test
    fun `first episode with no saved server picks highest quality hls`() {
        val low = stream("https://a.example/480.m3u8", "480p", StreamType.HLS)
        val hd = stream("https://b.example/1080.m3u8", "1080p", StreamType.HLS)
        val chosen = LastWorkingServerLogic.selectBestCandidate(listOf(low, hd), savedServer = null)
        assertEquals(hd.url, chosen?.url)
        assertTrue(LastWorkingServerLogic.isGenericServerName("Server 1"))
        assertTrue(LastWorkingServerLogic.isGenericServerName("server 12"))
    }
}
