package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadOptionGrouping
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadPreferences
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import org.junit.Assert.assertEquals
import org.junit.Test

class V130DownloadGroupingTest {

    @Test
    fun `groups duplicate qualities into one chip while preserving distinct server mirrors`() {
        val candidates = listOf(
            StreamCandidate("https://cdn-a.example.com/1080.m3u8", "1080p", StreamType.HLS),
            StreamCandidate("https://cdn-b.example.com/1080.mp4", "1080p", StreamType.PROGRESSIVE),
            StreamCandidate("https://cdn-b.example.com/1080.mp4", "1080p", StreamType.PROGRESSIVE), // exact duplicate
            StreamCandidate("https://cdn-c.example.com/400.m3u8", "400p", StreamType.HLS),
            StreamCandidate("https://cdn-d.example.com/400.m3u8", "400p", StreamType.HLS)
        )

        val groups = DownloadOptionGrouping.groupCandidates(candidates)

        assertEquals(listOf("1080p", "400p"), groups.map { it.qualityLabel })
        // 1080p has 2 distinct servers (exact duplicate removed), Video file sorted first
        assertEquals(2, groups[0].servers.size)
        assertEquals("Video file - MP4", groups[0].servers[0].formatLabel)
        assertEquals("In-app offline - HLS", groups[0].servers[1].formatLabel)
        // 400p keeps both distinct mirrors
        assertEquals(2, groups[1].servers.size)
    }

    @Test
    fun `save destination distinguishes adaptive offline storage from public downloads`() {
        val prefs = DownloadPreferences(storageLocation = DownloadStorageLocation.PUBLIC_DOWNLOADS)
        val candidates = listOf(
            StreamCandidate("https://cdn-a.example.com/1080.mp4", "1080p", StreamType.PROGRESSIVE),
            StreamCandidate("https://cdn-b.example.com/1080.m3u8", "1080p", StreamType.HLS)
        )
        val servers = DownloadOptionGrouping.groupCandidates(candidates).first().servers
        assertEquals("Download/Yipyip Otaku/Anime", DownloadOptionGrouping.formatSaveDestination(servers[0], prefs))
        assertEquals("Yipyip offline storage", DownloadOptionGrouping.formatSaveDestination(servers[1], prefs))
    }
}
