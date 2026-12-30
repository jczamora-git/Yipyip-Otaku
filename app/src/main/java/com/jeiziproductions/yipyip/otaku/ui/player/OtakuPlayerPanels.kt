/*
 * Provenance: Ported and adapted from local Yipyip (`jeizi-ytprem`):
 *   player/ui/PlayerPanels.kt (PlayerSettingsOverlay, PlayerUpNextDrawer)
 *
 * Adapted to Yipyip Otaku's monochrome theme tokens (`OtakuColors`, `OtakuMetrics`)
 * and CloudStream anime domain (`StreamCandidate`, `SubtitleTrack`, `AnimeEpisode`).
 * No NewPipe/YouTube extraction dependencies.
 */
package com.jeiziproductions.yipyip.otaku.ui.player

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate
import com.jeiziproductions.yipyip.otaku.core.model.SubtitleTrack
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.stream.StreamGrouping
import com.jeiziproductions.yipyip.otaku.ui.stream.StreamServerGroup
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import java.util.Locale
import kotlin.math.abs

enum class OtakuSettingsTab(val label: String, val shortLabel: String = label) {
    QUALITY("Quality", "Quality"),
    AUDIO("Audio", "Audio"),
    SUBTITLES("Subtitles", "Subs"),
    SPEED("Speed", "Speed")
}

data class OtakuAudioTrackOption(
    val id: String,
    val label: String,
    val subtitle: String?,
    val language: String?,
    val isDefault: Boolean = false
)

private const val AUTO_QUALITY_SENTINEL = "__auto__"
private val OTAKU_SPEED_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
private val SUBTITLE_OFFSET_STEPS = listOf(
    -1000L to "-1s",
    -250L to "-0.25s",
    250L to "+0.25s",
    1000L to "+1s"
)

/**
 * Compact monochrome Playback Settings overlay (Quality, Audio, Subs, Speed).
 * - Landscape: near-black full-screen overlay with a single-row header
 *   `[Back] Playback settings        [Quality] [Audio] [Subs] [Speed]`,
 *   two-column Subtitles layout, scrollable body, and compact bottom-right `Cancel` / `Apply`.
 * - Portrait: compact rounded dark bottom sheet with the exact same staged controls.
 * Never recreates ExoPlayer. Discards edits on Cancel / Back.
 */
