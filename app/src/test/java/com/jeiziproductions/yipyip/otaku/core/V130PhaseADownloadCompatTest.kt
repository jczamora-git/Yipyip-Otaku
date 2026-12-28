package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadOptionGrouping
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class V130PhaseADownloadCompatTest {

    @Test
    fun `StreamCandidate keeps serverName independent from quality and backward compatible`() {
        val legacy = StreamCandidate(
            url = "https://cdn.example.com/ep1.mp4",
            quality = "1080p",
            streamType = StreamType.PROGRESSIVE
        )
        assertNull(legacy.serverName)

        val named = StreamCandidate(
            url = "https://cdn.example.com/ep1.mp4",
            quality = "1080p",
            streamType = StreamType.PROGRESSIVE,
            serverName = "Mp4upload"
        )
        assertEquals("1080p", named.quality)
        assertEquals("Mp4upload", named.serverName)
    }

    @Test
    fun `DownloadOptionGrouping prefers original serverName and numbers duplicates`() {
        val candidates = listOf(
            StreamCandidate("https://a.example.com/1.mp4", "1080p", StreamType.PROGRESSIVE, serverName = "Mp4upload"),
            StreamCandidate("https://b.example.com/2.mp4", "1080p", StreamType.PROGRESSIVE, serverName = "Mp4upload"),
            StreamCandidate("https://vidcdn.example.com/3.m3u8", "1080p", StreamType.HLS, serverName = null)
        )
        val servers = DownloadOptionGrouping.groupCandidates(candidates).first().servers
        assertEquals(listOf("Mp4upload 1", "Mp4upload 2", "Vidcdn"), servers.map { it.label })
    }
}
