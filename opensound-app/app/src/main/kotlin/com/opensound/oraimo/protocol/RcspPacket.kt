package com.opensound.oraimo.protocol

import java.io.ByteArrayOutputStream

/**
 * JieLi RCSP framing, LTV/Attr encoding, and command builders for Oraimo devices.
 */
object RcspOpcodes {
    const val GET_TARGET_INFO = 0x03
    const val GET_SYS_INFO = 0x07
    const val SET_SYS_INFO = 0x08
    const val UPDATE_SYS_INFO = 0x09
    const val SET_ADV_INFO = 0xC0
    const val GET_ADV_INFO = 0xC1
    const val NOTIFY_ADV_INFO = 0xC2
    const val SET_NOTIFY_ADV_INFO = 0xC3
    const val REQUEST_ADV_OP = 0xC4
    const val EXTRA_CUSTOM = 0xFF
}

object OraimoCustomCmd {
    const val NOISE_LEVEL_ADJUST = 0x03
    const val CHAT_MODE = 0x07
    const val WIDE_AREA_TAP = 0x09
    const val DUAL_DEVICE_SWITCH = 0x0A
    const val LONG_BATTERY_MODE = 0x0F
    const val SPATIAL_AUDIO = 0x10
    const val VOICE_PROMPT = 0x13
    const val ADAPTIVE_VOLUME = 0x18
    const val DUAL_DEVICE_INFO = 0x19
    const val TONE_VOLUME = 0x1B
    const val LDAC_MODE = 0x1C
    const val IN_EAR_DETECTION = 0x1D
    const val VOICE_CONTROL = 0x1E
    const val DEVICE_CAPABILITY = 0x21
}

data class RcspFrame(
    val isCommand: Boolean,
    val needsResponse: Boolean,
    val opCode: Int,
    val sn: Int,
    val status: Int = 0,
    val payload: ByteArray
) {
    fun encode(): ByteArray {
        val flags = (if (isCommand) 0x80 else 0x00) or (if (needsResponse) 0x40 else 0x00)
        val paramLen = if (isCommand) 1 + payload.size else 2 + payload.size
        val out = ByteArray(paramLen + 8)
        out[0] = 0xFE.toByte()
        out[1] = 0xDC.toByte()
        out[2] = 0xBA.toByte()
        out[3] = flags.toByte()
        out[4] = (opCode and 0xFF).toByte()
        out[5] = ((paramLen ushr 8) and 0xFF).toByte()
        out[6] = (paramLen and 0xFF).toByte()
        var idx = 7
        if (isCommand) {
            out[idx++] = (sn and 0xFF).toByte()
        } else {
            out[idx++] = (status and 0xFF).toByte()
            out[idx++] = (sn and 0xFF).toByte()
        }
        if (payload.isNotEmpty()) {
            System.arraycopy(payload, 0, out, idx, payload.size)
            idx += payload.size
        }
        out[idx] = 0xEF.toByte()
        return out
    }
}

data class LtvEntry(val type: Int, val value: ByteArray)

object RcspCodec {

    fun packLtv(type: Int, value: ByteArray): ByteArray {
        val out = ByteArray(value.size + 2)
        out[0] = ((value.size + 1) and 0xFF).toByte()
        out[1] = (type and 0xFF).toByte()
        System.arraycopy(value, 0, out, 2, value.size)
        return out
    }

    fun unpackLtvList(data: ByteArray, offset: Int = 0): List<LtvEntry> {
        val result = mutableListOf<LtvEntry>()
        var i = offset
        while (i + 2 <= data.size) {
            val len = data[i].toInt() and 0xFF
            if (len < 1 || i + 1 + len > data.size) break
            val type = data[i + 1].toInt() and 0xFF
            val valueLen = len - 1
            val value = if (valueLen > 0) data.copyOfRange(i + 2, i + 2 + valueLen) else ByteArray(0)
            result.add(LtvEntry(type, value))
            i += 1 + len
        }
        return result
    }

