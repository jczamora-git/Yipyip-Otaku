package com.jeiziproductions.yipyip.otaku.core.library

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local-first SharedPreferences store for user-created Custom Collections.
 * Stored in its own preferences file so existing Library and Watch History data
 * is never modified, overwritten, or risked during migrations.
 */
class CustomCollectionStore(context: Context) {

    private val prefs = (context.applicationContext ?: context)
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _collections = MutableStateFlow(loadCollections())
    val collections: StateFlow<List<CustomCollection>> = _collections.asStateFlow()

    fun createCollection(name: String, description: String = ""): CustomCollection? {
        val created = CustomCollectionLogic.createCollection(name, description) ?: return null
        val updated = listOf(created) + _collections.value
        _collections.value = updated
        persistCollections(updated)
        return created
    }

    fun updateCollection(collectionId: String, name: String, description: String): Boolean {
        val existing = _collections.value.firstOrNull { it.id == collectionId } ?: return false
        val renamed = CustomCollectionLogic.renameCollection(existing, name, description) ?: return false
        val updated = _collections.value.map { if (it.id == collectionId) renamed else it }
        _collections.value = updated
        persistCollections(updated)
        return true
    }

    /**
     * Deletes only the collection container. Never removes anime from Library or Watch History.
     */
    fun deleteCollection(collectionId: String) {
        val updated = CustomCollectionLogic.deleteCollection(_collections.value, collectionId)
        if (updated.size == _collections.value.size) return
        _collections.value = updated
        persistCollections(updated)
    }

    fun addAnimeToCollection(collectionId: String, item: CustomCollectionItem) {
        val updated = _collections.value.map { col ->
            if (col.id == collectionId) CustomCollectionLogic.addItem(col, item) else col
        }
        _collections.value = updated
        persistCollections(updated)
    }

    fun removeAnimeFromCollection(collectionId: String, animeKey: String) {
        val updated = _collections.value.map { col ->
            if (col.id == collectionId) CustomCollectionLogic.removeItem(col, animeKey) else col
        }
        _collections.value = updated
        persistCollections(updated)
    }

    /**
     * Toggles [item] membership inside [collectionId].
     * Returns true if the anime is now inside the collection, false if removed.
     */
    fun toggleAnimeInCollection(collectionId: String, item: CustomCollectionItem): Boolean {
        var added = false
        val updated = _collections.value.map { col ->
            if (col.id == collectionId) {
                val (nextCol, nowPresent) = CustomCollectionLogic.toggleItem(col, item)
                added = nowPresent
                nextCol
            } else {
                col
            }
        }
        _collections.value = updated
        persistCollections(updated)
        return added
    }

    private fun loadCollections(): List<CustomCollection> {
        val raw = prefs.getString(KEY_COLLECTIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    val name = o.optString("name").trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    val seenKeys = HashSet<String>()
                    val itemsArr = o.optJSONArray("items")
                    val items = buildList {
                        if (itemsArr != null) {
                            for (j in 0 until itemsArr.length()) {
                                val io = itemsArr.optJSONObject(j) ?: continue
                                val animeId = io.optString("animeId").trim()
                                val sourceId = io.optString("sourceId").trim()
                                if (animeId.isEmpty() || sourceId.isEmpty()) continue
                                val anilistId = if (io.has("anilistId") && !io.isNull("anilistId")) {
                                    io.optInt("anilistId").takeIf { it > 0 }
                                } else {
                                    null
                                }
                                val animeKey = io.optString("animeKey").trim().ifEmpty {
                                    CustomCollectionLogic.canonicalItemKey(anilistId, sourceId, animeId)
                                }
                                if (!seenKeys.add(animeKey)) continue
                                add(
                                    CustomCollectionItem(
                                        animeKey = animeKey,
                                        animeId = animeId,
                                        url = io.optString("url"),
                                        title = io.optString("title").ifBlank { "Untitled" },
                                        thumbnailUrl = io.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                                        sourceId = sourceId,
                                        sourceName = io.optString("sourceName").ifBlank { sourceId.substringAfterLast(':') },
                                        mediaType = io.optString("mediaType").takeIf { it.isNotBlank() },
                                        anilistId = anilistId,
                                        addedAtMs = io.optLong("addedAtMs", 0L)
                                    )
                                )
                            }
                        }
                    }
                    add(
                        CustomCollection(
                            id = id,
                            name = name,
                            description = o.optString("description").orEmpty(),
                            items = items,
                            createdAtMs = o.optLong("createdAtMs", 0L),
                            updatedAtMs = o.optLong("updatedAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistCollections(list: List<CustomCollection>) {
        val arr = JSONArray()
        list.forEach { col ->
            val itemsArr = JSONArray()
            col.items.forEach { item ->
                itemsArr.put(
                    JSONObject().apply {
                        put("animeKey", item.animeKey)
                        put("animeId", item.animeId)
                        put("url", item.url)
                        put("title", item.title)
                        item.thumbnailUrl?.let { put("thumbnailUrl", it) }
                        put("sourceId", item.sourceId)
                        put("sourceName", item.sourceName)
                        item.mediaType?.let { put("mediaType", it) }
                        item.anilistId?.let { put("anilistId", it) }
                        put("addedAtMs", item.addedAtMs)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", col.id)
                    put("name", col.name)
                    put("description", col.description)
                    put("items", itemsArr)
                    put("createdAtMs", col.createdAtMs)
                    put("updatedAtMs", col.updatedAtMs)
                }
            )
        }
        prefs.edit().putString(KEY_COLLECTIONS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "yipyip_otaku_collections_prefs"
        private const val KEY_COLLECTIONS = "custom_collections"
    }
}
