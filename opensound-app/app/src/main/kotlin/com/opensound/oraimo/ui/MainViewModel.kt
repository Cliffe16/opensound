package com.opensound.oraimo.ui

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.opensound.oraimo.bluetooth.BluetoothAudioRouter
import com.opensound.oraimo.bluetooth.CachedSppRoute
import com.opensound.oraimo.bluetooth.EarbudFinderAudio
import com.opensound.oraimo.bluetooth.FinderChannel
import com.opensound.oraimo.bluetooth.OraimoSppClient
import com.opensound.oraimo.protocol.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@SuppressLint("MissingPermission")
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val bluetoothManager =
        application.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val prefs = application.getSharedPreferences("opensound_prefs", Context.MODE_PRIVATE)

    private val audioRouter = BluetoothAudioRouter(
        context = application,
        adapterProvider = { bluetoothAdapter }
    )

    private val finderAudio = EarbudFinderAudio(application)

    private val client = OraimoSppClient(
        localPhoneNameProvider = { runCatching { bluetoothAdapter?.name }.getOrNull() },
        loadCachedRoute = { mac ->
            val raw = prefs.getString("spp_route_$mac", null) ?: return@OraimoSppClient null
            val parts = raw.split("|")
            if (parts.size == 2) CachedSppRoute(parts[0], parts[1] == "1") else null
        },
        saveCachedRoute = { mac, route ->
            prefs.edit().putString("spp_route_$mac", "${route.uuid}|${if (route.secure) "1" else "0"}").apply()
        },
        shouldAutoRestoreDualDevice = { mac ->
            prefs.getBoolean("dual_pref_$mac", false)
        },
        onRequestAudioRoute = { device ->
            audioRouter.ensureAudioConnected(device)
        },
        onDisconnectedCallback = {
            finderAudio.stop()
        }
    )

    val deviceState: StateFlow<DeviceState> = client.state
    val isFinderRinging: StateFlow<Boolean> = finderAudio.isRinging
    val activeFinderChannel: StateFlow<FinderChannel> = finderAudio.activeChannel

    private val _bondedDevices = MutableStateFlow<List<BondedBtDevice>>(emptyList())
    val bondedDevices: StateFlow<List<BondedBtDevice>> = _bondedDevices.asStateFlow()

    private val _customEqPresets = MutableStateFlow<List<EqPreset>>(emptyList())
    val customEqPresets: StateFlow<List<EqPreset>> = _customEqPresets.asStateFlow()

    private val _bluetoothEnabled = MutableStateFlow(true)
    val bluetoothEnabled: StateFlow<Boolean> = _bluetoothEnabled.asStateFlow()

    private var lastSelectedDevice: BondedBtDevice? = null
    private var refreshJob: Job? = null
    private var autoConnectAttempted = false

    init {
        loadCustomPresets()
        audioRouter.start()
        viewModelScope.launch {
            audioRouter.a2dpConnectedAddresses.collect { connectedAddrs ->
                val currentAddr = deviceState.value.connectedAddress.uppercase()
                if (currentAddr.isNotEmpty()) {
                    client.updateAudioConnected(connectedAddrs.contains(currentAddr))
                }
                refreshBondedDevices()
            }
        }
    }

    fun refreshBondedDevices() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch(Dispatchers.IO) {
            val adapter = bluetoothAdapter
            val enabled = adapter?.isEnabled == true
            _bluetoothEnabled.value = enabled
            if (adapter == null || !enabled) {
                _bondedDevices.value = emptyList()
                return@launch
            }

            val audioConnected = audioRouter.a2dpConnectedAddresses.value
            val bonded = runCatching { adapter.bondedDevices }.getOrNull().orEmpty()
            val mapped = bonded.mapNotNull { dev ->
                val name = runCatching { dev.name }.getOrNull() ?: return@mapNotNull null
                val uuids = runCatching { dev.uuids?.map { it.uuid.toString().lowercase() } }
                    .getOrNull()
                    .orEmpty()
                val profile = OraimoDeviceCatalog.matchByName(name)
                val isJieli = OraimoDeviceCatalog.isLikelyJieliSpp(name, uuids)
                val hasSpp = uuids.contains(OraimoDeviceCatalog.UUID_SPP) ||
                    uuids.contains(OraimoDeviceCatalog.UUID_JIELI_SPP) ||
                    uuids.contains(OraimoDeviceCatalog.UUID_ORAIMO_SPP)
                val isAudio = audioConnected.contains(dev.address.uppercase())
                BondedBtDevice(
                    name = name,
                    address = dev.address,
                    uuids = uuids,
                    profile = profile,
                    isJieliSpp = isJieli,
                    hasClassicSpp = hasSpp,
                    isAudioConnected = isAudio
                )
            }.sortedWith(
                compareByDescending<BondedBtDevice> { it.isAudioConnected && it.isJieliSpp }
                    .thenByDescending { it.profile != null }
                    .thenByDescending { it.isJieliSpp }
                    .thenByDescending { it.isAudioConnected }
                    .thenByDescending { it.hasClassicSpp }
                    .thenBy { it.name.lowercase() }
            )

            _bondedDevices.value = mapped

            // Auto-connect immediately on launch if a compatible device is already playing audio
            if (!autoConnectAttempted && deviceState.value.phase == ConnectionPhase.DISCONNECTED) {
                val activeCompatible = mapped.firstOrNull { it.isAudioConnected && (it.profile != null || it.isJieliSpp) }
                if (activeCompatible != null) {
                    autoConnectAttempted = true
                    connect(activeCompatible)
                }
            }
        }
    }

    fun connect(bonded: BondedBtDevice) {
        autoConnectAttempted = true
        val adapter = bluetoothAdapter ?: return
        val btDevice: BluetoothDevice = runCatching { adapter.getRemoteDevice(bonded.address) }.getOrNull()
            ?: return
        lastSelectedDevice = bonded
        val profile = bonded.profile ?: OraimoDeviceCatalog.genericJieliProfile.copy(modelName = bonded.name)
        val audioConnected = audioRouter.isAudioConnected(bonded.address)
        client.connect(btDevice, profile, audioConnected)

        viewModelScope.launch(Dispatchers.IO) {
            delay(1000)
            audioRouter.refreshConnectedAudioDevices()
            client.updateAudioConnected(audioRouter.isAudioConnected(bonded.address))
        }
    }

    fun retryConnection() {
        val last = lastSelectedDevice
        if (last != null) {
            connect(last)
        } else {
            disconnect()
        }
    }

    fun requestAudioRouteOrOpenSettings(context: Context) {
        val addr = deviceState.value.connectedAddress
        val adapter = bluetoothAdapter
        if (addr.isNotBlank() && adapter != null) {
            val btDevice = runCatching { adapter.getRemoteDevice(addr) }.getOrNull()
            if (btDevice != null) {
                val accepted = audioRouter.ensureAudioConnected(btDevice)
                if (accepted) {
                    viewModelScope.launch(Dispatchers.IO) {
                        delay(1200)
                        audioRouter.refreshConnectedAudioDevices()
                        val connected = audioRouter.isAudioConnected(addr)
                        client.updateAudioConnected(connected)
                        if (!connected) {
                            openBluetoothSettings(context)
                        }
                    }
                    return
                }
            }
        }
        openBluetoothSettings(context)
    }

    fun openBluetoothSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun disconnect() {
        autoConnectAttempted = true
        finderAudio.stop()
        client.disconnect()
    }

    fun refreshDeviceState() {
        viewModelScope.launch(Dispatchers.IO) {
            audioRouter.refreshConnectedAudioDevices()
            val addr = deviceState.value.connectedAddress
            if (addr.isNotBlank()) {
                client.updateAudioConnected(audioRouter.isAudioConnected(addr))
            }
            client.refreshAll()
        }
    }

    // ── ANC / Noise Control ──────────────────────────────────────

    fun setNoiseControlMode(mode: NoiseControlMode) = client.setNoiseControlMode(mode)

    // ── Equalizer ────────────────────────────────────────────────

    fun applyEqPreset(preset: EqPreset) = client.setEq(preset.modeIndex, preset.bands)

    fun applyCustomEqBands(bands: List<Int>) = client.setEq(modeIndex = 6, bands = bands)

    fun saveCustomEqPreset(name: String, bands: List<Int>) {
        val cleanName = name.trim().replace("|", "").replace(";", "")
        if (cleanName.isEmpty()) return
        val preset = EqPreset(
            id = "custom_${System.currentTimeMillis()}",
            name = cleanName,
            modeIndex = 6,
            bands = List(10) { i -> bands.getOrElse(i) { 0 }.coerceIn(-10, 10) },
            isCustom = true
        )
        val updated = _customEqPresets.value + preset
        _customEqPresets.value = updated
        persistCustomPresets(updated)
    }

    fun deleteCustomEqPreset(id: String) {
        val updated = _customEqPresets.value.filterNot { it.id == id }
        _customEqPresets.value = updated
        persistCustomPresets(updated)
    }

    private fun loadCustomPresets() {
        val raw = prefs.getString("custom_eq_list", "").orEmpty()
        if (raw.isBlank()) return
        val list = raw.split(";").mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size != 3) return@mapNotNull null
            val bands = parts[2].split(",").mapNotNull { it.toIntOrNull() }
            if (bands.size != 10) return@mapNotNull null
            EqPreset(id = parts[0], name = parts[1], modeIndex = 6, bands = bands, isCustom = true)
        }
        _customEqPresets.value = list
    }

    private fun persistCustomPresets(list: List<EqPreset>) {
        val encoded = list.joinToString(";") { p ->
            "${p.id}|${p.name}|${p.bands.joinToString(",")}"
        }
        prefs.edit().putString("custom_eq_list", encoded).apply()
    }

    // ── Touch / Button Controls ──────────────────────────────────

    fun updateSingleGesture(side: EarSide, action: TapAction, function: KeyFunction) {
        val current = deviceState.value.keyGestures.toMutableList()
        val idx = current.indexOfFirst { it.side == side && it.action == action }
        val updated = KeyGesture(side, action, function)
        if (idx >= 0) current[idx] = updated else current.add(updated)
        client.setKeyGestures(current)
    }

    fun applyQuickControlPreset(side: EarSide, mode: String) {
        val current = deviceState.value.keyGestures
            .filterNot { it.side == side && it.action in listOf(TapAction.SINGLE_TAP, TapAction.DOUBLE_TAP, TapAction.TRIPLE_TAP) }
            .toMutableList()

        val presets = when (mode) {
            "music" -> listOf(
                KeyGesture(side, TapAction.SINGLE_TAP, KeyFunction.NONE),
                KeyGesture(side, TapAction.DOUBLE_TAP, KeyFunction.PLAY_PAUSE),
                KeyGesture(
                    side,
                    TapAction.TRIPLE_TAP,
                    if (side == EarSide.LEFT) KeyFunction.PREV_TRACK else KeyFunction.NEXT_TRACK
                )
            )
            "volume" -> listOf(
                KeyGesture(side, TapAction.SINGLE_TAP, KeyFunction.NONE),
                KeyGesture(side, TapAction.DOUBLE_TAP, KeyFunction.VOLUME_DOWN),
                KeyGesture(side, TapAction.TRIPLE_TAP, KeyFunction.VOLUME_UP)
            )
            else -> listOf(
                KeyGesture(side, TapAction.SINGLE_TAP, KeyFunction.NONE),
                KeyGesture(side, TapAction.DOUBLE_TAP, KeyFunction.NONE),
                KeyGesture(side, TapAction.TRIPLE_TAP, KeyFunction.NONE)
            )
        }
        current.addAll(presets)
        client.setKeyGestures(current)
    }

    // ── Hardware Toggles & Dual-Device ───────────────────────────

    fun setGameMode(enabled: Boolean) = client.setGameMode(enabled)
    fun setDeviceName(name: String) = client.setDeviceName(name)
    fun setDualDeviceEnabled(enabled: Boolean) {
        val mac = deviceState.value.connectedAddress.uppercase()
        if (mac.isNotEmpty()) {
            prefs.edit().putBoolean("dual_pref_$mac", enabled).apply()
        }
        client.setDualDeviceEnabled(enabled)
    }
    fun refreshDualDeviceList() = client.refreshDualDeviceList()
    fun connectDualDevice(mac: String) = client.dualDeviceAction(mac, 2)
    fun disconnectDualDevice(mac: String) = client.dualDeviceAction(mac, 1)
    fun removeDualDevice(mac: String) = client.dualDeviceAction(mac, 3)

    fun setSpatialAudio(enabled: Boolean) =
        client.setCustomToggle(OraimoCustomCmd.SPATIAL_AUDIO, enabled)

    fun setAdaptiveVolume(enabled: Boolean) =
        client.setCustomToggle(OraimoCustomCmd.ADAPTIVE_VOLUME, enabled)

    fun setInEarDetection(enabled: Boolean) =
        client.setCustomToggle(OraimoCustomCmd.IN_EAR_DETECTION, enabled)

    // ── Find My Earbuds ──────────────────────────────────────────

    fun startFinderChime(channel: FinderChannel) = finderAudio.start(channel)
    fun stopFinderChime() = finderAudio.stop()

    fun onHostPaused() {
        if (finderAudio.isRinging.value) finderAudio.stop()
    }

    override fun onCleared() {
        super.onCleared()
        finderAudio.destroy()
        audioRouter.stop()
        client.destroy()
    }
}
