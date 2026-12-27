package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginEntry
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginLoadState
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.onboarding.OnboardingExtensionStatus
import com.jeiziproductions.yipyip.otaku.core.onboarding.OnboardingLogic
import com.jeiziproductions.yipyip.otaku.core.onboarding.OnboardingState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase5OnboardingTest {

    private fun plugin(
        name: String,
        repoUrl: String = "https://example.com/repo.json",
        downloaded: Boolean = false,
        approved: Boolean = false,
        loadState: CloudStreamPluginLoadState = CloudStreamPluginLoadState.NOT_DOWNLOADED,
        lastError: String? = null
    ) = CloudStreamPluginEntry(
        internalName = name,
        name = name,
        version = 1,
        apiVersion = 1,
        downloadUrl = "https://example.com/$name.cs3",
        repoUrl = repoUrl,
        isDownloaded = downloaded,
        userApproved = approved,
        autoRestoreEnabled = approved,
        loadState = loadState,
        lastError = lastError
    )

    private fun sourceFor(p: CloudStreamPluginEntry) = SourceDescriptor(
        id = "cloudstream:${p.stableKey}:${p.name}",
        name = p.name,
        kind = SourceKind.ANIME,
        language = "en",
        extensionPackage = "cloudstream.${p.stableKey}",
        apiVersion = "1"
    )

    @Test
    fun `fresh install shows onboarding while existing v1_0_0 user skips it`() {
        val fresh = OnboardingState()
        assertTrue(OnboardingLogic.shouldShowOnLaunch(fresh, hasExistingUserData = false))
        assertFalse(OnboardingLogic.shouldShowOnLaunch(fresh, hasExistingUserData = true))
    }

    @Test
    fun `completed and skipped onboarding never retrigger automatically`() {
        assertFalse(
            OnboardingLogic.shouldShowOnLaunch(
                OnboardingState(completed = true),
                hasExistingUserData = false
            )
        )
        assertFalse(
            OnboardingLogic.shouldShowOnLaunch(
                OnboardingState(skipped = true),
                hasExistingUserData = false
            )
        )
    }

    @Test
    fun `step index clamps safely across process recreation`() {
        assertEquals(0, OnboardingLogic.clampStep(-3))
        assertEquals(2, OnboardingLogic.clampStep(2))
        assertEquals(3, OnboardingLogic.clampStep(99))
    }

    @Test
    fun `curated extensions resolve dynamically without inventing missing entries`() {
        val raghav = plugin("RaghavAnime", downloaded = true, approved = true, loadState = CloudStreamPluginLoadState.LOADED)
        val gotaku = plugin("GoTaku", downloaded = false)
        val other = plugin("UnrelatedSource")

        val resolved = OnboardingLogic.resolveCuratedExtensions(
            plugins = listOf(raghav, gotaku, other),
            activeSources = listOf(sourceFor(raghav))
        )

        assertEquals(2, resolved.size)
        val rItem = resolved.first { it.spec.displayName == "RaghavAnime" }
        assertEquals(OnboardingExtensionStatus.ACTIVE, rItem.status)
        assertTrue(rItem.isActiveProvider)

        val gItem = resolved.first { it.spec.displayName == "GoTaku" }
        assertEquals(OnboardingExtensionStatus.NOT_INSTALLED, gItem.status)
        assertFalse(gItem.isActiveProvider)
    }

    @Test
    fun `partial failure isolates failed extension without affecting active providers`() {
        val good = plugin("GoTaku", downloaded = true, approved = true, loadState = CloudStreamPluginLoadState.LOADED)
        val bad = plugin("AniChan", downloaded = false, loadState = CloudStreamPluginLoadState.FAILED, lastError = "HTTP 500")

        val resolved = OnboardingLogic.resolveCuratedExtensions(
            plugins = listOf(good, bad),
            activeSources = listOf(sourceFor(good))
        )
        assertEquals(OnboardingExtensionStatus.ACTIVE, resolved.first { it.spec.displayName == "GoTaku" }.status)
        assertEquals(OnboardingExtensionStatus.FAILED, resolved.first { it.spec.displayName == "AniChan" }.status)

        val (installed, active) = OnboardingLogic.summarizeResults(listOf(good, bad), listOf(sourceFor(good)))
        assertEquals(1, installed)
        assertEquals(1, active)
    }

    @Test
    fun `downloaded extension is not falsely counted as active provider`() {
        val downloadedOnly = plugin("ReAnime", downloaded = true, approved = false, loadState = CloudStreamPluginLoadState.ARCHIVE_VALID)
        val (installed, active) = OnboardingLogic.summarizeResults(listOf(downloadedOnly), emptyList())
        assertEquals(1, installed)
        assertEquals(0, active)
    }

    @Test
    fun `whats new does not trigger before target version and triggers once on 1_2_0`() {
        assertFalse(
            OnboardingLogic.shouldShowWhatsNewAuto(
                installedVersionName = "1.0.0",
                lastAcknowledgedVersion = "",
                isEstablishedUser = true
            )
        )
        assertFalse(
            OnboardingLogic.shouldShowWhatsNewAuto(
                installedVersionName = "1.1.0",
                lastAcknowledgedVersion = "1.0.0",
                isEstablishedUser = true
            )
        )
        assertTrue(
            OnboardingLogic.shouldShowWhatsNewAuto(
                installedVersionName = "1.2.0",
                lastAcknowledgedVersion = "1.1.0",
                isEstablishedUser = true
            )
        )
        assertTrue(
            OnboardingLogic.shouldShowWhatsNewAuto(
                installedVersionName = "1.2.0",
                lastAcknowledgedVersion = "1.0.0",
                isEstablishedUser = true
            )
        )
        assertFalse(
            OnboardingLogic.shouldShowWhatsNewAuto(
                installedVersionName = "1.2.0",
                lastAcknowledgedVersion = "1.2.0",
                isEstablishedUser = true
            )
        )
        assertFalse(
            OnboardingLogic.shouldShowWhatsNewAuto(
                installedVersionName = "1.2.0",
                lastAcknowledgedVersion = "1.1.0",
                isEstablishedUser = false
            )
        )
    }

    @Test
    fun `semver comparison handles standard release versions`() {
        assertTrue(OnboardingLogic.compareSemver("1.1.0", "1.0.0") > 0)
        assertTrue(OnboardingLogic.compareSemver("1.0.0", "1.1.0") < 0)
        assertEquals(0, OnboardingLogic.compareSemver("v1.1.0", "1.1.0"))
        assertTrue(OnboardingLogic.compareSemver("1.10.0", "1.2.0") > 0)
    }
}
