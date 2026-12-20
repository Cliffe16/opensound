package com.opensound.oraimo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BluetoothDisabled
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
                    .padding(start = 24.dp, end = 12.dp, top = 18.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "OpenSound",
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.inkPrimary
                )
                IconButton(onClick = onRefresh, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        tint = colors.inkSecondary
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp)
        ) {
            if (!hasPermissions) {
                item {
                    InlinePrompt(
                        title = "Allow Bluetooth to find your earbuds",
                        actionLabel = "Allow",
                        onAction = onRequestPermissions
                    )
                }
            } else if (!bluetoothEnabled) {
                item {
                    InlinePrompt(
                        title = "Bluetooth is off",
                        actionLabel = "Open Bluetooth",
                        onAction = onOpenBluetoothSettings
                    )
                }
            }

            if (deviceState.phase == ConnectionPhase.ERROR) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.deck)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = deviceState.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onRetry,
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.inkPrimary,
                                    contentColor = colors.canvas
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                            ) {
                                Text("Retry", style = MaterialTheme.typography.labelLarge)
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

            if (hasPermissions && bluetoothEnabled) {
                if (compatible.isEmpty()) {
                    item {
                        InlinePrompt(
                            title = "No paired earbuds found",
                            actionLabel = "Bluetooth settings",
                            onAction = onOpenBluetoothSettings
                        )
                    }
                } else {
                    itemsIndexed(compatible, key = { _, d -> d.address }) { idx, dev ->
                        UnboxedDeviceRow(
                            device = dev,
                            onClick = { onSelectDevice(dev) }
                        )
                        if (idx < compatible.lastIndex) {
                            HorizontalDivider(
                                color = colors.hairline,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 112.dp, end = 24.dp)
                            )
                        }
                    }
                }

                if (others.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showOthers = !showOthers }
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Other devices (${others.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkMuted
                            )
                            Icon(
                                imageVector = if (showOthers) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.inkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (showOthers) {
                        itemsIndexed(others, key = { _, d -> d.address }) { idx, dev ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectDevice(dev) }
                                    .padding(horizontal = 24.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = null,
                                    tint = colors.inkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Text(
                                    text = dev.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (idx < others.lastIndex) {
                                HorizontalDivider(
                                    color = colors.hairline,
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(onClick = onOpenBluetoothSettings) {
                            Text(
                                text = "Pair in Bluetooth settings",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnboxedDeviceRow(
    device: BondedBtDevice,
    onClick: () -> Unit
) {
    val colors = AppTheme.colors
    val visualType = device.profile?.visualType ?: DeviceVisualType.SPACEBUDS

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DeviceProductArtwork(
            visualType = visualType,
            contentDescription = device.name,
            modifier = Modifier.size(72.dp),
            cornerRadius = 18.dp,
            blendToCanvas = true
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = device.name,
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (device.isAudioConnected) {
                Spacer(modifier = Modifier.height(4.dp))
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
                        color = colors.accent
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = if (device.isAudioConnected) colors.inkPrimary else colors.inkMuted,
            modifier = Modifier.size(18.dp)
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
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            DeviceProductArtwork(
                visualType = visualType,
                contentDescription = deviceName,
                modifier = Modifier.size(220.dp),
                cornerRadius = 28.dp,
                blendToCanvas = true
            )
            Text(
                text = deviceName,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            LinearProgressIndicator(
                modifier = Modifier
                    .width(96.dp)
                    .height(2.5.dp)
                    .clip(CircleShape),
                color = colors.accent,
                trackColor = colors.pill
            )
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onCancel) {
                Text("Cancel", color = colors.inkMuted)
            }
        }
    }
}

@Composable
private fun InlinePrompt(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.BluetoothDisabled,
            contentDescription = null,
            tint = colors.inkMuted,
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
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.inkPrimary,
                contentColor = colors.canvas
            ),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(actionLabel, fontWeight = FontWeight.SemiBold)
        }
    }
}
