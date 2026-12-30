package com.jeiziproductions.yipyip.otaku.ui.screens

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jeiziproductions.yipyip.otaku.core.player.VolumeBoostLogic
import com.jeiziproductions.yipyip.otaku.core.settings.PlayerGestureDemo
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuFilterPill
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val DemoBoostRed = Color(0xFFE53935)

/**
 * Checks whether the device has animations disabled via Android's animator duration scale.
 */
@Composable
fun rememberReducedMotionPreferred(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        scale <= 0f
    }
}

/**
 * Interactive, lightweight Compose-only player gesture demonstration card.
 * Never alters device brightness, hardware volume, or actual player settings.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerGestureDemoCard(
    volumeBoostEnabled: Boolean,
    modifier: Modifier = Modifier,
    initialGesture: PlayerGestureDemo = PlayerGestureDemo.SINGLE_TAP,
    onGestureChanged: (PlayerGestureDemo) -> Unit = {}
) {
    var selected by remember { mutableStateOf(initialGesture) }
    var replayKey by remember { mutableIntStateOf(0) }
    val reducedMotion = rememberReducedMotionPreferred()
    val lifecycleOwner = LocalLifecycleOwner.current
    var isVisible by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isVisible = event == Lifecycle.Event.ON_RESUME || event == Lifecycle.Event.ON_START
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val progress = remember { Animatable(0f) }

    LaunchedEffect(selected, replayKey, reducedMotion, isVisible) {
        if (reducedMotion || !isVisible) {
            progress.snapTo(0.65f)
            return@LaunchedEffect
        }
        progress.snapTo(0f)
        delay(120L)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1400, easing = LinearEasing)
        )
    }

    val p = progress.value

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
    ) {
        // Gesture selector pills
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8),
            verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
        ) {
            PlayerGestureDemo.entries.forEach { gesture ->
                OtakuFilterPill(
                    label = gesture.label,
                    selected = selected == gesture,
                    onClick = {
                        selected = gesture
                        onGestureChanged(gesture)
                        replayKey++
                    }
                )
            }
        }

        // Mock player surface
        Surface(
            color = Color(0xFF0E0E0F),
            shape = RoundedCornerShape(OtakuMetrics.CardRadiusLarge),
            border = BorderStroke(0.8.dp, OtakuColors.BorderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (selected) {
                    PlayerGestureDemo.SINGLE_TAP -> {
                        val controlsAlpha = when {
                            reducedMotion -> 1f
                            p < 0.25f -> p / 0.25f
                            p < 0.75f -> 1f
                            else -> (1f - p) / 0.25f
                        }.coerceIn(0f, 1f)
                        val touchAlpha = if (p in 0.08f..0.38f) 1f else 0f

                        // Faint mock controls
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(controlsAlpha)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Episode 1", style = MaterialTheme.typography.labelSmall, color = OtakuColors.TextPrimary)
                                Icon(OtakuIcons.Settings, contentDescription = null, tint = OtakuColors.TextSecondary, modifier = Modifier.size(16.dp))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(OtakuIcons.Pause, contentDescription = null, tint = OtakuColors.TextPrimary, modifier = Modifier.size(30.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.25f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.4f)
                                        .fillMaxHeight()
                                        .background(OtakuColors.Accent)
                                )
                            }
                        }

                        TouchDot(
                            alpha = touchAlpha,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    PlayerGestureDemo.DOUBLE_TAP -> {
                        val pulse = if (reducedMotion) 1f else when {
                            p in 0.1f..0.28f -> 1f
                            p in 0.36f..0.54f -> 1f
                            else -> 0f
                        }
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("-10s", style = MaterialTheme.typography.labelMedium, color = OtakuColors.TextSecondary)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight(0.6f)
                                    .background(Color.White.copy(alpha = 0.12f))
                            )
                            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                                TouchDot(alpha = pulse)
                                Surface(
                                    color = Color.Black.copy(alpha = 0.7f),
                                    shape = CircleShape,
                                    modifier = Modifier.alpha(if (reducedMotion || p > 0.25f) 1f else 0f)
                                ) {
                                    Text(
                                        text = "+10s",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OtakuColors.TextPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    PlayerGestureDemo.SWIPE_SEEK -> {
                        val scrub = if (reducedMotion) 0.65f else (0.25f + (0.55f * p)).coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "+00:${(scrub * 45).roundToInt().toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OtakuColors.TextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .padding(top = 18.dp)
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(scrub)
                                        .fillMaxHeight()
                                        .background(OtakuColors.Accent)
                                )
                            }
                            TouchDot(
                                alpha = 0.9f,
                                modifier = Modifier
                                    .padding(top = 10.dp)
                                    .offset { IntOffset(((scrub - 0.5f) * 200f).roundToInt(), 0) }
                            )
                        }
                    }

                    PlayerGestureDemo.BRIGHTNESS -> {
                        val level = if (reducedMotion) 0.72f else (0.25f + (0.65f * p)).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Left side", style = MaterialTheme.typography.labelSmall, color = OtakuColors.TextMuted)
                                TouchDot(
                                    alpha = 0.9f,
                                    modifier = Modifier.offset { IntOffset(0, ((0.5f - level) * 90f).roundToInt()) }
                                )
                            }
                            DemoVerticalBar(
                                icon = OtakuIcons.Brightness,
                                whiteFraction = level,
                                redFraction = 0f,
                                label = "${(level * 100f).roundToInt()}%"
                            )
                        }
                    }

                    PlayerGestureDemo.VOLUME -> {
                        val maxPct = if (volumeBoostEnabled) 200f else 100f
                        val pct = if (reducedMotion) {
                            if (volumeBoostEnabled) 150f else 80f
                        } else {
                            (35f + (maxPct - 35f) * p).coerceIn(0f, maxPct)
                        }
                        val whiteFrac = VolumeBoostLogic.computeBaseWhiteFillFraction(pct, volumeBoostEnabled)
                        val redFrac = VolumeBoostLogic.computeBoostRedOverlayFraction(pct, volumeBoostEnabled)
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DemoVerticalBar(
                                icon = OtakuIcons.VolumeUp,
                                whiteFraction = whiteFrac,
                                redFraction = redFrac,
                                label = "${pct.roundToInt()}%"
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Right side", style = MaterialTheme.typography.labelSmall, color = OtakuColors.TextMuted)
                                TouchDot(
                                    alpha = 0.9f,
                                    modifier = Modifier.offset { IntOffset(0, ((0.5f - (pct / maxPct)) * 90f).roundToInt()) }
                                )
                            }
                        }
                    }

                    PlayerGestureDemo.LOCK -> {
                        val locked = reducedMotion || p >= 0.45f
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Surface(
                                color = if (locked) OtakuColors.SelectedControl else OtakuColors.SurfaceElevated,
                                shape = CircleShape,
                                border = BorderStroke(0.8.dp, OtakuColors.BorderStrong)
                            ) {
                                Icon(
                                    imageVector = if (locked) OtakuIcons.Lock else OtakuIcons.LockOpen,
                                    contentDescription = if (locked) "Controls locked" else "Controls unlocked",
                                    tint = if (locked) OtakuColors.SelectedControlText else OtakuColors.TextPrimary,
                                    modifier = Modifier
                                        .padding(18.dp)
                                        .size(28.dp)
                                )
                            }
                            Text(
                                text = if (locked) "Gestures locked" else "Tap to lock",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextSecondary,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Caption + Replay control
        Surface(
            color = OtakuColors.Surface,
            shape = RoundedCornerShape(OtakuMetrics.CardRadius),
            border = BorderStroke(0.7.dp, OtakuColors.Border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = selected.caption,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary
                    )
                    Text(
                        text = selected.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary
                    )
                }
                if (!reducedMotion) {
                    OtakuTextButton(
                        onClick = { replayKey++ },
                        label = "Replay",
                        color = OtakuColors.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun TouchDot(
    alpha: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(28.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.9f))
        )
    }
}

@Composable
private fun DemoVerticalBar(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    whiteFraction: Float,
    redFraction: Float,
    label: String
) {
    Column(
        modifier = Modifier
            .width(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.78f))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = OtakuColors.TextPrimary, modifier = Modifier.size(18.dp))
        Box(
            modifier = Modifier
                .width(5.dp)
                .height(66.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (whiteFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(whiteFraction.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(OtakuColors.Accent)
                )
            }
            if (redFraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(redFraction.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(DemoBoostRed)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
            color = OtakuColors.TextPrimary,
            maxLines = 1
        )
    }
}

enum class GuidePlayerControl(
    val title: String,
    val location: String,
    val description: String
) {
    UP_NEXT(
        title = "Episode List",
        location = "Right edge of the player (swappable with Lock)",
        description = "Open the episode list to switch episodes manually without leaving fullscreen."
    ),
    SKIP_OP(
        title = "Skip Opening / Ending",
        location = "Bottom-right by default (configurable)",
        description = "Appears automatically during validated AniSkip OP/ED intervals even when controls are hidden."
    ),
    PLAYBACK_SETTINGS(
        title = "Playback Settings",
        location = "Top-right of the player",
        description = "Change server, quality, subtitles, audio tracks, and playback speed."
    ),
    LOCK(
        title = "Lock Controls",
        location = "Left side of the player (swappable with Episode List)",
        description = "Tap Lock to disable gestures until you tap Unlock in the same spot. Swap sides under App Settings → Playback & Audio → Player Controls."
    )
}

/**
 * Interactive visual map illustrating real fullscreen player control positions.
 * Purely educational — never initializes a Media3 player or alters playback state.
 */
