package com.jeiziproductions.yipyip.otaku.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.R
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMotion

/**
 * Minimal one-shot AMOLED startup handoff overlay:
 * - Pure black (#000000) background with the centered original Yipyip Y logo.
 * - Smoothly scales and glides the logo into the Home header logo bounds (~900ms)
 *   while fading the backdrop out to reveal Home seamlessly.
 * - Never blocks background initialization and always removes itself cleanly via `finally`.
 */
@Composable
fun OtakuStartupSplashOverlay(
    targetLogoBounds: Rect?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        try {
            // Wait a single frame so the Home header reports its real root bounds
            withFrameNanos { }
            logoProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = OtakuMotion.StartupLogoMs,
                    easing = OtakuMotion.EmphasizedDecelerate
                )
            )
        } finally {
            onFinished()
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val rootWidthPx = with(density) { maxWidth.toPx() }
        val rootHeightPx = with(density) { maxHeight.toPx() }
        val startSizeDp = 72.dp
        val startSizePx = with(density) { startSizeDp.toPx() }
        val endSizePx = with(density) { 28.dp.toPx() }

        val p = logoProgress.value
        val backdropAlpha = (1f - ((p - 0.20f) / 0.72f)).coerceIn(0f, 1f)

        val fallbackCenterX = with(density) { 34.dp.toPx() }
        val fallbackCenterY = with(density) { 58.dp.toPx() }
        val targetCenterX = targetLogoBounds?.center?.x ?: fallbackCenterX
        val targetCenterY = targetLogoBounds?.center?.y ?: fallbackCenterY
        val targetScale = ((targetLogoBounds?.width ?: endSizePx) / startSizePx).coerceIn(0.25f, 1f)

        val currentDx = (targetCenterX - rootWidthPx / 2f) * p
        val currentDy = (targetCenterY - rootHeightPx / 2f) * p
        val currentScale = 1f + (targetScale - 1f) * p
        val logoAlpha = if (targetLogoBounds == null) (1f - ((p - 0.60f) / 0.40f)).coerceIn(0f, 1f) else 1f

        // Layer 1: Pure AMOLED black backdrop that reveals the Home shell seamlessly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropAlpha }
                .background(OtakuColors.Background)
        )

        // Layer 2: Original Yipyip Y logo (primary focal point, visible immediately on frame 1)
        Image(
            painter = painterResource(id = R.drawable.ic_yipyip_otaku),
            contentDescription = null,
            modifier = Modifier
                .size(startSizeDp)
                .graphicsLayer {
                    translationX = currentDx
                    translationY = currentDy
                    scaleX = currentScale
                    scaleY = currentScale
                    alpha = logoAlpha
                }
        )
    }
}
