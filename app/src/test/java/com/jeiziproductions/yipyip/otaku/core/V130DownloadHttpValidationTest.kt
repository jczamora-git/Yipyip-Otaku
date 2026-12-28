package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.downloads.DownloadHttpValidation
import com.jeiziproductions.yipyip.otaku.core.downloads.MediaResponseValidation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V130DownloadHttpValidationTest {

    @Test
    fun `accepts valid video and octet-stream content types`() {
        assertTrue(DownloadHttpValidation.validateContentType("video/mp4") is MediaResponseValidation.Valid)
        assertTrue(DownloadHttpValidation.validateContentType("video/webm; codecs=vp9") is MediaResponseValidation.Valid)
        assertTrue(DownloadHttpValidation.validateContentType("application/octet-stream") is MediaResponseValidation.Valid)
        assertTrue(DownloadHttpValidation.validateContentType(null) is MediaResponseValidation.Valid)
    }

    @Test
    fun `rejects html error pages json and disguised playlists`() {
        val html = DownloadHttpValidation.validateContentType("text/html; charset=utf-8")
        assertTrue(html is MediaResponseValidation.Invalid)

        val json = DownloadHttpValidation.validateContentType("application/json")
        assertTrue(json is MediaResponseValidation.Invalid)

        val playlist = DownloadHttpValidation.validateContentType("application/vnd.apple.mpegurl")
        assertTrue(playlist is MediaResponseValidation.Invalid)
        assertEquals("playlist_mismatch", (playlist as MediaResponseValidation.Invalid).category)
    }

    @Test
    fun `validates HTTP 206 Content-Range start byte safely`() {
        assertTrue(DownloadHttpValidation.canSafelyAppendResume(206, "bytes 1024-2047/4096", 1024L))
        assertFalse(DownloadHttpValidation.canSafelyAppendResume(206, "bytes 0-2047/4096", 1024L))
        assertFalse(DownloadHttpValidation.canSafelyAppendResume(200, "bytes 1024-2047/4096", 1024L))
        assertFalse(DownloadHttpValidation.canSafelyAppendResume(206, null, 1024L))
        assertEquals(4096L, DownloadHttpValidation.parseContentRangeTotal("bytes 1024-2047/4096"))
        assertEquals(-1L, DownloadHttpValidation.parseContentRangeTotal("bytes 1024-2047/*"))
    }

    @Test
    fun `classifies HTTP 403 and 404 with user-friendly messages`() {
        val (msg403, cat403) = DownloadHttpValidation.classifyHttpStatusError(403)
        assertEquals("server_rejected_403", cat403)
        assertTrue(msg403.contains("doesn't allow downloading"))

        val (_, cat404) = DownloadHttpValidation.classifyHttpStatusError(404)
        assertEquals("link_expired_404", cat404)
    }
}
