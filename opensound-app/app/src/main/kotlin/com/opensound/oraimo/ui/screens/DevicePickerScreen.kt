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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import com.opensound.oraimo.ui.theme.*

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
    val haptics = LocalHapticFeedback.current

    val compatible = remember(bondedDevices) {
        bondedDevices.filter { it.profile != null || it.isJieliSpp }
    }
    val featuredActive = remember(compatible) {
        compatible.firstOrNull { it.isAudioConnected }
    }
    val secondaryCompatible = remember(compatible, featuredActive) {
        if (featuredActive != null) compatible.filterNot { it.address == featuredActive.address } else compatible
    }
    val others = remember(bondedDevices) {
        bondedDevices.filter { it.profile == null && !it.isJieliSpp }
    }
    var showOthers by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // Keep list pinned to top when the active audio hero card resolves into index 0
    LaunchedEffect(featuredActive?.address) {
        if (featuredActive != null) {
            listState.scrollToItem(0)
        }
    }

    if (deviceState.phase == ConnectionPhase.CONNECTING) {
        ConnectingOverlay(
            deviceName = deviceState.connectedDeviceName.ifBlank { deviceState.profile.modelName },
            visualType = deviceState.profile.visualType,
            onCancel = onCancelConnect
        )
        return
    }

    Scaffold(
        containerColor = CanvasDark,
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OpenSoundBrandMark(modifier = Modifier.size(34.dp))
                    Column {
                        Text(
                            text = "OpenSound",
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkPrimary
                        )
                        Text(
                            text = "Your audio devices",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRefresh()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(SurfaceCard)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh devices",
                        tint = InkPrimary
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!hasPermissions) {
                item {
                    ActionNoticeCard(
                        icon = Icons.Rounded.SettingsBluetooth,
                        title = "Allow Bluetooth access",
                        body = "OpenSound needs Bluetooth permission to see your paired earbuds and adjust their settings.",
                        primaryLabel = "Allow access",
                        onPrimary = onRequestPermissions
                    )
                }
            } else if (!bluetoothEnabled) {
                item {
                    ActionNoticeCard(
                        icon = Icons.Rounded.BluetoothDisabled,
                        title = "Bluetooth is turned off",
                        body = "Turn on Bluetooth in your phone settings to connect to your earbuds.",
                        primaryLabel = "Open Bluetooth settings",
                        onPrimary = onOpenBluetoothSettings
                    )
                }
            }

            if (deviceState.phase == ConnectionPhase.ERROR) {
                item {
                    RecoveryNoticeCard(
                        message = deviceState.statusMessage,
                        onRetry = onRetry,
                        onOpenSettings = onOpenBluetoothSettings,
                        onDismiss = onCancelConnect
                    )
                }
            }

            if (hasPermissions && bluetoothEnabled) {
                if (compatible.isEmpty()) {
                    item {
                        EmptyAudioDevicesCard(onOpenBluetoothSettings = onOpenBluetoothSettings)
                    }
                } else {
                    if (featuredActive != null) {
                        item(key = "featured_${featuredActive.address}") {
                            FeaturedActiveDeviceCard(
                                device = featuredActive,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectDevice(featuredActive)
                                }
                            )
                        }
                    }

                    if (secondaryCompatible.isNotEmpty()) {
                        if (featuredActive != null) {
                            item {
                                Text(
                                    text = "Other earbuds & audio",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkSecondary,
                                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                                )
                            }
                        }
                        items(secondaryCompatible, key = { it.address }) { dev ->
                            DeviceHeroRowCard(
                                device = dev,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectDevice(dev)
                                }
                            )
                        }
                    }
                }

                if (others.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showOthers = !showOthers }
                                .padding(horizontal = 4.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Other paired devices (${others.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkSecondary
                            )
                            Icon(
                                imageVector = if (showOthers) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = InkSecondary
                            )
                        }
                    }

                    if (showOthers) {
                        items(others, key = { it.address }) { dev ->
                            OtherDeviceRowCard(
                                device = dev,
                                onClick = { onSelectDevice(dev) }
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    TextButton(
                        onClick = onOpenBluetoothSettings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsBluetooth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = InkSecondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Pair a new device in Bluetooth settings",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedActiveDeviceCard(
    device: BondedBtDevice,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(140),
        label = "featured_scale"
    )
    val visualType = device.profile?.visualType ?: DeviceVisualType.SPACEBUDS

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(28.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = CanvasDark,
        border = BorderStroke(1.dp, OraimoLime.copy(alpha = 0.42f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(CanvasDark)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(OraimoLimeSoft)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    LiveAudioWaveBars(color = OraimoLime)
                    Text(
                        text = "Audio active",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = OraimoLime
                    )
                }

                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(182.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(OraimoLime.copy(alpha = 0.11f), Color.Transparent)
                                )
                            )
                    )
                    DeviceProductArtwork(
                        visualType = visualType,
                        contentDescription = device.name,
                        modifier = Modifier.size(168.dp),
                        cornerRadius = 24.dp,
                        blendColor = CanvasDark
                    )
                }

                Text(
                    text = device.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OraimoLime,
                        contentColor = OnLimeInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = "Open controls",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceHeroRowCard(
    device: BondedBtDevice,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = tween(140),
        label = "card_scale"
    )
    val visualType = device.profile?.visualType ?: DeviceVisualType.SPACEBUDS
    val subtitle = if (device.isAudioConnected) "Audio connected" else "Tap to connect"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(22.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (device.isAudioConnected) OraimoLime.copy(alpha = 0.45f) else HairlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DeviceProductArtwork(
                visualType = visualType,
                contentDescription = device.name,
                modifier = Modifier.size(74.dp),
                cornerRadius = 16.dp,
                blendColor = SurfaceCard
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (device.isAudioConnected) OraimoLime else InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = InkMuted
            )
        }
    }
}

@Composable
private fun OtherDeviceRowCard(
    device: BondedBtDevice,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceCard.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, HairlineBorder.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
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
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (device.isAudioConnected) "Audio connected" else "Paired",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (device.isAudioConnected) OraimoLime else InkMuted
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = InkMuted
            )
        }
    }
}

