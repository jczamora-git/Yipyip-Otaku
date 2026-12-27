package com.jeiziproductions.yipyip.otaku.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiziproductions.yipyip.otaku.R
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginEntry
import com.jeiziproductions.yipyip.otaku.core.cloudstream.CloudStreamPluginLoadState
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.onboarding.OnboardingExtensionItem
import com.jeiziproductions.yipyip.otaku.core.onboarding.OnboardingExtensionStatus
import com.jeiziproductions.yipyip.otaku.core.onboarding.OnboardingLogic
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuAdaptiveModal
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuBadge
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuCompactButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuIcons
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuOutlinedButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuPrimaryButton
import com.jeiziproductions.yipyip.otaku.ui.components.OtakuTextButton
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuColors
import com.jeiziproductions.yipyip.otaku.ui.theme.OtakuMetrics
import kotlinx.coroutines.launch

/**
 * Four-step AMOLED monochrome first-launch onboarding experience.
 * Reuses the real CloudStream extension manager and requires explicit user confirmation
 * before downloading, approving, or activating any third-party extension.
 */
@Composable
fun OnboardingScreen(
    currentStep: Int,
    plugins: List<CloudStreamPluginEntry>,
    activeSources: List<SourceDescriptor>,
    isBusy: Boolean,
    isReopened: Boolean,
    onStepChange: (Int) -> Unit,
    onInstallAndLoadPlugin: suspend (String) -> Unit,
    onRetryActivatePlugin: suspend (String) -> Unit,
    onComplete: () -> Unit,
    onSkip: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val statusOverrides = remember { mutableStateMapOf<String, OnboardingExtensionStatus>() }
    val errorOverrides = remember { mutableStateMapOf<String, String>() }
    var skippedKeys by remember { mutableStateOf(setOf<String>()) }
    var selectedKeys by remember { mutableStateOf(setOf<String>()) }
    var initializedSelection by remember { mutableStateOf(false) }
    var isInstallingBatch by remember { mutableStateOf(false) }
    var showConfirmInstall by remember { mutableStateOf(false) }

    val curatedItems = remember(plugins, activeSources, statusOverrides.toMap(), skippedKeys, errorOverrides.toMap()) {
        OnboardingLogic.resolveCuratedExtensions(
            plugins = plugins,
            activeSources = activeSources,
            activeStatuses = statusOverrides,
            skippedKeys = skippedKeys,
            errors = errorOverrides
        )
    }

    // Preselect recommended extensions that aren't already active
    LaunchedEffect(curatedItems) {
        if (!initializedSelection && curatedItems.isNotEmpty()) {
            selectedKeys = curatedItems
                .filter { !it.isActiveProvider && it.plugin != null }
                .mapNotNull { it.plugin?.stableKey }
                .toSet()
            initializedSelection = true
        }
    }

    val (installedCount, activeCount) = remember(plugins, activeSources) {
        OnboardingLogic.summarizeResults(plugins, activeSources)
    }

    fun runInstallForKeys(keys: List<String>) {
        if (keys.isEmpty() || isInstallingBatch) return
        isInstallingBatch = true
        scope.launch {
            try {
                for (key in keys) {
                    val plugin = plugins.firstOrNull { it.stableKey == key } ?: continue
                    val alreadyActive = activeSources.any { it.extensionPackage == "cloudstream.$key" }
                    if (alreadyActive) {
                        statusOverrides[key] = OnboardingExtensionStatus.ACTIVE
                        continue
                    }
                    errorOverrides.remove(key)
                    if (plugin.isDownloaded) {
                        statusOverrides[key] = OnboardingExtensionStatus.LOADING
                        runCatching { onRetryActivatePlugin(key) }
                            .onSuccess { statusOverrides.remove(key) }
                            .onFailure {
                                statusOverrides[key] = OnboardingExtensionStatus.FAILED
                                errorOverrides[key] = it.message ?: "Activation failed"
                            }
                    } else {
                        statusOverrides[key] = OnboardingExtensionStatus.DOWNLOADING
                        runCatching { onInstallAndLoadPlugin(key) }
                            .onSuccess { statusOverrides.remove(key) }
                            .onFailure {
                                statusOverrides[key] = OnboardingExtensionStatus.FAILED
                                errorOverrides[key] = it.message ?: "Install failed"
                            }
                    }
                }
            } finally {
                isInstallingBatch = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OtakuColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Step Progress Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(OnboardingLogic.TOTAL_STEPS) { idx ->
                    val isCurrent = idx == currentStep
                    val isPast = idx < currentStep
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (isCurrent) 24.dp else 10.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isCurrent -> OtakuColors.TextPrimary
                                    isPast -> OtakuColors.TextSecondary
                                    else -> OtakuColors.Border
                                }
                            )
                    )
                }
            }
            if (currentStep < OnboardingLogic.TOTAL_STEPS - 1) {
                OtakuTextButton(
                    onClick = onSkip,
                    label = if (isReopened) "Close" else "Skip",
                    color = OtakuColors.TextSecondary
                )
            }
        }

        // Step Content
        Box(modifier = Modifier.weight(1f)) {
            when (currentStep) {
                0 -> WelcomeStep()
                1 -> MakeItYoursStep()
                2 -> SourcesStep(
                    items = curatedItems,
                    selectedKeys = selectedKeys,
                    isBusy = isBusy || isInstallingBatch,
                    onToggleSelect = { key ->
                        selectedKeys = if (key in selectedKeys) selectedKeys - key else selectedKeys + key
                    },
                    onRetryItem = { key -> runInstallForKeys(listOf(key)) }
                )
                else -> CompleteStep(
                    installedCount = installedCount,
                    activeCount = activeCount
                )
            }
        }

        // Footer Navigation
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space16),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (currentStep) {
                0 -> {
                    OtakuPrimaryButton(
                        onClick = { onStepChange(1) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Continue", maxLines = 1, softWrap = false)
                    }
                }
                1 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                    ) {
                        OtakuOutlinedButton(onClick = { onStepChange(0) }) {
                            Text("Back", maxLines = 1, softWrap = false)
                        }
                        OtakuPrimaryButton(
                            onClick = { onStepChange(2) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Next: Sources", maxLines = 1, softWrap = false)
                        }
                    }
                }
                2 -> {
                    val actionableKeys = selectedKeys.filter { key ->
                        val item = curatedItems.firstOrNull { it.plugin?.stableKey == key }
                        item != null && !item.isActiveProvider
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                    ) {
                        OtakuOutlinedButton(
                            onClick = {
                                skippedKeys = skippedKeys + actionableKeys
                                onStepChange(3)
                            },
                            enabled = !isInstallingBatch
                        ) {
                            Text("Skip for Now", maxLines = 1, softWrap = false)
                        }
                        OtakuPrimaryButton(
                            onClick = {
                                if (actionableKeys.isNotEmpty()) {
                                    showConfirmInstall = true
                                } else {
                                    onStepChange(3)
                                }
                            },
                            loading = isInstallingBatch,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = when {
                                    isInstallingBatch -> "Installing..."
                                    actionableKeys.isNotEmpty() -> "Install Selected (${actionableKeys.size})"
                                    else -> "Continue"
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (installedCount > 0 && !isInstallingBatch) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            OtakuTextButton(
                                onClick = { onStepChange(3) },
                                label = "Finish Setup",
                                color = OtakuColors.TextPrimary
                            )
                        }
                    }
                }
                else -> {
                    OtakuPrimaryButton(
                        onClick = onComplete,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Start Exploring", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }

    // Explicit trust approval dialog before installing/activating third-party extensions
    if (showConfirmInstall) {
        val toInstall = curatedItems.filter {
            it.plugin?.stableKey in selectedKeys && !it.isActiveProvider
        }
        OtakuAdaptiveModal(
            title = "Install & Approve Extensions?",
            subtitle = "Explicit confirmation required for third-party code",
            onDismiss = { showConfirmInstall = false },
            footer = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space12),
                    horizontalArrangement = Arrangement.spacedBy(OtakuMetrics.Space8)
                ) {
                    OtakuOutlinedButton(onClick = { showConfirmInstall = false }, compact = true) {
                        Text("Cancel", maxLines = 1, softWrap = false)
                    }
                    OtakuPrimaryButton(
                        onClick = {
                            showConfirmInstall = false
                            runInstallForKeys(toInstall.mapNotNull { it.plugin?.stableKey })
                        },
                        compact = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Approve & Install", maxLines = 1, softWrap = false)
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OtakuMetrics.ScreenHorizontal, vertical = OtakuMetrics.Space8),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "These third-party extensions run inside Yipyip Otaku's sandbox to fetch anime streams. You can unload or remove them anytime in Extensions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextSecondary
                )
                toInstall.forEach { item ->
                    val name = item.plugin?.name ?: item.spec.displayName
                    Text(
                        text = "• $name",
                        style = MaterialTheme.typography.labelMedium,
                        color = OtakuColors.TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = OtakuMetrics.ScreenHorizontal),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_yipyip_otaku),
            contentDescription = "Yipyip Otaku logo",
            modifier = Modifier.size(84.dp)
        )
        Spacer(Modifier.height(OtakuMetrics.Space24))
        Text(
            text = "Welcome to Yipyip Otaku",
            style = MaterialTheme.typography.headlineMedium,
            color = OtakuColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Watch your way.",
            style = MaterialTheme.typography.titleMedium,
            color = OtakuColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(OtakuMetrics.Space20))
        Text(
            text = "Discover anime, stream episodes through extensions you control, and organize your personal library in one clean monochrome space.",
            style = MaterialTheme.typography.bodyMedium,
            color = OtakuColors.TextMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MakeItYoursStep() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = OtakuMetrics.ScreenHorizontal,
            vertical = OtakuMetrics.Space16
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Make It Yours",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OtakuColors.TextPrimary
                )
                Text(
                    text = "Local-first by design. No account or login required.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OtakuColors.TextSecondary
                )
            }
        }
        item { Spacer(Modifier.height(4.dp)) }
        item {
            OnboardingFeatureCard(
                icon = OtakuIcons.LibraryShelf,
                title = "Personal Watchlist",
                description = "Track Watching, Plan to Watch, Completed, On Hold, Dropped, and Favorites directly on your device."
            )
        }
        item {
            OnboardingFeatureCard(
                icon = OtakuIcons.CheckCircle,
                title = "Automatic Episode Completion",
                description = "Episodes mark as watched at your chosen threshold, with manual overrides anytime."
            )
        }
        item {
            OnboardingFeatureCard(
                icon = OtakuIcons.DataStats,
                title = "Viewing Statistics",
                description = "Real counts of episodes watched, completed shows, and playback activity in your Data hub."
            )
        }
        item {
            OnboardingFeatureCard(
                icon = OtakuIcons.Sparkle,
                title = "Personalized Recommendations",
                description = "Deterministic local picks inspired by what you watch—never uploaded anywhere."
            )
        }
    }
}

