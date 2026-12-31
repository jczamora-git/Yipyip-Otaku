package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.changelog.AppChangelog
import com.jeiziproductions.yipyip.otaku.core.changelog.ChangelogCategory
import com.jeiziproductions.yipyip.otaku.core.changelog.ChangelogRelease
import com.jeiziproductions.yipyip.otaku.core.changelog.ChangelogSection
import com.jeiziproductions.yipyip.otaku.core.update.UpdateRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppChangelogTest {

    @Test
    fun `normalizeVersion strips leading v and build suffixes`() {
        assertEquals("1.3.1", AppChangelog.normalizeVersion("1.3.1"))
        assertEquals("1.3.1", AppChangelog.normalizeVersion("v1.3.1"))
        assertEquals("1.3.1", AppChangelog.normalizeVersion("V1.3.1-debug"))
        assertEquals("1.3.2", AppChangelog.normalizeVersion("  v1.3.2+build42 "))
    }

    @Test
    fun `resolveForVersion returns verified v1_3_1 release notes offline`() {
        val release = AppChangelog.resolveForVersion("v1.3.1")
        assertNotNull(release)
        assertEquals("1.3.1", release!!.version)
        assertEquals("Player Reliability & Experience Patch", release.title)

        val sections = AppChangelog.visibleSections(release)
        assertEquals(
            listOf(
                ChangelogCategory.WHATS_NEW,
                ChangelogCategory.IMPROVEMENTS,
                ChangelogCategory.FIXES,
                ChangelogCategory.KNOWN_LIMITATIONS
            ),
            sections.map { it.category }
        )
        assertTrue(sections.all { it.items.isNotEmpty() })
    }

    @Test
    fun `resolveForVersion matches future releases and returns null when missing`() {
        val future = ChangelogRelease(
            version = "1.3.2",
            title = "Future Patch",
            sections = listOf(ChangelogSection(ChangelogCategory.FIXES, listOf("Sample fix")))
        )
        val matched = AppChangelog.resolveForVersion("1.3.2", listOf(future) + AppChangelog.RELEASES)
        assertEquals("1.3.2", matched?.version)

        assertNull(AppChangelog.resolveForVersion("9.9.9"))
        assertNull(AppChangelog.resolveForVersion("   "))
    }

    @Test
    fun `visibleSections omits empty categories and enforces canonical order`() {
        val release = ChangelogRelease(
            version = "2.0.0",
            sections = listOf(
                ChangelogSection(ChangelogCategory.FIXES, listOf("Fix A")),
                ChangelogSection(ChangelogCategory.IMPROVEMENTS, listOf("   ", "")),
                ChangelogSection(ChangelogCategory.WHATS_NEW, listOf("Feature A"))
            )
        )
        val visible = AppChangelog.visibleSections(release)
        assertEquals(listOf(ChangelogCategory.WHATS_NEW, ChangelogCategory.FIXES), visible.map { it.category })
    }

    @Test
    fun `full changelog url uses official repository constant`() {
        assertEquals("${UpdateRepository.REPOSITORY_URL}/blob/main/CHANGELOG.md", AppChangelog.FULL_CHANGELOG_URL)
    }
}
