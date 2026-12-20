package com.opensound.oraimo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.opensound.oraimo.bluetooth.FinderChannel
import com.opensound.oraimo.protocol.*
import com.opensound.oraimo.ui.components.BatteryRingGauge
import com.opensound.oraimo.ui.components.ChargingCaseIcon
import com.opensound.oraimo.ui.components.DeviceProductArtwork
import com.opensound.oraimo.ui.components.EarbudSideIcon
import com.opensound.oraimo.ui.components.SleekToggleSwitch
import com.opensound.oraimo.ui.components.SmoothEqCurve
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
    var dualDeviceParent by remember { mutableStateOf(DashboardRoute.HOME) }
    var showFindSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    val haptics = LocalHapticFeedback.current

    BackHandler(enabled = route != DashboardRoute.HOME) {
        route = when (route) {
            DashboardRoute.TOUCH_CONTROLS -> DashboardRoute.SETTINGS
            DashboardRoute.DUAL_DEVICE -> dualDeviceParent
            else -> DashboardRoute.HOME
        }
    }

    AnimatedContent(
        targetState = route,
        transitionSpec = {
            val forward = targetState.ordinal > initialState.ordinal
            if (forward) {
                (slideInHorizontally(tween(180, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(150)))
                    .togetherWith(slideOutHorizontally(tween(160)) { -it / 8 } + fadeOut(tween(110)))
            } else {
                (slideInHorizontally(tween(180, easing = FastOutSlowInEasing)) { -it / 8 } + fadeIn(tween(150)))
                    .togetherWith(slideOutHorizontally(tween(160)) { it / 6 } + fadeOut(tween(110)))
            }
        },
        label = "dashboard_route"
    ) { activeRoute ->
        when (activeRoute) {
            DashboardRoute.HOME -> {
                MinimalDeviceHome(
                    state = state,
                    customPresets = customPresets,
                    onBack = onDisconnect,
                    onOpenSettings = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        route = DashboardRoute.SETTINGS
                    },
                    onOpenEqualizer = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        route = DashboardRoute.EQUALIZER
                    },
                    onOpenDualDevice = {
                        dualDeviceParent = DashboardRoute.HOME
                        onRefreshDualDevices()
                        route = DashboardRoute.DUAL_DEVICE
                    },
                    onConnectAudio = onConnectAudio,
                    onSetNoiseMode = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetNoiseMode(it)
                    },
                    onApplyEqPreset = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onApplyEqPreset(it)
                    },
                    onSetDualDevice = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetDualDevice(it)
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
                        dualDeviceParent = DashboardRoute.SETTINGS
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
                    onBack = { route = dualDeviceParent },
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
            containerColor = colors.deck,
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
                    Text("Save", fontWeight = FontWeight.SemiBold)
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

// ── Unboxed Minimal Device Home ──────────────────────────────────

@Composable
private fun MinimalDeviceHome(
    state: DeviceState,
    customPresets: List<EqPreset>,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenDualDevice: () -> Unit,
    onConnectAudio: () -> Unit,
    onSetNoiseMode: (NoiseControlMode) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onSetDualDevice: (Boolean) -> Unit
) {
    val colors = AppTheme.colors
    val features = state.features
    val displayTitle = state.advDeviceName.ifBlank { state.connectedDeviceName }.ifBlank { state.profile.modelName }
    val builtIns = remember(state.profile) { OraimoDeviceCatalog.builtInEqPresets(state.profile) }
    val allPresets = remember(builtIns, customPresets) { builtIns + customPresets }
    val activeEqLabel = remember(state.eqState.modeIndex, builtIns) {
        builtIns.firstOrNull { it.modeIndex == state.eqState.modeIndex }?.name ?: "Custom"
    }
    val activeEqBands = remember(state.eqState.bands, state.profile.activeEqBandCount) {
        state.eqState.bands.take(state.profile.activeEqBandCount)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        // Floating borderless top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Devices",
                    tint = colors.inkPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (state.isAudioConnected) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                        Text(
                            text = "Connected",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkSecondary
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.warningSoft)
                            .clickable(onClick = onConnectAudio)
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Connect audio",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.warning
                        )
                    }
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = colors.inkPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Open hardware hero + circular battery rings
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            DeviceProductArtwork(
                visualType = state.profile.visualType,
                contentDescription = displayTitle,
                modifier = Modifier.size(224.dp),
                cornerRadius = 28.dp,
                blendToCanvas = true
            )

            Spacer(modifier = Modifier.height(20.dp))

            BatteryRingsRow(state = state)
        }

        // Docked Acoustic Control Deck
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = colors.deck
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (features.anc) {
                    SlidingNoiseControlBar(
                        currentMode = state.noiseMode,
                        onSelectMode = onSetNoiseMode
                    )
                }

                // Inline live EQ with 1-tap presets + direct Tune button
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Equalizer",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary
                            )
                            Text(
                                text = activeEqLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.pill)
                                .clickable(onClick = onOpenEqualizer)
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = colors.inkPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Tune",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.inkPrimary
                            )
                        }
                    }

                    SmoothEqCurve(
                        bands = activeEqBands,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenEqualizer)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(allPresets, key = { it.id }) { preset ->
                            val selected = state.eqState.modeIndex == preset.modeIndex && !preset.isCustom
                            val chipBg by animateColorAsState(
                                targetValue = if (selected) colors.accent else colors.pill,
                                animationSpec = tween(150),
                                label = "eq_chip_bg"
                            )
                            val chipFg by animateColorAsState(
                                targetValue = if (selected) colors.onAccent else colors.inkSecondary,
                                animationSpec = tween(150),
                                label = "eq_chip_fg"
                            )
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(chipBg)
                                    .clickable { onApplyEqPreset(preset) }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = chipFg
                                )
                            }
                        }
                    }
                }

                // Direct 1-tap Dual-device row on multipoint models
                if (features.dualDevice) {
                    HorizontalDivider(thickness = 0.5.dp, color = colors.hairline)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenDualDevice)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Devices,
                                contentDescription = null,
                                tint = if (state.dualDeviceEnabled) colors.accent else colors.inkSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dual-device",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.inkPrimary
                                )
                                Text(
                                    text = if (state.dualDeviceEnabled) "Connected devices" else "Connect 2 devices at once",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Open dual-device",
                                tint = colors.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        SleekToggleSwitch(
                            checked = state.dualDeviceEnabled,
                            onCheckedChange = onSetDualDevice
                        )
                    }
                }
            }
        }
    }
}

