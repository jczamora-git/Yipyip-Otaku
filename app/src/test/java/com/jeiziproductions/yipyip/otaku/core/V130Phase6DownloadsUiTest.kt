package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadRecord
import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadState
import com.jeiziproductions.yipyip.otaku.ui.screens.groupCompletedDownloadsByAnime
import org.junit.Assert.assertEquals
import org.junit.Test

class V130Phase6DownloadsUiTest {

    private fun dl(
        id: String,
        canonicalAnimeKey: String,
        title: String,
        sourceId: String,
        epNum: Float,
        dubStatus: String = "Subbed",
        state: DownloadState = DownloadState.COMPLETED,
        bytes: Long = 100_000L,
        completedAtMs: Long? = 100L,
        missing: Boolean = false
    ) = DownloadRecord(
        downloadId = id,
        canonicalAnimeKey = canonicalAnimeKey,
        canonicalEpisodeKey = "$canonicalAnimeKey:s1:ep${epNum.toInt()}",
        animeId = "$sourceId-$canonicalAnimeKey",
        animeTitle = title,
        sourceId = sourceId,
        sourceName = sourceId,
        episodeId = id,
        episodeUrl = "https://example.com/$id",
        episodeName = "Episode ${epNum.toInt()}",
        episodeNumber = epNum,
        season = 1,
        dubStatus = dubStatus,
        streamUrl = "https://example.com/$id.mp4",
        state = state,
        bytesDownloaded = bytes,
        completedAtMs = completedAtMs,
        updatedAtMs = completedAtMs ?: 0L,
        isFileMissing = missing
    )

    @Test
    fun `groups completed downloads by canonical anime across providers and sub dub`() {
        val records = listOf(
            dl("1", "anilist:10", "Death March", "anichan", 1f, "Subbed", bytes = 250_000L, completedAtMs = 100L),
            dl("2", "anilist:10", "Death March", "anikoto", 2f, "Dubbed", bytes = 350_000L, completedAtMs = 500L),
            dl("3", "anilist:20", "Other Anime", "anichan", 1f, "Subbed", bytes = 200_000L, completedAtMs = 300L),
            // Should be excluded from completed anime groups:
            dl("4", "anilist:10", "Death March", "anichan", 3f, state = DownloadState.DOWNLOADING, completedAtMs = null),
            dl("5", "anilist:10", "Death March", "anichan", 4f, state = DownloadState.COMPLETED, missing = true)
        )

        val groups = groupCompletedDownloadsByAnime(records)

        assertEquals(2, groups.size)
        // Sorted by most recent completed activity descending
        assertEquals("anilist:10", groups[0].canonicalAnimeKey)
        assertEquals(2, groups[0].completedCount)
        assertEquals(600_000L, groups[0].totalBytes)
        assertEquals("anilist:20", groups[1].canonicalAnimeKey)
        assertEquals(1, groups[1].completedCount)
    }
}
