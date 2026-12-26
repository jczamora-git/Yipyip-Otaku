package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiziproductions.yipyip.otaku.R
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics

/**
 * Personal Yipyip Otaku hub (4th root dock destination).
 * Structure inspired by the original Yipyip page, rendered strictly in Yipyip Otaku's
 * AMOLED black monochrome design language.
 */
@Composable
fun YipyipScreen(
    state: OtakuAppState,
    hasUpdateAvailable: Boolean = false,
    onOpenLibrary: () -> Unit,
    onOpenWatchHistory: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val installedCount = remember(state.plugins) { state.plugins.count { it.isDownloaded } }
    val activeCount = remember(state.plugins, state.animeSources) {
        state.plugins.count { plugin ->
            plugin.isDownloaded && state.animeSources.any { it.extensionPackage == "cloudstream.${plugin.stableKey}" }
        }
    }
    val savedCount = state.savedAnime.size
    val historyCount = state.watchHistory.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = OtakuMetrics.ScreenHorizontal,
            end = OtakuMetrics.ScreenHorizontal,
            top = OtakuMetrics.Space16,
            bottom = OtakuMetrics.Space32
        ),
        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space20)
    ) {
        // 1. Brand Header
        item(key = "otaku_hub_header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_yipyip_otaku),
                        contentDescription = null,
                        tint = OtakuColors.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Yipyip Otaku",
                        style = MaterialTheme.typography.labelMedium,
                        color = OtakuColors.TextSecondary
                    )
                }
                Text(
                    text = "Your Otaku.",
                    style = MaterialTheme.typography.displaySmall,
                    color = OtakuColors.TextPrimary
                )
                Text(
                    text = "Your anime world, your way.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OtakuColors.TextSecondary
                )
            }
        }

        // 2. Main Hero Card (subtle cropped monochrome Y silhouette)
        item(key = "otaku_hub_hero") {
            Surface(
                color = OtakuColors.Surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(0.7.dp, OtakuColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_yipyip_otaku),
                        contentDescription = null,
                        tint = OtakuColors.TextPrimary.copy(alpha = 0.08f),
                        modifier = Modifier
                            .size(134.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = 22.dp, y = (-16).dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "YOUR SPACE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                letterSpacing = 1.2.sp
                            ),
                            color = OtakuColors.TextMuted
                        )
                        Column(
                            modifier = Modifier.padding(end = 36.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Made for your anime.",
                                style = MaterialTheme.typography.headlineSmall,
                                color = OtakuColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Your library, your watchlist, your experience.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OtakuColors.TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3. YOUR SPACE (2-column bento grid)
        item(key = "otaku_your_space") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HubSectionLabel("YOUR SPACE")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                ) {
                    HubBentoCard(
                        icon = OtakuIcons.LibraryShelf,
                        title = "My Library",
                        subtitle = "Your saved anime",
                        countBadge = if (savedCount > 0) savedCount.toString() else null,
                        onClick = onOpenLibrary,
                        modifier = Modifier.weight(1f)
                    )
                    HubBentoCard(
                        icon = OtakuIcons.History,
                        title = "Watch History",
                        subtitle = "Pick up where you left off",
                        countBadge = if (historyCount > 0) historyCount.toString() else null,
                        onClick = onOpenWatchHistory,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. MANAGE YOUR OTAKU
        item(key = "otaku_manage") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HubSectionLabel("MANAGE YOUR OTAKU")
                HubActionCard(
                    icon = OtakuIcons.Extensions,
                    title = "Extensions",
                    subtitle = "Manage streaming sources",
                    badgeText = if (installedCount > 0) "$installedCount · $activeCount active" else null,
                    onClick = onOpenExtensions
                )
                HubActionCard(
                    icon = OtakuIcons.Settings,
                    title = "App Settings",
                    subtitle = "Playback, subtitles and preferences",
                    onClick = onOpenSettings
                )
                HubActionCard(
                    icon = OtakuIcons.Download,
                    title = "App Updates",
                    subtitle = "Check for new versions",
                    badgeText = if (hasUpdateAvailable) "Update available" else null,
                    onClick = onOpenUpdates
                )
            }
        }

        // 5. HELP & ABOUT (2-column when width allows)
        item(key = "otaku_help_about") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HubSectionLabel("HELP & ABOUT")
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth >= 280.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                        ) {
                            HubCompactTile(
                                title = "Help & Guides",
                                icon = OtakuIcons.Info,
                                onClick = onOpenHelp,
                                modifier = Modifier.weight(1f)
                            )
                            HubBrandTile(
                                title = "About Otaku",
                                onClick = onOpenAbout,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            HubCompactTile(
                                title = "Help & Guides",
                                icon = OtakuIcons.Info,
                                onClick = onOpenHelp,
                                modifier = Modifier.fillMaxWidth()
                            )
                            HubBrandTile(
                                title = "About Otaku",
                                onClick = onOpenAbout,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            letterSpacing = 0.8.sp
        ),
        fontWeight = FontWeight.SemiBold,
        color = OtakuColors.TextMuted,
        modifier = Modifier.padding(horizontal = OtakuMetrics.Space4)
    )
}

@Composable
private fun HubBentoCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    countBadge: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadiusLarge),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
            .clip(RoundedCornerShape(OtakuMetrics.CardRadiusLarge))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = OtakuColors.TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
                if (!countBadge.isNullOrBlank()) {
                    OtakuBadge(
                        label = countBadge,
                        color = OtakuColors.TextSecondary,
                        background = OtakuColors.SurfaceElevated
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = OtakuColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HubActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(OtakuColors.SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = OtakuColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = OtakuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!badgeText.isNullOrBlank()) {
                    OtakuBadge(
                        label = badgeText,
                        color = OtakuColors.TextSecondary,
                        background = OtakuColors.SurfaceElevated
                    )
                }
                Icon(
                    imageVector = OtakuIcons.ChevronRight,
                    contentDescription = null,
                    tint = OtakuColors.TextMuted,
                    modifier = Modifier.size(OtakuMetrics.IconInline)
                )
            }
        }
    }
}

@Composable
private fun HubCompactTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
            .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OtakuColors.TextPrimary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = OtakuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HubBrandTile(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
            .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_yipyip_otaku),
                contentDescription = null,
                tint = OtakuColors.TextPrimary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = OtakuColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
