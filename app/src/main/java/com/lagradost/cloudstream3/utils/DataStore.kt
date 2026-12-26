/*
 * Provenance: Adapted from https://github.com/recloudstream/cloudstream
 * File: app/src/main/java/com/lagradost/cloudstream3/utils/DataStore.kt
 * License: GNU General Public License v3.0 (GPL-3.0) — see LICENSE and NOTICE.md.
 *
 * Minimal real SharedPreferences-backed DataStore preserving the upstream JVM package,
 * object name, and method signatures required by CloudStream plugins (including inlined
 * `CloudStreamApp.getKey<T>` calls such as RaghavAnime's `CustomPosters`).
 * Uses a dedicated namespaced preference file isolated from Yipyip Otaku's own settings.
 */
package com.lagradost.cloudstream3.utils

import android.content.Context
import android.content.SharedPreferences
import com.lagradost.cloudstream3.mapper

object DataStore {
    const val PREFS_NAME = "yipyip_otaku_cloudstream_datastore"

    fun getFolderName(folder: String, path: String): String = "$folder/$path"

    fun getSharedPrefs(context: Context): SharedPreferences =
        (context.applicationContext ?: context).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun <T> setKey(context: Context, path: String, value: T) {
        val prefs = getSharedPrefs(context)
        val editor = prefs.edit()
        if (value == null) {
            editor.remove(path)
        } else {
            editor.putString(path, mapper.writeValueAsString(value))
        }
        editor.apply()
    }

    fun <T> setKey(context: Context, folder: String, path: String, value: T) {
        setKey(context, getFolderName(folder, path), value)
    }

    fun removeKey(context: Context, path: String) {
        getSharedPrefs(context).edit().remove(path).apply()
    }

    fun removeKey(context: Context, folder: String, path: String) {
        removeKey(context, getFolderName(folder, path))
    }

    fun containsKey(context: Context, path: String): Boolean =
        getSharedPrefs(context).contains(path)

    fun containsKey(context: Context, folder: String, path: String): Boolean =
        containsKey(context, getFolderName(folder, path))
}
