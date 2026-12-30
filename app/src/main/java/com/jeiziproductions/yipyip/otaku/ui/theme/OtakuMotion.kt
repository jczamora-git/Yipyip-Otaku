package com.jeiziproductions.yipyip.otaku.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Lightweight shared motion tokens inspired by Mochy's restrained, cohesive motion language.
 * Uses native Compose animation specs and respects system animator scale / reduced motion.
 */
object OtakuMotion {
    const val FastMs = 140
    const val NavIndicatorMs = 260
    const val OutgoingMs = 180
    const val IncomingMs = 320
    const val FadeThroughMs = IncomingMs
    const val TabSlideOffsetDp = 12
    const val TabExitSlideOffsetDp = 10
    const val ArtworkMs = 340
    const val StartupLogoMs = 900

    val StandardEasing: Easing = FastOutSlowInEasing
    val AccelerateEasing: Easing = FastOutLinearInEasing
    val DecelerateEasing: Easing = LinearOutSlowInEasing
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)

    fun durationOrZero(durationMs: Int, reducedMotion: Boolean): Int =
        if (reducedMotion) 0 else durationMs
}

/**
 * Checks Android's global animator duration scale so nonessential animations degrade
 * cleanly to instant transitions when the user disables animations / enables reduced motion.
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale <= 0f
        }.getOrDefault(false)
    }
}