@Composable
fun PlayerControlsMapCard(
    modifier: Modifier = Modifier,
    initialControl: GuidePlayerControl = GuidePlayerControl.UP_NEXT,
    onControlChanged: (GuidePlayerControl) -> Unit = {}
) {
    var selected by remember { mutableStateOf(initialControl) }
    val reducedMotion = rememberReducedMotionPreferred()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space12)
    ) {
        Text(
            text = "PLAYER CONTROLS",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = OtakuColors.TextMuted,
            modifier = Modifier.padding(horizontal = OtakuMetrics.Space4)
        )

        // Compact 16:9 mock fullscreen player map
        Surface(
            color = Color(0xFF0E0E0F),
            shape = RoundedCornerShape(OtakuMetrics.CardRadiusLarge),
            border = BorderStroke(0.8.dp, OtakuColors.BorderStrong),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                // Subtle mock title on top-left
                Text(
                    text = "Episode 1",
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextMuted.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.TopStart)
                )

                // Top-right: Playback Settings (sliders icon)
                Row(
                    modifier = Modifier.align(Alignment.TopEnd),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MapControlChip(
                        highlighted = selected == GuidePlayerControl.PLAYBACK_SETTINGS,
                        reducedMotion = reducedMotion,
                        contentDescription = "Highlight Playback Settings",
                        onClick = {
                            selected = GuidePlayerControl.PLAYBACK_SETTINGS
                            onControlChanged(GuidePlayerControl.PLAYBACK_SETTINGS)
                        }
                    ) { tint ->
                        Icon(
                            imageVector = OtakuIcons.Settings,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Left-center: shared Lock / Unlock control
                Box(modifier = Modifier.align(Alignment.CenterStart)) {
                    MapControlChip(
                        highlighted = selected == GuidePlayerControl.LOCK,
                        reducedMotion = reducedMotion,
                        contentDescription = "Highlight Lock Controls",
                        onClick = {
                            selected = GuidePlayerControl.LOCK
                            onControlChanged(GuidePlayerControl.LOCK)
                        }
                    ) { tint ->
                        Icon(
                            imageVector = OtakuIcons.LockOpen,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Subtle center play marker for spatial orientation
                Icon(
                    imageVector = OtakuIcons.Play,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(28.dp)
                )

                // Right edge: Up Next chevron
                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    MapControlChip(
                        highlighted = selected == GuidePlayerControl.UP_NEXT,
                        reducedMotion = reducedMotion,
                        contentDescription = "Highlight Up Next chevron",
                        onClick = {
                            selected = GuidePlayerControl.UP_NEXT
                            onControlChanged(GuidePlayerControl.UP_NEXT)
                        }
                    ) { tint ->
                        Icon(
                            imageVector = OtakuIcons.ChevronLeft,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Bottom bar + Bottom-right Skip OP pill
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "01:24 / 23:40",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontFeatureSettings = "tnum"),
                            color = OtakuColors.TextMuted.copy(alpha = 0.65f)
                        )
                        MapControlChip(
                            highlighted = selected == GuidePlayerControl.SKIP_OP,
                            reducedMotion = reducedMotion,
                            contentDescription = "Highlight Skip Opening button",
                            onClick = {
                                selected = GuidePlayerControl.SKIP_OP
                                onControlChanged(GuidePlayerControl.SKIP_OP)
                            }
                        ) { tint ->
                            Text(
                                text = "Skip OP",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = tint,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.22f)
                                .fillMaxHeight()
                                .background(OtakuColors.Accent.copy(alpha = 0.6f))
                        )
                    }
                }
            }
        }

        // Compact interactive control explanation cards
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            GuidePlayerControl.entries.forEach { control ->
                val isSelected = selected == control
                Surface(
                    color = if (isSelected) OtakuColors.SurfaceElevated else OtakuColors.Surface,
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(
                        if (isSelected) 1.dp else 0.7.dp,
                        if (isSelected) OtakuColors.TextPrimary.copy(alpha = 0.65f) else OtakuColors.Border
                    ),
                    onClick = {
                        selected = control
                        onControlChanged(control)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = if (isSelected) OtakuColors.SelectedControl else OtakuColors.SurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                val iconTint = if (isSelected) OtakuColors.SelectedControlText else OtakuColors.TextPrimary
                                when (control) {
                                    GuidePlayerControl.UP_NEXT -> Icon(
                                        imageVector = OtakuIcons.ChevronLeft,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    GuidePlayerControl.SKIP_OP -> Text(
                                        text = "+95",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = iconTint
                                    )
                                    GuidePlayerControl.PLAYBACK_SETTINGS -> Icon(
                                        imageVector = OtakuIcons.Settings,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    GuidePlayerControl.LOCK -> Icon(
                                        imageVector = OtakuIcons.LockOpen,
                                        contentDescription = null,
                                        tint = iconTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = control.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = control.location,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = OtakuColors.TextMuted,
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = control.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = OtakuColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapControlChip(
    highlighted: Boolean,
    reducedMotion: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit
) {
    val bgColor = if (highlighted) OtakuColors.SelectedControl else Color.Black.copy(alpha = 0.55f)
    val contentTint = if (highlighted) OtakuColors.SelectedControlText else OtakuColors.TextPrimary.copy(alpha = 0.85f)
    val borderColor = if (highlighted) OtakuColors.SelectedControl else Color.White.copy(alpha = 0.25f)
    val alphaValue = if (highlighted || reducedMotion) 1f else 0.78f

    Surface(
        color = bgColor,
        shape = CircleShape,
        border = BorderStroke(0.9.dp, borderColor),
        onClick = onClick,
        modifier = Modifier
            .height(30.dp)
            .alpha(alphaValue)
            .semantics { this.contentDescription = contentDescription }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            content(contentTint)
        }
    }
}
