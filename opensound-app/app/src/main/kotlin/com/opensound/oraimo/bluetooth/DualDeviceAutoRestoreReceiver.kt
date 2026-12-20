package com.opensound.oraimo.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.opensound.oraimo.protocol.JlAuthCipher
import com.opensound.oraimo.protocol.OraimoCustomCmd
import com.opensound.oraimo.protocol.OraimoDeviceCatalog
import com.opensound.oraimo.protocol.RcspCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Automatically re-applies Dual-Device (multipoint) ON in the background whenever a paired
 * device with saved Dual-Device preference connects over Bluetooth — even if OpenSound is closed.
 *
 * Some JieLi earbuds (such as OpenSnap N2) reset Dual-Device to OFF after sleeping in the case
 * or disconnecting. This lightweight receiver restores the user's preference in <1s without
 * requiring a persistent foreground service or opening the app.
 */
class DualDeviceAutoRestoreReceiver : BroadcastReceiver() {

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED) return

        val state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)
        if (state != BluetoothProfile.STATE_CONNECTED) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val device = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        } ?: return

        val mac = device.address?.uppercase() ?: return
        if (OraimoSppClient.activeSppMac == mac) return
        val prefs = context.getSharedPreferences("opensound_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("dual_pref_$mac", false)) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Brief settle window so the earbud's SPP service is ready right after A2DP connects
                delay(700)
                if (OraimoSppClient.activeSppMac == mac) return@launch
                restoreDualDeviceOnDevice(device, prefs, mac)
            } catch (_: Throwable) {
                // Best-effort silent background restore
            } finally {
                pendingResult.finish()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun restoreDualDeviceOnDevice(
        device: BluetoothDevice,
        prefs: android.content.SharedPreferences,
        mac: String
    ) {
        val cached = prefs.getString("spp_route_$mac", null)?.split("|")?.let { parts ->
            if (parts.size == 2) CachedSppRoute(parts[0], parts[1] == "1") else null
        }

        val candidates = buildList {
            if (cached != null) {
                runCatching { UUID.fromString(cached.uuid) }.getOrNull()?.let { add(it to cached.secure) }
            }
            add(UUID.fromString(OraimoDeviceCatalog.UUID_SPP) to true)
            add(UUID.fromString(OraimoDeviceCatalog.UUID_SPP) to false)
            add(UUID.fromString(OraimoDeviceCatalog.UUID_JIELI_SPP) to true)
            add(UUID.fromString(OraimoDeviceCatalog.UUID_ORAIMO_SPP) to true)
        }.distinct()

        var socket: android.bluetooth.BluetoothSocket? = null
        for ((uuid, secure) in candidates) {
            val s = runCatching {
                val sock = if (secure) {
                    device.createRfcommSocketToServiceRecord(uuid)
                } else {
                    device.createInsecureRfcommSocketToServiceRecord(uuid)
                }
                sock.connect()
                sock
            }.getOrNull()
            if (s != null) {
                socket = s
                prefs.edit().putString("spp_route_$mac", "$uuid|${if (secure) "1" else "0"}").apply()
                break
            }
        }

        val activeSocket = socket ?: return
        try {
            val input = activeSocket.inputStream
            val output = activeSocket.outputStream

            // Fast JieLi auth handshake
            val challenge = JlAuthCipher.getRandomAuthData()
            output.write(JlAuthCipher.RESET_AUTH_CMD)
            output.flush()
            delay(20)
            output.write(challenge)
            output.flush()

            val buf = ByteArray(512)
            var acc = ByteArray(0)
            val deadline = System.currentTimeMillis() + 2000L
            var authed = false
            while (System.currentTimeMillis() < deadline && !authed) {
                if (input.available() <= 0) {
                    delay(12)
                    continue
                }
                val n = input.read(buf)
                if (n <= 0) break
                acc += buf.copyOf(n)
                var pos = 0
                while (pos < acc.size) {
                    val rem = acc.size - pos
                    val b0 = acc[pos].toInt() and 0xFF
                    if (b0 == 0x01 && rem >= 17) {
                        pos += 17
                        output.write(JlAuthCipher.AUTH_OK_DATA)
                        output.flush()
                        continue
                    }
                    if (b0 == 0x00 && rem >= 17) {
                        val devChallenge = acc.copyOfRange(pos, pos + 17)
                        pos += 17
                        output.write(JlAuthCipher.getEncryptedAuthData(devChallenge))
                        output.flush()
                        continue
                    }
                    if (b0 == 0x02 && rem >= 5) {
                        val slice = acc.copyOfRange(pos, pos + 5)
                        pos += 5
                        if (slice.contentEquals(JlAuthCipher.AUTH_OK_DATA)) authed = true
                        continue
                    }
                    if ((b0 == 0x00 || b0 == 0x01) && rem < 17) break
                    if (b0 == 0x02 && rem < 5) break
                    pos += 1
                }
                acc = if (pos < acc.size) acc.copyOfRange(pos, acc.size) else ByteArray(0)
            }

            // Re-enable Dual-Device ON ([0x0A, 0x02])
            val cmd = RcspCodec.buildCustomToggle(sn = 1, cmdId = OraimoCustomCmd.DUAL_DEVICE_SWITCH, enabled = true)
            output.write(cmd.encode())
            output.flush()
            delay(180)
        } finally {
            runCatching { activeSocket.close() }
        }
    }
}
