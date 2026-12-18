package com.opensound.oraimo.protocol

data class BondedBtDevice(
    val name: String,
    val address: String,
    val uuids: List<String>,
    val profile: OraimoDeviceProfile?,
    val isJieliSpp: Boolean,
    val hasClassicSpp: Boolean,
    val isAudioConnected: Boolean = false
)

enum class ConnectionPhase {
    DISCONNECTED,
    CONNECTING,
    READY,
    ERROR
}

data class BatteryState(
    val leftPercent: Int = -1,
    val leftCharging: Boolean = false,
    val rightPercent: Int = -1,
    val rightCharging: Boolean = false,
    val casePercent: Int = -1,
    val caseCharging: Boolean = false,
    val singlePercent: Int = -1
) {
    val hasLeft: Boolean get() = leftPercent in 1..100
    val hasRight: Boolean get() = rightPercent in 1..100
    val hasCase: Boolean get() = casePercent in 1..100
    val hasSingle: Boolean get() = singlePercent in 1..100
}

enum class NoiseControlMode(val code: Int, val label: String) {
    ANC(1, "Noise Cancelling"),
    OFF(0, "Off"),
    TRANSPARENCY(2, "Transparency");

    companion object {
        fun fromCode(code: Int): NoiseControlMode = entries.firstOrNull { it.code == code } ?: OFF
    }
}

data class VoiceModeInfo(
    val mode: Int,
    val leftMax: Int = 0,
    val rightMax: Int = 0,
    val leftCur: Int = 0,
    val rightCur: Int = 0
)

data class EqPreset(
    val id: String,
    val name: String,
    val modeIndex: Int,
    val bands: List<Int>,
    val isCustom: Boolean = false
)

data class EqState(
    val modeIndex: Int = 1,
    val bands: List<Int> = List(10) { 0 },
    val freqsHz: List<Int> = listOf(60, 150, 400, 1000, 2400, 6000, 15000)
)

enum class EarSide(val code: Int, val label: String) {
    LEFT(1, "Left"),
    RIGHT(2, "Right"),
    CASE(3, "Case");

    companion object {
        fun fromCode(code: Int): EarSide = entries.firstOrNull { it.code == code } ?: LEFT
    }
}

enum class TapAction(val code: Int, val label: String) {
    SINGLE_TAP(1, "Single tap"),
    DOUBLE_TAP(2, "Double tap"),
    TRIPLE_TAP(3, "Triple tap"),
    LONG_PRESS(4, "Tap & hold");

    companion object {
        fun fromCode(code: Int): TapAction = entries.firstOrNull { it.code == code } ?: SINGLE_TAP
    }
}

enum class KeyFunction(val code: Int, val label: String) {
    NONE(0, "Off"),
    VOICE_ASSISTANT(2, "Voice assistant"),
    PREV_TRACK(3, "Previous track"),
    NEXT_TRACK(4, "Next track"),
    PLAY_PAUSE(5, "Play or pause"),
    CALL_BACK(8, "Redial last call"),
    VOLUME_UP(9, "Volume up"),
    VOLUME_DOWN(10, "Volume down"),
    GAME_MODE(11, "Game mode"),
    NOISE_CONTROL(12, "Noise control"),
    TAKE_PHOTO(13, "Take photo");

    companion object {
        fun fromCode(code: Int): KeyFunction = entries.firstOrNull { it.code == code } ?: NONE
    }
}

data class KeyGesture(
    val side: EarSide,
    val action: TapAction,
    val function: KeyFunction
)

data class DualDeviceEntry(
    val mac: String,
    val name: String,
    val connected: Boolean,
    val isThisPhone: Boolean
)

