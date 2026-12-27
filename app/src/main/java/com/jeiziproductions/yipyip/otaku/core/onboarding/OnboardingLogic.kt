package com.jeiziproductions.yipyip.otaku.core.onboarding

import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginEntry
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginLoadState
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor

enum class OnboardingExtensionStatus(val label: String) {
    NOT_INSTALLED("Not Installed"),
    DOWNLOADING("Downloading"),
    INSTALLED("Installed"),
    LOADING("Loading"),
    ACTIVE("Active"),
    FAILED("Failed"),
    SKIPPED("Skipped")
}

data class CuratedExtensionSpec(
    val displayName: String,
    val aliases: List<String>
)

data class OnboardingExtensionItem(
    val spec: CuratedExtensionSpec,
    val plugin: CloudStreamPluginEntry?,
    val status: OnboardingExtensionStatus,
    val isActiveProvider: Boolean,
    val errorMessage: String? = null
)

data class OnboardingState(
    val completed: Boolean = false,
    val skipped: Boolean = false,
    val currentStep: Int = 0,
    val lastAcknowledgedVersion: String = ""
) {
    val isFinished: Boolean get() = completed || skipped
}

data class WhatsNewHighlight(
    val title: String,
    val description: String
)

object OnboardingLogic {
    const val TOTAL_STEPS = 4
    const val TARGET_HIGHLIGHTS_VERSION = "1.2.0"

    val CURATED_EXTENSIONS: List<CuratedExtensionSpec> = listOf(
        CuratedExtensionSpec("RaghavAnime", listOf("raghavanime")),
        CuratedExtensionSpec("GoTaku", listOf("gotaku")),
        CuratedExtensionSpec("AniKotoAnime", listOf("anikotoanime", "anikoto")),
        CuratedExtensionSpec("AniChan", listOf("anichan")),
        CuratedExtensionSpec("ReAnime", listOf("reanime"))
    )

    val V1_2_0_HIGHLIGHTS: List<WhatsNewHighlight> = listOf(
        WhatsNewHighlight("Custom library collections", "Create, rename, and organize anime into Spotify-style collections with poster cover artwork."),
        WhatsNewHighlight("Unified Add to Library", "Manage watchlist status and custom collections together in one bottom sheet."),
        WhatsNewHighlight("Smart Auto Watch Status", "Automatically sets Watching on progress and Completed when a finished season is fully watched."),
        WhatsNewHighlight("Centralized episode tracking", "Watched states and safe resume progress sync across compatible sources and Subbed/Dubbed versions."),
        WhatsNewHighlight("Preferred Anime Version", "Subbed is now the default, with a global Subbed/Dubbed option in App Settings."),
        WhatsNewHighlight("Improved Up Next player", "Watched and in-progress indicators, immediate episode switching, loading states, and retry on failure."),
        WhatsNewHighlight("Improved Edit Home", "Smoother drag-and-drop sorting, swipe-to-hide sections, restore controls, and Reset confirmation."),
        WhatsNewHighlight("Subtitle & orientation fixes", "Preserves positioned signs, prevents overlapping cues, and restores orientation cleanly on exit.")
    )

    val V1_1_0_HIGHLIGHTS: List<WhatsNewHighlight> = listOf(
        WhatsNewHighlight("Persistent extensions", "Approved and enabled extensions restore automatically after app restarts."),
        WhatsNewHighlight("Episode watched tracking", "Automatic completion detection with configurable thresholds and manual overrides."),
        WhatsNewHighlight("Viewing statistics", "Track episodes watched, completed titles, activity, and real watch time in Data."),
        WhatsNewHighlight("Home customization", "Reorder discovery sections using drag-and-drop in Edit Home."),
        WhatsNewHighlight("Personalized recommendations", "Local-first For You, Because You Watched, and Interested collections."),
        WhatsNewHighlight("Smart watchlist reminders", "Optional inactivity reminders and weekly notifications with anti-spam cooldown."),
        WhatsNewHighlight("Onboarding and source setup", "Guided first-launch setup with explicit approval for third-party extensions.")
    )

