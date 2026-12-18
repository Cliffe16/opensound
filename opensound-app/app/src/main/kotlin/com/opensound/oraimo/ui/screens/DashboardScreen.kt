package com.opensound.oraimo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.opensound.oraimo.bluetooth.FinderChannel
import com.opensound.oraimo.protocol.*
import com.opensound.oraimo.ui.components.BatteryLevelBar
import com.opensound.oraimo.ui.components.ChargingCaseIcon
import com.opensound.oraimo.ui.components.DeviceProductArtwork
import com.opensound.oraimo.ui.components.EarbudSideIcon
import com.opensound.oraimo.ui.components.MiniEqSparkline
import com.opensound.oraimo.ui.theme.AppTheme

private enum class DashboardRoute {
    HOME,
    EQUALIZER,
    SETTINGS,
    TOUCH_CONTROLS,
    DUAL_DEVICE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DeviceState,
    customPresets: List<EqPreset>,
    isFinderRinging: Boolean,
    activeFinderChannel: FinderChannel,
    onDisconnect: () -> Unit,
    onRefresh: () -> Unit,
    onConnectAudio: () -> Unit,
    onSetNoiseMode: (NoiseControlMode) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onApplyCustomEqBands: (List<Int>) -> Unit,
    onSaveCustomPreset: (String, List<Int>) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onUpdateGesture: (EarSide, TapAction, KeyFunction) -> Unit,
    onApplyQuickPreset: (EarSide, String) -> Unit,
    onSetGameMode: (Boolean) -> Unit,
    onSetDeviceName: (String) -> Unit,
    onSetDualDevice: (Boolean) -> Unit,
    onRefreshDualDevices: () -> Unit,
    onConnectDualDevice: (String) -> Unit,
    onDisconnectDualDevice: (String) -> Unit,
    onRemoveDualDevice: (String) -> Unit,
    onSetSpatialAudio: (Boolean) -> Unit,
    onSetAdaptiveVolume: (Boolean) -> Unit,
    onSetInEarDetection: (Boolean) -> Unit,
    onStartFinderChime: (FinderChannel) -> Unit,
    onStopFinderChime: () -> Unit
) {
    var route by remember { mutableStateOf(DashboardRoute.HOME) }
    var showFindSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val haptics = LocalHapticFeedback.current

    BackHandler(enabled = route != DashboardRoute.HOME) {
        route = when (route) {
            DashboardRoute.TOUCH_CONTROLS, DashboardRoute.DUAL_DEVICE -> DashboardRoute.SETTINGS
            else -> DashboardRoute.HOME
        }
    }

    AnimatedContent(
        targetState = route,
        transitionSpec = {
            val forward = targetState.ordinal > initialState.ordinal
            if (forward) {
                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 5 } + fadeIn(tween(180)))
                    .togetherWith(slideOutHorizontally(tween(200)) { -it / 6 } + fadeOut(tween(140)))
            } else {
                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 6 } + fadeIn(tween(180)))
                    .togetherWith(slideOutHorizontally(tween(200)) { it / 5 } + fadeOut(tween(140)))
            }
        },
        label = "dashboard_route"
    ) { activeRoute ->
        when (activeRoute) {
            DashboardRoute.HOME -> {
                MinimalDeviceHome(
                    state = state,
                    onBack = onDisconnect,
                    onOpenSettings = { route = DashboardRoute.SETTINGS },
                    onOpenEqualizer = { route = DashboardRoute.EQUALIZER },
                    onConnectAudio = onConnectAudio,
                    onSetNoiseMode = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetNoiseMode(it)
                    }
                )
            }
            DashboardRoute.EQUALIZER -> {
                EqualizerScreen(
                    state = state,
                    customPresets = customPresets,
                    onBack = { route = DashboardRoute.HOME },
                    onApplyPreset = onApplyEqPreset,
                    onApplyCustomBands = onApplyCustomEqBands,
                    onSaveCustomPreset = onSaveCustomPreset,
                    onDeleteCustomPreset = onDeleteCustomPreset
                )
            }
            DashboardRoute.SETTINGS -> {
                DeviceSettingsScreen(
                    state = state,
                    isFinderRinging = isFinderRinging,
                    onBack = { route = DashboardRoute.HOME },
                    onOpenTouchControls = { route = DashboardRoute.TOUCH_CONTROLS },
                    onOpenDualDevice = {
                        onRefreshDualDevices()
                        route = DashboardRoute.DUAL_DEVICE
                    },
                    onOpenFindEarbuds = { showFindSheet = true },
                    onOpenRename = { showRenameDialog = true },
                    onRefresh = onRefresh,
                    onSwitchDevice = onDisconnect,
                    onSetGameMode = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetGameMode(it)
                    },
                    onSetSpatialAudio = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetSpatialAudio(it)
                    },
                    onSetAdaptiveVolume = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetAdaptiveVolume(it)
                    },
                    onSetInEarDetection = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetInEarDetection(it)
                    }
                )
            }
            DashboardRoute.TOUCH_CONTROLS -> {
                TouchControlsScreen(
                    state = state,
                    onBack = { route = DashboardRoute.SETTINGS },
                    onUpdateGesture = onUpdateGesture,
                    onApplyQuickPreset = onApplyQuickPreset
                )
            }
            DashboardRoute.DUAL_DEVICE -> {
                DualDeviceScreen(
                    state = state,
                    onBack = { route = DashboardRoute.SETTINGS },
                    onToggle = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetDualDevice(it)
                    },
                    onRefreshList = onRefreshDualDevices,
                    onConnect = onConnectDualDevice,
                    onDisconnect = onDisconnectDualDevice,
                    onRemove = onRemoveDualDevice
                )
            }
        }
    }

    if (showFindSheet) {
        FindEarbudsBottomSheet(
            isAudioConnected = state.isAudioConnected,
            isRinging = isFinderRinging,
            activeChannel = activeFinderChannel,
            onConnectAudio = {
                showFindSheet = false
                onConnectAudio()
            },
            onStartChime = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onStartFinderChime(it)
            },
            onStopChime = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onStopFinderChime()
            },
            onDismiss = {
                if (isFinderRinging) onStopFinderChime()
                showFindSheet = false
            }
        )
    }

    if (showRenameDialog) {
        val colors = AppTheme.colors
        val displayTitle = state.advDeviceName.ifBlank { state.connectedDeviceName }.ifBlank { state.profile.modelName }
        var newName by remember { mutableStateOf(displayTitle) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = colors.surface,
            title = { Text("Rename", color = colors.inkPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(28) },
                    label = { Text("Device name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) onSetDeviceName(newName)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Text("Save", fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            }
        )
    }
}

// ── Minimal Device Home (Mandatory Controls Only) ────────────────

@Composable
private fun MinimalDeviceHome(
    state: DeviceState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onConnectAudio: () -> Unit,
    onSetNoiseMode: (NoiseControlMode) -> Unit
) {
    val colors = AppTheme.colors
    val features = state.features
    val displayTitle = state.advDeviceName.ifBlank { state.connectedDeviceName }.ifBlank { state.profile.modelName }
    val builtIns = remember(state.profile) { OraimoDeviceCatalog.builtInEqPresets(state.profile) }
    val activeEqLabel = remember(state.eqState.modeIndex, builtIns) {
        builtIns.firstOrNull { it.modeIndex == state.eqState.modeIndex }?.name ?: "Custom"
    }
    val activeEqBands = remember(state.eqState.bands, state.profile.activeEqBandCount) {
        state.eqState.bands.take(state.profile.activeEqBandCount)
    }

    Scaffold(
        containerColor = colors.canvas,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Devices",
                        tint = colors.inkPrimary
                    )
                }
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )
                IconButton(onClick = onOpenSettings, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = colors.inkPrimary
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            AnimatedVisibility(visible = !state.isAudioConnected) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.warningSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Audio not connected",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.warning
                        )
                        TextButton(onClick = onConnectAudio) {
                            Text("Connect", color = colors.warning, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            DeviceProductArtwork(
                visualType = state.profile.visualType,
                contentDescription = displayTitle,
                modifier = Modifier.size(228.dp),
                cornerRadius = 28.dp
            )

            BatteryStrip(state = state)

            if (features.anc) {
                NoiseControlBar(
                    currentMode = state.noiseMode,
                    onSelectMode = onSetNoiseMode
                )
            }

            // Equalizer row
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenEqualizer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Equalizer",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = activeEqLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkSecondary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    MiniEqSparkline(bands = activeEqBands)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = colors.inkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ── Battery Strip (Flat, Uncluttered) ────────────────────────────

@Composable
private fun BatteryStrip(state: DeviceState) {
    val colors = AppTheme.colors
    val battery = state.battery

    if (state.profile.isSingleUnit) {
        if (!battery.hasSingle) return
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Battery", style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
                BatteryLevelBar(
                    percent = battery.singlePercent,
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                )
                Text(
                    text = "${battery.singlePercent}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = colors.inkPrimary
                )
            }
        }
        return
    }

    val units = buildList {
        val isOpenEar = state.profile.formFactor == DeviceFormFactor.OPEN_EAR
        if (battery.hasLeft) add(Triple("L", battery.leftPercent, battery.leftCharging to isOpenEar))
        if (battery.hasRight) add(Triple("R", battery.rightPercent, battery.rightCharging to isOpenEar))
        if (battery.hasCase) add(Triple("Case", battery.casePercent, battery.caseCharging to false))
    }

    if (units.isEmpty()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = colors.accent
            )
            Text("Reading battery", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            units.forEachIndexed { idx, (label, pct, meta) ->
                val (charging, isOpenEar) = meta
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        when (label) {
                            "L" -> EarbudSideIcon(isLeft = true, tint = colors.inkSecondary, isOpenEar = isOpenEar, modifier = Modifier.size(16.dp))
                            "R" -> EarbudSideIcon(isLeft = false, tint = colors.inkSecondary, isOpenEar = isOpenEar, modifier = Modifier.size(16.dp))
                            else -> ChargingCaseIcon(tint = colors.inkSecondary, accent = colors.accent, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "$pct%",
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.inkPrimary
                        )
                        if (charging) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = "Charging",
                                tint = colors.accent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    BatteryLevelBar(
                        percent = pct,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
                if (idx < units.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(28.dp)
                            .background(colors.divider)
                    )
                }
            }
        }
    }
}

// ── Noise Control Bar (ANC Models Only) ──────────────────────────

@Composable
private fun NoiseControlBar(
    currentMode: NoiseControlMode,
    onSelectMode: (NoiseControlMode) -> Unit
) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                NoiseControlMode.ANC to "ANC",
                NoiseControlMode.OFF to "Off",
                NoiseControlMode.TRANSPARENCY to "Transparency"
            ).forEach { (mode, label) ->
                val selected = currentMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) colors.accent else Color.Transparent)
                        .clickable { onSelectMode(mode) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) colors.onAccent else colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ── Device Settings Screen (All Secondary Controls & Features) ───

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeviceSettingsScreen(
    state: DeviceState,
    isFinderRinging: Boolean,
    onBack: () -> Unit,
    onOpenTouchControls: () -> Unit,
    onOpenDualDevice: () -> Unit,
    onOpenFindEarbuds: () -> Unit,
    onOpenRename: () -> Unit,
    onRefresh: () -> Unit,
    onSwitchDevice: () -> Unit,
    onSetGameMode: (Boolean) -> Unit,
    onSetSpatialAudio: (Boolean) -> Unit,
    onSetAdaptiveVolume: (Boolean) -> Unit,
    onSetInEarDetection: (Boolean) -> Unit
) {
    val colors = AppTheme.colors
    val features = state.features

    val toggles = buildList<Triple<String, Boolean, (Boolean) -> Unit>> {
        if (features.gameMode) add(Triple("Game mode", state.gameMode, onSetGameMode))
        if (features.spatialAudio) add(Triple("Spatial audio", state.spatialAudio, onSetSpatialAudio))
        if (features.adaptiveVolume) add(Triple("Adaptive volume", state.adaptiveVolume, onSetAdaptiveVolume))
        if (features.inEarDetection) add(Triple("In-ear detection", state.inEarDetection, onSetInEarDetection))
    }

    Scaffold(
        containerColor = colors.canvas,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.canvas,
                    titleContentColor = colors.inkPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.inkPrimary
                        )
                    }
                },
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Controls & Sound Modes
            if (features.touchControls || toggles.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        var hasPrev = false
                        if (features.touchControls) {
                            SettingsNavRow(
                                title = "Touch controls",
                                value = null,
                                onClick = onOpenTouchControls
                            )
                            hasPrev = true
                        }
                        toggles.forEach { (label, checked, onChange) ->
                            if (hasPrev) SettingsDivider()
                            SettingsToggleRow(
                                title = label,
                                checked = checked,
                                onCheckedChange = onChange
                            )
                            hasPrev = true
                        }
                    }
                }
            }

            // Device Utilities
            if (features.dualDevice || features.findEarbuds || features.renameDevice) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        var hasPrev = false
                        if (features.dualDevice) {
                            SettingsNavRow(
                                title = "Dual-device",
                                value = if (state.dualDeviceEnabled) "On" else "Off",
                                accentValue = state.dualDeviceEnabled,
                                onClick = onOpenDualDevice
                            )
                            hasPrev = true
                        }
                        if (features.findEarbuds) {
                            if (hasPrev) SettingsDivider()
                            SettingsNavRow(
                                title = "Find earbuds",
                                value = if (isFinderRinging) "Ringing" else null,
                                accentValue = isFinderRinging,
                                onClick = onOpenFindEarbuds
                            )
                            hasPrev = true
                        }
                        if (features.renameDevice) {
                            if (hasPrev) SettingsDivider()
                            SettingsNavRow(
                                title = "Rename",
                                value = null,
                                onClick = onOpenRename
                            )
                        }
                    }
                }
            }

            // Connection actions
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsNavRow(title = "Refresh", value = null, showChevron = false, onClick = onRefresh)
                    SettingsDivider()
                    SettingsNavRow(title = "Switch device", value = null, showChevron = false, onClick = onSwitchDevice)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    value: String?,
    accentValue: Boolean = false,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.inkPrimary,
            modifier = Modifier.weight(1f)
        )
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = if (accentValue) colors.accent else colors.inkSecondary
            )
        }
        if (showChevron) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.inkMuted
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.inkPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.inkSecondary,
                uncheckedTrackColor = colors.surfaceSubtle,
                uncheckedBorderColor = colors.divider
            )
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = AppTheme.colors.divider,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

