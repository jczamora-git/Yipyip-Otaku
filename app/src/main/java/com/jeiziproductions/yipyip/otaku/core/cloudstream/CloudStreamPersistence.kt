package com.jeiziproductions.yipyip.otaku.core.cloudstream

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight SharedPreferences persistence for CloudStream repositories, verified plugin
 * checksums, versions, and explicit user trust approvals. No extra Gradle dependencies.
 * Never auto-executes plugins on restore.
 */
class CloudStreamPersistence(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    data class PersistedPlugin(
        val internalName: String,
        val repoUrl: String,
        val version: Int,
        val apiVersion: Int,
        val localFilePath: String,
        val sha256: String?,
        val userApproved: Boolean,
        val autoRestoreEnabled: Boolean = false,
        val installedAtMs: Long = 0L
    )

    fun saveRepoUrls(urls: List<String>) {
        val arr = JSONArray()
        urls.distinct().forEach { arr.put(it) }
        prefs.edit().putString(KEY_REPOS, arr.toString()).apply()
    }

    fun loadRepoUrls(): List<String> {
        val raw = prefs.getString(KEY_REPOS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val u = arr.optString(i).trim()
                    if (u.isNotEmpty()) add(u)
                }
            }
        }.getOrDefault(emptyList())
    }

    fun savePlugins(plugins: List<PersistedPlugin>) {
        val arr = JSONArray()
        plugins.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("internalName", p.internalName)
                    put("repoUrl", p.repoUrl)
                    put("version", p.version)
                    put("apiVersion", p.apiVersion)
                    put("localFilePath", p.localFilePath)
                    p.sha256?.let { put("sha256", it) }
                    put("userApproved", p.userApproved)
                    put("autoRestoreEnabled", p.autoRestoreEnabled)
                    if (p.installedAtMs > 0L) put("installedAtMs", p.installedAtMs)
                }
            )
        }
        prefs.edit().putString(KEY_PLUGINS, arr.toString()).apply()
    }

    fun loadPlugins(): List<PersistedPlugin> {
        val raw = prefs.getString(KEY_PLUGINS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val internalName = obj.optString("internalName")
                    val path = obj.optString("localFilePath")
                    if (internalName.isBlank() || path.isBlank()) continue
                    val approved = obj.optBoolean("userApproved", false)
                    // Backward-compatible migration: v1.0.0 entries without autoRestoreEnabled
                    // default to userApproved so previously approved extensions auto-restore.
                    val autoRestore = if (obj.has("autoRestoreEnabled")) {
                        obj.optBoolean("autoRestoreEnabled", false)
                    } else {
                        approved
                    }
                    add(
                        PersistedPlugin(
                            internalName = internalName,
                            repoUrl = obj.optString("repoUrl"),
                            version = obj.optInt("version", 0),
                            apiVersion = obj.optInt("apiVersion", 1),
                            localFilePath = path,
                            sha256 = obj.optString("sha256").takeIf { it.isNotBlank() },
                            userApproved = approved,
                            autoRestoreEnabled = autoRestore,
                            installedAtMs = obj.optLong("installedAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveSourceInstallOrder(sourceIds: List<String>) {
        val arr = JSONArray()
        sourceIds.distinct().forEach { id -> if (id.isNotBlank()) arr.put(id) }
        prefs.edit().putString(KEY_SOURCE_ORDER, arr.toString()).apply()
    }

    fun loadSourceInstallOrder(): List<String> {
        val raw = prefs.getString(KEY_SOURCE_ORDER, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i).trim()
                    if (id.isNotEmpty()) add(id)
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "yipyip_otaku_cloudstream_prefs"
        private const val KEY_REPOS = "repo_urls"
        private const val KEY_PLUGINS = "downloaded_plugins"
        private const val KEY_SOURCE_ORDER = "source_install_order"
    }
}
