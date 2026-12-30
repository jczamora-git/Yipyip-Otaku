/*
 * Provenance: Adapted from local Yipyip (`jeizi-ytprem`) reference:
 * - player/ui/PlayerGestureController.kt
 * - player/ui/PlayerComponents.kt (CinematicSeekBar)
 * Adapted for Yipyip Otaku's monochrome/lavender design system without NewPipe/YouTube dependencies.
 */
package com.jeiziproductions.yipyip.otaku.ui.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.formatDurationMs
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Single-owner gesture mode preventing competing gestures during a single pointer sequence.
 */
enum class OtakuGestureMode {
    IDLE,
    PENDING,
    VERTICAL_BRIGHTNESS,
    VERTICAL_VOLUME,
    PRECISE_SEEK
}

/**
 * Platform adapter for window-scoped brightness (no WRITE_SETTINGS permission)
 * and Android STREAM_MUSIC media volume.
 */
object OtakuPlayerHardwareControls {
    const val MIN_BRIGHTNESS = 0.01f
    const val MAX_BRIGHTNESS = 1.0f

    fun readEffectiveBrightness(activity: Activity?): Float {
        if (activity == null) return 0.5f
        val windowVal = activity.window.attributes.screenBrightness
        if (windowVal in MIN_BRIGHTNESS..MAX_BRIGHTNESS) return windowVal
        val systemVal = runCatching {
            Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
        }.getOrDefault(0.5f)
        return systemVal.coerceIn(MIN_BRIGHTNESS, MAX_BRIGHTNESS)
    }

    fun applyWindowBrightness(activity: Activity?, brightness: Float) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) return
        val window = activity.window
        val lp = window.attributes
        val clamped = brightness.coerceIn(MIN_BRIGHTNESS, MAX_BRIGHTNESS)
        if (abs(lp.screenBrightness - clamped) > 0.002f) {
            lp.screenBrightness = clamped
            window.attributes = lp
        }
    }

    fun restoreWindowBrightness(activity: Activity?, originalBrightness: Float?) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) return
        val window = activity.window
        val lp = window.attributes
        lp.screenBrightness = originalBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window.attributes = lp
    }

    fun readVolumeState(context: Context): Pair<Int, Int> {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return 0 to 15
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        return current to max
    }

    fun applyVolumeStep(context: Context, step: Int, maxStep: Int) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        am.setStreamVolume(AudioManager.STREAM_MUSIC, step.coerceIn(0, maxStep), 0)
    }

    fun computePreciseSeekTarget(
        originPositionMs: Long,
        durationMs: Long,
        deltaXPx: Float,
        containerWidthPx: Float
    ): Long {
        if (durationMs <= 0L) return originPositionMs.coerceAtLeast(0L)
        val safeWidth = containerWidthPx.coerceAtLeast(1f)
        val fullWidthSpanMs = when {
            durationMs <= 5 * 60_000L -> (durationMs * 0.45f).toLong().coerceIn(45_000L, 90_000L)
            durationMs <= 30 * 60_000L -> 180_000L
            else -> (durationMs * 0.12f).toLong().coerceIn(180_000L, 900_000L)
        }
        val offsetMs = ((deltaXPx / safeWidth) * fullWidthSpanMs).toLong()
        return (originPositionMs + offsetMs).coerceIn(0L, durationMs)
    }

    fun formatSignedOffset(deltaMs: Long): String {
        val sign = if (deltaMs >= 0L) "+" else "-"
        return "$sign${formatDurationMs(abs(deltaMs))}"
    }
}

private val VolumeBoostOverlayRed = Color(0xFFE53935)

@Composable
fun OtakuVerticalGestureIndicator(
    visible: Boolean,
    fraction: Float,
    isBrightness: Boolean,
    modifier: Modifier = Modifier,
    boostOverlayFraction: Float = 0f,
    labelOverride: String? = null
) {
    val clamped = fraction.coerceIn(0f, 1f)
    val clampedBoost = if (isBrightness) 0f else boostOverlayFraction.coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = 60),
        label = "gesture_fill"
    )
    val animatedBoost by animateFloatAsState(
        targetValue = clampedBoost,
        animationSpec = tween(durationMillis = 60),
        label = "gesture_boost_overlay"
    )
    val percent = (clamped * 100f).roundToInt()
    val displayText = labelOverride ?: "$percent%"

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)),
        exit = fadeOut(tween(180)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .width(58.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black.copy(alpha = 0.74f))
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = when {
                    isBrightness -> OtakuIcons.Brightness
                    percent == 0 && clampedBoost <= 0f -> OtakuIcons.VolumeOff
                    else -> OtakuIcons.VolumeUp
                },
                contentDescription = if (isBrightness) "Brightness" else "Volume",
                tint = OtakuColors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(104.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                if (animatedFill > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(animatedFill)
                            .clip(RoundedCornerShape(50))
                            .background(OtakuColors.Accent)
                    )
                }
                if (animatedBoost > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(animatedBoost)
                            .clip(RoundedCornerShape(50))
                            .background(VolumeBoostOverlayRed)
                    )
                }
            }
            Text(
                text = displayText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = OtakuColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun OtakuPreciseSeekOverlay(
    visible: Boolean,
    targetPositionMs: Long,
    deltaMs: Long,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(160)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black.copy(alpha = 0.80f))
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = formatDurationMs(targetPositionMs),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 24.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = OtakuColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = OtakuPlayerHardwareControls.formatSignedOffset(deltaMs),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = OtakuColors.TextPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Release to seek",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = OtakuColors.TextSecondary
            )
        }
    }
}

