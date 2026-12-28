package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadRecord
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V130DownloadProgressAndDedupTest {

    private fun rec(
        bytes: Long,
        total: Long = -1L,
        reportedPercent: Float = -1f,
        state: DownloadState = DownloadState.DOWNLOADING
    ) = DownloadRecord(
        downloadId = "dl1",
        canonicalAnimeKey = "anilist:1",
        canonicalEpisodeKey = "anilist:1:s1:ep1",
        animeId = "a1",
        animeTitle = "Death March",
        sourceId = "s1",
        sourceName = "Source 1",
        episodeId = "ep1",
        episodeUrl = "https://example.com/ep1",
        episodeName = "Episode 1",
        streamUrl = "https://example.com/ep1.m3u8",
        state = state,
        bytesDownloaded = bytes,
        totalBytes = total,
        reportedPercent = reportedPercent
    )

    @Test
    fun `progressive download computes accurate percentage from total bytes`() {
        val r = rec(bytes = 180_000_000L, total = 400_000_000L)
        assertTrue(r.hasKnownProgress)
        assertEquals(0.45f, r.progressFraction, 0.001f)
    }

    @Test
    fun `hls download uses Media3 reported percent when totalBytes is unknown`() {
        val r = rec(bytes = 101_800_000L, total = -1L, reportedPercent = 42.5f)
        assertTrue(r.hasKnownProgress)
        assertEquals(0.425f, r.progressFraction, 0.001f)
    }

    @Test
    fun `unknown total and unknown percent produces indeterminate progress`() {
        val r = rec(bytes = 101_800_000L, total = -1L, reportedPercent = -1f)
        assertFalse(r.hasKnownProgress)
        assertEquals(0f, r.progressFraction, 0.001f)
    }

    @Test
    fun `completed download always reports full progress`() {
        val r = rec(bytes = 500_000_000L, total = 500_000_000L, state = DownloadState.COMPLETED)
        assertTrue(r.hasKnownProgress)
        assertEquals(1f, r.progressFraction, 0.001f)
    }
}
