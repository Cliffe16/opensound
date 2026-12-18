package com.opensound.oraimo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opensound.oraimo.bluetooth.FinderChannel
import com.opensound.oraimo.protocol.*
import com.opensound.oraimo.ui.components.BatteryLevelBar
import com.opensound.oraimo.ui.components.ChargingCaseIcon
import com.opensound.oraimo.ui.components.DeviceProductArtwork
import com.opensound.oraimo.ui.components.EarbudSideIcon
import com.opensound.oraimo.ui.components.MiniEqSparkline
import com.opensound.oraimo.ui.theme.*

private enum class DashboardSubPage {
    HOME,
    EQUALIZER,
    TOUCH_CONTROLS
}

private data class QuickToggleItem(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val checked: Boolean,
    val onToggle: (Boolean) -> Unit
)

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
    var subPage by remember { mutableStateOf(DashboardSubPage.HOME) }
    var showDualDeviceSheet by remember { mutableStateOf(false) }
    var showFindSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    val haptics = LocalHapticFeedback.current

    BackHandler(enabled = subPage != DashboardSubPage.HOME) {
        subPage = DashboardSubPage.HOME
    }

    AnimatedContent(
        targetState = subPage,
        transitionSpec = {
            if (targetState != DashboardSubPage.HOME) {
                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(200)))
                    .togetherWith(slideOutHorizontally(tween(220)) { -it / 6 } + fadeOut(tween(160)))
            } else {
                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 5 } + fadeIn(tween(200)))
                    .togetherWith(slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(160)))
            }
        },
        label = "dashboard_nav"
    ) { page ->
        when (page) {
            DashboardSubPage.EQUALIZER -> {
                EqualizerScreen(
                    state = state,
                    customPresets = customPresets,
                    onBack = { subPage = DashboardSubPage.HOME },
                    onApplyPreset = onApplyEqPreset,
                    onApplyCustomBands = onApplyCustomEqBands,
                    onSaveCustomPreset = onSaveCustomPreset,
                    onDeleteCustomPreset = onDeleteCustomPreset
                )
            }
            DashboardSubPage.TOUCH_CONTROLS -> {
                TouchControlsScreen(
                    state = state,
                    onBack = { subPage = DashboardSubPage.HOME },
                    onUpdateGesture = onUpdateGesture,
                    onApplyQuickPreset = onApplyQuickPreset
                )
            }
            DashboardSubPage.HOME -> {
                DashboardHomeContent(
                    state = state,
                    isFinderRinging = isFinderRinging,
                    showOverflowMenu = showOverflowMenu,
                    onShowOverflowMenu = { showOverflowMenu = it },
                    onShowRenameDialog = { showRenameDialog = true },
                    onDisconnect = onDisconnect,
                    onRefresh = onRefresh,
                    onConnectAudio = onConnectAudio,
                    onSetNoiseMode = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetNoiseMode(it)
                    },
                    onOpenEqualizer = { subPage = DashboardSubPage.EQUALIZER },
                    onOpenTouchControls = { subPage = DashboardSubPage.TOUCH_CONTROLS },
                    onOpenDualDevice = {
                        if (state.features.dualDeviceList) onRefreshDualDevices()
                        showDualDeviceSheet = true
                    },
                    onOpenFindEarbuds = { showFindSheet = true },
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
        }
    }

    if (showDualDeviceSheet) {
        DualDeviceBottomSheet(
            state = state,
            onDismiss = { showDualDeviceSheet = false },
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
        val displayTitle = state.advDeviceName.ifBlank { state.connectedDeviceName }.ifBlank { state.profile.modelName }
        var newName by remember { mutableStateOf(displayTitle) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Rename device", color = InkPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(28) },
                    label = { Text("Device name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OraimoLime,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) onSetDeviceName(newName)
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OraimoLime, contentColor = OnLimeInk)
                ) {
                    Text("Save", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun DashboardHomeContent(
    state: DeviceState,
    isFinderRinging: Boolean,
    showOverflowMenu: Boolean,
    onShowOverflowMenu: (Boolean) -> Unit,
    onShowRenameDialog: () -> Unit,
    onDisconnect: () -> Unit,
    onRefresh: () -> Unit,
    onConnectAudio: () -> Unit,
    onSetNoiseMode: (NoiseControlMode) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenTouchControls: () -> Unit,
    onOpenDualDevice: () -> Unit,
    onOpenFindEarbuds: () -> Unit,
    onSetGameMode: (Boolean) -> Unit,
    onSetSpatialAudio: (Boolean) -> Unit,
    onSetAdaptiveVolume: (Boolean) -> Unit,
    onSetInEarDetection: (Boolean) -> Unit
) {
    val features = state.features
    val displayTitle = state.advDeviceName.ifBlank { state.connectedDeviceName }.ifBlank { state.profile.modelName }
    val builtIns = remember(state.profile) { OraimoDeviceCatalog.builtInEqPresets(state.profile) }
    val activeEqLabel = remember(state.eqState.modeIndex, builtIns) {
        builtIns.firstOrNull { it.modeIndex == state.eqState.modeIndex }?.name ?: "Custom"
    }
    val activeEqBands = remember(state.eqState.bands, state.profile.activeEqBandCount) {
        state.eqState.bands.take(state.profile.activeEqBandCount)
    }
    val touchSummary = remember(state.keyGestures) {
        val dbl = state.keyGestures.firstOrNull {
            it.action == TapAction.DOUBLE_TAP && it.function != KeyFunction.NONE
        }
        if (dbl != null) "Double tap: ${dbl.function.label}" else "Customize left and right taps"
    }

    val quickToggles = buildList {
        if (features.gameMode) {
            add(QuickToggleItem(Icons.Rounded.SportsEsports, "Game mode", "Low latency", state.gameMode, onSetGameMode))
        }
        if (features.spatialAudio) {
            add(QuickToggleItem(Icons.Rounded.SurroundSound, "Spatial audio", "Wide soundstage", state.spatialAudio, onSetSpatialAudio))
        }
        if (features.adaptiveVolume) {
            add(QuickToggleItem(Icons.Rounded.Tune, "Adaptive volume", "Auto loudness", state.adaptiveVolume, onSetAdaptiveVolume))
        }
        if (features.inEarDetection) {
            add(QuickToggleItem(Icons.Rounded.Hearing, "In-ear detect", "Auto pause", state.inEarDetection, onSetInEarDetection))
        }
    }

    Scaffold(
        containerColor = CanvasDark,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDisconnect, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "All devices",
                        tint = InkPrimary
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (features.renameDevice) {
                            IconButton(
                                onClick = onShowRenameDialog,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Rename device",
                                    tint = InkSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (state.isAudioConnected) "Connected" else "Controls ready",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.isAudioConnected) OraimoLime else StatusAmber
                    )
                }
                Box {
                    IconButton(
                        onClick = { onShowOverflowMenu(true) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = InkPrimary
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { onShowOverflowMenu(false) },
                        containerColor = SurfaceElevated
                    ) {
                        DropdownMenuItem(
                            text = { Text("Refresh status", color = InkPrimary) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = InkSecondary)
                            },
                            onClick = {
                                onShowOverflowMenu(false)
                                onRefresh()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Switch device", color = InkPrimary) },
                            leadingIcon = {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = InkSecondary)
                            },
                            onClick = {
                                onShowOverflowMenu(false)
                                onDisconnect()
                            }
                        )
                    }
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            AnimatedVisibility(visible = !state.isAudioConnected) {
                AudioRoutingBanner(onConnectAudio = onConnectAudio)
            }

            HeroShowcaseSection(state = state)

            if (features.anc) {
                NoiseControlSection(
                    currentMode = state.noiseMode,
                    onSelectMode = onSetNoiseMode
                )
            }

            // Primary Sound & Controls card with live EQ sparkline
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sound & controls",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkSecondary,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        NavigationFeatureRow(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Equalizer",
                            subtitle = activeEqLabel,
                            accentSubtitle = true,
                            trailingContent = {
                                MiniEqSparkline(bands = activeEqBands)
                            },
                            onClick = onOpenEqualizer
                        )
                        if (features.touchControls) {
                            RowDivider()
                            NavigationFeatureRow(
                                icon = Icons.Rounded.TouchApp,
                                title = "Touch controls",
                                subtitle = touchSummary,
                                onClick = onOpenTouchControls
                            )
                        }
                    }
                }
            }

            // Tactile Quick Modes grid (only shown for physically supported toggles)
            if (quickToggles.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Listening modes",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkSecondary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    if (quickToggles.size == 1) {
                        val item = quickToggles.first()
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ToggleFeatureRow(
                                icon = item.icon,
                                title = item.title,
                                subtitle = "Lower audio delay for games and video",
                                checked = item.checked,
                                onCheckedChange = item.onToggle
                            )
                        }
                    } else {
                        quickToggles.chunked(2).forEach { rowItems ->
                            if (rowItems.size == 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        QuickModeTile(
                                            item = item,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            } else {
                                val item = rowItems.first()
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (item.checked) OraimoLimeSoft else SurfaceCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (item.checked) OraimoLime.copy(alpha = 0.55f) else HairlineBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ToggleFeatureRow(
                                        icon = item.icon,
                                        title = item.title,
                                        subtitle = item.subtitle,
                                        checked = item.checked,
                                        onCheckedChange = item.onToggle
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Device Utilities (Dual-Device & Find My Earbuds — strictly model-gated)
            if (features.dualDevice || features.findEarbuds) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Device",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkSecondary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (features.dualDevice) {
                                NavigationFeatureRow(
                                    icon = Icons.Rounded.Devices,
                                    title = "Dual-device connection",
                                    subtitle = if (state.dualDeviceEnabled) "On for phone and laptop" else "Off",
                                    accentSubtitle = state.dualDeviceEnabled,
                                    onClick = onOpenDualDevice
                                )
                            }
                            if (features.dualDevice && features.findEarbuds) {
                                RowDivider()
                            }
                            if (features.findEarbuds) {
                                NavigationFeatureRow(
                                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                    title = "Find my earbuds",
                                    subtitle = if (isFinderRinging) "Playing chime…" else "Play a loud chime to locate them",
                                    accentSubtitle = isFinderRinging,
                                    onClick = onOpenFindEarbuds
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuickModeTile(
    item: QuickToggleItem,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(130),
        label = "tile_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (item.checked) OraimoLimeSoft else SurfaceCard,
        animationSpec = tween(180),
        label = "tile_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (item.checked) OraimoLime.copy(alpha = 0.55f) else HairlineBorder,
        animationSpec = tween(180),
        label = "tile_border"
    )

    Surface(
        modifier = modifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(20.dp))
            .clickable(interactionSource = interactionSource, indication = null) {
                item.onToggle(!item.checked)
            },
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (item.checked) OraimoLime else SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = if (item.checked) OnLimeInk else InkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = if (item.checked) "On" else "Off",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (item.checked) OraimoLime else InkMuted
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ── Hero Showcase & Battery Row ──────────────────────────────────

@Composable
private fun HeroShowcaseSection(state: DeviceState) {
    val targetGlow = when {
        !state.isAudioConnected -> StatusAmber.copy(alpha = 0.14f)
        state.spatialAudio || state.noiseMode == NoiseControlMode.ANC -> StatusInfo.copy(alpha = 0.15f)
        else -> OraimoLime.copy(alpha = 0.13f)
    }
    val glowColor by animateColorAsState(
        targetValue = targetGlow,
        animationSpec = tween(420),
        label = "hero_glow"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(230.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(glowColor, Color.Transparent)
                        )
                    )
            )
            DeviceProductArtwork(
                visualType = state.profile.visualType,
                contentDescription = state.profile.modelName,
                modifier = Modifier.size(214.dp),
                cornerRadius = 28.dp,
                blendColor = CanvasDark
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        val battery = state.battery
        if (state.profile.isSingleUnit) {
            if (battery.hasSingle) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = OraimoLime
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Battery", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            Spacer(modifier = Modifier.height(6.dp))
                            BatteryLevelBar(
                                percent = battery.singlePercent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                            )
                        }
                        Text(
                            text = "${battery.singlePercent}%",
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            color = InkPrimary
                        )
                    }
                }
            }
        } else {
            val anyReported = battery.hasLeft || battery.hasRight || battery.hasCase
            if (!anyReported) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = OraimoLime
                        )
                        Text(
                            text = "Checking battery level…",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isOpenEar = state.profile.formFactor == DeviceFormFactor.OPEN_EAR
                    if (battery.hasLeft) {
                        BatteryUnitPill(
                            label = "Left",
                            percent = battery.leftPercent,
                            charging = battery.leftCharging,
                            icon = {
                                EarbudSideIcon(
                                    isLeft = true,
                                    tint = InkPrimary,
                                    isOpenEar = isOpenEar,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (battery.hasRight) {
                        BatteryUnitPill(
                            label = "Right",
                            percent = battery.rightPercent,
                            charging = battery.rightCharging,
                            icon = {
                                EarbudSideIcon(
                                    isLeft = false,
                                    tint = InkPrimary,
                                    isOpenEar = isOpenEar,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (battery.hasCase) {
                        BatteryUnitPill(
                            label = "Case",
                            percent = battery.casePercent,
                            charging = battery.caseCharging,
                            icon = { ChargingCaseIcon(tint = InkPrimary, modifier = Modifier.size(20.dp)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryUnitPill(
    label: String,
    percent: Int,
    charging: Boolean,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    icon()
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                if (charging) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Charging",
                        tint = OraimoLime,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = InkPrimary
            )
            BatteryLevelBar(
                percent = percent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            )
        }
    }
}

// ── Audio Routing Banner ─────────────────────────────────────────

@Composable
private fun AudioRoutingBanner(onConnectAudio: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StatusAmberSoft,
        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StatusAmber.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = StatusAmber
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Audio isn't routed yet",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
                Text(
                    text = "Connect audio so music plays through your earbuds instead of phone speakers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            Button(
                onClick = onConnectAudio,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StatusAmber,
                    contentColor = OnLimeInk
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.height(40.dp)
            ) {
                Text("Connect", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
    }
}

// ── Noise Control Section (ANC-capable models only) ──────────────

@Composable
private fun NoiseControlSection(
    currentMode: NoiseControlMode,
    onSelectMode: (NoiseControlMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Noise control",
            style = MaterialTheme.typography.titleSmall,
            color = InkSecondary,
            modifier = Modifier.padding(start = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Triple(NoiseControlMode.ANC, "ANC", Icons.Rounded.NoiseAware),
                    Triple(NoiseControlMode.OFF, "Off", Icons.Rounded.DoNotDisturbOn),
                    Triple(NoiseControlMode.TRANSPARENCY, "Aware", Icons.Rounded.Hearing)
                ).forEach { (mode, shortLabel, icon) ->
                    val selected = currentMode == mode
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(15.dp))
                            .background(if (selected) OraimoLime else Color.Transparent)
                            .clickable { onSelectMode(mode) }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = shortLabel,
                            tint = if (selected) OnLimeInk else InkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = shortLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) OnLimeInk else InkSecondary
                        )
                    }
                }
            }
        }
    }
}

// ── Reusable Clean Feature Rows ──────────────────────────────────

@Composable
private fun NavigationFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentSubtitle: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OraimoLime,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (accentSubtitle) OraimoLime else InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(10.dp))
            trailingContent()
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = InkMuted
        )
    }
}

@Composable
private fun ToggleFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (checked) OraimoLimeSoft else SurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) OraimoLime else InkSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnLimeInk,
                checkedTrackColor = OraimoLime,
                uncheckedThumbColor = InkSecondary,
                uncheckedTrackColor = SurfaceSoft,
                uncheckedBorderColor = HairlineBorder
            )
        )
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        color = HairlineBorder,
        modifier = Modifier.padding(start = 70.dp, end = 16.dp)
    )
}

// ── Dual-Device Bottom Sheet ─────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DualDeviceBottomSheet(
    state: DeviceState,
    onDismiss: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onRefreshList: () -> Unit,
    onConnect: (String) -> Unit,
    onDisconnect: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        dragHandle = { BottomSheetDefaults.DragHandle(color = HairlineBorder) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Dual-device connection",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Stay connected to your phone and laptop at the same time",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = state.dualDeviceEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnLimeInk,
                        checkedTrackColor = OraimoLime,
                        uncheckedThumbColor = InkSecondary,
                        uncheckedTrackColor = SurfaceSoft,
                        uncheckedBorderColor = HairlineBorder
                    )
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "How to connect a laptop or second device",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    StepGuideRow("1", "Turn Dual-device connection on above while both earbuds are out of the case.")
                    StepGuideRow("2", "Connect your earbuds from your laptop's Bluetooth settings (select high-quality Stereo audio, not Hands-Free).")
                    StepGuideRow("3", "Play a video on your laptop — your phone audio pauses automatically. Pause or close the video to switch back.")
                }
            }

            if (state.features.dualDeviceList) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Paired devices",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkSecondary
                    )
                    TextButton(onClick = onRefreshList) {
                        Text("Refresh", color = OraimoLime)
                    }
                }
                if (state.dualDevices.isEmpty()) {
                    Text(
                        text = "No second device paired yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                } else {
                    state.dualDevices.forEach { dev ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (dev.connected) OraimoLime.copy(alpha = 0.45f) else HairlineBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (dev.isThisPhone) Icons.Rounded.Smartphone else Icons.Rounded.Laptop,
                                    contentDescription = null,
                                    tint = if (dev.connected) OraimoLime else InkSecondary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (dev.isThisPhone) "${dev.name} (This phone)" else dev.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (dev.connected) "Connected" else "Paired",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (dev.connected) OraimoLime else InkMuted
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
                                            color = OraimoLime
                                        )
                                    }
                                    IconButton(onClick = { onRemove(dev.mac) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Forget device",
                                            tint = StatusDanger
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun StepGuideRow(number: String, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(OraimoLimeSoft),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = OraimoLime
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
            modifier = Modifier.weight(1f)
        )
    }
}

// ── Find My Earbuds Bottom Sheet ─────────────────────────────────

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
    var selectedChannel by remember { mutableStateOf(activeChannel) }

    val pulseTransition = rememberInfiniteTransition(label = "ring_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        dragHandle = { BottomSheetDefaults.DragHandle(color = HairlineBorder) }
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
                text = "Find my earbuds",
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = StatusAmberSoft,
                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = StatusAmber,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Remove earbuds from your ears before ringing. Your volume resets automatically when you stop.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPrimary
                    )
                }
            }

            if (!isAudioConnected) {
                Text(
                    text = "Connect audio to your earbuds first so they can play the locating chime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onConnectAudio,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OraimoLime, contentColor = OnLimeInk),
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
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceElevated)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(FinderChannel.LEFT, FinderChannel.BOTH, FinderChannel.RIGHT).forEach { ch ->
                        val active = selectedChannel == ch
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) OraimoLime else Color.Transparent)
                                .clickable {
                                    selectedChannel = ch
                                    if (isRinging) onStartChime(ch)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ch.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) OnLimeInk else InkSecondary
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .size(112.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRinging) {
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(StatusDanger.copy(alpha = 0.22f))
                        )
                    }
                    Surface(
                        onClick = {
                            if (isRinging) onStopChime() else onStartChime(selectedChannel)
                        },
                        shape = CircleShape,
                        color = if (isRinging) StatusDanger else OraimoLime,
                        modifier = Modifier.size(84.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isRinging) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isRinging) "Stop chime" else "Play chime",
                                tint = if (isRinging) Color.White else OnLimeInk,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }

                Text(
                    text = if (isRinging) {
                        "Ringing ${selectedChannel.label.lowercase()} — tap Stop when found"
                    } else {
                        "Tap to play a chime"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isRinging) StatusDanger else InkSecondary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
