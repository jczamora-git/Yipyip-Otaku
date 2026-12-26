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

data class CloudStreamEngineStatus(
    val hostRuntimeAvailable: Boolean = false,
    val kotlinReflectionFunctional: Boolean = false,
    val pluginLoaderInitialized: Boolean = false,
    val mainApiInitialized: Boolean = false,
    val registeredProviders: Int = 0,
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
    val lastError: String? = null
)
