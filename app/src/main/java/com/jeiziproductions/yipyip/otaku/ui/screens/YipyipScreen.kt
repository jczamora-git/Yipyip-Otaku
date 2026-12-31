package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiziproductions.yipyip.otaku.BuildConfig
import com.jeiziproductions.yipyip.otaku.R
import com.jeiziproductions.yipyip.otaku.ui.app.OtakuAppState
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMotion
import com.jeiziproductions.yipyip.otaku.ui.theme.rememberReducedMotionEnabled

/**
 * Refined personal Yipyip Otaku Hub (4th root dock destination):
 * 1. Compact branded header ("Yipyip Otaku" / "Your anime hub")
 * 2. Preserved "YOUR SPACE" hero card with Y silhouette watermark
 * 3. Featured dynamic App Version / Update card (replaces redundant Update tile)
 * 4. 2x2 monochrome illustrated bento grid: Extensions, Data, About, Help & Guides
 * 5. Grouped App Settings utility panel with 4 direct quick shortcuts
 */
@Composable
fun YipyipScreen(
    state: OtakuAppState,
    hasUpdateAvailable: Boolean = false,
    onOpenExtensions: () -> Unit,
    onOpenData: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelpCenter: () -> Unit = {},
    onOpenSourceQuickPicker: () -> Unit = {},
    onOpenSubtitleQuickSheet: () -> Unit = {},
    onOpenRecommendationsQuickSheet: () -> Unit = {},
    onOpenWatchlistReminders: () -> Unit = {},
    onOpenChangelog: () -> Unit = {}
) {
    val installedCount = remember(state.plugins) { state.plugins.count { it.isDownloaded } }
    val activeCount = remember(state.plugins, state.animeSources) {
        state.plugins.count { plugin ->
            plugin.isDownloaded && state.animeSources.any { it.extensionPackage == "cloudstream.${plugin.stableKey}" }
        }
    }
    val versionName = BuildConfig.VERSION_NAME
    val decorativeMajor = remember(versionName) {
        versionName.trim().removePrefix("v").removePrefix("V").ifBlank { versionName }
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
        verticalArrangement = Arrangement.spacedBy(OtakuMetrics.Space16)
    ) {
        // 1. Compact Branded Header
        item(key = "otaku_hub_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = OtakuColors.Surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.7.dp, OtakuColors.Border),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_yipyip_otaku),
                            contentDescription = "Yipyip Otaku",
                            tint = OtakuColors.TextPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Yipyip Otaku",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = OtakuColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Your anime hub",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. Preserved Original "YOUR SPACE" Hero Card
        item(key = "otaku_hub_hero") {
            Surface(
                color = OtakuColors.Surface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(0.7.dp, OtakuColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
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

        // 3. Expressive Monochrome 2x2 Illustrated Bento Grid
        item(key = "otaku_hub_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                ) {
                    HubBentoCard(
                        icon = OtakuIcons.Extensions,
                        title = "Extensions",
                        subtitle = if (installedCount > 0) "$activeCount active" else "Manage sources",
                        onClick = onOpenExtensions,
                        decoration = { ExtensionsCardDecoration(modifier = Modifier.matchParentSize()) },
                        modifier = Modifier.weight(1f)
                    )
                    HubBentoCard(
                        icon = OtakuIcons.DataStats,
                        title = "Data",
                        subtitle = "Stats & activity",
                        onClick = onOpenData,
                        decoration = { DataCardDecoration(modifier = Modifier.matchParentSize()) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.CardGap)
                ) {
                    HubBentoCard(
                        icon = null,
                        useBrandIcon = true,
                        title = "About",
                        subtitle = "App information",
                        onClick = onOpenAbout,
                        decoration = {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_yipyip_otaku),
                                contentDescription = null,
                                tint = OtakuColors.TextPrimary.copy(alpha = 0.065f),
                                modifier = Modifier
                                    .size(88.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = 18.dp, y = (-12).dp)
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    HubBentoCard(
                        icon = OtakuIcons.Info,
                        title = "Help & Guides",
                        subtitle = "Tutorials & troubleshooting",
                        onClick = onOpenHelpCenter,
                        decoration = { HelpGuidesCardDecoration(modifier = Modifier.matchParentSize()) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Grouped App Settings Utility Panel
        item(key = "otaku_hub_settings_module") {
            Surface(
                color = OtakuColors.Surface,
                shape = RoundedCornerShape(OtakuMetrics.CardRadiusLarge),
                border = BorderStroke(0.7.dp, OtakuColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OtakuColors.SurfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = OtakuIcons.Settings,
                                    contentDescription = null,
                                    tint = OtakuColors.TextPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "App Settings",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Customize your experience",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = OtakuIcons.ChevronRight,
                            contentDescription = "Open App Settings",
                            tint = OtakuColors.TextMuted,
                            modifier = Modifier.size(OtakuMetrics.IconInline)
                        )
                    }

                    HorizontalDivider(
                        color = OtakuColors.Border.copy(alpha = 0.7f),
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmbeddedShortcutCell(
                            icon = OtakuIcons.Server,
                            label = "Sources",
                            onClick = onOpenSourceQuickPicker,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 0.6.dp, height = 28.dp)
                                .background(OtakuColors.Border.copy(alpha = 0.7f))
                        )
                        EmbeddedShortcutCell(
                            icon = OtakuIcons.Subtitles,
                            label = "Subtitles",
                            onClick = onOpenSubtitleQuickSheet,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(
                        color = OtakuColors.Border.copy(alpha = 0.5f),
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EmbeddedShortcutCell(
                            icon = OtakuIcons.Sparkle,
                            label = "Recommendations",
                            onClick = onOpenRecommendationsQuickSheet,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 0.6.dp, height = 28.dp)
                                .background(OtakuColors.Border.copy(alpha = 0.7f))
                        )
                        EmbeddedShortcutCell(
                            icon = OtakuIcons.Bell,
                            label = "Reminders",
                            status = if (state.reminderPrefs.notificationsEnabled) "On" else "Off",
                            onClick = onOpenWatchlistReminders,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 5. Featured App Version / Update Card (bottom section)
        item(key = "otaku_hub_version") {
            FeaturedVersionCard(
                versionName = versionName,
                decorativeWatermark = decorativeMajor,
                hasUpdateAvailable = hasUpdateAvailable,
                onOpenChangelog = onOpenChangelog,
                onCheckUpdates = onOpenUpdates
            )
        }
    }
}

@Composable
private fun FeaturedVersionCard(
    versionName: String,
    decorativeWatermark: String,
    hasUpdateAvailable: Boolean,
    onOpenChangelog: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.985f else 1f,
        animationSpec = if (reducedMotion) snap() else tween(OtakuMotion.FastMs, easing = OtakuMotion.StandardEasing),
        label = "version_card_press"
    )

    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(0.7.dp, if (hasUpdateAvailable) OtakuColors.BorderStrong else OtakuColors.Border.copy(alpha = 0.85f)),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClickLabel = "View What's New changelog",
                onClick = onOpenChangelog
            )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle oversized decorative version numeral anchored in the rear-right
            Text(
                text = decorativeWatermark,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 96.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-4).sp,
                    fontFeatureSettings = "tnum"
                ),
                color = OtakuColors.TextPrimary.copy(alpha = 0.045f),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 14.dp, y = 6.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = OtakuIcons.Download,
                            contentDescription = null,
                            tint = OtakuColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "APP VERSION",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                letterSpacing = 1.1.sp
                            ),
                            color = OtakuColors.TextMuted
                        )
                    }
                    if (hasUpdateAvailable) {
                        OtakuBadge(
                            label = "Update ready",
                            color = OtakuColors.TextPrimary,
                            background = OtakuColors.SurfaceHighlight
                        )
                    }
                }

                Text(
                    text = versionName,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = OtakuColors.TextPrimary,
                    maxLines = 1
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hasUpdateAvailable) "New version available" else "Current installed version",
                        style = MaterialTheme.typography.labelSmall,
                        color = OtakuColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    )
                    Surface(
                        color = if (hasUpdateAvailable) OtakuColors.PrimaryButton else OtakuColors.SurfaceElevated,
                        shape = CircleShape,
                        border = if (hasUpdateAvailable) null else BorderStroke(0.7.dp, OtakuColors.BorderStrong),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(
                                onClickLabel = if (hasUpdateAvailable) "Update Now" else "Check for app updates",
                                onClick = onCheckUpdates
                            )
                    ) {
                        Text(
                            text = if (hasUpdateAvailable) "Update Now" else "Check Updates",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (hasUpdateAvailable) OtakuColors.PrimaryButtonText else OtakuColors.TextPrimary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubBentoCard(
    icon: ImageVector?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useBrandIcon: Boolean = false,
    decoration: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit = {}
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.98f else 1f,
        animationSpec = if (reducedMotion) snap() else tween(OtakuMotion.FastMs, easing = OtakuMotion.StandardEasing),
        label = "bento_card_press"
    )

    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadiusLarge),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = modifier
            .heightIn(min = 116.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(OtakuMetrics.CardRadiusLarge))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            decoration()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                if (useBrandIcon) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_yipyip_otaku),
                        contentDescription = null,
                        tint = OtakuColors.TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = OtakuColors.TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box(modifier = Modifier.height(22.dp))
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
}

/**
 * Monochrome abstract modular-blocks illustration for the Extensions card.
 */
@Composable
private fun ExtensionsCardDecoration(modifier: Modifier = Modifier) {
    val lineColor = OtakuColors.TextPrimary.copy(alpha = 0.085f)
    val fillColor = OtakuColors.TextPrimary.copy(alpha = 0.045f)
    Canvas(modifier = modifier) {
        val w = size.width
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val unit = 26.dp.toPx()
        // Connected modular tiles anchored top-right
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(w - unit * 1.45f, -unit * 0.25f),
            size = Size(unit, unit),
            cornerRadius = CornerRadius(7.dp.toPx())
        )
        drawRoundRect(
            color = lineColor,
            topLeft = Offset(w - unit * 1.45f, -unit * 0.25f),
            size = Size(unit, unit),
            cornerRadius = CornerRadius(7.dp.toPx()),
            style = stroke
        )
        drawRoundRect(
            color = lineColor,
            topLeft = Offset(w - unit * 0.72f, unit * 0.55f),
            size = Size(unit * 0.95f, unit * 0.95f),
            cornerRadius = CornerRadius(7.dp.toPx()),
            style = stroke
        )
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(w - unit * 2.18f, unit * 0.52f),
            size = Size(unit * 0.7f, unit * 0.7f),
            cornerRadius = CornerRadius(5.dp.toPx())
        )
    }
}

/**
 * Monochrome abstract ascending-bars & trend curve for the Data card (purely decorative).
 */
@Composable
private fun DataCardDecoration(modifier: Modifier = Modifier) {
    val barFill = OtakuColors.TextPrimary.copy(alpha = 0.06f)
    val barStrong = OtakuColors.TextPrimary.copy(alpha = 0.095f)
    val trendStroke = OtakuColors.TextPrimary.copy(alpha = 0.11f)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barW = 11.dp.toPx()
        val gap = 6.dp.toPx()
        val rightEdge = w - 12.dp.toPx()
        val bottomEdge = h * 0.76f
        val r = CornerRadius(4.dp.toPx())

        val h1 = 18.dp.toPx()
        val h2 = 30.dp.toPx()
        val h3 = 44.dp.toPx()

        drawRoundRect(barFill, Offset(rightEdge - barW * 3 - gap * 2, bottomEdge - h1), Size(barW, h1), r)
        drawRoundRect(barFill, Offset(rightEdge - barW * 2 - gap, bottomEdge - h2), Size(barW, h2), r)
        drawRoundRect(barStrong, Offset(rightEdge - barW, bottomEdge - h3), Size(barW, h3), r)

        val path = Path().apply {
            moveTo(rightEdge - barW * 3 - gap * 2 + barW / 2f, bottomEdge - h1 - 8.dp.toPx())
            lineTo(rightEdge - barW * 2 - gap + barW / 2f, bottomEdge - h2 - 8.dp.toPx())
            lineTo(rightEdge - barW / 2f, bottomEdge - h3 - 8.dp.toPx())
        }
        drawPath(
            path = path,
            color = trendStroke,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Monochrome minimalist open-book / layered guide-sheets outline for the Help & Guides card.
 */
@Composable
private fun HelpGuidesCardDecoration(modifier: Modifier = Modifier) {
    val lineColor = OtakuColors.TextPrimary.copy(alpha = 0.085f)
    val fillColor = OtakuColors.TextPrimary.copy(alpha = 0.04f)
    Canvas(modifier = modifier) {
        val w = size.width
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val pageW = 28.dp.toPx()
        val pageH = 38.dp.toPx()
        val leftX = w - pageW * 1.45f
        val topY = -6.dp.toPx()

        // Back layered guide sheet
        drawRoundRect(
            color = fillColor,
            topLeft = Offset(leftX + 10.dp.toPx(), topY + 6.dp.toPx()),
            size = Size(pageW, pageH),
            cornerRadius = CornerRadius(6.dp.toPx())
        )
        // Front guide sheet outline
        drawRoundRect(
            color = lineColor,
            topLeft = Offset(leftX, topY),
            size = Size(pageW, pageH),
            cornerRadius = CornerRadius(6.dp.toPx()),
            style = stroke
        )
        // Open-book spine fold accent
        val midY = topY + pageH * 0.56f
        drawLine(
            color = lineColor,
            start = Offset(leftX + 6.dp.toPx(), midY),
            end = Offset(leftX + pageW - 6.dp.toPx(), midY),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = lineColor,
            start = Offset(leftX + 6.dp.toPx(), midY + 7.dp.toPx()),
            end = Offset(leftX + pageW - 10.dp.toPx(), midY + 7.dp.toPx()),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun EmbeddedShortcutCell(
    icon: ImageVector,
    label: String,
    status: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 50.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OtakuColors.TextSecondary,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = OtakuColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (status != null) Modifier.weight(1f) else Modifier
        )
        if (status != null) {
            Text(
                text = status,
                style = MaterialTheme.typography.labelSmall,
                color = if (status == "On") OtakuColors.TextPrimary else OtakuColors.TextMuted,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
