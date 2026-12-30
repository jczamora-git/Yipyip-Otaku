package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.settings.HelpCenterCatalog
import com.jeiziproductions.yipyip.otaku.core.settings.PlayerGestureDemo
import com.jeiziproductions.yipyip.otaku.core.settings.TroubleshootingAction
import com.jeiziproductions.yipyip.otaku.core.settings.TroubleshootingCategory
import com.jeiziproductions.yipyip.otaku.core.settings.TroubleshootingIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HelpCenterLogicTest {

    @Test
    fun `gesture demos match implemented left right mapping`() {
        assertTrue(PlayerGestureDemo.BRIGHTNESS.caption.contains("left", ignoreCase = true))
        assertTrue(PlayerGestureDemo.VOLUME.caption.contains("right", ignoreCase = true))
        assertTrue(PlayerGestureDemo.VOLUME.detail.contains("200%"))
        assertEquals(6, PlayerGestureDemo.entries.size)
    }

    @Test
    fun `troubleshooting covers all five categories with valid icons and no outdated bottom bar references`() {
        val categoriesPresent = HelpCenterCatalog.TROUBLESHOOTING_ITEMS.map { it.category }.toSet()
        assertEquals(TroubleshootingCategory.entries.toSet(), categoriesPresent)

        HelpCenterCatalog.TROUBLESHOOTING_ITEMS.forEach { item ->
            assertTrue(item.steps.isNotEmpty())
            assertTrue(item.actionLabel.isNotBlank())
            val joined = (item.steps + item.explanation).joinToString(" ")
            assertFalse(joined.contains("bottom navigation", ignoreCase = true))
        }

        val playback = HelpCenterCatalog.TROUBLESHOOTING_ITEMS.first { it.id == "playback_failed" }
        assertEquals(TroubleshootingIcon.PLAY, playback.icon)
        assertTrue(HelpCenterCatalog.TROUBLESHOOTING_ITEMS.any { it.action == TroubleshootingAction.OPEN_DOWNLOADS })
        assertTrue(HelpCenterCatalog.TROUBLESHOOTING_ITEMS.any { it.action == TroubleshootingAction.OPEN_SUBTITLE_SETTINGS })
        assertTrue(HelpCenterCatalog.TROUBLESHOOTING_ITEMS.any { it.action == TroubleshootingAction.OPEN_SEARCH })
        assertTrue(HelpCenterCatalog.TROUBLESHOOTING_ITEMS.any { it.action == TroubleshootingAction.OPEN_LIBRARY })
        assertTrue(HelpCenterCatalog.TROUBLESHOOTING_ITEMS.any { it.action == TroubleshootingAction.OPEN_SETTINGS })
        assertTrue(HelpCenterCatalog.TROUBLESHOOTING_ITEMS.any { it.action == TroubleshootingAction.OPEN_UPDATES })
    }

    @Test
    fun `quick help filtering matches titles answers and keywords`() {
        assertEquals(HelpCenterCatalog.QUICK_HELP_ITEMS.size, HelpCenterCatalog.filterQuickHelp("").size)
        val serverHits = HelpCenterCatalog.filterQuickHelp("mirror")
        assertTrue(serverHits.any { it.id == "change_server" })
        val dlHits = HelpCenterCatalog.filterQuickHelp("offline")
        assertTrue(dlHits.any { it.id == "download_episodes" })
        assertTrue(HelpCenterCatalog.filterQuickHelp("xyznonexistent").isEmpty())
    }

    @Test
    fun `troubleshooting filtering narrows by problem text and category`() {
        val subHits = HelpCenterCatalog.filterTroubleshooting("subtitles")
        assertTrue(subHits.any { it.id == "subtitles_missing" })
        assertTrue(subHits.any { it.id == "offline_subtitles_missing" })
        assertTrue(HelpCenterCatalog.filterTroubleshooting("xyznonexistent").isEmpty())
    }
}