@Composable
fun OtakuPlaybackSettingsOverlay(
    visible: Boolean,
    isFullscreen: Boolean,
    resolvedStreams: List<StreamCandidate>,
    currentStream: StreamCandidate,
    preferredQuality: String,
    preferredServerHost: String?,
    audioTracks: List<OtakuAudioTrackOption>,
    selectedAudioId: String?,
    subtitles: List<SubtitleTrack>,
    selectedSubtitleUrl: String?,
    currentSpeed: Float,
    currentSubtitleOffsetMs: Long = 0L,
    aniSkipResult: com.jeiziproductions.yipyip.otaku.core.player.AniSkipResult? = null,
    onRetryAniSkip: (() -> Unit)? = null,
    upNextDiagnostics: com.jeiziproductions.yipyip.otaku.core.player.UpNextDiagnostics? = null,
    onApply: (
        newStream: StreamCandidate?,
        newAudioId: String?,
        audioChanged: Boolean,
        newSubtitleUrl: String?,
        subtitleChanged: Boolean,
        newSpeed: Float?,
        newSubtitleOffsetMs: Long?
    ) -> Unit,
    onOpenSubtitleAppearance: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalConfiguration.current
    val useFullscreenOverlay = isFullscreen || config.orientation == Configuration.ORIENTATION_LANDSCAPE

    val grouped = remember(resolvedStreams, preferredQuality, preferredServerHost) {
        StreamGrouping.group(resolvedStreams, preferredQuality, preferredServerHost)
    }

    var activeTab by remember(visible) { mutableStateOf(OtakuSettingsTab.QUALITY) }
    var draftStreamUrl by remember(visible, currentStream.url) { mutableStateOf(currentStream.url) }
    var draftAudioId by remember(visible, selectedAudioId) { mutableStateOf(selectedAudioId) }
    var draftSubtitleUrl by remember(visible, selectedSubtitleUrl) { mutableStateOf(selectedSubtitleUrl) }
    var draftSubtitleOffsetMs by remember(visible, currentSubtitleOffsetMs) { mutableStateOf(currentSubtitleOffsetMs) }
    var draftSpeed by remember(visible, currentSpeed) { mutableStateOf(currentSpeed) }

    fun commitApply() {
        val targetStream = when {
            draftStreamUrl == AUTO_QUALITY_SENTINEL -> grouped.recommended?.candidate
            draftStreamUrl != currentStream.url -> resolvedStreams.firstOrNull { it.url == draftStreamUrl }
            else -> null
        }?.takeIf { it.url != currentStream.url }

        val audioChanged = draftAudioId != selectedAudioId
        val subtitleChanged = draftSubtitleUrl != selectedSubtitleUrl
        val speedChanged = abs(draftSpeed - currentSpeed) > 0.005f
        val offsetChanged = draftSubtitleOffsetMs != currentSubtitleOffsetMs

        onApply(
            targetStream,
            draftAudioId,
            audioChanged,
            draftSubtitleUrl,
            subtitleChanged,
            if (speedChanged) draftSpeed else null,
            if (offsetChanged) draftSubtitleOffsetMs else null
        )
        onDismiss()
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (useFullscreenOverlay) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(OtakuColors.Background.copy(alpha = 0.96f))
                        .displayCutoutPadding()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    CompactSettingsHeader(
                        activeTab = activeTab,
                        onSelectTab = { activeTab = it },
                        onBack = onDismiss
                    )

                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = OtakuColors.Border.copy(alpha = 0.6f), thickness = 0.6.dp)
                    aniSkipResult?.let { result ->
                        AniSkipDiagnosticsBanner(
                            result = result,
                            onRetry = onRetryAniSkip,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    upNextDiagnostics?.let { diag ->
                        UpNextDiagnosticsBanner(
                            diagnostics = diag,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val useTwoColumn = maxWidth >= 540.dp
                        SettingsTabBody(
                            activeTab = activeTab,
                            useTwoColumn = useTwoColumn,
                            currentStream = currentStream,
                            recommended = grouped.recommended?.candidate,
                            serverGroups = grouped.serverGroups,
                            audioTracks = audioTracks,
                            subtitles = subtitles,
                            draftStreamUrl = draftStreamUrl,
                            draftAudioId = draftAudioId,
                            draftSubtitleUrl = draftSubtitleUrl,
                            draftSubtitleOffsetMs = draftSubtitleOffsetMs,
                            draftSpeed = draftSpeed,
                            onSelectStreamUrl = { draftStreamUrl = it },
                            onSelectAudioId = { draftAudioId = it },
                            onSelectSubtitleUrl = { draftSubtitleUrl = it },
                            onAdjustSubtitleOffset = {
                                draftSubtitleOffsetMs = it.coerceIn(
                                    SubtitleSyncHelper.MIN_OFFSET_MS,
                                    SubtitleSyncHelper.MAX_OFFSET_MS
                                )
                            },
                            onOpenSubtitleAppearance = onOpenSubtitleAppearance,
                            onSelectSpeed = { draftSpeed = it }
                        )
                    }

                    HorizontalDivider(color = OtakuColors.Border.copy(alpha = 0.6f), thickness = 0.6.dp)
                    CompactSettingsFooter(
                        onCancel = onDismiss,
                        onApply = ::commitApply,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        } else {
            // Portrait compact rounded bottom sheet
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(150))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.56f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                )
            }

            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(220)) + fadeIn(tween(180)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = tween(180)) + fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .heightIn(max = (config.screenHeightDp * 0.74f).dp)
                    .clip(RoundedCornerShape(topStart = OtakuMetrics.SheetRadius, topEnd = OtakuMetrics.SheetRadius))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(OtakuColors.Surface)
                        .navigationBarsPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .padding(top = 10.dp, bottom = 10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.24f))
                            .align(Alignment.CenterHorizontally)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Playback settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = OtakuColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    )
                    aniSkipResult?.let { result ->
                        AniSkipDiagnosticsBanner(
                            result = result,
                            onRetry = onRetryAniSkip,
                            modifier = Modifier.padding(
                                horizontal = OtakuMetrics.ScreenHorizontal,
                                vertical = 6.dp
                            )
                        )
                    }
                    upNextDiagnostics?.let { diag ->
                        UpNextDiagnosticsBanner(
                            diagnostics = diag,
                            modifier = Modifier.padding(
                                horizontal = OtakuMetrics.ScreenHorizontal,
                                vertical = 2.dp
                            )
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    CompactTabPillRow(
                        activeTab = activeTab,
                        onSelectTab = { activeTab = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = OtakuMetrics.ScreenHorizontal)
                    )
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = OtakuColors.Border.copy(alpha = 0.6f), thickness = 0.6.dp)

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 180.dp, max = 360.dp)
                            .padding(horizontal = OtakuMetrics.Space12)
                    ) {
                        SettingsTabBody(
                            activeTab = activeTab,
                            useTwoColumn = maxWidth >= 540.dp,
                            currentStream = currentStream,
                            recommended = grouped.recommended?.candidate,
                            serverGroups = grouped.serverGroups,
                            audioTracks = audioTracks,
                            subtitles = subtitles,
                            draftStreamUrl = draftStreamUrl,
                            draftAudioId = draftAudioId,
                            draftSubtitleUrl = draftSubtitleUrl,
                            draftSubtitleOffsetMs = draftSubtitleOffsetMs,
                            draftSpeed = draftSpeed,
                            onSelectStreamUrl = { draftStreamUrl = it },
                            onSelectAudioId = { draftAudioId = it },
                            onSelectSubtitleUrl = { draftSubtitleUrl = it },
                            onAdjustSubtitleOffset = {
                                draftSubtitleOffsetMs = it.coerceIn(
                                    SubtitleSyncHelper.MIN_OFFSET_MS,
                                    SubtitleSyncHelper.MAX_OFFSET_MS
                                )
                            },
                            onOpenSubtitleAppearance = onOpenSubtitleAppearance,
                            onSelectSpeed = { draftSpeed = it }
                        )
                    }

                    HorizontalDivider(color = OtakuColors.Border.copy(alpha = 0.6f), thickness = 0.6.dp)
                    CompactSettingsFooter(
                        onCancel = onDismiss,
                        onApply = ::commitApply,
                        modifier = Modifier.padding(
                            start = OtakuMetrics.ScreenHorizontal,
                            end = OtakuMetrics.ScreenHorizontal,
                            top = 8.dp
                        )
                    )
                }
            }
        }
    }
}

