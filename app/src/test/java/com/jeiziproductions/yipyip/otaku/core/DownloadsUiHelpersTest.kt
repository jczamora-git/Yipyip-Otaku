package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadFormat
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadRecord
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState
import com.jeiziproductions.yipyip.otaku.ui.screens.formatEpisodeNumberLabel
import com.jeiziproductions.yipyip.otaku.ui.screens.formatOfflineEpisodeTitle
import com.jeiziproductions.yipyip.otaku.ui.screens.groupCompletedDownloadsByAnime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadsUiHelpersTest {

    private fun record(
        id: String,
        canonicalAnimeKey: String,
        title: String,
        episodeName: String,
        epNum: Float? = 1f,
        dubStatus: String? = "Subbed",
        state: DownloadState = DownloadState.COMPLETED,
        bytes: Long = 100_000_000L,
        isFileMissing: Boolean = false
    ) = DownloadRecord(
        downloadId = id,
        canonicalAnimeKey = canonicalAnimeKey,
        canonicalEpisodeKey = "$canonicalAnimeKey:s1e${epNum?.toInt() ?: 0}",
        animeId = id,
        animeTitle = title,
        sourceId = "cs:test",
        sourceName = "TestSource",
        episodeId = "ep_$id",
        episodeUrl = "https://example.com/$id",
        episodeName = episodeName,
        episodeNumber = epNum,
        season = 1,
        dubStatus = dubStatus,
        quality = "1080p",
        format = DownloadFormat.ADAPTIVE_HLS,
        streamUrl = "https://example.com/$id.m3u8",
        state = state,
        bytesDownloaded = bytes,
        isFileMissing = isFileMissing,
        updatedAtMs = 1_000L,
        completedAtMs = 1_000L
    )

    @Test
    fun `strips redundant subbed and dubbed prefixes when badge is shown`() {
        assertEquals("Legendary Class", formatOfflineEpisodeTitle("[Subbed] Legendary Class", "Subbed"))
        assertEquals("Episode 2", formatOfflineEpisodeTitle("[Dubbed] - Episode 2", "Dubbed"))
        assertEquals("Pilot", formatOfflineEpisodeTitle("(Sub) Pilot", "Subbed"))
        assertEquals("[Subbed] Pilot", formatOfflineEpisodeTitle("[Subbed] Pilot", null))
        assertEquals("Episode", formatOfflineEpisodeTitle("   ", "Subbed"))
    }

    @Test
    fun `formats episode numbers cleanly`() {
        assertEquals("1", formatEpisodeNumberLabel(1.0f))
        assertEquals("12", formatEpisodeNumberLabel(12.0f))
        assertEquals("12.5", formatEpisodeNumberLabel(12.5f))
        assertNull(formatEpisodeNumberLabel(null))
        assertNull(formatEpisodeNumberLabel(0f))
    }

    @Test
    fun `groups completed non-missing episodes canonically across providers`() {
        val list = listOf(
            record("1", "anilist:100", "Shared Show", "Ep 1", epNum = 1f, bytes = 200L),
            record("2", "anilist:100", "Shared Show", "Ep 2", epNum = 2f, bytes = 300L),
            record("3", "anilist:100", "Shared Show", "Ep 3", epNum = 3f, state = DownloadState.FAILED, bytes = 50L),
            record("4", "anilist:100", "Shared Show", "Ep 4", epNum = 4f, isFileMissing = true, bytes = 400L)
        )
        val groups = groupCompletedDownloadsByAnime(list)
        assertEquals(1, groups.size)
        assertEquals(2, groups.first().completedCount)
        assertEquals(500L, groups.first().totalBytes)
    }

    @Test
    fun `empty completed list returns no anime groups`() {
        val list = listOf(
            record("1", "anilist:100", "Queued Show", "Ep 1", state = DownloadState.QUEUED)
        )
        assertTrue(groupCompletedDownloadsByAnime(list).isEmpty())
    }
}
