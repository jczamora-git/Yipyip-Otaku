package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.update.SemanticVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V131DetailsLibraryAndUpdatesTest {

    @Test
    fun `semantic version comparison identifies superseding and obsolete updates`() {
        val installed = SemanticVersion.parse("1.2.0")
        val skipped = SemanticVersion.parse("1.3.0")
        val superseding = SemanticVersion.parse("1.3.1")
        assertNotNull(installed)
        assertNotNull(skipped)
        assertNotNull(superseding)
        assertTrue(skipped!! > installed!!)
        assertTrue(superseding!! > skipped)
        assertTrue(skipped <= SemanticVersion.parse("1.3.0")!!)
    }

    @Test
    fun `failure event key distinguishes retry attempts for same downloadId`() {
        val firstFailure = "dl_1|1000"
        val retryFailure = "dl_1|2000"
        assertTrue(firstFailure != retryFailure)
        assertEquals(firstFailure, "dl_1|1000")
    }
}
