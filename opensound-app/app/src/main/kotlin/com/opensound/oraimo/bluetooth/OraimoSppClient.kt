package com.opensound.oraimo.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import com.opensound.oraimo.protocol.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

data class CachedSppRoute(val uuid: String, val secure: Boolean)

@SuppressLint("MissingPermission")
class OraimoSppClient(
    private val localPhoneNameProvider: () -> String?,
    private val loadCachedRoute: (String) -> CachedSppRoute? = { null },
    private val saveCachedRoute: (String, CachedSppRoute) -> Unit = { _, _ -> },
    private val shouldAutoRestoreDualDevice: (String) -> Boolean = { false },
    private val onRequestAudioRoute: (BluetoothDevice) -> Unit = {},
    private val onDisconnectedCallback: () -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()
    private val snCounter = AtomicInteger(1)

    companion object {
        @Volatile
        var activeSppMac: String? = null
    }

    private val _state = MutableStateFlow(DeviceState())
    val state: StateFlow<DeviceState> = _state.asStateFlow()

    @Volatile
    private var socket: BluetoothSocket? = null
    @Volatile
    private var outputStream: OutputStream? = null
    @Volatile
    private var activeJob: Job? = null

    private val streamParser = RcspStreamParser()

    fun updateAudioConnected(connected: Boolean) {
        _state.update { it.copy(isAudioConnected = connected) }
    }

    fun connect(device: BluetoothDevice, profile: OraimoDeviceProfile, audioAlreadyConnected: Boolean) {
        disconnect(silent = true)

        val displayName = runCatching { device.name }.getOrNull().orEmpty().ifBlank { profile.modelName }
        activeSppMac = device.address.uppercase()
        _state.value = DeviceState(
            phase = ConnectionPhase.CONNECTING,
            statusMessage = "Connecting to $displayName…",
            connectedDeviceName = displayName,
            connectedAddress = device.address,
            profile = profile,
            isAudioConnected = audioAlreadyConnected,
            eqState = EqState(freqsHz = profile.eqFrequenciesHz)
        )

        activeJob = scope.launch {
            try {
                if (!audioAlreadyConnected) {
                    runCatching { onRequestAudioRoute(device) }
                }

                val sppSocket = openSppSocket(device)
                socket = sppSocket
                outputStream = sppSocket.outputStream
                val inputStream = sppSocket.inputStream

                streamParser.clear()

                val leftover = performAuthHandshake(inputStream)
                if (!isActive) return@launch

                _state.update {
                    it.copy(
                        phase = ConnectionPhase.READY,
                        statusMessage = "Connected"
                    )
                }

                if (!_state.value.isAudioConnected) {
                    runCatching { onRequestAudioRoute(device) }
                }

                if (leftover.isNotEmpty()) {
                    handleRcspBytes(leftover)
                }

                launch { runInitialSync(profile) }
                readLoop(inputStream)
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                activeSppMac = null
                closeSocketQuietly()
                onDisconnectedCallback()
                _state.update {
                    it.copy(
                        phase = ConnectionPhase.ERROR,
                        statusMessage = friendlyDisconnectMessage(displayName, it.phase == ConnectionPhase.READY)
                    )
                }
            }
        }
    }

    fun disconnect(silent: Boolean = false) {
        activeSppMac = null
        activeJob?.cancel()
        activeJob = null
        closeSocketQuietly()
        streamParser.clear()
        onDisconnectedCallback()
        if (!silent) {
            _state.value = DeviceState(
                phase = ConnectionPhase.DISCONNECTED,
                statusMessage = "Select a device"
            )
        }
    }

    fun destroy() {
        disconnect(silent = true)
        scope.cancel()
    }

    private fun friendlyDisconnectMessage(deviceName: String, wasPreviouslyConnected: Boolean): String {
        return if (wasPreviouslyConnected) {
            "$deviceName disconnected. Keep the earbuds nearby and try again."
        } else {
            "Could not connect to $deviceName. Take the earbuds out of the case and try again."
        }
    }

    // ── Fast Cached SPP Socket Setup ─────────────────────────────

    private fun openSppSocket(device: BluetoothDevice): BluetoothSocket {
        val address = device.address.uppercase()
        val cached = loadCachedRoute(address)

        val candidates = buildList {
            if (cached != null) {
                runCatching { UUID.fromString(cached.uuid) }.getOrNull()?.let { u ->
                    add(u to cached.secure)
                }
            }
            val uuids = buildList {
                add(UUID.fromString(OraimoDeviceCatalog.UUID_SPP))
                val devUuids = runCatching { device.uuids?.map { it.uuid } }.getOrNull().orEmpty()
                val jlUuid = UUID.fromString(OraimoDeviceCatalog.UUID_JIELI_SPP)
                val oraimoUuid = UUID.fromString(OraimoDeviceCatalog.UUID_ORAIMO_SPP)
                if (devUuids.contains(jlUuid)) add(jlUuid)
                if (devUuids.contains(oraimoUuid)) add(oraimoUuid)
            }
            for (u in uuids) {
                add(u to true)
                add(u to false)
            }
        }.distinct()

        var lastError: IOException? = null
        for ((uuid, secure) in candidates) {
            try {
                val s = if (secure) {
                    device.createRfcommSocketToServiceRecord(uuid)
                } else {
                    device.createInsecureRfcommSocketToServiceRecord(uuid)
                }
                s.connect()
                saveCachedRoute(address, CachedSppRoute(uuid.toString(), secure))
                return s
            } catch (e: IOException) {
                lastError = e
            }
        }
        throw lastError ?: IOException("Unable to reach earbuds")
    }

    // ── Fast JieLi Authentication Handshake ──────────────────────

    private suspend fun performAuthHandshake(input: InputStream): ByteArray {
        val appChallenge = JlAuthCipher.getRandomAuthData()
        val expectedDeviceReply = JlAuthCipher.getEncryptedAuthData(appChallenge)

        writeRaw(JlAuthCipher.RESET_AUTH_CMD)
        delay(20)
        writeRaw(appChallenge)

        var deviceVerified = false
        var appAcceptedByDevice = false
        val rxBuf = ByteArray(1024)
        var acc = ByteArray(0)
        val startMs = System.currentTimeMillis()
        val deadline = startMs + 2600L
        var retried = false

        while (System.currentTimeMillis() < deadline) {
            val avail = input.available()
            if (avail <= 0) {
                if (!retried && System.currentTimeMillis() - startMs > 900L && !deviceVerified) {
                    retried = true
                    writeRaw(appChallenge)
                }
                delay(10)
                continue
            }

            val n = input.read(rxBuf)
            if (n <= 0) throw IOException("Connection closed")
            acc += rxBuf.copyOf(n)

            var consumed = 0
            while (consumed < acc.size) {
                val rem = acc.size - consumed
                val b0 = acc[consumed].toInt() and 0xFF

                if (rem >= 3 && b0 == 0xFE &&
                    (acc[consumed + 1].toInt() and 0xFF) == 0xDC &&
                    (acc[consumed + 2].toInt() and 0xFF) == 0xBA
                ) {
                    if (rem >= 8) {
                        val opCode = acc[consumed + 4].toInt() and 0xFF
                        val pLen = ((acc[consumed + 5].toInt() and 0xFF) shl 8) or (acc[consumed + 6].toInt() and 0xFF)
                        val total = pLen + 8
                        if (rem >= total && (acc[consumed + total - 1].toInt() and 0xFF) == 0xEF) {
                            if (opCode == 0x06) {
                                consumed += total
                                continue
                            } else {
                                return acc.copyOfRange(consumed, acc.size)
                            }
                        }
                    }
                    break
                }

                if (b0 == 0x01 && rem >= 17) {
                    consumed += 17
                    deviceVerified = true
                    writeRaw(JlAuthCipher.AUTH_OK_DATA)
                    continue
                }

                if (b0 == 0x00 && rem >= 17) {
                    val devChallenge = acc.copyOfRange(consumed, consumed + 17)
                    consumed += 17
                    writeRaw(JlAuthCipher.getEncryptedAuthData(devChallenge))
                    continue
                }

                if (b0 == 0x02 && rem >= 5) {
                    val passSlice = acc.copyOfRange(consumed, consumed + 5)
                    consumed += 5
                    if (passSlice.contentEquals(JlAuthCipher.AUTH_OK_DATA)) {
                        appAcceptedByDevice = true
                    }
                    continue
                }

                if ((b0 == 0x00 || b0 == 0x01) && rem < 17) break
                if (b0 == 0x02 && rem < 5) break
                consumed += 1
            }

            acc = if (consumed < acc.size) acc.copyOfRange(consumed, acc.size) else ByteArray(0)
            if (appAcceptedByDevice) return acc
        }
        return acc
    }

    // ── Fast Targeted Initial Sync ───────────────────────────────

    private suspend fun runInitialSync(profile: OraimoDeviceProfile) {
        val isGeneric = profile.deviceType == 0

        sendFrame(RcspCodec.buildGetAdvInfo(nextSn()))
        delay(20)
        sendFrame(RcspCodec.buildGetSysInfo(nextSn(), 0xFF, 0x00001010))
        delay(20)
        sendFrame(RcspCodec.buildControlAdvBroadcast(nextSn(), false))

        if (profile.supportsAnc || isGeneric) {
            delay(20)
            sendFrame(RcspCodec.buildGetSysInfo(nextSn(), 0xFF, 0x00004000))
            delay(20)
            sendFrame(RcspCodec.buildGetSysInfo(nextSn(), 0xFF, 0x00002000))
        }

        if (isGeneric) {
            delay(20)
            sendFrame(RcspCodec.buildCustomQuery(nextSn(), OraimoCustomCmd.DEVICE_CAPABILITY))
        }

        if (profile.supportsDualDevice || isGeneric) {
            delay(20)
            val mac = _state.value.connectedAddress.uppercase()
            if (mac.isNotEmpty() && shouldAutoRestoreDualDevice(mac)) {
                _state.update { it.copy(dualDeviceEnabled = true) }
                sendFrame(RcspCodec.buildCustomToggle(nextSn(), OraimoCustomCmd.DUAL_DEVICE_SWITCH, true))
                delay(40)
            }
            sendFrame(RcspCodec.buildCustomQuery(nextSn(), OraimoCustomCmd.DUAL_DEVICE_SWITCH))
        }

        if (profile.supportsDualDeviceList) {
            delay(20)
            sendFrame(RcspCodec.buildCustomQuery(nextSn(), OraimoCustomCmd.DUAL_DEVICE_INFO))
        }

        if (profile.supportsSpatialAudio) {
            delay(20)
            sendFrame(RcspCodec.buildCustomQuery(nextSn(), OraimoCustomCmd.SPATIAL_AUDIO))
        }

        if (profile.supportsAdaptiveVolume) {
            delay(20)
            sendFrame(RcspCodec.buildCustomQuery(nextSn(), OraimoCustomCmd.ADAPTIVE_VOLUME))
        }

        if (profile.supportsInEarDetection) {
            delay(20)
            sendFrame(RcspCodec.buildCustomQuery(nextSn(), OraimoCustomCmd.IN_EAR_DETECTION))
        }

        if (profile.isSingleUnit) {
            delay(20)
            sendFrame(RcspCodec.buildGetSysInfo(nextSn(), 0xFF, 0x00000001))
        }
    }

    // ── Public Control Methods ───────────────────────────────────

    fun refreshAll() {
        if (_state.value.phase != ConnectionPhase.READY) return
        scope.launch { runInitialSync(_state.value.profile) }
    }

    fun setNoiseControlMode(mode: NoiseControlMode) {
        val currentList = _state.value.availableVoiceModes
        val target = currentList.firstOrNull { it.mode == mode.code } ?: VoiceModeInfo(mode.code)
        _state.update { it.copy(noiseMode = mode) }
        scope.launch {
            sendFrame(RcspCodec.buildSetVoiceMode(nextSn(), target))
        }
    }

    fun setEq(modeIndex: Int, bands: List<Int>) {
        val activeCount = _state.value.profile.activeEqBandCount
        val clamped = List(10) { i ->
            if (i < activeCount) bands.getOrElse(i) { 0 }.coerceIn(-10, 10) else 0
        }
        _state.update { it.copy(eqState = it.eqState.copy(modeIndex = modeIndex, bands = clamped)) }
        scope.launch {
            sendFrame(RcspCodec.buildSetEq(nextSn(), modeIndex, clamped))
        }
    }

    fun setKeyGestures(gestures: List<KeyGesture>) {
        _state.update { it.copy(keyGestures = gestures) }
        scope.launch {
            sendFrame(RcspCodec.buildSetKeySettings(nextSn(), gestures))
            delay(100)
            sendFrame(RcspCodec.buildGetAdvInfo(nextSn()))
        }
    }

    fun setGameMode(enabled: Boolean) {
        _state.update { it.copy(gameMode = enabled) }
        scope.launch {
            sendFrame(RcspCodec.buildSetGameMode(nextSn(), enabled))
        }
    }

    fun setDeviceName(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        scope.launch {
            sendFrame(RcspCodec.buildSetDeviceName(nextSn(), trimmed))
            delay(100)
            sendFrame(RcspCodec.buildGetAdvInfo(nextSn()))
        }
    }

    fun setDualDeviceEnabled(enabled: Boolean) {
        _state.update { it.copy(dualDeviceEnabled = enabled) }
        scope.launch {
            sendFrame(RcspCodec.buildCustomToggle(nextSn(), OraimoCustomCmd.DUAL_DEVICE_SWITCH, enabled))
            if (enabled) {
                delay(250)
                sendFrame(RcspCodec.buildCustomQuery(nextSn(), OraimoCustomCmd.DUAL_DEVICE_INFO))
            }
        }
    }

    fun refreshDualDeviceList() {
        if (!_state.value.features.dualDevice) return
        scope.launch {
            sendFrame(RcspCodec.buildCustomQuery(nextSn(), OraimoCustomCmd.DUAL_DEVICE_INFO))
        }
    }

    fun dualDeviceAction(mac: String, actionCode: Int) {
        val macBytes = runCatching { RcspCodec.macStringToBytes(mac) }.getOrNull() ?: return
        val payload = ByteArray(8)
        payload[0] = OraimoCustomCmd.DUAL_DEVICE_INFO.toByte()
        payload[1] = actionCode.toByte()
        System.arraycopy(macBytes, 0, payload, 2, 6)
        scope.launch {
            sendFrame(RcspCodec.buildCustomCmd(nextSn(), payload))
            delay(450)
            sendFrame(RcspCodec.buildCustomQuery(nextSn(), OraimoCustomCmd.DUAL_DEVICE_INFO))
        }
    }

    fun setCustomToggle(cmdId: Int, enabled: Boolean) {
        _state.update { s ->
            when (cmdId) {
                OraimoCustomCmd.SPATIAL_AUDIO -> s.copy(spatialAudio = enabled)
                OraimoCustomCmd.ADAPTIVE_VOLUME -> s.copy(adaptiveVolume = enabled)
                OraimoCustomCmd.IN_EAR_DETECTION -> s.copy(inEarDetection = enabled)
                else -> s
            }
        }
        scope.launch {
            sendFrame(RcspCodec.buildCustomToggle(nextSn(), cmdId, enabled))
        }
    }

    // ── Read Loop & Packet Dispatch ──────────────────────────────

    private suspend fun readLoop(input: InputStream) {
        val buf = ByteArray(2048)
        while (currentCoroutineContext().isActive) {
            val n = input.read(buf)
            if (n <= 0) throw IOException("Remote device closed connection")
            handleRcspBytes(buf.copyOf(n))
        }
    }

    private suspend fun handleRcspBytes(chunk: ByteArray) {
        val frames = streamParser.feed(chunk)
        for (frame in frames) {
            processFrame(frame)
        }
    }

    private suspend fun processFrame(frame: RcspFrame) {
        if (frame.isCommand) {
            when (frame.opCode) {
                RcspOpcodes.NOTIFY_ADV_INFO -> parseNotifyAdvInfo(frame.payload)
                RcspOpcodes.UPDATE_SYS_INFO -> parseSysInfoPayload(frame.payload)
                RcspOpcodes.EXTRA_CUSTOM -> parseCustomCmdPayload(frame.payload)
                RcspOpcodes.REQUEST_ADV_OP -> {
                    scope.launch {
                        delay(40)
                        sendFrame(RcspCodec.buildGetAdvInfo(nextSn()))
                    }
                }
            }
            if (frame.needsResponse) {
                sendFrame(RcspCodec.buildAckResponse(frame.opCode, frame.sn, status = 0))
            }
        } else {
            if (frame.status != 0) return
            when (frame.opCode) {
                RcspOpcodes.GET_ADV_INFO -> parseAdvInfoResponse(frame.payload)
                RcspOpcodes.GET_SYS_INFO -> parseSysInfoPayload(frame.payload)
                RcspOpcodes.EXTRA_CUSTOM -> {
                    if (frame.payload.isNotEmpty()) parseCustomCmdPayload(frame.payload)
                }
            }
        }
    }

    // ── Response & Notification Parsers ──────────────────────────

    private fun parseAdvInfoResponse(payload: ByteArray) {
        val entries = RcspCodec.unpackLtvList(payload)
        _state.update { s ->
            var battery = s.battery
            var advName = s.advDeviceName
            var keys = s.keyGestures
            var gameMode = s.gameMode

            for (entry in entries) {
                val v = entry.value
                when (entry.type) {
                    0 -> {
                        if (v.isNotEmpty()) {
                            val b0 = v[0].toInt() and 0xFF
                            val lChg = (b0 ushr 7) == 1
                            val lPct = (b0 and 0x7F).coerceAtMost(100)
                            var rChg = battery.rightCharging
                            var rPct = battery.rightPercent
                            var cChg = battery.caseCharging
                            var cPct = battery.casePercent
                            if (v.size >= 2) {
                                val b1 = v[1].toInt() and 0xFF
                                rChg = (b1 ushr 7) == 1
                                rPct = (b1 and 0x7F).coerceAtMost(100)
                            }
                            if (v.size >= 3) {
                                val b2 = v[2].toInt() and 0xFF
                                cChg = (b2 ushr 7) == 1
                                cPct = (b2 and 0x7F).coerceAtMost(100)
                            }
                            battery = battery.copy(
                                leftPercent = lPct,
                                leftCharging = lChg,
                                rightPercent = rPct,
                                rightCharging = rChg,
                                casePercent = cPct,
                                caseCharging = cChg
                            )
                        }
                    }
                    1 -> {
                        if (v.isNotEmpty()) advName = String(v, StandardCharsets.UTF_8)
                    }
                    2 -> {
                        val parsed = mutableListOf<KeyGesture>()
                        var i = 0
                        while (i + 3 <= v.size) {
                            parsed.add(
                                KeyGesture(
                                    side = EarSide.fromCode(v[i].toInt() and 0xFF),
                                    action = TapAction.fromCode(v[i + 1].toInt() and 0xFF),
                                    function = KeyFunction.fromCode(v[i + 2].toInt() and 0xFF)
                                )
                            )
                            i += 3
                        }
                        if (parsed.isNotEmpty()) keys = parsed
                    }
                    5 -> {
                        if (v.isNotEmpty()) {
                            gameMode = (v[0].toInt() and 0xFF) == 2
                        }
                    }
                }
            }
            s.copy(
                battery = battery,
                advDeviceName = advName,
                keyGestures = keys,
                gameMode = gameMode
            )
        }
    }

    private fun parseNotifyAdvInfo(payload: ByteArray) {
        if (payload.size < 18) return
        val bL = payload[14].toInt() and 0xFF
        val bR = payload[15].toInt() and 0xFF
        val bC = payload[16].toInt() and 0xFF
        _state.update { s ->
            s.copy(
                battery = s.battery.copy(
                    leftCharging = (bL ushr 7) == 1,
                    leftPercent = (bL and 0x7F).coerceAtMost(100),
                    rightCharging = (bR ushr 7) == 1,
                    rightPercent = (bR and 0x7F).coerceAtMost(100),
                    caseCharging = (bC ushr 7) == 1,
                    casePercent = (bC and 0x7F).coerceAtMost(100)
                )
            )
        }
    }

    private fun parseSysInfoPayload(payload: ByteArray) {
        if (payload.size < 2) return
        val function = payload[0].toInt() and 0xFF
        if (function != 0xFF) return
        val attrs = RcspCodec.unpackLtvList(payload, offset = 1)

        _state.update { s ->
            var state = s
            for (attr in attrs) {
                val d = attr.value
                if (d.isEmpty()) continue
                when (attr.type) {
                    0 -> {
                        val pct = (d[0].toInt() and 0xFF).coerceAtMost(100)
                        state = state.copy(battery = state.battery.copy(singlePercent = pct))
                    }
                    4 -> {
                        val b0 = d[0].toInt() and 0xFF
                        val dynamic = (b0 and 0x80) != 0
                        val mode = b0 and 0x7F
                        val bands = if (dynamic && d.size >= 2) {
                            val count = (d[1].toInt() and 0xFF).coerceAtMost(d.size - 2)
                            List(count) { i -> d[2 + i].toInt().coerceIn(-10, 10) }
                        } else if (d.size >= 11) {
                            List(10) { i -> d[1 + i].toInt().coerceIn(-10, 10) }
                        } else {
                            state.eqState.bands
                        }
                        val padded = if (bands.size >= 10) bands.take(10) else bands + List(10 - bands.size) { 0 }
                        state = state.copy(
                            eqState = state.eqState.copy(
                                modeIndex = mode,
                                bands = padded
                            )
                        )
                    }
                    12 -> {
                        val count = d[0].toInt() and 0xFF
                        if (count in 5..12 && d.size >= 1 + count * 2) {
                            val freqs = List(count) { i -> RcspCodec.be2ToInt(d, 1 + i * 2) }
                            val activeCount = state.profile.activeEqBandCount
                            if (freqs.size >= activeCount && freqs.take(activeCount).all { it in 20..24000 }) {
                                state = state.copy(eqState = state.eqState.copy(freqsHz = freqs.take(activeCount)))
                            }
                        }
                    }
                    13 -> {
                        if (d.size >= 9) {
                            val vm = parseVoiceMode(d, 0)
                            state = state.copy(noiseMode = NoiseControlMode.fromCode(vm.mode))
                        }
                    }
                    14 -> {
                        val count = d[0].toInt() and 0xFF
                        if (count > 0 && d.size >= 1 + count * 9) {
                            val modes = List(count) { i -> parseVoiceMode(d, 1 + i * 9) }
                            state = state.copy(availableVoiceModes = modes)
                        }
                    }
                }
            }
            state
        }
    }

    private fun parseVoiceMode(data: ByteArray, offset: Int): VoiceModeInfo = VoiceModeInfo(
        mode = data[offset].toInt() and 0xFF,
        leftMax = RcspCodec.be2ToInt(data, offset + 1),
        rightMax = RcspCodec.be2ToInt(data, offset + 3),
        leftCur = RcspCodec.be2ToInt(data, offset + 5),
        rightCur = RcspCodec.be2ToInt(data, offset + 7)
    )

    private fun parseCustomCmdPayload(data: ByteArray) {
        if (data.isEmpty()) return
        val cmd = data[0].toInt() and 0xFF
        val boolVal = data.size >= 2 && (data[1].toInt() and 0xFF) == 2

        _state.update { s ->
            when (cmd) {
                OraimoCustomCmd.DUAL_DEVICE_SWITCH -> s.copy(dualDeviceEnabled = boolVal)
                OraimoCustomCmd.SPATIAL_AUDIO -> s.copy(spatialAudio = boolVal)
                OraimoCustomCmd.ADAPTIVE_VOLUME -> s.copy(adaptiveVolume = boolVal)
                OraimoCustomCmd.IN_EAR_DETECTION -> s.copy(inEarDetection = boolVal)
                OraimoCustomCmd.DEVICE_CAPABILITY -> {
                    if (data.size >= 2) {
                        s.copy(capabilities = DeviceCapabilities(data.copyOfRange(1, data.size)))
                    } else s
                }
                OraimoCustomCmd.DUAL_DEVICE_INFO -> parseDualDeviceInfo(s, data)
                else -> s
            }
        }
    }

    private fun parseDualDeviceInfo(state: DeviceState, data: ByteArray): DeviceState {
        if (data.size < 3) return state
        val subCmd = data[1].toInt() and 0xFF
        if (subCmd != 0 || data.size <= 3) return state

        val localName = localPhoneNameProvider()
        val entries = mutableListOf<DualDeviceEntry>()
        var idx = 3
        while (idx < data.size) {
            val entryLen = data[idx].toInt() and 0xFF
            val start = idx + 1
            if (entryLen < 7 || start + entryLen > data.size) break
            val mac = RcspCodec.parseMacBytes(data, start)
            val connected = (data[start + 6].toInt() and 0xFF) == 1
            val nameLen = entryLen - 7
            val name = if (nameLen > 0) {
                String(data, start + 7, nameLen, StandardCharsets.UTF_8).trim()
            } else {
                mac
            }
            val isThisPhone = !localName.isNullOrBlank() && localName.equals(name, ignoreCase = true)
            entries.add(
                DualDeviceEntry(
                    mac = mac,
                    name = name.ifBlank { mac },
                    connected = connected,
                    isThisPhone = isThisPhone
                )
            )
            idx = start + entryLen
        }
        return state.copy(dualDevices = entries)
    }

    private fun nextSn(): Int = (snCounter.getAndIncrement() and 0xFF).let { if (it == 0) 1 else it }

    private suspend fun sendFrame(frame: RcspFrame) {
        writeRaw(frame.encode())
    }

    private suspend fun writeRaw(bytes: ByteArray) {
        val os = outputStream ?: return
        writeMutex.withLock {
            os.write(bytes)
            os.flush()
        }
    }

    private fun closeSocketQuietly() {
        runCatching { outputStream?.close() }
        runCatching { socket?.close() }
        outputStream = null
        socket = null
    }
}