@Composable
private fun ConnectingOverlay(
    deviceName: String,
    visualType: DeviceVisualType,
    onCancel: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasDark)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(OraimoLime.copy(alpha = 0.14f), Color.Transparent)
                            )
                        )
                )
                DeviceProductArtwork(
                    visualType = visualType,
                    contentDescription = deviceName,
                    modifier = Modifier.size(210.dp),
                    cornerRadius = 28.dp,
                    blendColor = CanvasDark
                )
            }
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
                color = OraimoLime,
                trackColor = SurfaceElevated
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Connecting to $deviceName",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Keep your earbuds nearby and out of the case",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel", color = InkPrimary)
            }
        }
    }
}

@Composable
private fun RecoveryNoticeCard(
    message: String,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Couldn't connect",
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OraimoLime,
                        contentColor = OnLimeInk
                    ),
                    modifier = Modifier.height(44.dp)
                ) {
                    Text("Try again", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.height(44.dp)
                ) {
                    Text("Bluetooth", color = InkPrimary)
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Dismiss", color = InkMuted)
                }
            }
        }
    }
}

@Composable
private fun ActionNoticeCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    primaryLabel: String,
    onPrimary: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(OraimoLimeSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = OraimoLime)
            }
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = InkPrimary)
            Text(text = body, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
            Button(
                onClick = onPrimary,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OraimoLime,
                    contentColor = OnLimeInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(primaryLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun EmptyAudioDevicesCard(onOpenBluetoothSettings: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = OraimoLime,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = "No earbuds paired yet",
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Pair your earbuds in Android Bluetooth settings first, then come right back here.",
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onOpenBluetoothSettings,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OraimoLime,
                    contentColor = OnLimeInk
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Open Bluetooth settings", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
