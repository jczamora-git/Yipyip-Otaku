package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamCompatibilityChecker
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamManifest
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginIdentity
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorCategory
import com.jeiziproductions.yipyip.otaku.core.error.SourceErrorMapper
import com.jeiziproductions.yipyip.otaku.core.model.AnimeDetails
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.CompatibilityStatus
import com.jeiziproductions.yipyip.otaku.core.model.MediaPage
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.SourceKind
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.provider.AnimeSourceProvider
import com.jeiziproductions.yipyip.otaku.core.routing.SourceRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudStreamLifecycleAndIdentityTest {

    @Test
    fun stableKeySeparatesSameInternalNameAcrossRepositories() {
        val repoA = CloudStreamPluginIdentity.stableKey(
            "https://repo-a.example.com/repo.json",
            "GoTaku"
        )
        val repoB = CloudStreamPluginIdentity.stableKey(
            "https://repo-b.example.com/repo.json",
            "GoTaku"
        )
        assertNotEquals(repoA, repoB)
        assertTrue(repoA.endsWith("_GoTaku"))
        assertTrue(repoB.endsWith("_GoTaku"))
    }

    @Test
    fun sha256VerificationEnforcesIntegrityAndPrefixNormalization() {
        val digest = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertEquals(true, CloudStreamPluginIdentity.verifySha256(digest, "sha256-$digest"))
        assertEquals(true, CloudStreamPluginIdentity.verifySha256(digest.uppercase(), digest))
        assertEquals(false, CloudStreamPluginIdentity.verifySha256("deadbeef", "sha256-$digest"))
        assertEquals(false, CloudStreamPluginIdentity.verifySha256(null, "sha256-$digest"))
        assertNull(CloudStreamPluginIdentity.verifySha256(digest, null))
        assertNull(CloudStreamPluginIdentity.verifySha256(digest, "   "))
    }

    @Test
    fun unregisterByPackageCleansOnlyTargetPluginProviders() = runTest {
        val registry = SourceRegistry()
        val keyA = CloudStreamPluginIdentity.stableKey("https://repo-a.example/repo.json", "GoTaku")
        val keyB = CloudStreamPluginIdentity.stableKey("https://repo-b.example/repo.json", "GoTaku")

        assertTrue(registry.registerAnime(stubProvider("cloudstream.$keyA", "GoTaku")))
        assertTrue(registry.registerAnime(stubProvider("cloudstream.$keyB", "GoTaku")))
        assertEquals(2, registry.listByKind(SourceKind.ANIME).size)

        val removed = registry.unregisterByPackage("cloudstream.$keyA")
        assertEquals(1, removed)
        val remaining = registry.listByKind(SourceKind.ANIME)
        assertEquals(1, remaining.size)
        assertEquals("cloudstream.$keyB", remaining[0].extensionPackage)
    }

    @Test
    fun compatibilityCheckerDetectsMissingKotlinSetsKt() {
        val checker = CloudStreamCompatibilityChecker { className ->
            className != "kotlin.collections.SetsKt"
        }
        val report = checker.checkArchive(
            apiVersion = 1,
            hasClassesDex = true,
            hasManifestJson = true,
            manifest = CloudStreamManifest(
                name = "GoTaku",
                pluginClassName = "com.example.GoTakuPlugin",
                version = 15
            )
        )
        assertFalse(report.isCompatible)
        assertEquals(CompatibilityStatus.MISSING_RUNTIME_DEPENDENCY, report.status)
        assertTrue(report.missingRuntimeClasses.contains("kotlin.collections.SetsKt"))
    }

    @Test
    fun errorMapperPreservesRootCauseForSetsKtAndMainApiInitFailures() {
        val setsKtError = SourceErrorMapper.map(NoClassDefFoundError("kotlin/collections/SetsKt"))
        assertEquals(SourceErrorCategory.RUNTIME_LINKAGE, setsKtError.category)
        assertTrue(setsKtError.message.contains("SetsKt"))

        val initError = SourceErrorMapper.map(
            ExceptionInInitializerError(IllegalStateException("MainAPIKt failed"))
        )
        assertEquals(SourceErrorCategory.PROVIDER_CRASH, initError.category)
        assertTrue(initError.message.contains("MainAPIKt failed"))
        assertTrue(initError.message.contains("ExceptionInInitializerError"))
    }

    @Test
    fun errorMapperDistinguishesUnsupportedOperationFromCrash() {
        val err = SourceErrorMapper.map(UnsupportedOperationException("Main page unsupported"))
        assertEquals(SourceErrorCategory.UNSUPPORTED_OPERATION, err.category)
    }

    private fun stubProvider(pkg: String, name: String): AnimeSourceProvider = object : AnimeSourceProvider {
        override val descriptor = SourceDescriptor(
            id = "$pkg:$name",
            name = name,
            kind = SourceKind.ANIME,
            language = "en",
            extensionPackage = pkg,
            apiVersion = "1"
        )
        override suspend fun searchAnime(query: String, page: Int) = MediaPage<AnimeSummary>(emptyList())
        override suspend fun getAnimeDetails(anime: AnimeSummary) = AnimeDetails(anime.id, anime.url, anime.title, sourceId = descriptor.id)
        override suspend fun getEpisodes(anime: AnimeSummary) = emptyList<AnimeEpisode>()
        override suspend fun resolveStreams(episode: AnimeEpisode) = emptyList<StreamCandidate>()
    }
}
