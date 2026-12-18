package com.opensound.oraimo

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.opensound.oraimo.protocol.ConnectionPhase
import com.opensound.oraimo.ui.MainViewModel
import com.opensound.oraimo.ui.screens.DashboardScreen
import com.opensound.oraimo.ui.screens.DevicePickerScreen
import com.opensound.oraimo.ui.theme.OpenSoundTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            OpenSoundTheme {
                OpenSoundApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (hasRequiredBtPermissions()) {
            viewModel.refreshBondedDevices()
            if (viewModel.deviceState.value.phase == ConnectionPhase.READY) {
                viewModel.refreshDeviceState()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onHostPaused()
    }

    private fun hasRequiredBtPermissions(): Boolean {
        return requiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requiredPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
}

@Composable
private fun OpenSoundApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val deviceState by viewModel.deviceState.collectAsState()
    val bondedDevices by viewModel.bondedDevices.collectAsState()
    val bluetoothEnabled by viewModel.bluetoothEnabled.collectAsState()
    val customPresets by viewModel.customEqPresets.collectAsState()
    val isFinderRinging by viewModel.isFinderRinging.collectAsState()
    val activeFinderChannel by viewModel.activeFinderChannel.collectAsState()

    val perms = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    var hasPermissions by remember {
        mutableStateOf(
            perms.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermissions = result.values.all { it }
        if (hasPermissions) {
            viewModel.refreshBondedDevices()
        }
    }

    LaunchedEffect(Unit) {
        if (hasPermissions) {
            viewModel.refreshBondedDevices()
        } else {
            launcher.launch(perms)
        }
    }

    if (deviceState.phase == ConnectionPhase.READY) {
        DashboardScreen(
            state = deviceState,
            customPresets = customPresets,
            isFinderRinging = isFinderRinging,
            activeFinderChannel = activeFinderChannel,
            onDisconnect = viewModel::disconnect,
            onRefresh = viewModel::refreshDeviceState,
            onConnectAudio = { viewModel.requestAudioRouteOrOpenSettings(context) },
            onSetNoiseMode = viewModel::setNoiseControlMode,
            onApplyEqPreset = viewModel::applyEqPreset,
            onApplyCustomEqBands = viewModel::applyCustomEqBands,
            onSaveCustomPreset = viewModel::saveCustomEqPreset,
            onDeleteCustomPreset = viewModel::deleteCustomEqPreset,
            onUpdateGesture = viewModel::updateSingleGesture,
            onApplyQuickPreset = viewModel::applyQuickControlPreset,
            onSetGameMode = viewModel::setGameMode,
            onSetDeviceName = viewModel::setDeviceName,
            onSetDualDevice = viewModel::setDualDeviceEnabled,
            onRefreshDualDevices = viewModel::refreshDualDeviceList,
            onConnectDualDevice = viewModel::connectDualDevice,
            onDisconnectDualDevice = viewModel::disconnectDualDevice,
            onRemoveDualDevice = viewModel::removeDualDevice,
            onSetSpatialAudio = viewModel::setSpatialAudio,
            onSetAdaptiveVolume = viewModel::setAdaptiveVolume,
            onSetInEarDetection = viewModel::setInEarDetection,
            onStartFinderChime = viewModel::startFinderChime,
            onStopFinderChime = viewModel::stopFinderChime
        )
    } else {
        DevicePickerScreen(
            bondedDevices = bondedDevices,
            bluetoothEnabled = bluetoothEnabled,
            deviceState = deviceState,
            hasPermissions = hasPermissions,
            onRequestPermissions = { launcher.launch(perms) },
            onRefresh = viewModel::refreshBondedDevices,
            onSelectDevice = viewModel::connect,
            onRetry = viewModel::retryConnection,
            onCancelConnect = viewModel::disconnect,
            onOpenBluetoothSettings = { viewModel.openBluetoothSettings(context) }
        )
    }
}