    fun intToBe4(v: Int): ByteArray = byteArrayOf(
        ((v ushr 24) and 0xFF).toByte(),
        ((v ushr 16) and 0xFF).toByte(),
        ((v ushr 8) and 0xFF).toByte(),
        (v and 0xFF).toByte()
    )

    fun intToBe2(v: Int): ByteArray = byteArrayOf(
        ((v ushr 8) and 0xFF).toByte(),
        (v and 0xFF).toByte()
    )

    fun be2ToInt(data: ByteArray, offset: Int): Int {
        if (offset + 2 > data.size) return 0
        return ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)
    }

    fun parseMacBytes(data: ByteArray, offset: Int): String {
        if (offset + 6 > data.size) return ""
        return (0 until 6).joinToString(":") { i ->
            "%02X".format(data[offset + i].toInt() and 0xFF)
        }
    }

    fun macStringToBytes(mac: String): ByteArray {
        val parts = mac.split(":")
        require(parts.size == 6) { "Invalid MAC: $mac" }
        return ByteArray(6) { parts[it].toInt(16).toByte() }
    }

    fun toHex(bytes: ByteArray): String =
        bytes.joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }

    // ── Command Builders ─────────────────────────────────────────

    fun buildGetAdvInfo(sn: Int, mask: Int = -1): RcspFrame =
        RcspFrame(true, true, RcspOpcodes.GET_ADV_INFO, sn, payload = intToBe4(mask))

    fun buildSetAdvInfo(sn: Int, ltvType: Int, value: ByteArray): RcspFrame =
        RcspFrame(true, true, RcspOpcodes.SET_ADV_INFO, sn, payload = packLtv(ltvType, value))

    fun buildControlAdvBroadcast(sn: Int, enable: Boolean): RcspFrame =
        RcspFrame(true, true, RcspOpcodes.SET_NOTIFY_ADV_INFO, sn, payload = byteArrayOf(if (enable) 1 else 0))

    fun buildGetSysInfo(sn: Int, function: Int = 0xFF, mask: Int): RcspFrame {
        val payload = ByteArray(5)
        payload[0] = (function and 0xFF).toByte()
        System.arraycopy(intToBe4(mask), 0, payload, 1, 4)
        return RcspFrame(true, true, RcspOpcodes.GET_SYS_INFO, sn, payload = payload)
    }

    fun buildSetSysInfo(sn: Int, function: Int = 0xFF, attrType: Int, attrData: ByteArray): RcspFrame {
        val ltv = packLtv(attrType, attrData)
        val payload = ByteArray(1 + ltv.size)
        payload[0] = (function and 0xFF).toByte()
        System.arraycopy(ltv, 0, payload, 1, ltv.size)
        return RcspFrame(true, true, RcspOpcodes.SET_SYS_INFO, sn, payload = payload)
    }

    /**
     * Always encodes the fixed 11-byte format `[mode, b0..b9]` (dynamic = false),
     * matching the official Oraimo Sound implementation (`EqualizerActivity.java:221`).
     */
    fun buildSetEq(sn: Int, mode: Int, gains: List<Int>): RcspFrame {
        val attrData = ByteArray(11)
        attrData[0] = (mode and 0x7F).toByte()
        for (i in 0 until 10) {
            attrData[1 + i] = gains.getOrElse(i) { 0 }.coerceIn(-10, 10).toByte()
        }
        return buildSetSysInfo(sn, 0xFF, 4, attrData)
    }

    fun buildSetVoiceMode(sn: Int, voiceMode: VoiceModeInfo): RcspFrame {
        val data = ByteArray(9)
        data[0] = (voiceMode.mode and 0xFF).toByte()
        System.arraycopy(intToBe2(voiceMode.leftMax), 0, data, 1, 2)
        System.arraycopy(intToBe2(voiceMode.rightMax), 0, data, 3, 2)
        System.arraycopy(intToBe2(voiceMode.leftCur), 0, data, 5, 2)
        System.arraycopy(intToBe2(voiceMode.rightCur), 0, data, 7, 2)
        return buildSetSysInfo(sn, 0xFF, 13, data)
    }

    fun buildSetKeySettings(sn: Int, keys: List<KeyGesture>): RcspFrame {
        val bos = ByteArrayOutputStream()
        for (k in keys) {
            bos.write(k.side.code and 0xFF)
            bos.write(k.action.code and 0xFF)
            bos.write(k.function.code and 0xFF)
        }
        return buildSetAdvInfo(sn, 2, bos.toByteArray())
    }

    fun buildSetGameMode(sn: Int, enabled: Boolean): RcspFrame =
        buildSetAdvInfo(sn, 5, byteArrayOf(if (enabled) 2 else 1))

    fun buildSetDeviceName(sn: Int, name: String): RcspFrame =
        buildSetAdvInfo(sn, 1, name.toByteArray(Charsets.UTF_8))

    fun buildCustomCmd(sn: Int, data: ByteArray, needsResponse: Boolean = true): RcspFrame =
        RcspFrame(true, needsResponse, RcspOpcodes.EXTRA_CUSTOM, sn, payload = data)

    fun buildCustomToggle(sn: Int, cmdId: Int, enabled: Boolean): RcspFrame =
        buildCustomCmd(sn, byteArrayOf(cmdId.toByte(), if (enabled) 2 else 1))

    fun buildCustomQuery(sn: Int, cmdId: Int): RcspFrame =
        buildCustomCmd(sn, byteArrayOf(cmdId.toByte(), 0))

    fun buildAckResponse(opCode: Int, sn: Int, status: Int = 0, payload: ByteArray = ByteArray(0)): RcspFrame =
        RcspFrame(isCommand = false, needsResponse = false, opCode = opCode, sn = sn, status = status, payload = payload)
}