/**
 * Single-row landscape header:
 *   `[Back] Playback settings          [Quality] [Audio] [Subs] [Speed]`
 * Gracefully wraps pills onto a compact second row only when width is unusually narrow (< 520dp).
 */
@Composable
private fun CompactSettingsHeader(
    activeTab: OtakuSettingsTab,
    onSelectTab: (OtakuSettingsTab) -> Unit,
    onBack: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val singleRow = maxWidth >= 520.dp
        if (singleRow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = true)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = OtakuIcons.Back,
                            contentDescription = "Back",
                            tint = OtakuColors.TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Playback settings",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = OtakuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CompactTabPillRow(
                    activeTab = activeTab,
                    onSelectTab = onSelectTab
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = OtakuIcons.Back,
                            contentDescription = "Back",
                            tint = OtakuColors.TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Playback settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = OtakuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                CompactTabPillRow(
                    activeTab = activeTab,
                    onSelectTab = onSelectTab,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CompactTabPillRow(
    activeTab: OtakuSettingsTab,
    onSelectTab: (OtakuSettingsTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OtakuSettingsTab.entries.forEach { tab ->
            val isSelected = tab == activeTab
            val bg by animateColorAsState(
                targetValue = if (isSelected) OtakuColors.SelectedControl else OtakuColors.SurfaceElevated,
                animationSpec = tween(140),
                label = "player_tab_bg"
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) OtakuColors.SelectedControlText else OtakuColors.TextSecondary,
                animationSpec = tween(140),
                label = "player_tab_fg"
            )
            Surface(
                color = bg,
                shape = CircleShape,
                border = if (isSelected) null else BorderStroke(0.6.dp, OtakuColors.Border),
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .clip(CircleShape)
                    .semantics {
                        contentDescription = tab.label
                        selected = isSelected
                    }
                    .clickable(role = Role.Tab) { onSelectTab(tab) }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = tab.shortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactSettingsFooter(
    onCancel: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FooterActionPill(
            label = "Cancel",
            primary = false,
            onClick = onCancel
        )
        Spacer(Modifier.width(8.dp))
        FooterActionPill(
            label = "Apply",
            primary = true,
            onClick = onApply
        )
    }
}

@Composable
private fun FooterActionPill(
    label: String,
    primary: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (primary) OtakuColors.PrimaryButton else OtakuColors.Surface,
        contentColor = if (primary) OtakuColors.PrimaryButtonText else OtakuColors.TextPrimary,
        shape = CircleShape,
        border = if (primary) null else BorderStroke(0.8.dp, OtakuColors.BorderStrong),
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (primary) OtakuColors.PrimaryButtonText else OtakuColors.TextPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Right-side Up Next episode drawer in landscape; scrollable bottom sheet in portrait.
 * Uses strictly the real ordered episode list for the currently playing anime.
 */
data class UpNextEpisodeStatus(
    val progressFraction: Float = 0f,
    val isWatched: Boolean = false
)

@Composable
fun OtakuUpNextDrawer(
    visible: Boolean,
    isFullscreen: Boolean,
    animeTitle: String,
    activeVariantLabel: String? = null,
    episodes: List<AnimeEpisode>,
    currentEpisodeId: String?,
    loadingEpisodeId: String? = null,
    episodeStatuses: Map<String, UpNextEpisodeStatus> = emptyMap(),
    progressByEpisodeId: Map<String, Float> = emptyMap(),
    onSelectEpisode: (AnimeEpisode) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val config = LocalConfiguration.current
    val useSideDrawer = isFullscreen || config.orientation == Configuration.ORIENTATION_LANDSCAPE
    val drawerWidth = (config.screenWidthDp * 0.38f).coerceIn(270f, 360f).dp
    var dragAccumulated by remember(visible) { mutableFloatStateOf(0f) }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(190)),
            exit = fadeOut(tween(160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        if (useSideDrawer) {
            AnimatedVisibility(
                visible = visible,
                enter = slideInHorizontally(initialOffsetX = { it }, animationSpec = tween(240)) + fadeIn(tween(190)),
                exit = slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(210)) + fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(drawerWidth)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(OtakuColors.Surface.copy(alpha = 0.96f))
                        .displayCutoutPadding()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragAccumulated = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    if (dragAmount > 0f) dragAccumulated += dragAmount
                                },
                                onDragEnd = {
                                    if (dragAccumulated > 90f) onDismiss()
                                    dragAccumulated = 0f
                                },
                                onDragCancel = { dragAccumulated = 0f }
                            )
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    UpNextDrawerContent(
                        animeTitle = animeTitle,
                        activeVariantLabel = activeVariantLabel,
                        episodes = episodes,
                        currentEpisodeId = currentEpisodeId,
                        loadingEpisodeId = loadingEpisodeId,
                        episodeStatuses = episodeStatuses,
                        progressByEpisodeId = progressByEpisodeId,
                        onSelectEpisode = { ep ->
                            onDismiss()
                            onSelectEpisode(ep)
                        },
                        onDismiss = onDismiss
                    )
                }
            }
        } else {
            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(initialOffsetY = { it / 2 }, animationSpec = tween(220)) + fadeIn(tween(180)),
                exit = slideOutVertically(targetOffsetY = { it / 2 }, animationSpec = tween(180)) + fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .heightIn(max = (config.screenHeightDp * 0.62f).dp)
                    .clip(RoundedCornerShape(topStart = OtakuMetrics.SheetRadius, topEnd = OtakuMetrics.SheetRadius))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(OtakuColors.Surface)
                        .navigationBarsPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    UpNextDrawerContent(
                        animeTitle = animeTitle,
                        activeVariantLabel = activeVariantLabel,
                        episodes = episodes,
                        currentEpisodeId = currentEpisodeId,
                        loadingEpisodeId = loadingEpisodeId,
                        episodeStatuses = episodeStatuses,
                        progressByEpisodeId = progressByEpisodeId,
                        onSelectEpisode = { ep ->
                            onDismiss()
                            onSelectEpisode(ep)
                        },
                        onDismiss = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun UpNextDrawerContent(
    animeTitle: String,
    activeVariantLabel: String?,
    episodes: List<AnimeEpisode>,
    currentEpisodeId: String?,
    loadingEpisodeId: String?,
    episodeStatuses: Map<String, UpNextEpisodeStatus>,
    progressByEpisodeId: Map<String, Float>,
    onSelectEpisode: (AnimeEpisode) -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 6.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Up Next",
                    style = MaterialTheme.typography.titleMedium,
                    color = OtakuColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (!activeVariantLabel.isNullOrBlank()) {
                    OtakuBadge(
                        label = activeVariantLabel,
                        color = OtakuColors.TextPrimary,
                        background = OtakuColors.SurfaceHighlight
                    )
                }
            }
            if (animeTitle.isNotBlank()) {
                Text(
                    text = animeTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = OtakuIcons.ChevronRight,
                contentDescription = "Close Up Next",
                tint = OtakuColors.TextPrimary
            )
        }
    }
    HorizontalDivider(color = OtakuColors.Border.copy(alpha = 0.6f))

    if (episodes.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No episodes available.", color = OtakuColors.TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(episodes, key = { it.id }) { ep ->
                val isCurrent = ep.id == currentEpisodeId
                val isLoading = ep.id == loadingEpisodeId
                val status = episodeStatuses[ep.id]
                val isWatched = status?.isWatched == true
                val progress = status?.progressFraction ?: (progressByEpisodeId[ep.id] ?: 0f)
                val showProgressBar = !isWatched && progress > 0f
                Surface(
                    color = if (isCurrent || isLoading) OtakuColors.SurfaceHighlight else OtakuColors.SurfaceElevated,
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(
                        width = if (isCurrent || isLoading) 1.dp else 0.7.dp,
                        color = if (isCurrent || isLoading) OtakuColors.SelectedControl.copy(alpha = 0.8f) else OtakuColors.Border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectEpisode(ep) }
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                // Strip redundant "[Subbed] " / "[Dubbed] " prefix when list is already filtered
                                val displayName = if (!activeVariantLabel.isNullOrBlank()) {
                                    ep.name.replace(
                                        Regex("^\\[${Regex.escape(activeVariantLabel)}\\]\\s*", RegexOption.IGNORE_CASE),
                                        ""
                                    )
                                } else {
                                    ep.name
                                }
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.5.sp),
                                    fontWeight = if (isCurrent || isLoading) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isWatched && !isCurrent && !isLoading) {
                                        OtakuColors.TextSecondary
                                    } else {
                                        OtakuColors.TextPrimary
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isWatched) {
                                    Icon(
                                        imageVector = OtakuIcons.CheckCircle,
                                        contentDescription = "Watched",
                                        tint = OtakuColors.TextPrimary.copy(alpha = 0.88f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                when {
                                    isLoading -> {
                                        OtakuBadge(
                                            label = "Loading",
                                            color = OtakuColors.SelectedControlText,
                                            background = OtakuColors.SelectedControl
                                        )
                                    }
                                    isCurrent -> {
                                        OtakuBadge(
                                            label = "Playing",
                                            color = OtakuColors.SelectedControlText,
                                            background = OtakuColors.SelectedControl
                                        )
                                    }
                                    !isWatched -> {
                                        Icon(
                                            imageVector = OtakuIcons.Play,
                                            contentDescription = "Play episode",
                                            tint = OtakuColors.TextSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (showProgressBar) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .background(Color.White.copy(alpha = 0.14f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                                        .height(2.5.dp)
                                        .background(OtakuColors.Accent)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsTabBody(
    activeTab: OtakuSettingsTab,
    useTwoColumn: Boolean,
    currentStream: StreamCandidate,
    recommended: StreamCandidate?,
    serverGroups: List<StreamServerGroup>,
    audioTracks: List<OtakuAudioTrackOption>,
    subtitles: List<SubtitleTrack>,
    draftStreamUrl: String?,
    draftAudioId: String?,
    draftSubtitleUrl: String?,
    draftSubtitleOffsetMs: Long,
    draftSpeed: Float,
    onSelectStreamUrl: (String) -> Unit,
    onSelectAudioId: (String?) -> Unit,
    onSelectSubtitleUrl: (String?) -> Unit,
    onAdjustSubtitleOffset: (Long) -> Unit,
    onOpenSubtitleAppearance: () -> Unit,
    onSelectSpeed: (Float) -> Unit
) {
    when (activeTab) {
        OtakuSettingsTab.QUALITY -> QualityTabContent(
            currentStream = currentStream,
            recommended = recommended,
            serverGroups = serverGroups,
            draftStreamUrl = draftStreamUrl,
            onSelectStreamUrl = onSelectStreamUrl
        )

        OtakuSettingsTab.AUDIO -> {
            if (audioTracks.size <= 1) {
                SettingsEmptyMessage("No alternate audio tracks available for this stream.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "audio_hdr") {
                        SectionMicroLabel("AUDIO TRACK", modifier = Modifier.padding(bottom = 2.dp))
                    }
                    items(audioTracks, key = { it.id }) { track ->
                        SettingsCompactSelectRow(
                            title = track.label,
                            subtitle = track.subtitle,
                            selected = track.id == draftAudioId || (draftAudioId == null && track.isDefault),
                            onClick = { onSelectAudioId(track.id) }
                        )
                    }
                }
            }
        }

        OtakuSettingsTab.SUBTITLES -> SubtitlesTabContent(
            useTwoColumn = useTwoColumn,
            subtitles = subtitles,
            draftSubtitleUrl = draftSubtitleUrl,
            draftSubtitleOffsetMs = draftSubtitleOffsetMs,
            onSelectSubtitleUrl = onSelectSubtitleUrl,
            onAdjustSubtitleOffset = onAdjustSubtitleOffset,
            onOpenSubtitleAppearance = onOpenSubtitleAppearance
        )

        OtakuSettingsTab.SPEED -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionMicroLabel("PLAYBACK SPEED")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OTAKU_SPEED_OPTIONS.forEach { speed ->
                        val isSelected = abs(draftSpeed - speed) < 0.005f
                        Surface(
                            color = if (isSelected) OtakuColors.SelectedControl else OtakuColors.SurfaceElevated,
                            shape = CircleShape,
                            border = if (isSelected) null else BorderStroke(0.7.dp, OtakuColors.Border),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(CircleShape)
                                .semantics { selected = isSelected }
                                .clickable(role = Role.Tab) { onSelectSpeed(speed) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (speed == 1.0f) "1.0x Normal" else "${speed}x",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) OtakuColors.SelectedControlText else OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = OtakuIcons.Check,
                                        contentDescription = "Selected",
                                        tint = OtakuColors.SelectedControlText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QualityTabContent(
    currentStream: StreamCandidate,
    recommended: StreamCandidate?,
    serverGroups: List<StreamServerGroup>,
    draftStreamUrl: String?,
    onSelectStreamUrl: (String) -> Unit
) {
    val activeGroup = remember(serverGroups, currentStream.url) {
        serverGroups.firstOrNull { g ->
            (g.options + g.alternatives).any { it.candidate.url == currentStream.url }
        }
    }
    var expandedServerKey by remember(serverGroups, activeGroup?.serverKey) {
        mutableStateOf(activeGroup?.serverKey ?: serverGroups.firstOrNull()?.serverKey)
    }

    if (serverGroups.isEmpty()) {
        SettingsEmptyMessage("No selectable quality options available.")
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "currently_playing_hdr") {
            SectionMicroLabel("CURRENTLY PLAYING")
        }
        item(key = "currently_playing_card") {
            val activeOpt = activeGroup?.let { g ->
                (g.options + g.alternatives).firstOrNull { it.candidate.url == currentStream.url }
            }
            Surface(
                color = OtakuColors.SurfaceHighlight,
                shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                border = BorderStroke(0.9.dp, OtakuColors.PrimaryButton.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = activeGroup?.displayName ?: "Current Server",
                            style = MaterialTheme.typography.titleSmall,
                            color = OtakuColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val hostSuffix = activeGroup?.hostHint?.let { " • $it" }.orEmpty()
                        Text(
                            text = "${activeOpt?.qualityLabel ?: currentStream.quality.ifBlank { "Auto" }} • ${StreamGrouping.formatStreamType(currentStream.streamType)}$hostSuffix",
                            style = MaterialTheme.typography.labelSmall,
                            color = OtakuColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OtakuBadge(
                        label = if (draftStreamUrl == currentStream.url) "Selected" else "Active",
                        color = OtakuColors.SelectedControlText,
                        background = OtakuColors.SelectedControl
                    )
                }
            }
        }

        if (recommended != null && recommended.url != currentStream.url) {
            item(key = AUTO_QUALITY_SENTINEL) {
                SettingsCompactSelectRow(
                    title = "Auto (Recommended)",
                    subtitle = "Best compatible stream",
                    selected = draftStreamUrl == AUTO_QUALITY_SENTINEL,
                    onClick = { onSelectStreamUrl(AUTO_QUALITY_SENTINEL) }
                )
            }
        }

        item(key = "available_servers_hdr") {
            SectionMicroLabel(
                "AVAILABLE SERVERS (${serverGroups.size})",
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(serverGroups, key = { it.serverKey }) { group ->
            val isExpanded = expandedServerKey == group.serverKey
            val options = (group.options + group.alternatives)
                .distinctBy { it.candidate.url }
                .sortedByDescending { opt ->
                    Regex("(\\d{3,4})p").find(opt.qualityLabel)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                }
            val containsDraft = options.any { it.candidate.url == draftStreamUrl }
            Surface(
                color = OtakuColors.Surface,
                shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                border = BorderStroke(
                    width = if (containsDraft) 0.9.dp else 0.7.dp,
                    color = if (containsDraft) OtakuColors.BorderStrong else OtakuColors.Border
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                // Expanding/collapsing NEVER switches streams
                                expandedServerKey = if (isExpanded) null else group.serverKey
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = group.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = OtakuColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val hostSuffix = group.hostHint?.let { " • $it" }.orEmpty()
                            Text(
                                text = "${group.bestOption.qualityLabel} • ${group.bestOption.formatLabel}$hostSuffix",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) OtakuIcons.ChevronUp else OtakuIcons.ChevronDown,
                            contentDescription = if (isExpanded) "Collapse server" else "Expand server",
                            tint = OtakuColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (isExpanded) {
                        HorizontalDivider(color = OtakuColors.Border.copy(alpha = 0.7f), thickness = 0.6.dp)
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            options.forEach { opt ->
                                SettingsCompactSelectRow(
                                    title = "${opt.qualityLabel} · ${opt.formatLabel}",
                                    selected = opt.candidate.url == draftStreamUrl,
                                    onClick = { onSelectStreamUrl(opt.candidate.url) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Subtitle settings with two balanced independent columns in landscape:
 * - Left: SUBTITLE TRACK (scrollable compact 40-44dp rows with check indicator)
 * - Right: SUBTITLE TIMING (prominent offset readout, reset button, 4 step pills, sign guide)
 * Gracefully stacks into a single scrollable list on narrow/portrait widths.
 */
@Composable
private fun SubtitlesTabContent(
    useTwoColumn: Boolean,
    subtitles: List<SubtitleTrack>,
    draftSubtitleUrl: String?,
    draftSubtitleOffsetMs: Long,
    onSelectSubtitleUrl: (String?) -> Unit,
    onAdjustSubtitleOffset: (Long) -> Unit,
    onOpenSubtitleAppearance: () -> Unit
) {
    val groupedSubs = remember(subtitles) {
        subtitles
            .distinctBy { it.url }
            .groupBy { formatSubtitleLang(it.language) }
    }
    val selectedTrack = subtitles.firstOrNull { it.url == draftSubtitleUrl }
    val timingSupported = SubtitleSyncHelper.isOffsetSupported(selectedTrack)

    if (useTwoColumn) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // LEFT COLUMN: Subtitle Tracks (independent scroll)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SectionMicroLabel("SUBTITLE TRACK")
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(bottom = 6.dp)
                ) {
                    item(key = "sub_off") {
                        SettingsCompactSelectRow(
                            title = "Off",
                            selected = draftSubtitleUrl == null,
                            onClick = { onSelectSubtitleUrl(null) }
                        )
                    }
                    groupedSubs.forEach { (langLabel, tracks) ->
                        if (tracks.size == 1) {
                            val t = tracks.first()
                            item(key = "$langLabel|${t.url}") {
                                SettingsCompactSelectRow(
                                    title = langLabel,
                                    selected = draftSubtitleUrl == t.url,
                                    onClick = { onSelectSubtitleUrl(t.url) }
                                )
                            }
                        } else {
                            item(key = "hdr_$langLabel") {
                                SectionMicroLabel(
                                    "$langLabel (${tracks.size})",
                                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                                )
                            }
                            items(tracks, key = { "$langLabel|${it.url}" }) { t ->
                                val idx = tracks.indexOf(t) + 1
                                SettingsCompactSelectRow(
                                    title = "$langLabel • Track $idx",
                                    selected = draftSubtitleUrl == t.url,
                                    onClick = { onSelectSubtitleUrl(t.url) }
                                )
                            }
                        }
                    }
                }
            }

            // RIGHT COLUMN: Subtitle Timing + Subtitle Appearance entry
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionMicroLabel("SUBTITLE TIMING")
                SubtitleTimingCard(
                    selectedTrack = selectedTrack,
                    timingSupported = timingSupported,
                    offsetMs = draftSubtitleOffsetMs,
                    onAdjustOffset = onAdjustSubtitleOffset
                )
                SubtitleAppearanceEntryButton(
                    onClick = onOpenSubtitleAppearance,
                    modifier = Modifier.align(Alignment.Start)
                )
            }
        }
    } else {
        // Narrow/portrait stacked scrollable fallback
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item(key = "sub_hdr") {
                SectionMicroLabel("SUBTITLE TRACK")
            }
            item(key = "sub_off") {
                SettingsCompactSelectRow(
                    title = "Off",
                    selected = draftSubtitleUrl == null,
                    onClick = { onSelectSubtitleUrl(null) }
                )
            }
            groupedSubs.forEach { (langLabel, tracks) ->
                if (tracks.size == 1) {
                    val t = tracks.first()
                    item(key = "$langLabel|${t.url}") {
                        SettingsCompactSelectRow(
                            title = langLabel,
                            selected = draftSubtitleUrl == t.url,
                            onClick = { onSelectSubtitleUrl(t.url) }
                        )
                    }
                } else {
                    item(key = "hdr_$langLabel") {
                        SectionMicroLabel(
                            "$langLabel (${tracks.size})",
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                        )
                    }
                    items(tracks, key = { "$langLabel|${it.url}" }) { t ->
                        val idx = tracks.indexOf(t) + 1
                        SettingsCompactSelectRow(
                            title = "$langLabel • Track $idx",
                            selected = draftSubtitleUrl == t.url,
                            onClick = { onSelectSubtitleUrl(t.url) }
                        )
                    }
                }
            }
            item(key = "sub_timing_hdr") {
                SectionMicroLabel(
                    "SUBTITLE TIMING",
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            item(key = "sub_timing_card") {
                SubtitleTimingCard(
                    selectedTrack = selectedTrack,
                    timingSupported = timingSupported,
                    offsetMs = draftSubtitleOffsetMs,
                    onAdjustOffset = onAdjustSubtitleOffset
                )
            }
            item(key = "sub_appearance_btn") {
                SubtitleAppearanceEntryButton(
                    onClick = onOpenSubtitleAppearance,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SubtitleAppearanceEntryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.SurfaceElevated,
        shape = CircleShape,
        border = BorderStroke(0.7.dp, OtakuColors.BorderStrong),
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .semantics { contentDescription = "Open Subtitle Appearance settings" }
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = OtakuIcons.Settings,
                contentDescription = null,
                tint = OtakuColors.TextPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Appearance",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = OtakuColors.TextPrimary,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun SubtitleTimingCard(
    selectedTrack: SubtitleTrack?,
    timingSupported: Boolean,
    offsetMs: Long,
    onAdjustOffset: (Long) -> Unit
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedTrack == null) {
                Text(
                    text = "Select an external SRT or WebVTT subtitle track to adjust timing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextSecondary
                )
            } else if (!timingSupported) {
                Text(
                    text = "Timing adjustment is unavailable for this subtitle track.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextSecondary
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = SubtitleSyncHelper.formatOffsetSeconds(offsetMs),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 30.sp,
                            lineHeight = 34.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        fontWeight = FontWeight.Bold,
                        color = OtakuColors.TextPrimary
                    )
                    Surface(
                        color = if (offsetMs != 0L) OtakuColors.SurfaceElevated else Color.Transparent,
                        shape = CircleShape,
                        border = BorderStroke(
                            0.7.dp,
                            if (offsetMs != 0L) OtakuColors.BorderStrong else OtakuColors.Border.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = "Reset subtitle timing" }
                            .clickable(enabled = offsetMs != 0L, role = Role.Button) {
                                onAdjustOffset(0L)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = OtakuIcons.Refresh,
                                contentDescription = null,
                                tint = if (offsetMs != 0L) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (offsetMs != 0L) OtakuColors.TextPrimary else OtakuColors.TextMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SUBTITLE_OFFSET_STEPS.forEach { (delta, lbl) ->
                        Surface(
                            color = OtakuColors.SurfaceElevated,
                            shape = CircleShape,
                            border = BorderStroke(0.7.dp, OtakuColors.BorderStrong),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 36.dp)
                                .clip(CircleShape)
                                .semantics { contentDescription = "Adjust subtitle timing by $lbl" }
                                .clickable(role = Role.Button) { onAdjustOffset(offsetMs + delta) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = SubtitleSyncHelper.describeOffset(offsetMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextSecondary
                    )
                    Text(
                        text = "Negative = Earlier  ·  Positive = Later",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionMicroLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            letterSpacing = 0.6.sp
        ),
        color = OtakuColors.TextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsCompactSelectRow(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) OtakuColors.SurfaceHighlight else OtakuColors.Surface,
        shape = RoundedCornerShape(12.dp),
        border = if (selected) BorderStroke(0.8.dp, OtakuColors.BorderStrong) else BorderStroke(0.5.dp, Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(12.dp))
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) OtakuColors.TextPrimary else OtakuColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = OtakuIcons.Check,
                    contentDescription = "Selected",
                    tint = OtakuColors.TextPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsEmptyMessage(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = OtakuColors.TextMuted
        )
    }
}

private fun formatSubtitleLang(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.equals("und", ignoreCase = true)) return "Unknown"
    val parsed = runCatching {
        Locale.forLanguageTag(trimmed.replace('_', '-')).displayLanguage
    }.getOrNull()
    return parsed?.takeIf { it.isNotBlank() && !it.equals(trimmed, ignoreCase = true) }
        ?.replaceFirstChar { it.uppercase() }
        ?: trimmed
}

@Composable
private fun AniSkipDiagnosticsBanner(
    result: com.jeiziproductions.yipyip.otaku.core.player.AniSkipResult,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val statusText = result.status.label
    val isMatched = result.status == com.jeiziproductions.yipyip.otaku.core.player.AniSkipStatus.MATCHED
    Surface(
        color = OtakuColors.SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.6.dp, OtakuColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ANISKIP STATUS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (isMatched) OtakuColors.TextPrimary else OtakuColors.TextMuted
                    )
                    if (onRetry != null && !isMatched && result.status != com.jeiziproductions.yipyip.otaku.core.player.AniSkipStatus.FETCHING) {
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = OtakuColors.TextPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onRetry)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (isMatched) {
                val parts = buildList {
                    result.opening?.let {
                        add("OP ${com.jeiziproductions.yipyip.otaku.core.player.UpNextPromptLogic.formatSecondsRange(it)}")
                    }
                    result.ending?.let {
                        add("ED ${com.jeiziproductions.yipyip.otaku.core.player.UpNextPromptLogic.formatSecondsRange(it)}")
                    }
                }
                if (parts.isNotEmpty()) {
                    Text(
                        text = parts.joinToString("  ·  "),
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextPrimary
                    )
                }
            }
            if (expanded) {
                val metaParts = buildList {
                    result.malId?.let { add("MAL $it") }
                    result.episodeNumber?.let { epNum ->
                        add(if (result.episodeNumberInferred) "Ep $epNum (inferred)" else "Ep $epNum (explicit)")
                    }
                    result.durationSec?.let { add("Dur ${it.toInt()}s") }
                    result.primaryHttpStatus?.let { add("Primary HTTP $it (${result.primaryReturnedCount})") }
                    result.diagnosticHttpStatus?.let { add("Probe HTTP $it (${result.diagnosticReturnedCount})") }
                    if (result.returnedCount > 0 || result.acceptedCount > 0) {
                        add("Accepted ${result.acceptedCount}/${result.returnedCount}")
                    }
                    add(if (result.fromCache) "Cache" else "Fresh")
                    add(if (isMatched) "Origin: AniSkip" else "Origin: Manual fallback")
                    result.detail?.takeIf { it.isNotBlank() }?.let { add(it) }
                }
                Text(
                    text = metaParts.joinToString("  ·  "),
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextMuted
                )
                if (result.candidates.isNotEmpty()) {
                    HorizontalDivider(
                        color = OtakuColors.Border.copy(alpha = 0.5f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                    Text(
                        text = "ANISKIP CANDIDATES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextSecondary
                    )
                    result.candidates.forEachIndexed { idx, c ->
                        val range = "${com.jeiziproductions.yipyip.otaku.core.player.UpNextPromptLogic.formatClockMs((c.startTimeSec * 1000.0).toLong())} - ${com.jeiziproductions.yipyip.otaku.core.player.UpNextPromptLogic.formatClockMs((c.endTimeSec * 1000.0).toLong())}"
                        val sign = if (c.diffSec >= 0) "+" else ""
                        val diffStr = "$sign${c.diffSec.toInt()}s (${String.format(Locale.US, "%.1f", c.diffPercent)}%)"
                        val statusLine = if (c.accepted) "Accepted" else "Rejected — ${c.reason ?: "Mismatch"}"
                        Text(
                            text = "${idx + 1}. ${c.skipType.uppercase(Locale.US)} · $range · rec ${c.recordedLengthSec.toInt()}s (diff $diffStr) · $statusLine",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (c.accepted) OtakuColors.TextPrimary else OtakuColors.TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpNextDiagnosticsBanner(
    diagnostics: com.jeiziproductions.yipyip.otaku.core.player.UpNextDiagnostics,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        color = OtakuColors.SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.6.dp, OtakuColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "UP NEXT STATUS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextSecondary
                )
                Text(
                    text = diagnostics.statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (diagnostics.eligible) OtakuColors.TextPrimary else OtakuColors.TextMuted
                )
            }
            diagnostics.reason?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextMuted
                )
            }
            if (expanded) {
                val lines = buildList {
                    add("Trigger: ${diagnostics.triggerSourceLabel} · Show at ${diagnostics.showAtLabel}")
                    add("Position: ${diagnostics.positionLabel} / ${diagnostics.durationLabel}")
                    add("Next: ${diagnostics.nextEpisodeLabel ?: "None in selected source"}")
                    add("Threshold reached: ${if (diagnostics.thresholdReached) "Yes" else "No"} · Dismissed: ${if (diagnostics.dismissed) "Yes" else "No"}")
                }
                Text(
                    text = lines.joinToString("\n"),
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextMuted
                )
            }
        }
    }
}
