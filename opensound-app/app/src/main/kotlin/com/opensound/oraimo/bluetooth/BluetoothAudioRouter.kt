package com.opensound.oraimo.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks real Bluetooth A2DP (media audio) and HFP (call audio) profile connections
 * and attempts to connect them automatically when the user connects a device in OpenSound.
 *
 * Opening a Classic SPP control socket alone does NOT route media audio to earbuds —
 * Android requires the A2DP/HFP profiles to be connected as well.
 */
@SuppressLint("MissingPermission")
class BluetoothAudioRouter(
    private val context: Context,
    private val adapterProvider: () -> BluetoothAdapter?
) {
    @Volatile
    private var a2dpProxy: BluetoothA2dp? = null

    @Volatile
    private var headsetProxy: BluetoothHeadset? = null

    private val _a2dpConnectedAddresses = MutableStateFlow<Set<String>>(emptySet())
    val a2dpConnectedAddresses: StateFlow<Set<String>> = _a2dpConnectedAddresses.asStateFlow()

    private var receiverRegistered = false

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            when (profile) {
                BluetoothProfile.A2DP -> a2dpProxy = proxy as? BluetoothA2dp
                BluetoothProfile.HEADSET -> headsetProxy = proxy as? BluetoothHeadset
            }
            refreshConnectedAudioDevices()
        }

        override fun onServiceDisconnected(profile: Int) {
            when (profile) {
                BluetoothProfile.A2DP -> a2dpProxy = null
                BluetoothProfile.HEADSET -> headsetProxy = null
            }
            refreshConnectedAudioDevices()
        }
    }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action == BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED ||
                action == BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED ||
                action == BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED
            ) {
                refreshConnectedAudioDevices()
            }
        }
    }

    fun start() {
        val adapter = adapterProvider()
        if (adapter != null) {
            runCatching { adapter.getProfileProxy(context, profileListener, BluetoothProfile.A2DP) }
            runCatching { adapter.getProfileProxy(context, profileListener, BluetoothProfile.HEADSET) }
        }
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
                addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED)
                addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(stateReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                context.registerReceiver(stateReceiver, filter)
            }
            receiverRegistered = true
        }
        refreshConnectedAudioDevices()
    }

    fun refreshConnectedAudioDevices() {
        val connected = mutableSetOf<String>()
        runCatching {
            a2dpProxy?.connectedDevices?.forEach { dev ->
                dev.address?.let { connected.add(it.uppercase()) }
            }
        }
        // Fallback: if A2DP proxy isn't bound yet, check headset proxy or reflection isConnected()
        if (connected.isEmpty()) {
            runCatching {
                headsetProxy?.connectedDevices?.forEach { dev ->
                    dev.address?.let { connected.add(it.uppercase()) }
                }
            }
        }
        _a2dpConnectedAddresses.value = connected
    }

    fun isAudioConnected(address: String): Boolean {
        if (address.isBlank()) return false
        val upper = address.uppercase()
        if (_a2dpConnectedAddresses.value.contains(upper)) return true
        val dev = runCatching { adapterProvider()?.getRemoteDevice(address) }.getOrNull() ?: return false
        val a2dpState = runCatching { a2dpProxy?.getConnectionState(dev) }.getOrNull()
        return a2dpState == BluetoothProfile.STATE_CONNECTED
    }

    /**
     * Attempts to connect A2DP (media) and HFP (calls) profiles via BluetoothA2dp/BluetoothHeadset
     * `connect(BluetoothDevice)`, matching the official Oraimo Sound / JieLi BluetoothBrEdr flow.
     *
     * Returns true if audio is already connected or the profile connect call was accepted.
     * Returns false if Android restricted hidden-API invocation (the UI will guide the user
     * with a one-tap button to Bluetooth settings).
     */
    fun ensureAudioConnected(device: BluetoothDevice): Boolean {
        if (isAudioConnected(device.address)) return true

        var a2dpRequested = false
        val a2dp = a2dpProxy
        if (a2dp != null) {
            a2dpRequested = invokeProfileConnect(a2dp, device)
        }
        val hfp = headsetProxy
        if (hfp != null) {
            invokeProfileConnect(hfp, device)
        }
        refreshConnectedAudioDevices()
        return a2dpRequested || isAudioConnected(device.address)
    }

    private fun invokeProfileConnect(proxy: Any, device: BluetoothDevice): Boolean {
        return runCatching {
            val method = proxy.javaClass.getMethod("connect", BluetoothDevice::class.java)
            method.isAccessible = true
            (method.invoke(proxy, device) as? Boolean) == true
        }.getOrDefault(false)
    }

    fun stop() {
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(stateReceiver) }
            receiverRegistered = false
        }
        val adapter = adapterProvider()
        if (adapter != null) {
            a2dpProxy?.let { runCatching { adapter.closeProfileProxy(BluetoothProfile.A2DP, it) } }
            headsetProxy?.let { runCatching { adapter.closeProfileProxy(BluetoothProfile.HEADSET, it) } }
        }
        a2dpProxy = null
        headsetProxy = null
    }
}