@Composable
private fun OnboardingFeatureCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    Surface(
        color = OtakuColors.Surface,
        shape = RoundedCornerShape(OtakuMetrics.CardRadius),
        border = BorderStroke(0.7.dp, OtakuColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OtakuColors.TextPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun SourcesStep(
    items: List<OnboardingExtensionItem>,
    selectedKeys: Set<String>,
    isBusy: Boolean,
    onToggleSelect: (String) -> Unit,
    onRetryItem: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = OtakuMetrics.ScreenHorizontal,
            vertical = OtakuMetrics.Space12
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Your Anime Sources",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OtakuColors.TextPrimary
                )
                Text(
                    text = "Recommended picks from your configured repository. Explicit approval is required before installing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OtakuColors.TextSecondary
                )
            }
        }

        if (isBusy && items.isEmpty()) {
            item {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = OtakuColors.Accent,
                    trackColor = OtakuColors.Border
                )
            }
        }

        if (items.isEmpty() && !isBusy) {
            item {
                Surface(
                    color = OtakuColors.Surface,
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(0.7.dp, OtakuColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Extension catalog is still loading or offline. You can skip now and install sources anytime in Extensions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(items, key = { it.plugin?.stableKey ?: it.spec.displayName }) { item ->
                val plugin = item.plugin ?: return@items
                val checked = plugin.stableKey in selectedKeys || item.isActiveProvider
                val statusColor = when (item.status) {
                    OnboardingExtensionStatus.ACTIVE -> OtakuColors.StatusSuccess
                    OnboardingExtensionStatus.FAILED -> OtakuColors.StatusError
                    OnboardingExtensionStatus.DOWNLOADING,
                    OnboardingExtensionStatus.LOADING -> OtakuColors.StatusWarning
                    else -> OtakuColors.TextSecondary
                }
                Surface(
                    color = OtakuColors.Surface,
                    shape = RoundedCornerShape(OtakuMetrics.CardRadius),
                    border = BorderStroke(0.7.dp, OtakuColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(OtakuMetrics.CardRadius))
                        .clickable(enabled = !item.isActiveProvider && !isBusy) {
                            onToggleSelect(plugin.stableKey)
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (!item.isActiveProvider && !isBusy) {
                                        onToggleSelect(plugin.stableKey)
                                    }
                                },
                                enabled = !item.isActiveProvider && !isBusy,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = OtakuColors.TextPrimary,
                                    checkmarkColor = OtakuColors.Background,
                                    uncheckedColor = OtakuColors.BorderStrong
                                )
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = plugin.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OtakuColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "v${plugin.version} · ${plugin.repoUrl.substringAfter("://").substringBefore('/')}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OtakuBadge(
                                label = item.status.label,
                                color = statusColor,
                                background = OtakuColors.SurfaceElevated
                            )
                        }
                        if (item.status == OnboardingExtensionStatus.FAILED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.errorMessage ?: "Installation failed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OtakuColors.StatusError,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                OtakuCompactButton(
                                    label = "Retry",
                                    onClick = { onRetryItem(plugin.stableKey) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompleteStep(
    installedCount: Int,
    activeCount: Int
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = OtakuMetrics.ScreenHorizontal),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(OtakuColors.SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = OtakuIcons.Check,
                contentDescription = null,
                tint = OtakuColors.TextPrimary,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(OtakuMetrics.Space20))
        Text(
            text = "You're All Set",
            style = MaterialTheme.typography.headlineMedium,
            color = OtakuColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(OtakuMetrics.Space12))
        if (installedCount > 0 || activeCount > 0) {
            Surface(
                color = OtakuColors.Surface,
                shape = RoundedCornerShape(OtakuMetrics.CardRadiusLarge),
                border = BorderStroke(0.7.dp, OtakuColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$installedCount extension${if (installedCount == 1) "" else "s"} installed",
                        style = MaterialTheme.typography.titleMedium,
                        color = OtakuColors.TextPrimary
                    )
                    Text(
                        text = "$activeCount active source${if (activeCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OtakuColors.TextSecondary
                    )
                }
            }
        } else {
            Text(
                text = "No extensions were installed yet. You can browse discovery right away and install sources anytime from Yipyip → Extensions.",
                style = MaterialTheme.typography.bodyMedium,
                color = OtakuColors.TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
