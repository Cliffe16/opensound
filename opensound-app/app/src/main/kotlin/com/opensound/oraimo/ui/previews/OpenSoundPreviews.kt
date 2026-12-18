package com.opensound.oraimo.ui.previews

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.opensound.oraimo.bluetooth.FinderChannel
import com.opensound.oraimo.protocol.*
import com.opensound.oraimo.ui.screens.DashboardScreen
import com.opensound.oraimo.ui.screens.DevicePickerScreen
import com.opensound.oraimo.ui.screens.EqualizerScreen
import com.opensound.oraimo.ui.screens.TouchControlsScreen
import com.opensound.oraimo.ui.theme.OpenSoundTheme

@Preview(showBackground = true, backgroundColor = 0xFF0B0E13, widthDp = 390, heightDp = 844)
@Composable
fun DevicePickerPreview() {
    val openSnap = OraimoDeviceCatalog.matchByName("oraimo OpenSnap N2")!!
    val freePods = OraimoDeviceCatalog.matchByName("oraimo FreePods 3C")!!
    OpenSoundTheme {
        DevicePickerScreen(
            bondedDevices = listOf(
                BondedBtDevice(
                    name = "oraimo OpenSnap N2",
                    address = "AA:BB:CC:DD:EE:01",
                    uuids = emptyList(),
                    profile = openSnap,
                    isJieliSpp = true,
                    hasClassicSpp = true,
                    isAudioConnected = true
                ),
                BondedBtDevice(
                    name = "oraimo FreePods 3C",
                    address = "AA:BB:CC:DD:EE:02",
                    uuids = emptyList(),
                    profile = freePods,
                    isJieliSpp = true,
                    hasClassicSpp = true,
                    isAudioConnected = false
                )
            ),
            bluetoothEnabled = true,
            deviceState = DeviceState(),
            hasPermissions = true,
            onRequestPermissions = {},
            onRefresh = {},
            onSelectDevice = {},
            onRetry = {},
            onCancelConnect = {},
            onOpenBluetoothSettings = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0E13, widthDp = 390, heightDp = 844)
@Composable
fun OpenSnapN2DashboardPreview() {
    val profile = OraimoDeviceCatalog.matchByName("oraimo OpenSnap N2")!!
    OpenSoundTheme {
        DashboardScreen(
            state = DeviceState(
                phase = ConnectionPhase.READY,
                connectedDeviceName = "oraimo OpenSnap N2",
                profile = profile,
                isAudioConnected = true,
                battery = BatteryState(leftPercent = 85, rightPercent = 90, casePercent = 0),
                eqState = EqState(modeIndex = 2, bands = listOf(10, 6, 3, -1, -2, -3, 1, 0, 0, 0)),
                keyGestures = listOf(KeyGesture(EarSide.LEFT, TapAction.DOUBLE_TAP, KeyFunction.PLAY_PAUSE)),
                gameMode = false,
                dualDeviceEnabled = true,
                spatialAudio = true,
                adaptiveVolume = false
            ),
            customPresets = emptyList(),
            isFinderRinging = false,
            activeFinderChannel = FinderChannel.BOTH,
            onDisconnect = {},
            onRefresh = {},
            onConnectAudio = {},
            onSetNoiseMode = {},
            onApplyEqPreset = {},
            onApplyCustomEqBands = {},
            onSaveCustomPreset = { _, _ -> },
            onDeleteCustomPreset = {},
            onUpdateGesture = { _, _, _ -> },
            onApplyQuickPreset = { _, _ -> },
            onSetGameMode = {},
            onSetDeviceName = {},
            onSetDualDevice = {},
            onRefreshDualDevices = {},
            onConnectDualDevice = {},
            onDisconnectDualDevice = {},
            onRemoveDualDevice = {},
            onSetSpatialAudio = {},
            onSetAdaptiveVolume = {},
            onSetInEarDetection = {},
            onStartFinderChime = {},
            onStopFinderChime = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0E13, widthDp = 390, heightDp = 844)
@Composable
fun EqualizerPreview() {
    val profile = OraimoDeviceCatalog.matchByName("oraimo OpenSnap N2")!!
    OpenSoundTheme {
        EqualizerScreen(
            state = DeviceState(
                phase = ConnectionPhase.READY,
                profile = profile,
                eqState = EqState(modeIndex = 2, bands = listOf(10, 6, 3, -1, -2, -3, 1, 0, 0, 0))
            ),
            customPresets = emptyList(),
            onBack = {},
            onApplyPreset = {},
            onApplyCustomBands = {},
            onSaveCustomPreset = { _, _ -> },
            onDeleteCustomPreset = {}
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0E13, widthDp = 390, heightDp = 844)
@Composable
fun TouchControlsPreview() {
    val profile = OraimoDeviceCatalog.matchByName("oraimo OpenSnap N2")!!
    OpenSoundTheme {
        TouchControlsScreen(
            state = DeviceState(
                phase = ConnectionPhase.READY,
                profile = profile,
                keyGestures = listOf(
                    KeyGesture(EarSide.LEFT, TapAction.DOUBLE_TAP, KeyFunction.PLAY_PAUSE),
                    KeyGesture(EarSide.LEFT, TapAction.TRIPLE_TAP, KeyFunction.PREV_TRACK)
                )
            ),
            onBack = {},
            onUpdateGesture = { _, _, _ -> },
            onApplyQuickPreset = { _, _ -> }
        )
    }
}
