package com.opensound.oraimo.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.opensound.oraimo.protocol.BondedBtDevice
import com.opensound.oraimo.protocol.ConnectionPhase
import com.opensound.oraimo.protocol.DeviceState
import com.opensound.oraimo.protocol.DeviceVisualType
import com.opensound.oraimo.ui.components.DeviceProductArtwork
import com.opensound.oraimo.ui.components.LiveAudioWaveBars
import com.opensound.oraimo.ui.components.OpenSoundBrandMark
import com.opensound.oraimo.ui.theme.AppTheme

@Composable
fun DevicePickerScreen(
    bondedDevices: List<BondedBtDevice>,
    bluetoothEnabled: Boolean,
    deviceState: DeviceState,
    hasPermissions: Boolean,
    onRequestPermissions: () -> Unit,
    onRefresh: () -> Unit,
    onSelectDevice: (BondedBtDevice) -> Unit,
    onRetry: () -> Unit,
    onCancelConnect: () -> Unit,
    onOpenBluetoothSettings: () -> Unit
) {
    val colors = AppTheme.colors
    val haptics = LocalHapticFeedback.current
    val compatible = remember(bondedDevices) {
        bondedDevices.filter { it.profile != null || it.isJieliSpp }
    }
    val others = remember(bondedDevices) {
        bondedDevices.filter { it.profile == null && !it.isJieliSpp }
    }
    var showOthers by remember { mutableStateOf(false) }

    if (deviceState.phase == ConnectionPhase.CONNECTING) {
        ConnectingView(
            deviceName = deviceState.connectedDeviceName.ifBlank { deviceState.profile.modelName },
            visualType = deviceState.profile.visualType,
            onCancel = onCancelConnect
        )
        return
    }

    Scaffold(
        containerColor = colors.canvas,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OpenSoundBrandMark(modifier = Modifier.size(30.dp))
                    Text(
                        text = "OpenSound",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.inkPrimary
                    )
                }
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRefresh()
                    },
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasPermissions) {
                item {
                    SimplePromptBlock(
                        icon = Icons.Rounded.SettingsBluetooth,
                        title = "Bluetooth permission required",
                        actionLabel = "Allow",
                        onAction = onRequestPermissions
                    )
                }
            } else if (!bluetoothEnabled) {
                item {
                    SimplePromptBlock(
                        icon = Icons.Rounded.BluetoothDisabled,
                        title = "Bluetooth is off",
                        actionLabel = "Open Bluetooth",
                        onAction = onOpenBluetoothSettings
                    )
                }
            }

            if (deviceState.phase == ConnectionPhase.ERROR) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = deviceState.statusMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onRetry,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accent,
                                        contentColor = colors.onAccent
                                    )
                                ) {
                                    Text("Retry")
                                }
                                OutlinedButton(
                                    onClick = onOpenBluetoothSettings,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Text("Bluetooth", color = colors.inkPrimary)
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                TextButton(onClick = onCancelConnect) {
                                    Text("Dismiss", color = colors.inkMuted)
                                }
                            }
                        }
                    }
                }
            }

            if (hasPermissions && bluetoothEnabled) {
                if (compatible.isEmpty()) {
                    item {
                        SimplePromptBlock(
                            icon = Icons.Rounded.Headphones,
                            title = "No paired earbuds found",
                            actionLabel = "Open Bluetooth",
                            onAction = onOpenBluetoothSettings
                        )
                    }
                } else {
                    items(compatible, key = { it.address }) { dev ->
                        DeviceCardRow(
                            device = dev,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectDevice(dev)
                            }
                        )
                    }
                }

                if (others.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showOthers = !showOthers }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Other devices (${others.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkSecondary
                            )
                            Icon(
                                imageVector = if (showOthers) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.inkSecondary
                            )
                        }
                    }

                    if (showOthers) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    others.forEachIndexed { idx, dev ->
                                        OtherDeviceRow(
                                            device = dev,
                                            onClick = { onSelectDevice(dev) }
                                        )
                                        if (idx < others.lastIndex) {
                                            HorizontalDivider(
                                                color = colors.divider,
                                                modifier = Modifier.padding(start = 58.dp, end = 16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(onClick = onOpenBluetoothSettings) {
                            Icon(
                                imageVector = Icons.Rounded.SettingsBluetooth,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                                tint = colors.inkSecondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Bluetooth settings",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceCardRow(
    device: BondedBtDevice,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = tween(140),
        label = "device_row_scale"
    )
    val visualType = device.profile?.visualType ?: DeviceVisualType.SPACEBUDS

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(22.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(
            width = if (device.isAudioConnected) 1.5.dp else 1.dp,
            color = if (device.isAudioConnected) colors.accent.copy(alpha = 0.55f) else colors.border
        ),
        shadowElevation = if (!colors.isDark && device.isAudioConnected) 3.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DeviceProductArtwork(
                visualType = visualType,
                contentDescription = device.name,
                modifier = Modifier.size(if (device.isAudioConnected) 68.dp else 62.dp),
                cornerRadius = 16.dp
            )
            Spacer(modifier = Modifier.width(15.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (device.isAudioConnected) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.accentSoft)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        LiveAudioWaveBars(color = colors.accent)
                        Text(
                            text = "Connected",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (device.isAudioConnected) colors.accentSoft else colors.surfaceSubtle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (device.isAudioConnected) colors.accent else colors.inkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun OtherDeviceRow(
    device: BondedBtDevice,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceSubtle),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Headphones,
                contentDescription = null,
                tint = colors.inkSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = device.name,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.inkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.inkMuted
        )
    }
}

@Composable
private fun ConnectingView(
    deviceName: String,
    visualType: DeviceVisualType,
    onCancel: () -> Unit
) {
    val colors = AppTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(230.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(colors.accentGlow, Color.Transparent)
                            )
                        )
                )
                DeviceProductArtwork(
                    visualType = visualType,
                    contentDescription = deviceName,
                    modifier = Modifier.size(204.dp),
                    cornerRadius = 28.dp,
                    elevatedInLight = true
                )
            }
            CircularProgressIndicator(
                modifier = Modifier.size(26.dp),
                strokeWidth = 2.5.dp,
                color = colors.accent,
                trackColor = colors.surfaceSubtle
            )
            Text(
                text = deviceName,
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, colors.border)
            ) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    }
}

@Composable
private fun SimplePromptBlock(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                ),
                modifier = Modifier.height(44.dp)
            ) {
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
