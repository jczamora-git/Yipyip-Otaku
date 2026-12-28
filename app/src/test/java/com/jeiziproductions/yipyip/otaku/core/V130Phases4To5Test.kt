package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadFormat
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadLogic
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadRecord
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadStorageLocation
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.StreamType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class V130Phases4To5Test {

    @Test
    fun `sanitizes unsafe path characters and formats episode filenames`() {
        assertEquals("Re Zero Starting Life", DownloadLogic.sanitizeFileName("Re:Zero / Starting*Life?"))
        assertEquals("Episode 01.mp4", DownloadLogic.buildEpisodeFileName(1f, "Ep 1", "Subbed", "mp4"))
        assertEquals("Episode 12 (Dub).mp4", DownloadLogic.buildEpisodeFileName(12f, "Ep 12", "Dubbed", "mp4"))
        assertEquals(
            "Download/Yipyip Otaku/Anime/Death March",
            DownloadLogic.buildPublicRelativeDir(DownloadStorageLocation.PUBLIC_DOWNLOADS, "Death March")
        )
        assertEquals(
            "Movies/Yipyip Otaku/Death March",
            DownloadLogic.buildPublicRelativeDir(DownloadStorageLocation.MOVIES_GALLERY, "Death March")
        )
    }

    @Test
    fun `detects progressive HLS and DASH formats accurately`() {
        val mp4 = StreamCandidate(url = "https://cdn.example.com/ep1.mp4", streamType = StreamType.PROGRESSIVE, quality = "1080p")
        val hls = StreamCandidate(url = "https://cdn.example.com/master.m3u8", streamType = StreamType.HLS, quality = "720p")
        val dash = StreamCandidate(url = "https://cdn.example.com/manifest.mpd", streamType = StreamType.DASH, quality = "720p")
        assertEquals(DownloadFormat.PROGRESSIVE, DownloadLogic.detectFormat(mp4))
        assertEquals(DownloadFormat.ADAPTIVE_HLS, DownloadLogic.detectFormat(hls))
        assertEquals(DownloadFormat.ADAPTIVE_DASH, DownloadLogic.detectFormat(dash))
        assertEquals("video/mp4" to "mp4", DownloadLogic.guessMimeTypeAndExt(mp4.url, DownloadFormat.PROGRESSIVE))
        assertEquals("application/x-mpegURL" to "m3u8", DownloadLogic.guessMimeTypeAndExt(hls.url, DownloadFormat.ADAPTIVE_HLS))
    }

    @Test
    fun `canonical download key separates sub and dub variants`() {
        val subKey = DownloadLogic.canonicalDownloadKey("anilist:100:s1:ep1", "Subbed")
        val dubKey = DownloadLogic.canonicalDownloadKey("anilist:100:s1:ep1", "Dubbed")
        assertNotEquals(subKey, dubKey)
        assertEquals(subKey, DownloadLogic.canonicalDownloadKey("anilist:100:s1:ep1", null))
    }

    @Test
    fun `computes storage stats ignoring missing files`() {
        fun rec(id: String, state: DownloadState, bytes: Long, missing: Boolean = false) = DownloadRecord(
            downloadId = id,
            canonicalAnimeKey = "anilist:1",
            canonicalEpisodeKey = "anilist:1:s1:ep$id",
            animeId = "a1",
            animeTitle = "Sample",
            sourceId = "s1",
            sourceName = "Source 1",
            episodeId = id,
            episodeUrl = "https://example.com/$id",
            episodeName = "Ep $id",
            streamUrl = "https://example.com/$id.mp4",
            state = state,
            bytesDownloaded = bytes,
            isFileMissing = missing
        )
        val stats = DownloadLogic.computeStats(
            records = listOf(
                rec("1", DownloadState.COMPLETED, 100_000L),
                rec("2", DownloadState.COMPLETED, 200_000L, missing = true),
                rec("3", DownloadState.QUEUED, 0L),
                rec("4", DownloadState.DOWNLOADING, 50_000L),
                rec("5", DownloadState.FAILED, 10_000L)
            ),
            availableDeviceBytes = 2_000_000_000L
        )
        assertEquals(100_000L, stats.totalDownloadedBytes)
        assertEquals(1, stats.completedCount)
        assertEquals(1, stats.queuedCount)
        assertEquals(1, stats.activeCount)
        assertEquals(1, stats.failedCount)
        assertTrue(DownloadLogic.hasEnoughStorage(200L * 1024 * 1024, 100L * 1024 * 1024))
        assertFalse(DownloadLogic.hasEnoughStorage(10L * 1024 * 1024, 0L))
    }
}
