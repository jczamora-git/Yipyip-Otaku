package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadOptionGrouping
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import org.junit.Assert.assertEquals
import org.junit.Test

class V130AutoDownloadSelectionTest {

    @Test
    fun `verified working HLS server ranks above unverified MP4 and failed mirror ranks last`() {
        val candidates = listOf(
            StreamCandidate("https://a.example.com/1.mp4", "1080p", StreamType.PROGRESSIVE, serverName = "Mp4Broken"),
            StreamCandidate("https://b.example.com/2.mp4", "1080p", StreamType.PROGRESSIVE, serverName = "Mp4Unverified"),
            StreamCandidate("https://c.example.com/3.m3u8", "1080p", StreamType.HLS, serverName = "HlsWorking")
        )
        val group = DownloadOptionGrouping.groupCandidates(candidates).first()
        val hlsServer = group.servers.first { it.label == "HlsWorking" }
        val hlsKey = DownloadOptionGrouping.serverCompatKey("raghav", hlsServer)

        val ranked = DownloadOptionGrouping.rankCandidatesForAutoSelection(
            sourceId = "raghav",
            servers = group.servers,
            successCounts = mapOf(hlsKey to 2),
            failedUrls = setOf("https://a.example.com/1.mp4")
        )

        assertEquals(listOf("HlsWorking", "Mp4Unverified", "Mp4Broken"), ranked.map { it.label })
    }
}
