/*
 * Provenance: Adapted from https://github.com/recloudstream/cloudstream
 * File: app/src/main/java/com/lagradost/cloudstream3/CloudStreamApp.kt
 * License: GNU General Public License v3.0 (GPL-3.0) — see LICENSE and NOTICE.md.
 *
 * Minimal host bridge exposing the upstream `CloudStreamApp.Companion` binary contract
 * (`context`, `setKey`, `removeKey`) backed by Yipyip Otaku's real `Application` context
 * and namespaced `DataStore` SharedPreferences.
 *
 * Does NOT replace `YipyipOtakuApplication` in `AndroidManifest.xml` and does NOT bundle
 * CloudStream's UI, Crash reporting (ACRA), or image loader setup.
 */
package com.lagradost.cloudstream3

import android.content.Context
import com.lagradost.cloudstream3.utils.DataStore
import java.lang.ref.WeakReference

class CloudStreamApp {
    companion object {
        private var _context: WeakReference<Context>? = null

        var context: Context?
            get() = _context?.get()
            private set(value) {
                _context = value?.let { WeakReference(it.applicationContext ?: it) }
            }

        /**
         * Called by Yipyip Otaku's real `Application` and plugin engine adapter to supply
         * the active application context without replacing `YipyipOtakuApplication`.
         */
        @JvmStatic
        fun attachHostContext(hostContext: Context) {
            context = hostContext.applicationContext ?: hostContext
        }

        fun <T> setKey(path: String, value: T) {
            val ctx = context ?: return
            DataStore.setKey(ctx, path, value)
        }

        fun <T> setKey(folder: String, path: String, value: T) {
            val ctx = context ?: return
            DataStore.setKey(ctx, folder, path, value)
        }

        fun removeKey(path: String) {
            val ctx = context ?: return
            DataStore.removeKey(ctx, path)
        }

        fun removeKey(folder: String, path: String) {
            val ctx = context ?: return
            DataStore.removeKey(ctx, folder, path)
        }
    }
}
