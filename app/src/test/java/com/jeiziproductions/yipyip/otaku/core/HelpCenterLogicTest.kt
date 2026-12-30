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

    @Test
    fun `sharing troubleshooting category and quick help entries are searchable without duplicate ids`() {
        val quickIds = HelpCenterCatalog.QUICK_HELP_ITEMS.map { it.id }
        assertEquals(quickIds.size, quickIds.toSet().size)
        val troubleIds = HelpCenterCatalog.TROUBLESHOOTING_ITEMS.map { it.id }
        assertEquals(troubleIds.size, troubleIds.toSet().size)

        val sharingOnly = HelpCenterCatalog.filterTroubleshooting(
            "",
            com.jeiziproductions.yipyip.otaku.core.settings.TroubleshootingFilter.SHARING
        )
        assertEquals(5, sharingOnly.size)
        assertTrue(sharingOnly.all { it.category == TroubleshootingCategory.SHARING })

        val allItems = HelpCenterCatalog.filterTroubleshooting(
            "",
            com.jeiziproductions.yipyip.otaku.core.settings.TroubleshootingFilter.ALL
        )
        assertTrue(allItems.containsAll(sharingOnly))

        assertTrue(HelpCenterCatalog.filterQuickHelp("share card").any { it.id == "recommend_anime" })
        assertTrue(HelpCenterCatalog.filterQuickHelp("anime shelf").any { it.id == "share_collection" })
        assertTrue(HelpCenterCatalog.filterQuickHelp("png").any { it.id == "recommend_anime" })
        assertTrue(HelpCenterCatalog.filterQuickHelp("gallery").any { it.id == "share_collection" })
    }
}
