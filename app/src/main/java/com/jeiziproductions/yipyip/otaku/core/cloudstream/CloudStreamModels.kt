package com.jeiziproductions.yipyip.otaku.core.cloudstream

import com.jeiziproductions.yipyip.otaku.core.model.CompatibilityStatus

data class CloudStreamRepo(
    val url: String,
    val name: String,
    val description: String? = null,
    val manifestVersion: Int = 1,
    val pluginListUrls: List<String> = emptyList(),
    val pluginCount: Int = 0,
    val fetchedAtMs: Long = 0L,
    val lastError: String? = null
)

data class CloudStreamManifest(
    val name: String? = null,
    val pluginClassName: String? = null,
    val version: Int? = null,
    val requiresResources: Boolean = false
)

data class CloudStreamCompatibilityReport(
    val status: CompatibilityStatus,
    val isCompatible: Boolean,
    val reason: String,
    val apiVersion: Int?,
    val hasClassesDex: Boolean = false,
    val hasManifestJson: Boolean = false,
    val requiresResources: Boolean = false,
    val missingRuntimeClasses: List<String> = emptyList(),
    val referencedRuntimeSymbols: List<String> = emptyList(),
    val referencedLibraries: List<String> = emptyList()
)

enum class CloudStreamPluginLoadState {
    NOT_DOWNLOADED,
    DOWNLOADED,
    METADATA_COMPATIBLE,
    ARCHIVE_VALID,
    ENTRY_CLASS_RESOLVED,
    HOST_API_COMPATIBLE,
    INITIALIZED,
    PROVIDER_REGISTERED,
    FUNCTIONAL,
    INCOMPATIBLE,
    LOADED,
    FAILED
}

enum class CloudStreamStageStatus {
    PASS,
    FAIL,
    BLOCKED,
    PENDING
}

enum class EngineHealth {
    READY,
    DEGRADED,
    BLOCKED,
    NOT_TESTED
}

data class CloudStreamEngineStatus(
    val hostRuntimeAvailable: Boolean = false,
    val kotlinRuntimeClassesPresent: Boolean = false,
    val cryptographyDependencyAvailable: Boolean = false,
    val cryptographyProviderRegistered: Boolean = false,
    val cryptographySelfTestPassed: Boolean = false,
    val kotlinReflectionFunctional: Boolean = false,
    val pluginLoaderInitialized: Boolean = false,
    val mainApiInitialized: Boolean = false,
    val extractorRegistryInitialized: Boolean = false,
    val classLoaderName: String = "",
    val classLoaderChain: String = "",
    val buildType: String = "",
    val isDebugBuild: Boolean = false,
    val isInMemoryFastDeploy: Boolean = false,
    val health: EngineHealth = EngineHealth.NOT_TESTED,
    val registeredProviders: Int = 0,
    val registeredExtractors: Int = 0,
    val missingComponents: List<String> = emptyList(),
    val diagnosticHint: String? = null
)

data class CloudStreamPluginStages(
    val downloadSuccessful: CloudStreamStageStatus = CloudStreamStageStatus.PENDING,
    val fileValidated: CloudStreamStageStatus = CloudStreamStageStatus.PENDING,
    val runtimeAvailable: CloudStreamStageStatus = CloudStreamStageStatus.PENDING,
    val pluginInitialized: CloudStreamStageStatus = CloudStreamStageStatus.PENDING,
    val providerRegistered: CloudStreamStageStatus = CloudStreamStageStatus.PENDING
)

enum class ExtensionRestoreState {
    IDLE,
    RESTORING,
    COMPLETE,
    PARTIAL_FAILURE
}

/**
 * Pure decision helper for extension auto-restore and duplicate provider prevention.
 */
object ExtensionRestoreDecision {
    fun shouldRestore(
        isDownloaded: Boolean,
        userApproved: Boolean,
        autoRestoreEnabled: Boolean,
        isCompatible: Boolean,
        alreadyRegistered: Boolean
    ): Boolean {
        return isDownloaded && userApproved && autoRestoreEnabled && isCompatible && !alreadyRegistered
    }

    fun hasDuplicateProvider(
        sourceId: String,
        registeredSourceIds: Set<String>
    ): Boolean {
        return sourceId.isBlank() || sourceId in registeredSourceIds
    }
}

data class CloudStreamPluginEntry(
    val internalName: String,
    val name: String,
    val version: Int,
    val apiVersion: Int,
    val downloadUrl: String,
    val repoUrl: String,
    val tvTypes: List<String> = emptyList(),
    val language: String? = null,
    val description: String? = null,
    val authors: List<String> = emptyList(),
    val status: Int = 1,
    val expectedFileHash: String? = null,
    val actualSha256: String? = null,
    val hashVerified: Boolean? = null,
    val isDownloaded: Boolean = false,
    val localFilePath: String? = null,
    val manifest: CloudStreamManifest? = null,
    val compatibility: CloudStreamCompatibilityReport? = null,
    val loadState: CloudStreamPluginLoadState = CloudStreamPluginLoadState.NOT_DOWNLOADED,
    val stages: CloudStreamPluginStages = CloudStreamPluginStages(),
    val userApproved: Boolean = false,
    val autoRestoreEnabled: Boolean = false,
    val installedVersion: Int? = null,
    val hasUpdate: Boolean = false,
    val lastError: String? = null
) {
    /**
     * Repository-scoped stable identity preventing collisions when two repositories
     * publish plugins sharing the same `internalName`.
     */
    val stableKey: String
        get() = CloudStreamPluginIdentity.stableKey(repoUrl, internalName)
}

object CloudStreamPluginIdentity {
    fun stableKey(repoUrl: String, internalName: String): String {
        val safeName = sanitizeSegment(internalName)
        if (repoUrl.isBlank()) return safeName
        val repoHash = java.security.MessageDigest.getInstance("SHA-256")
            .digest(repoUrl.trim().toByteArray(Charsets.UTF_8))
            .take(4)
            .joinToString("") { "%02x".format(it) }
        return "${repoHash}_$safeName"
    }

    fun sanitizeSegment(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)

    fun normalizeHash(rawHash: String?): String? =
        rawHash?.trim()?.removePrefix("sha256-")?.takeIf { it.isNotBlank() }?.lowercase()

    fun verifySha256(actualHex: String?, expectedRaw: String?): Boolean? {
        val expected = normalizeHash(expectedRaw) ?: return null
        val actual = actualHex?.trim()?.lowercase() ?: return false
        return actual == expected
    }
}