/**
 * Incremental byte-stream framer for JieLi RCSP packets (`FE DC BA ... EF`).
 */
class RcspStreamParser {
    private val buffer = ByteArrayOutputStream()

    fun feed(chunk: ByteArray): List<RcspFrame> {
        buffer.write(chunk)
        val frames = mutableListOf<RcspFrame>()
        val data = buffer.toByteArray()
        var pos = 0

        while (pos < data.size) {
            val start = findHeader(data, pos)
            if (start < 0) {
                pos = (data.size - 2).coerceAtLeast(pos)
                break
            }
            pos = start
            if (pos + 8 > data.size) break

            val flags = data[pos + 3].toInt() and 0xFF
            val opCode = data[pos + 4].toInt() and 0xFF
            val paramLen = ((data[pos + 5].toInt() and 0xFF) shl 8) or (data[pos + 6].toInt() and 0xFF)
            val totalLen = paramLen + 8

            if (paramLen > 4096) {
                pos += 3
                continue
            }
            if (pos + totalLen > data.size) break

            if ((data[pos + totalLen - 1].toInt() and 0xFF) != 0xEF) {
                pos += 3
                continue
            }

            val isCommand = (flags and 0x80) != 0
            val needsResponse = (flags and 0x40) != 0

            if (isCommand && paramLen >= 1) {
                val sn = data[pos + 7].toInt() and 0xFF
                val payload = if (paramLen > 1) data.copyOfRange(pos + 8, pos + 7 + paramLen) else ByteArray(0)
                frames.add(RcspFrame(true, needsResponse, opCode, sn, 0, payload))
            } else if (!isCommand && paramLen >= 2) {
                val status = data[pos + 7].toInt() and 0xFF
                val sn = data[pos + 8].toInt() and 0xFF
                val payload = if (paramLen > 2) data.copyOfRange(pos + 9, pos + 7 + paramLen) else ByteArray(0)
                frames.add(RcspFrame(false, false, opCode, sn, status, payload))
            }
            pos += totalLen
        }

        buffer.reset()
        if (pos < data.size) {
            buffer.write(data, pos, data.size - pos)
        }
        return frames
    }

    fun clear() = buffer.reset()

    private fun findHeader(data: ByteArray, from: Int): Int {
        for (i in from..data.size - 3) {
            if ((data[i].toInt() and 0xFF) == 0xFE &&
                (data[i + 1].toInt() and 0xFF) == 0xDC &&
                (data[i + 2].toInt() and 0xFF) == 0xBA
            ) {
                return i
            }
        }
        return -1
    }
}
