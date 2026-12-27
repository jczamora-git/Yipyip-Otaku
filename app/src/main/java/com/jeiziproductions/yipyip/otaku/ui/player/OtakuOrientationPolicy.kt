package com.jeiziproductions.yipyip.otaku.ui.player

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Centralized orientation and system-bars policy for Yipyip Otaku.
 *
 * Ensures:
 * - Player playback defaults to sensor landscape with immersive transient system bars.
 * - Normal screens restore portrait on phones (< 600dp smallestWidth) and remain flexible
 *   (`SCREEN_ORIENTATION_UNSPECIFIED`) on tablets/large screens so landscape layouts work cleanly.
 * - Never relies on capturing a potentially stale `activity.requestedOrientation` inside the player.
 */
object OtakuOrientationPolicy {
    private const val TABLET_SMALLEST_WIDTH_DP = 600

    fun isTablet(activity: Activity): Boolean =
        activity.resources.configuration.smallestScreenWidthDp >= TABLET_SMALLEST_WIDTH_DP

    fun applyPlayerOrientation(activity: Activity?, landscape: Boolean) {
        val act = activity ?: return
        val target = if (landscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else if (isTablet(act)) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        if (act.requestedOrientation != target) {
            act.requestedOrientation = target
        }
        val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (landscape) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun restoreNormalAppOrientation(activity: Activity?) {
        val act = activity ?: return
        val target = if (isTablet(act)) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        if (act.requestedOrientation != target) {
            act.requestedOrientation = target
        }
        val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}