// ── Circular Battery Ring Gauges ─────────────────────────────────

@Composable
private fun BatteryRingsRow(state: DeviceState) {
    val colors = AppTheme.colors
    val battery = state.battery

    if (state.profile.isSingleUnit) {
        if (!battery.hasSingle) return
        val icon = when (state.profile.formFactor) {
            DeviceFormFactor.SPEAKER -> Icons.Rounded.Speaker
            else -> Icons.Rounded.Headphones
        }
        BatteryRingGauge(
            label = "Battery",
            percent = battery.singlePercent,
            charging = false,
            icon = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.inkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        )
        return
    }

    val isOpenEar = state.profile.formFactor == DeviceFormFactor.OPEN_EAR
    val units = buildList {
        if (battery.hasLeft) add(Triple("Left", battery.leftPercent, battery.leftCharging))
        if (battery.hasRight) add(Triple("Right", battery.rightPercent, battery.rightCharging))
        if (battery.hasCase) add(Triple("Case", battery.casePercent, battery.caseCharging))
    }

    if (units.isEmpty()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 12.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 1.8.dp,
                color = colors.accent
            )
            Text(
                text = "Reading battery",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted
            )
        }
        return
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        units.forEach { (label, pct, charging) ->
            BatteryRingGauge(
                label = label,
                percent = pct,
                charging = charging,
                icon = {
                    when (label) {
                        "Left" -> EarbudSideIcon(isLeft = true, tint = colors.inkPrimary, isOpenEar = isOpenEar, modifier = Modifier.size(20.dp))
                        "Right" -> EarbudSideIcon(isLeft = false, tint = colors.inkPrimary, isOpenEar = isOpenEar, modifier = Modifier.size(20.dp))
                        else -> ChargingCaseIcon(tint = colors.inkPrimary, accent = colors.accent, modifier = Modifier.size(20.dp))
                    }
                }
            )
        }
    }
}

