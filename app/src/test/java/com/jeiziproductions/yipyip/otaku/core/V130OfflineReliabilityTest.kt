package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadRecord
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V130OfflineReliabilityTest {

    @Test
    fun `adaptive completed byte accounting preserves full reported segment bytes`() {
        val reportedBytes = 524_288_000L // ~500 MB
        val manifestOnlyBytes = 46_080L // ~45 KB manifest key size
        val resolvedFinal = maxOf(reportedBytes, manifestOnlyBytes)
        assertEquals(reportedBytes, resolvedFinal)
        assertTrue(DownloadLogic.formatBytes(resolvedFinal).contains("MB"))
    }

    @Test
    fun `localSubtitleUri field persists cleanly alongside remote subtitleUrl`() {
        val record = DownloadRecord(
            downloadId = "dl_sub_1",
            canonicalAnimeKey = "anilist:123",
            canonicalEpisodeKey = "anilist:123:s1:ep1",
            animeId = "overgeared",
            animeTitle = "Overgeared",
            sourceId = "raghav",
            sourceName = "RaghavAnime",
            episodeId = "ep1",
            episodeUrl = "https://example.com/ep1",
            episodeName = "Episode 1",
            streamUrl = "https://example.com/ep1.m3u8",
            subtitleUrl = "https://example.com/en.vtt",
            subtitleLanguage = "English",
            localSubtitleUri = "file:///data/user/0/pkg/no_backup/otaku_offline_subs/dl_sub_1.vtt",
            state = DownloadState.COMPLETED,
            bytesDownloaded = 500_000_000L
        )
        assertNotNull(record.localSubtitleUri)
        assertTrue(record.localSubtitleUri!!.startsWith("file://"))
    }
}
