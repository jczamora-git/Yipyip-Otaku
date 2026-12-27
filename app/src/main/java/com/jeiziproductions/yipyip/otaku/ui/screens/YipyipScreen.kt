package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
 * Redesigned for v1.1.0 with five primary actions:
 * - 2-column grid: Extensions, Data, Update, About
 * - Full-width card: App Settings
 */
@Composable
fun YipyipScreen(
    state: OtakuAppState,
    hasUpdateAvailable: Boolean = false,
    onOpenExtensions: () -> Unit,
    onOpenData: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val installedCount = remember(state.plugins) { state.plugins.count { it.isDownloaded } }
    val activeCount = remember(state.plugins, state.animeSources) {
        state.plugins.count { plugin ->
            plugin.isDownloaded && state.animeSources.any { it.extensionPackage == "cloudstream.${plugin.stableKey}" }
        }
    }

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

        // 2. Hero Card (subtle cropped monochrome Y silhouette)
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

        // 3. Four Compact Navigation Tiles (2x2 grid)
        item(key = "otaku_hub_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                ) {
                    HubTile(
                        icon = OtakuIcons.Extensions,
                        title = "Extensions",
                        subtitle = if (installedCount > 0) "$activeCount active" else "Manage sources",
                        onClick = onOpenExtensions,
                        modifier = Modifier.weight(1f)
                    )
                    HubTile(
                        icon = OtakuIcons.DataStats,
                        title = "Data",
                        subtitle = "Stats & activity",
                        onClick = onOpenData,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                ) {
                    HubTile(
                        icon = OtakuIcons.Download,
                        title = "Update",
                        subtitle = if (hasUpdateAvailable) "Update ready" else "Check versions",
                        badgeText = if (hasUpdateAvailable) "New" else null,
                        onClick = onOpenUpdates,
                        modifier = Modifier.weight(1f)
                    )
                    HubBrandTile(
                        title = "About",
                        subtitle = "Otaku info",
                        onClick = onOpenAbout,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Full-width App Settings card
        item(key = "otaku_hub_settings") {
            Surface(
                color = OtakuColors.Surface,
                shape = RoundedCornerShape(OtakuMetrics.CardRadiusLarge),
                border = BorderStroke(0.7.dp, OtakuColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(OtakuMetrics.CardRadiusLarge))
                    .clickable(onClick = onOpenSettings)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(OtakuColors.SurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = OtakuIcons.Settings,
                                contentDescription = null,
                                tint = OtakuColors.TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "App Settings",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = OtakuColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Playback, subtitles & preferences",
                                style = MaterialTheme.typography.labelSmall,
                                color = OtakuColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
}

@Composable
private fun HubTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String? = null,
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                if (!badgeText.isNullOrBlank()) {
                    OtakuBadge(
                        label = badgeText,
                        color = OtakuColors.TextPrimary,
                        background = OtakuColors.SurfaceHighlight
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HubBrandTile(
    title: String,
    subtitle: String,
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_yipyip_otaku),
                contentDescription = null,
                tint = OtakuColors.TextPrimary,
                modifier = Modifier.size(22.dp)
            )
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
