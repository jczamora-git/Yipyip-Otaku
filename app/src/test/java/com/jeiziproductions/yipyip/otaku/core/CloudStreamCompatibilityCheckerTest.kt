package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamCompatibilityChecker
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamDexInspector
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamManifest
import com.jeiziproductions.yipyip.otaku.core.model.CompatibilityStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudStreamCompatibilityCheckerTest {

    private val noRuntime = CloudStreamCompatibilityChecker { false }
    private val withRuntime = CloudStreamCompatibilityChecker { true }

    @Test
    fun reportsMissingRuntimeHonestly() {
        val manifest = CloudStreamManifest(
            name = "TestPlugin",
            pluginClassName = "com.example.TestPlugin",
            version = 1,
            requiresResources = false
        )
        val report = noRuntime.checkArchive(
            apiVersion = 1,
            hasClassesDex = true,
            hasManifestJson = true,
            manifest = manifest
        )
        assertFalse(report.isCompatible)
        assertEquals(CompatibilityStatus.MISSING_RUNTIME_DEPENDENCY, report.status)
        assertTrue(report.missingRuntimeClasses.isNotEmpty())
    }

    @Test
    fun rejectsMissingDexOrManifest() {
        val report = withRuntime.checkArchive(
            apiVersion = 1,
            hasClassesDex = false,
            hasManifestJson = true,
            manifest = CloudStreamManifest(pluginClassName = "com.example.TestPlugin")
        )
        assertFalse(report.isCompatible)
        assertEquals(CompatibilityStatus.MISSING_METADATA, report.status)
    }

    @Test
    fun rejectsWrongApiVersion() {
        val report = withRuntime.checkArchive(
            apiVersion = 2,
            hasClassesDex = true,
            hasManifestJson = true,
            manifest = CloudStreamManifest(pluginClassName = "com.example.TestPlugin")
        )
        assertFalse(report.isCompatible)
        assertEquals(CompatibilityStatus.INCOMPATIBLE_API_VERSION, report.status)
    }

    @Test
    fun rejectsMalformedDexAndPropagatesSymbols() {
        val badDex = CloudStreamDexInspector.inspect(byteArrayOf(1, 2, 3))
        assertFalse(badDex.isValidDex)

        val inspection = CloudStreamDexInspector.DexInspectionResult(
            isValidDex = true,
            referencedRuntimeSymbols = listOf("cloudstream3.MainAPI", "cloudstream3.app (NiceHttp)"),
            referencedLibraries = listOf("com.github.Blatzar:NiceHttp", "org.jsoup:jsoup")
        )
        val report = noRuntime.checkArchive(
            apiVersion = 1,
            hasClassesDex = true,
            hasManifestJson = true,
            manifest = CloudStreamManifest(pluginClassName = "com.example.TestPlugin"),
            dexInspection = inspection
        )
        assertFalse(report.isCompatible)
        assertEquals(2, report.referencedLibraries.size)
        assertTrue(report.reason.contains("NiceHttp"))
    }
}