// ── Dual-Device Screen (Connected Devices & Multipoint) ──────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DualDeviceScreen(
    state: DeviceState,
    onBack: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onRefreshList: () -> Unit,
    onConnect: (String) -> Unit,
    onDisconnect: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    val colors = AppTheme.colors
    val hasHostList = state.features.dualDeviceList || state.dualDevices.isNotEmpty()

    Scaffold(
        containerColor = colors.canvas,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.canvas,
                    titleContentColor = colors.inkPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.inkPrimary
                        )
                    }
                },
                title = {
                    Text(
                        text = "Dual-device",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary
                    )
                },
                actions = {
                    IconButton(onClick = onRefreshList, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            tint = colors.inkPrimary
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Master toggle
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                SettingsToggleRow(
                    title = "Dual-device",
                    checked = state.dualDeviceEnabled,
                    onCheckedChange = onToggle
                )
            }

            Text(
                text = "Connect up to 2 devices at once. Turn this on with both earbuds out of the case, then pair your laptop or second phone in its Bluetooth settings.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // Connected devices section
            Text(
                text = "Connected devices",
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkSecondary,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (state.dualDevices.isNotEmpty()) {
                        state.dualDevices.forEachIndexed { idx, dev ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (dev.isThisPhone) Icons.Rounded.Smartphone else Icons.Rounded.Laptop,
                                    contentDescription = null,
                                    tint = if (dev.connected) colors.accent else colors.inkSecondary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (dev.isThisPhone) "${dev.name} (This phone)" else dev.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (dev.connected) "Connected" else "Paired",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (dev.connected) colors.accent else colors.inkMuted
                                    )
                                }
                                if (!dev.isThisPhone) {
                                    TextButton(
                                        onClick = {
                                            if (dev.connected) onDisconnect(dev.mac) else onConnect(dev.mac)
                                        }
                                    ) {
                                        Text(
                                            text = if (dev.connected) "Disconnect" else "Connect",
                                            color = colors.accent
                                        )
                                    }
                                    IconButton(onClick = { onRemove(dev.mac) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Forget",
                                            tint = colors.danger
                                        )
                                    }
                                }
                            }
                            if (idx < state.dualDevices.lastIndex) {
                                SettingsDivider()
                            }
                        }
                    } else {
                        // Show this phone's live link + honest status for the second slot
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Smartphone,
                                contentDescription = null,
                                tint = colors.accent
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "This phone",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.inkPrimary
                                )
                                Text(
                                    text = if (state.isAudioConnected) "Connected" else "Settings linked",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.accent
                                )
                            }
                        }

                        if (!hasHostList) {
                            SettingsDivider()
                            Text(
                                text = "This model supports 2 devices at once, but its firmware does not report the second device's name to the phone. Manage the second device from its own Bluetooth settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        } else {
                            SettingsDivider()
                            Text(
                                text = "No second device reported yet. Pair another device or tap Refresh.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ── Find Earbuds Bottom Sheet ────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FindEarbudsBottomSheet(
    isAudioConnected: Boolean,
    isRinging: Boolean,
    activeChannel: FinderChannel,
    onConnectAudio: () -> Unit,
    onStartChime: (FinderChannel) -> Unit,
    onStopChime: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AppTheme.colors
    var selectedChannel by remember { mutableStateOf(activeChannel) }

    val pulseTransition = rememberInfiniteTransition(label = "ring_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.divider) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Find earbuds",
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary
            )

            Text(
                text = "Take earbuds out of your ears before ringing. Media volume resets when you stop.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center
            )

            if (!isAudioConnected) {
                Button(
                    onClick = onConnectAudio,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("Connect audio")
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceSubtle)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(FinderChannel.LEFT, FinderChannel.BOTH, FinderChannel.RIGHT).forEach { ch ->
                        val active = selectedChannel == ch
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) colors.surface else Color.Transparent)
                                .clickable {
                                    selectedChannel = ch
                                    if (isRinging) onStartChime(ch)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ch.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) colors.inkPrimary else colors.inkSecondary
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(vertical = 6.dp)
                        .size(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRinging) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(colors.dangerSoft)
                        )
                    }
                    Surface(
                        onClick = {
                            if (isRinging) onStopChime() else onStartChime(selectedChannel)
                        },
                        shape = CircleShape,
                        color = if (isRinging) colors.danger else colors.accent,
                        modifier = Modifier.size(76.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isRinging) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isRinging) "Stop" else "Ring",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                Text(
                    text = if (isRinging) "Tap to stop" else "Tap to ring",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isRinging) colors.danger else colors.inkSecondary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
