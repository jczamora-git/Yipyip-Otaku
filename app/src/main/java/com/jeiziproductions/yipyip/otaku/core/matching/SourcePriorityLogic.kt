package com.jeiziproductions.yipyip.otaku.core.matching

import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor

/**
 * Pure, testable source priority ordering for Automatic Source Selection (v1.3.0 Phase 1).
 *
 * Priority order:
 * 1. Explicit per-anime source override (if installed and eligible)
 * 2. Global preferred streaming source (if not [AUTO_SOURCE_ID] and eligible)
 * 3. First installed/activated eligible source in stable persisted order
 * 4. Remaining installed eligible sources in deterministic order
 *
 * Never mutates saved user preferences when a preferred source is temporarily unavailable.
 */
object SourcePriorityLogic {
    const val AUTO_SOURCE_ID = "auto"

    fun orderEligibleSources(
        sources: List<SourceDescriptor>,
        globalPreferredSourceId: String = AUTO_SOURCE_ID,
        installedOrderIds: List<String> = emptyList(),
        explicitPerAnimeSourceId: String? = null
    ): List<SourceDescriptor> {
        if (sources.size <= 1) return sources
        val byId = sources.associateBy { it.id }
        val result = ArrayList<SourceDescriptor>(sources.size)
        val seen = HashSet<String>(sources.size)

        fun addIfEligible(id: String?) {
            if (id.isNullOrBlank() || id == AUTO_SOURCE_ID) return
            val src = byId[id] ?: return
            if (seen.add(src.id)) {
                result.add(src)
            }
        }

        // 1. Explicit per-anime override
        addIfEligible(explicitPerAnimeSourceId)

        // 2. Global preferred source
        addIfEligible(globalPreferredSourceId)

        // 3. Stable installed/activated order
        for (orderId in installedOrderIds) {
            addIfEligible(orderId)
        }

        // 4. Deterministic fallback for any remaining eligible sources
        sources
            .filter { it.id !in seen }
            .sortedWith(compareBy({ it.name.lowercase() }, { it.id }))
            .forEach { src ->
                if (seen.add(src.id)) {
                    result.add(src)
                }
            }

        return result
    }

    fun resolvePreferredLabel(
        preferredSourceId: String,
        sources: List<SourceDescriptor>
    ): String {
        if (preferredSourceId.isBlank() || preferredSourceId == AUTO_SOURCE_ID) {
            return "Automatic (Default)"
        }
        val match = sources.firstOrNull { it.id == preferredSourceId }
        return match?.name ?: "Automatic (Preferred unavailable)"
    }
}