data class DeviceCapabilities(
    val rawBytes: ByteArray = ByteArray(0)
) {
    private fun bit(index: Int): Boolean {
        if (index < 0 || index >= rawBytes.size * 8) return false
        return ((rawBytes[index / 8].toInt() and 0xFF) and (1 shl (index % 8))) != 0
    }

    val isPopulated: Boolean get() = rawBytes.isNotEmpty()
    val noiseControl: Boolean get() = bit(0)
    val equalizer: Boolean get() = bit(1)
    val spatialAudio: Boolean get() = bit(2) || bit(20)
    val voicePrompt: Boolean get() = bit(3) || bit(36)
    val touchControl: Boolean get() = bit(5)
    val gameMode: Boolean get() = bit(6)
    val dualDevice: Boolean get() = bit(7)
    val renameDevice: Boolean get() = bit(8)
    val findDevice: Boolean get() = bit(10)
    val inEarDetection: Boolean get() = bit(15)
    val ldac: Boolean get() = bit(16)
    val toneVolume: Boolean get() = bit(17)
    val longBatteryMode: Boolean get() = bit(21)
    val wideAreaTap: Boolean get() = bit(26)
}

/**
 * Resolved per-device hardware feature gates.
 * Only features physically present on the connected model are enabled.
 */
data class EffectiveFeatures(
    val anc: Boolean,
    val dualDevice: Boolean,
    val dualDeviceList: Boolean,
    val spatialAudio: Boolean,
    val adaptiveVolume: Boolean,
    val inEarDetection: Boolean,
    val gameMode: Boolean,
    val findEarbuds: Boolean,
    val touchControls: Boolean,
    val renameDevice: Boolean
)

data class DeviceState(
    val phase: ConnectionPhase = ConnectionPhase.DISCONNECTED,
    val statusMessage: String = "Choose your earbuds to get started",
    val connectedDeviceName: String = "",
    val connectedAddress: String = "",
    val profile: OraimoDeviceProfile = OraimoDeviceCatalog.genericJieliProfile,
    val isAudioConnected: Boolean = false,
    val advDeviceName: String = "",
    val battery: BatteryState = BatteryState(),
    val noiseMode: NoiseControlMode = NoiseControlMode.OFF,
    val availableVoiceModes: List<VoiceModeInfo> = emptyList(),
    val eqState: EqState = EqState(),
    val keyGestures: List<KeyGesture> = emptyList(),
    val gameMode: Boolean = false,
    val dualDeviceEnabled: Boolean = false,
    val dualDevices: List<DualDeviceEntry> = emptyList(),
    val spatialAudio: Boolean = false,
    val adaptiveVolume: Boolean = false,
    val inEarDetection: Boolean = false,
    val capabilities: DeviceCapabilities = DeviceCapabilities()
) {
    /**
     * Authoritative hardware feature matrix for the currently connected device.
     * Known catalog models strictly follow their hardware spec; generic fallback
     * unlocks features only when the firmware reports them.
     */
    val features: EffectiveFeatures
        get() {
            val isGeneric = profile.deviceType == 0
            val caps = capabilities
            return EffectiveFeatures(
                anc = if (isGeneric) {
                    (caps.isPopulated && caps.noiseControl) || availableVoiceModes.size > 1
                } else {
                    profile.supportsAnc
                },
                dualDevice = if (isGeneric) caps.isPopulated && caps.dualDevice else profile.supportsDualDevice,
                dualDeviceList = if (isGeneric) dualDevices.isNotEmpty() else profile.supportsDualDeviceList,
                spatialAudio = if (isGeneric) caps.isPopulated && caps.spatialAudio else profile.supportsSpatialAudio,
                adaptiveVolume = if (isGeneric) false else profile.supportsAdaptiveVolume,
                inEarDetection = if (isGeneric) caps.isPopulated && caps.inEarDetection else profile.supportsInEarDetection,
                gameMode = if (isGeneric) !caps.isPopulated || caps.gameMode else profile.supportsGameMode,
                findEarbuds = if (isGeneric) caps.isPopulated && caps.findDevice else profile.supportsFindEarbuds,
                touchControls = if (isGeneric) !caps.isPopulated || caps.touchControl else profile.supportsTouchControls,
                renameDevice = if (isGeneric) caps.isPopulated && caps.renameDevice else profile.supportsRename
            )
        }
}
