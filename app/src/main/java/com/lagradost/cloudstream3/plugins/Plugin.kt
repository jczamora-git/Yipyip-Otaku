/*
 * Provenance: Adapted from https://github.com/recloudstream/cloudstream
 * File: app/src/main/java/com/lagradost/cloudstream3/plugins/Plugin.kt
 * License: GNU General Public License v3.0 (GPL-3.0) — see LICENSE and NOTICE.md.
 *
 * Included so CloudStream plugins that subclass `com.lagradost.cloudstream3.plugins.Plugin`
 * (rather than `BasePlugin` directly, which lives in `library-android:4.9.1`) resolve their
 * superclass cleanly. UI-coupled `registerVideoClickAction` is intentionally omitted because
 * CloudStream's `VideoClickAction` UI layer is not bundled in Yipyip Otaku.
 */
package com.lagradost.cloudstream3.plugins

import android.content.Context
import android.content.res.Resources
import kotlin.Throws

abstract class Plugin : BasePlugin() {
    /**
     * Called when your Plugin is loaded.
     * @param context Android Context
     */
    @Throws(Throwable::class)
    open fun load(context: Context) {
        // If not overridden by an extension, delegate to cross-platform BasePlugin.load()
        load()
    }

    /**
     * Contains plugin resources when requiresResources is true.
     */
    var resources: Resources? = null

    /**
     * Optional settings callback exposed by some plugins.
     */
    var openSettings: ((context: Context) -> Unit)? = null
}