/**
 * Ported from original Yipyip `CinematicSeekBar`:
 * buffered track, soft lavender active fill, animated height/thumb, deferred ExoPlayer seek.
 */
@Composable
fun OtakuCinematicSeekBar(
    positionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    enabled: Boolean,
    onScrubStart: () -> Unit,
    onScrubChange: (Long) -> Unit,
    onScrubEnd: (Long) -> Unit,
    modifier: Modifier = Modifier,
    skipMarkers: List<com.jeiziproductions.yipyip.otaku.core.player.SeekBarSkipMarker> = emptyList()
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L).toFloat()
    val playedFraction = if (isDragging) dragFraction else (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    val bufferedFraction = (bufferedPositionMs.toFloat() / safeDuration).coerceIn(0f, 1f)

    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 5.dp else 3.dp,
        animationSpec = tween(150),
        label = "seek_track_h"
    )
    val thumbRadius by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 6.dp,
        animationSpec = tween(150),
        label = "seek_thumb_r"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .semantics { contentDescription = "Playback timeline" }
            .pointerInput(enabled, durationMs) {
                if (!enabled || durationMs <= 0L) return@pointerInput
                detectTapGestures { offset ->
                    val fraction = (offset.x / widthPx).coerceIn(0f, 1f)
                    onScrubEnd((fraction * durationMs).toLong())
                }
            }
            .pointerInput(enabled, durationMs) {
                if (!enabled || durationMs <= 0L) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragFraction = (offset.x / widthPx).coerceIn(0f, 1f)
                        onScrubStart()
                        onScrubChange((dragFraction * durationMs).toLong())
                    },
                    onDragEnd = {
                        val finalPos = (dragFraction * durationMs).toLong()
                        isDragging = false
                        onScrubEnd(finalPos)
                    },
                    onDragCancel = {
                        val finalPos = (dragFraction * durationMs).toLong()
                        isDragging = false
                        onScrubEnd(finalPos)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                        onScrubChange((dragFraction * durationMs).toLong())
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
        ) {
            val trackPx = trackHeight.toPx()
            val radius = trackPx / 2f
            val centerY = size.height / 2f
            val topY = centerY - radius
            val fullWidth = size.width

            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(0f, topY),
                size = Size(fullWidth, trackPx),
                cornerRadius = CornerRadius(radius, radius)
            )
            if (bufferedFraction > 0f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.40f),
                    topLeft = Offset(0f, topY),
                    size = Size(fullWidth * bufferedFraction, trackPx),
                    cornerRadius = CornerRadius(radius, radius)
                )
            }
            if (playedFraction > 0f) {
                drawRoundRect(
                    color = if (enabled) OtakuColors.Accent else Color.White.copy(alpha = 0.4f),
                    topLeft = Offset(0f, topY),
                    size = Size(fullWidth * playedFraction, trackPx),
                    cornerRadius = CornerRadius(radius, radius)
                )
            }
            // Monochrome AniSkip OP/ED segment markers aligned strictly to this track geometry
            if (durationMs > 0L && skipMarkers.isNotEmpty()) {
                val markerHeight = (trackPx * 1.45f).coerceAtLeast(trackPx + 1.5f)
                val markerTop = centerY - markerHeight / 2f
                val markerRadius = CornerRadius(markerHeight / 2f, markerHeight / 2f)
                skipMarkers.forEach { marker ->
                    val startX = (fullWidth * marker.startFraction).coerceIn(0f, fullWidth)
                    val endX = (fullWidth * marker.endFraction).coerceIn(startX, fullWidth)
                    val segWidth = (endX - startX).coerceAtLeast(3f)
                    drawRoundRect(
                        color = if (marker.isOpening) {
                            Color.White.copy(alpha = 0.92f)
                        } else {
                            Color(0xFFCFCFD4).copy(alpha = 0.78f)
                        },
                        topLeft = Offset(startX, markerTop),
                        size = Size(segWidth, markerHeight),
                        cornerRadius = markerRadius
                    )
                }
            }
            if (enabled) {
                val thumbX = (fullWidth * playedFraction).coerceIn(0f, fullWidth)
                if (isDragging) {
                    drawCircle(
                        color = OtakuColors.Accent.copy(alpha = 0.30f),
                        radius = (thumbRadius + 5.dp).toPx(),
                        center = Offset(thumbX, centerY)
                    )
                }
                drawCircle(
                    color = OtakuColors.Accent,
                    radius = thumbRadius.toPx(),
                    center = Offset(thumbX, centerY)
                )
            }
        }
    }
}
