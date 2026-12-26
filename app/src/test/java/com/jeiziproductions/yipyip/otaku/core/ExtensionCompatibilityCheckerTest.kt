package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.extension.ExtensionCompatibilityChecker
import com.jeiziproductions.yipyip.otaku.core.model.CompatibilityStatus
import com.jeiziproductions.yipyip.otaku.core.model.ExtensionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtensionCompatibilityCheckerTest {

    private val allRuntimeClassesPresent = ExtensionCompatibilityChecker { true }
    private val noRuntimeClassesPresent = ExtensionCompatibilityChecker { false }

    @Test
    fun parsesAnimeAndMangaLibVersions() {
        assertEquals("16", allRuntimeClassesPresent.parseLibVersion(ExtensionType.ANIME, "16.3"))
        assertEquals("14", allRuntimeClassesPresent.parseLibVersion(ExtensionType.ANIME, "14.12"))
        assertEquals("1.4", allRuntimeClassesPresent.parseLibVersion(ExtensionType.MANGA, "1.4.25"))
        assertEquals("1.5", allRuntimeClassesPresent.parseLibVersion(ExtensionType.MANGA, "1.5.0"))
    }

    @Test
    fun flagsOutOfRangeAnimeApiVersion() {
        val report = allRuntimeClassesPresent.check(
            extensionType = ExtensionType.ANIME,
            versionName = "17.0",
            classNames = listOf(".TestSource"),
            signingCertSha256 = "AA:BB"
        )
        assertFalse(report.isCompatible)
        assertEquals(CompatibilityStatus.INCOMPATIBLE_API_VERSION, report.status)
    }

    @Test
    fun flagsMissingRuntimeDependenciesHonestly() {
        val report = noRuntimeClassesPresent.check(
            extensionType = ExtensionType.MANGA,
            versionName = "1.4.12",
            classNames = listOf(".TestMangaSource"),
            signingCertSha256 = "AA:BB"
        )
        assertFalse(report.isCompatible)
        assertEquals(CompatibilityStatus.MISSING_RUNTIME_DEPENDENCY, report.status)
        assertTrue(report.missingRuntimeClasses.isNotEmpty())
    }

    @Test
    fun passesWhenAllRequirementsMet() {
        val report = allRuntimeClassesPresent.check(
            extensionType = ExtensionType.ANIME,
            versionName = "16.2",
            classNames = listOf(".TestAnimeSource"),
            signingCertSha256 = "AA:BB"
        )
        assertTrue(report.isCompatible)
        assertEquals(CompatibilityStatus.COMPATIBLE, report.status)
    }

    @Test
    fun acceptsFactoryOnlyMetadata() {
        val report = allRuntimeClassesPresent.check(
            extensionType = ExtensionType.MANGA,
            versionName = "1.4.25",
            classNames = emptyList(),
            factoryClassNames = listOf(".TestSourceFactory"),
            signingCertSha256 = "AA:BB"
        )
        assertTrue(report.isCompatible)
        assertEquals(CompatibilityStatus.COMPATIBLE, report.status)
    }
}