// ── Spring-Animated Sliding ANC Capsule ──────────────────────────

@Composable
private fun SlidingNoiseControlBar(
    currentMode: NoiseControlMode,
    onSelectMode: (NoiseControlMode) -> Unit
) {
    val colors = AppTheme.colors
    val modes = remember {
        listOf(
            Triple(NoiseControlMode.ANC, "ANC", Icons.Rounded.NoiseAware),
            Triple(NoiseControlMode.OFF, "Off", Icons.Rounded.DoNotDisturbOn),
            Triple(NoiseControlMode.TRANSPARENCY, "Aware", Icons.Rounded.Hearing)
        )
    }
    val selectedIndex = modes.indexOfFirst { it.first == currentMode }.coerceAtLeast(0)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(colors.pill)
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / modes.size
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "anc_thumb_offset"
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(999.dp))
                .background(colors.accent)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            modes.forEach { (mode, label, icon) ->
                val selected = currentMode == mode
                val fg by animateColorAsState(
                    targetValue = if (selected) colors.onAccent else colors.inkSecondary,
                    animationSpec = tween(160),
                    label = "anc_fg"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onSelectMode(mode) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = fg
                    )
                }
            }
        }
    }
}

// ── Clean Hairline Settings Screen ───────────────────────────────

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

    val toggles = buildList<Triple<Pair<ImageVector, String>, Boolean, (Boolean) -> Unit>> {
        if (features.gameMode) add(Triple(Icons.Rounded.SportsEsports to "Game mode", state.gameMode, onSetGameMode))
        if (features.spatialAudio) add(Triple(Icons.Rounded.SurroundSound to "Spatial audio", state.spatialAudio, onSetSpatialAudio))
        if (features.adaptiveVolume) add(Triple(Icons.Rounded.Tune to "Adaptive volume", state.adaptiveVolume, onSetAdaptiveVolume))
        if (features.inEarDetection) add(Triple(Icons.Rounded.Hearing to "In-ear detection", state.inEarDetection, onSetInEarDetection))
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
                .padding(bottom = 24.dp)
        ) {
            if (features.touchControls || toggles.isNotEmpty()) {
                SettingsSectionHeader("Controls")
                if (features.touchControls) {
                    SettingsNavRow(
                        icon = Icons.Rounded.TouchApp,
                        title = "Touch controls",
                        value = null,
                        onClick = onOpenTouchControls
                    )
                    if (toggles.isNotEmpty()) SettingsHairline()
                }
                toggles.forEachIndexed { idx, (iconTitle, checked, onChange) ->
                    SettingsToggleRow(
                        icon = iconTitle.first,
                        title = iconTitle.second,
                        checked = checked,
                        onCheckedChange = onChange
                    )
                    if (idx < toggles.lastIndex) SettingsHairline()
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            if (features.dualDevice || features.findEarbuds || features.renameDevice) {
                SettingsSectionHeader("Device")
                var hasPrev = false
                if (features.dualDevice) {
                    SettingsNavRow(
                        icon = Icons.Rounded.Devices,
                        title = "Dual-device",
                        value = if (state.dualDeviceEnabled) "On" else "Off",
                        accentValue = state.dualDeviceEnabled,
                        activeIcon = state.dualDeviceEnabled,
                        onClick = onOpenDualDevice
                    )
                    hasPrev = true
                }
                if (features.findEarbuds) {
                    if (hasPrev) SettingsHairline()
                    SettingsNavRow(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        title = "Find earbuds",
                        value = if (isFinderRinging) "Ringing" else null,
                        accentValue = isFinderRinging,
                        activeIcon = isFinderRinging,
                        onClick = onOpenFindEarbuds
                    )
                    hasPrev = true
                }
                if (features.renameDevice) {
                    if (hasPrev) SettingsHairline()
                    SettingsNavRow(
                        icon = Icons.Rounded.Edit,
                        title = "Rename",
                        value = null,
                        onClick = onOpenRename
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            SettingsSectionHeader("Connection")
            SettingsNavRow(
                icon = Icons.Rounded.Refresh,
                title = "Refresh status",
                value = null,
                showChevron = false,
                onClick = onRefresh
            )
            SettingsHairline()
            SettingsNavRow(
                icon = Icons.Rounded.SwapHoriz,
                title = "Switch device",
                value = null,
                showChevron = false,
                onClick = onSwitchDevice
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = AppTheme.colors.inkMuted,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    value: String?,
    accentValue: Boolean = false,
    activeIcon: Boolean = false,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    val tint by animateColorAsState(
        targetValue = if (activeIcon) colors.accent else colors.inkSecondary,
        animationSpec = tween(150),
        label = "nav_icon_tint"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.inkPrimary,
            modifier = Modifier.weight(1f)
        )
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (accentValue) FontWeight.SemiBold else FontWeight.Normal,
                color = if (accentValue) colors.accent else colors.inkSecondary
            )
        }
        if (showChevron) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.inkMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = AppTheme.colors
    val tint by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.inkSecondary,
        animationSpec = tween(150),
        label = "toggle_icon_tint"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.inkPrimary,
            modifier = Modifier.weight(1f)
        )
        SleekToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsHairline() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = AppTheme.colors.hairline,
        modifier = Modifier.padding(start = 61.dp, end = 24.dp)
    )
}

// ── Dual-Device Screen ───────────────────────────────────────────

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
                            tint = colors.inkSecondary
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
                .padding(bottom = 24.dp)
        ) {
            SettingsToggleRow(
                icon = Icons.Rounded.Devices,
                title = "Dual-device",
                checked = state.dualDeviceEnabled,
                onCheckedChange = onToggle
            )

            Text(
                text = "Connect up to 2 devices at once. OpenSound keeps this on automatically whenever your earbuds reconnect.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(thickness = 0.5.dp, color = colors.hairline)
            Spacer(modifier = Modifier.height(8.dp))

            SettingsSectionHeader("Connected devices")

            if (state.dualDevices.isNotEmpty()) {
                state.dualDevices.forEachIndexed { idx, dev ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (dev.isThisPhone) Icons.Rounded.Smartphone else Icons.Rounded.Laptop,
                            contentDescription = null,
                            tint = if (dev.connected) colors.accent else colors.inkSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (dev.isThisPhone) "${dev.name} (This phone)" else dev.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (dev.connected) "Connected" else "Paired",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (dev.connected) colors.accent else colors.inkMuted
                            )
                        }
                        if (!dev.isThisPhone) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.pill)
                                    .clickable {
                                        if (dev.connected) onDisconnect(dev.mac) else onConnect(dev.mac)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (dev.connected) "Disconnect" else "Connect",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.inkPrimary
                                )
                            }
                            IconButton(onClick = { onRemove(dev.mac) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Forget",
                                    tint = colors.danger,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    if (idx < state.dualDevices.lastIndex) SettingsHairline()
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "This phone",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary
                        )
                        Text(
                            text = if (state.isAudioConnected) "Connected" else "Settings linked",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                    }
                }

                SettingsHairline()

                Text(
                    text = if (!hasHostList) {
                        "This model supports 2 devices at once, but its firmware does not share the second device's name. Connect your laptop from its own Bluetooth settings."
                    } else {
                        "No second device reported yet. Pair another device or tap Refresh."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)
                )
            }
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
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.deck,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.hairline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 6.dp),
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
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Connect audio", fontWeight = FontWeight.SemiBold)
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.pill)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(FinderChannel.LEFT, FinderChannel.BOTH, FinderChannel.RIGHT).forEach { ch ->
                        val active = selectedChannel == ch
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) colors.canvas else Color.Transparent)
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
                        .padding(vertical = 8.dp)
                        .size(104.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRinging) {
                        Box(
                            modifier = Modifier
                                .size(94.dp)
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
