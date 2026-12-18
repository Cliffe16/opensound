package com.opensound.oraimo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.opensound.oraimo.protocol.BondedBtDevice
import com.opensound.oraimo.protocol.ConnectionPhase
import com.opensound.oraimo.protocol.DeviceState
import com.opensound.oraimo.protocol.DeviceVisualType
import com.opensound.oraimo.ui.components.DeviceProductArtwork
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
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "OpenSound",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inkPrimary
                )
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        tint = colors.inkPrimary
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasPermissions) {
                item {
                    SimplePromptBlock(
                        title = "Bluetooth permission required",
                        actionLabel = "Allow",
                        onAction = onRequestPermissions
                    )
                }
            } else if (!bluetoothEnabled) {
                item {
                    SimplePromptBlock(
                        title = "Bluetooth is off",
                        actionLabel = "Open Bluetooth",
                        onAction = onOpenBluetoothSettings
                    )
                }
            }

            if (deviceState.phase == ConnectionPhase.ERROR) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = deviceState.statusMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onRetry,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.accent,
                                        contentColor = colors.onAccent
                                    )
                                ) {
                                    Text("Retry")
                                }
                                TextButton(onClick = onOpenBluetoothSettings) {
                                    Text("Bluetooth", color = colors.inkSecondary)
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
                            title = "No paired earbuds found",
                            actionLabel = "Pair in Bluetooth",
                            onAction = onOpenBluetoothSettings
                        )
                    }
                } else {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                compatible.forEachIndexed { idx, dev ->
                                    DeviceListRow(
                                        device = dev,
                                        onClick = { onSelectDevice(dev) }
                                    )
                                    if (idx < compatible.lastIndex) {
                                        HorizontalDivider(
                                            color = colors.divider,
                                            modifier = Modifier.padding(start = 86.dp, end = 16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (others.isNotEmpty()) {
                    item {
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
                                shape = RoundedCornerShape(18.dp),
                                color = colors.surface,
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
                            .padding(top = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(onClick = onOpenBluetoothSettings) {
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
private fun DeviceListRow(
    device: BondedBtDevice,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    val visualType = device.profile?.visualType ?: DeviceVisualType.SPACEBUDS

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DeviceProductArtwork(
            visualType = visualType,
            contentDescription = device.name,
            modifier = Modifier.size(58.dp),
            cornerRadius = 14.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = device.name,
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (device.isAudioConnected) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Connected",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accent
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.inkMuted
        )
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
        Icon(
            imageVector = Icons.Rounded.Headphones,
            contentDescription = null,
            tint = colors.inkSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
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
            DeviceProductArtwork(
                visualType = visualType,
                contentDescription = deviceName,
                modifier = Modifier.size(196.dp),
                cornerRadius = 26.dp
            )
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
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
            TextButton(onClick = onCancel) {
                Text("Cancel", color = colors.inkSecondary)
            }
        }
    }
}

@Composable
private fun SimplePromptBlock(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val colors = AppTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.BluetoothDisabled,
                contentDescription = null,
                tint = colors.inkSecondary,
                modifier = Modifier.size(28.dp)
            )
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
                Text(actionLabel, fontWeight = FontWeight.Medium)
            }
        }
    }
}
