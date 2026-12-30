package com.jeiziproductions.yipyip.otaku.core.recommendations

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local-first SharedPreferences store for recommendation feedback,
 * Interested collection snapshots, reversible Not-for-me suppressions,
 * surprise cooldown, and recommendation preferences.
 */
class RecommendationStore(context: Context) {

    private val prefs = (context.applicationContext ?: context)
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _interested = MutableStateFlow(loadSnapshots(KEY_INTERESTED))
    val interested: StateFlow<Map<Int, RecommendationSnapshot>> = _interested.asStateFlow()

    private val _rejected = MutableStateFlow(loadSnapshots(KEY_REJECTED))
    val rejected: StateFlow<Map<Int, RecommendationSnapshot>> = _rejected.asStateFlow()

    private val _hiddenGroups = MutableStateFlow(loadSnapshots(KEY_HIDDEN_GROUPS))
    val hiddenGroups: StateFlow<Map<Int, RecommendationSnapshot>> = _hiddenGroups.asStateFlow()

    private val _preferences = MutableStateFlow(loadPrefs())
    val preferences: StateFlow<RecommendationPreferences> = _preferences.asStateFlow()

    fun markInterested(snapshot: RecommendationSnapshot) {
        if (snapshot.anilistId <= 0) return
        val nextInterested = _interested.value + (snapshot.anilistId to snapshot)
        val nextRejected = _rejected.value - snapshot.anilistId
        _interested.value = nextInterested
        _rejected.value = nextRejected
        persistSnapshots(KEY_INTERESTED, nextInterested)
        persistSnapshots(KEY_REJECTED, nextRejected)
    }

    fun removeInterested(anilistId: Int) {
        if (anilistId <= 0) return
        val next = _interested.value - anilistId
        _interested.value = next
        persistSnapshots(KEY_INTERESTED, next)
    }

    fun markNotForMe(snapshot: RecommendationSnapshot) {
        if (snapshot.anilistId <= 0) return
        val nextRejected = _rejected.value + (snapshot.anilistId to snapshot)
        val nextInterested = _interested.value - snapshot.anilistId
        _rejected.value = nextRejected
        _interested.value = nextInterested
        persistSnapshots(KEY_REJECTED, nextRejected)
        persistSnapshots(KEY_INTERESTED, nextInterested)
    }

    fun undoNotForMe(anilistId: Int) {
        if (anilistId <= 0) return
        val next = _rejected.value - anilistId
        _rejected.value = next
        persistSnapshots(KEY_REJECTED, next)
    }

    fun clearAllFeedback() {
        _interested.value = emptyMap()
        _rejected.value = emptyMap()
        prefs.edit()
            .remove(KEY_INTERESTED)
            .remove(KEY_REJECTED)
            .apply()
    }

    /**
     * Hides a "Because You Watched" source-anime group independently of individual
     * Interested / Not-for-me feedback, watch history, and Library state.
     */
    fun hideGroup(snapshot: RecommendationSnapshot) {
        if (snapshot.anilistId <= 0) return
        val next = _hiddenGroups.value + (snapshot.anilistId to snapshot)
        _hiddenGroups.value = next
        persistSnapshots(KEY_HIDDEN_GROUPS, next)
    }

    fun restoreGroup(anilistId: Int) {
        if (anilistId <= 0) return
        val next = _hiddenGroups.value - anilistId
        _hiddenGroups.value = next
        persistSnapshots(KEY_HIDDEN_GROUPS, next)
    }

    fun clearHiddenGroups() {
        _hiddenGroups.value = emptyMap()
        prefs.edit().remove(KEY_HIDDEN_GROUPS).apply()
    }

    fun setPersonalizedEnabled(enabled: Boolean) {
        val next = _preferences.value.copy(personalizedEnabled = enabled)
        _preferences.value = next
        persistPrefs(next)
    }

    fun setSurpriseEnabled(enabled: Boolean) {
        val next = _preferences.value.copy(surpriseEnabled = enabled)
        _preferences.value = next
        persistPrefs(next)
    }

    fun recordSurpriseShown(nowMs: Long = System.currentTimeMillis()) {
        val next = _preferences.value.copy(lastSurpriseShownAtMs = nowMs)
        _preferences.value = next
        persistPrefs(next)
    }

    private fun loadPrefs(): RecommendationPreferences {
        return RecommendationPreferences(
            personalizedEnabled = prefs.getBoolean(KEY_PERSONALIZED_ENABLED, true),
            surpriseEnabled = prefs.getBoolean(KEY_SURPRISE_ENABLED, true),
            lastSurpriseShownAtMs = prefs.getLong(KEY_LAST_SURPRISE_MS, 0L)
        )
    }

    private fun persistPrefs(p: RecommendationPreferences) {
        prefs.edit()
            .putBoolean(KEY_PERSONALIZED_ENABLED, p.personalizedEnabled)
            .putBoolean(KEY_SURPRISE_ENABLED, p.surpriseEnabled)
            .putLong(KEY_LAST_SURPRISE_MS, p.lastSurpriseShownAtMs)
            .apply()
    }

    private fun loadSnapshots(key: String): Map<Int, RecommendationSnapshot> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            val result = LinkedHashMap<Int, RecommendationSnapshot>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optInt("anilistId", 0)
                if (id <= 0) continue
                val genres = buildList {
                    val gArr = o.optJSONArray("genres")
                    if (gArr != null) {
                        for (j in 0 until gArr.length()) {
                            val g = gArr.optString(j).trim()
                            if (g.isNotEmpty()) add(g)
                        }
                    }
                }
                result[id] = RecommendationSnapshot(
                    anilistId = id,
                    title = o.optString("title").ifBlank { "Untitled" },
                    coverImageUrl = o.optString("coverImageUrl").takeIf { it.isNotBlank() },
                    format = o.optString("format").takeIf { it.isNotBlank() },
                    averageScore = if (o.has("averageScore") && !o.isNull("averageScore")) o.optInt("averageScore") else null,
                    seasonYear = if (o.has("seasonYear") && !o.isNull("seasonYear")) o.optInt("seasonYear") else null,
                    genres = genres,
                    savedAtMs = o.optLong("savedAtMs", 0L)
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun persistSnapshots(key: String, map: Map<Int, RecommendationSnapshot>) {
        val arr = JSONArray()
        map.values.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("anilistId", s.anilistId)
                    put("title", s.title)
                    s.coverImageUrl?.let { put("coverImageUrl", it) }
                    s.format?.let { put("format", it) }
                    s.averageScore?.let { put("averageScore", it) }
                    s.seasonYear?.let { put("seasonYear", it) }
                    put("genres", JSONArray().apply { s.genres.forEach { put(it) } })
                    put("savedAtMs", s.savedAtMs)
                }
            )
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "yipyip_otaku_recommendations_prefs"
        private const val KEY_INTERESTED = "interested_snapshots"
        private const val KEY_REJECTED = "rejected_snapshots"
        private const val KEY_HIDDEN_GROUPS = "hidden_group_snapshots"
        private const val KEY_PERSONALIZED_ENABLED = "personalized_enabled"
        private const val KEY_SURPRISE_ENABLED = "surprise_enabled"
        private const val KEY_LAST_SURPRISE_MS = "last_surprise_shown_ms"
    }
}