    /**
     * Determines whether onboarding should be displayed automatically on launch.
     * Existing v1.0.0 users (detected by prior local data) are never forced into onboarding.
     */
    fun shouldShowOnLaunch(
        state: OnboardingState,
        hasExistingUserData: Boolean
    ): Boolean {
        if (state.isFinished) return false
        if (hasExistingUserData) return false
        return true
    }

    /**
     * Clamps step index to valid onboarding range [0..3].
     */
    fun clampStep(step: Int): Int = step.coerceIn(0, TOTAL_STEPS - 1)

    /**
     * Resolves curated extension specs strictly against real catalog/installed entries.
     * Never invents missing entries or fabricates URLs.
     */
    fun resolveCuratedExtensions(
        plugins: List<CloudStreamPluginEntry>,
        activeSources: List<SourceDescriptor>,
        activeStatuses: Map<String, OnboardingExtensionStatus> = emptyMap(),
        skippedKeys: Set<String> = emptySet(),
        errors: Map<String, String> = emptyMap()
    ): List<OnboardingExtensionItem> {
        val activePackages = activeSources.map { it.extensionPackage }.toSet()
        return CURATED_EXTENSIONS.mapNotNull { spec ->
            val matched = plugins.firstOrNull { p ->
                val normName = p.name.lowercase().replace(Regex("[^a-z0-9]"), "")
                val normInternal = p.internalName.lowercase().replace(Regex("[^a-z0-9]"), "")
                spec.aliases.any { alias ->
                    normName == alias || normInternal == alias || normName.contains(alias) || normInternal.contains(alias)
                }
            } ?: return@mapNotNull null

            val isActive = matched.isDownloaded && "cloudstream.${matched.stableKey}" in activePackages
            val overrideStatus = activeStatuses[matched.stableKey]
            val resolvedStatus = when {
                isActive -> OnboardingExtensionStatus.ACTIVE
                overrideStatus != null -> overrideStatus
                matched.stableKey in skippedKeys -> OnboardingExtensionStatus.SKIPPED
                matched.loadState == CloudStreamPluginLoadState.FAILED -> OnboardingExtensionStatus.FAILED
                matched.isDownloaded -> OnboardingExtensionStatus.INSTALLED
                else -> OnboardingExtensionStatus.NOT_INSTALLED
            }
            OnboardingExtensionItem(
                spec = spec,
                plugin = matched,
                status = resolvedStatus,
                isActiveProvider = isActive,
                errorMessage = errors[matched.stableKey] ?: matched.lastError
            )
        }
    }

    /**
     * Counts real installed vs active provider numbers without equating the two.
     */
    fun summarizeResults(
        plugins: List<CloudStreamPluginEntry>,
        activeSources: List<SourceDescriptor>
    ): Pair<Int, Int> {
        val installed = plugins.count { it.isDownloaded }
        val active = plugins.count { p ->
            p.isDownloaded && activeSources.any { it.extensionPackage == "cloudstream.${p.stableKey}" }
        }
        return installed to active
    }

    /**
     * Determines whether the automatic What's New sheet should be shown for an upgraded user.
     * Does NOT trigger while the actual installed versionName is still 1.0.0.
     */
    fun shouldShowWhatsNewAuto(
        installedVersionName: String,
        lastAcknowledgedVersion: String,
        isEstablishedUser: Boolean
    ): Boolean {
        if (!isEstablishedUser) return false
        if (installedVersionName.isBlank()) return false
        if (compareSemver(installedVersionName, TARGET_HIGHLIGHTS_VERSION) < 0) return false
        if (lastAcknowledgedVersion == installedVersionName) return false
        if (lastAcknowledgedVersion.isNotBlank() && compareSemver(installedVersionName, lastAcknowledgedVersion) <= 0) {
            return false
        }
        return true
    }

    fun compareSemver(a: String, b: String): Int {
        val pa = a.trim().removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val pb = b.trim().removePrefix("v").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(pa.size, pb.size)
        for (i in 0 until maxLen) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
