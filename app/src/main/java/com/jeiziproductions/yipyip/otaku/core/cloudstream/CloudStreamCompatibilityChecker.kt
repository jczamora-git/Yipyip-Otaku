package com.jeiziproductions.yipyip.otaku.core.cloudstream

import com.jeiziproductions.yipyip.otaku.core.model.CompatibilityStatus

/**
 * Evaluates CloudStream plugin (`.cs3`) compatibility independently of Android APK extensions.
 *
 * Licensing note: CloudStream's host runtime (`com.lagradost.cloudstream3.*`) is GPL-3.0.
 * Yipyip Otaku does NOT bundle or copy GPL runtime code; therefore plugins requiring those
 * classes are honestly classified as [CompatibilityStatus.MISSING_RUNTIME_DEPENDENCY].
 */
class CloudStreamCompatibilityChecker(
    private val classExists: (String) -> Boolean = ::defaultClassExists
) {
    fun checkMetadataOnly(apiVersion: Int): CloudStreamCompatibilityReport {
        if (apiVersion != SUPPORTED_API_VERSION) {
            return CloudStreamCompatibilityReport(
                status = CompatibilityStatus.INCOMPATIBLE_API_VERSION,
                isCompatible = false,
                reason = "Plugin apiVersion=$apiVersion differs from CloudStream target apiVersion=$SUPPORTED_API_VERSION.",
                apiVersion = apiVersion
            )
        }
        val missing = REQUIRED_HOST_RUNTIME_CLASSES.filterNot { classExists(it) }
        if (missing.isNotEmpty()) {
            return CloudStreamCompatibilityReport(
                status = CompatibilityStatus.MISSING_RUNTIME_DEPENDENCY,
                isCompatible = false,
                reason = "CloudStream GPL-3.0 host runtime is not bundled. Missing: ${missing.joinToString(", ")}.",
                apiVersion = apiVersion,
                missingRuntimeClasses = missing
            )
        }
        return CloudStreamCompatibilityReport(
            status = CompatibilityStatus.COMPATIBLE,
            isCompatible = true,
            reason = "Metadata apiVersion=$apiVersion and host runtime ABI are available.",
            apiVersion = apiVersion
        )
    }

    fun checkArchive(
        apiVersion: Int,
        hasClassesDex: Boolean,
        hasManifestJson: Boolean,
        manifest: CloudStreamManifest?,
        dexInspection: CloudStreamDexInspector.DexInspectionResult? = null
    ): CloudStreamCompatibilityReport {
        if (!hasClassesDex || !hasManifestJson) {
            val missingParts = buildList {
                if (!hasClassesDex) add("classes.dex")
                if (!hasManifestJson) add("manifest.json")
            }
            return CloudStreamCompatibilityReport(
                status = CompatibilityStatus.MISSING_METADATA,
                isCompatible = false,
                reason = "Invalid .cs3 archive: missing ${missingParts.joinToString(", ")}.",
                apiVersion = apiVersion,
                hasClassesDex = hasClassesDex,
                hasManifestJson = hasManifestJson,
                requiresResources = manifest?.requiresResources ?: false
            )
        }

        if (manifest?.pluginClassName.isNullOrBlank()) {
            return CloudStreamCompatibilityReport(
                status = CompatibilityStatus.MISSING_METADATA,
                isCompatible = false,
                reason = "manifest.json is missing required pluginClassName.",
                apiVersion = apiVersion,
                hasClassesDex = true,
                hasManifestJson = true,
                requiresResources = manifest?.requiresResources ?: false
            )
        }

        if (apiVersion != SUPPORTED_API_VERSION) {
            return CloudStreamCompatibilityReport(
                status = CompatibilityStatus.INCOMPATIBLE_API_VERSION,
                isCompatible = false,
                reason = "Plugin apiVersion=$apiVersion is unsupported (expected $SUPPORTED_API_VERSION).",
                apiVersion = apiVersion,
                hasClassesDex = true,
                hasManifestJson = true,
                requiresResources = manifest.requiresResources,
                referencedRuntimeSymbols = dexInspection?.referencedRuntimeSymbols.orEmpty(),
                referencedLibraries = dexInspection?.referencedLibraries.orEmpty()
            )
        }

        val missing = REQUIRED_HOST_RUNTIME_CLASSES.filterNot { classExists(it) }
        if (missing.isNotEmpty()) {
            val refLibs = dexInspection?.referencedLibraries.orEmpty()
            val refSymbols = dexInspection?.referencedRuntimeSymbols.orEmpty()
            val extraDetail = buildString {
                if (refSymbols.isNotEmpty()) append(" DEX symbols: ${refSymbols.joinToString(", ")}.")
                if (refLibs.isNotEmpty()) append(" Transitive libs: ${refLibs.joinToString(", ")}.")
            }
            return CloudStreamCompatibilityReport(
                status = CompatibilityStatus.MISSING_RUNTIME_DEPENDENCY,
                isCompatible = false,
                reason = "Valid .cs3 archive (class=${manifest.pluginClassName}, " +
                    "requiresResources=${manifest.requiresResources}), blocked by missing CloudStream " +
                    "GPL-3.0 host runtime: ${missing.joinToString(", ")}.$extraDetail",
                apiVersion = apiVersion,
                hasClassesDex = true,
                hasManifestJson = true,
                requiresResources = manifest.requiresResources,
                missingRuntimeClasses = missing,
                referencedRuntimeSymbols = refSymbols,
                referencedLibraries = refLibs
            )
        }

        return CloudStreamCompatibilityReport(
            status = CompatibilityStatus.COMPATIBLE,
            isCompatible = true,
            reason = "Compatible .cs3 plugin archive (${manifest.pluginClassName}).",
            apiVersion = apiVersion,
            hasClassesDex = true,
            hasManifestJson = true,
            requiresResources = manifest.requiresResources,
            referencedRuntimeSymbols = dexInspection?.referencedRuntimeSymbols.orEmpty(),
            referencedLibraries = dexInspection?.referencedLibraries.orEmpty()
        )
    }

    companion object {
        const val SUPPORTED_API_VERSION = 1

        val REQUIRED_HOST_RUNTIME_CLASSES = listOf(
            "com.lagradost.cloudstream3.MainAPI",
            "com.lagradost.cloudstream3.MainAPIKt",
            "com.lagradost.cloudstream3.plugins.BasePlugin",
            "com.lagradost.cloudstream3.plugins.Plugin",
            "com.lagradost.cloudstream3.plugins.CloudstreamPlugin",
            "com.lagradost.cloudstream3.utils.ExtractorLink",
            "kotlin.collections.SetsKt",
            "kotlin.collections.CollectionsKt",
            "kotlin.jvm.internal.Intrinsics",
            "kotlin.jvm.internal.Reflection",
            "kotlin.reflect.jvm.internal.ReflectionFactoryImpl"
        )

        private fun defaultClassExists(className: String): Boolean {
            return try {
                Class.forName(className, false, CloudStreamCompatibilityChecker::class.java.classLoader)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }
}
