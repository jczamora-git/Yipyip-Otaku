/*
 * Provenance: Adapted from https://github.com/recloudstream/cloudstream
 * File: app/src/main/java/com/lagradost/cloudstream3/CommonActivity.kt
 * License: GNU General Public License v3.0 (GPL-3.0) — see LICENSE and NOTICE.md.
 *
 * Minimal host bridge exposing the upstream `CommonActivity` Kotlin object binary contract
 * (`INSTANCE`, `getActivity(): Activity?`) backed by a `WeakReference<Activity>` updated
 * via real Android `Application.ActivityLifecycleCallbacks`.
 *
 * Does NOT import CloudStream's UI, theme, or navigation stack.
 */
package com.lagradost.cloudstream3

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

object CommonActivity {
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val lifecycleRegistered = AtomicBoolean(false)

    @Volatile
    private var _activity: WeakReference<Activity>? = null

    /**
     * Currently active Android [Activity] held weakly to avoid leaks.
     * Matches upstream `CommonActivity.INSTANCE.getActivity(): Activity`.
     */
    var activity: Activity?
        get() = _activity?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }
        set(value) {
            _activity = value?.let { WeakReference(it) }
        }

    @JvmStatic
    fun registerLifecycleCallbacks(application: Application) {
        if (!lifecycleRegistered.compareAndSet(false, true)) return
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(act: Activity, savedInstanceState: Bundle?) {
                activity = act
            }

            override fun onActivityStarted(act: Activity) {
                activity = act
            }

            override fun onActivityResumed(act: Activity) {
                activity = act
            }

            override fun onActivityPaused(act: Activity) {
                // Keep reference until destroyed/replaced so background coroutines
                // checking CommonActivity.activity during brief pauses still resolve cleanly.
            }

            override fun onActivityStopped(act: Activity) = Unit

            override fun onActivitySaveInstanceState(act: Activity, outState: Bundle) = Unit

            override fun onActivityDestroyed(act: Activity) {
                if (_activity?.get() === act) {
                    _activity = null
                }
            }
        })
    }

    fun showToast(message: String?, duration: Int = Toast.LENGTH_SHORT) {
        val text = message?.takeIf { it.isNotBlank() } ?: return
        val act = activity ?: CloudStreamApp.context ?: return
        val show = Runnable {
            Toast.makeText(act, text, duration).show()
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            show.run()
        } else {
            mainHandler.post(show)
        }
    }
}
