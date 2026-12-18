package com.opensound.oraimo.bluetooth

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class FinderChannel(val label: String) {
    BOTH("Both"),
    LEFT("Left"),
    RIGHT("Right")
}

/**
 * Local A2DP stereo chime player for Find My Earbuds.
 *
 * Matches the official Oraimo Sound implementation (`other/n.java`):
 * Oraimo JieLi earbuds do not play an internal sound on RCSP SearchDev (0x19) — that opcode
 * only boosts gain and fails to restore it. Instead, the app plays a loud looping stereo-panned
 * high-frequency sonar chirp over `STREAM_MUSIC`, saves the user's original media volume before
 * boosting, and unconditionally restores the exact saved volume on stop, disconnect, or exit.
 */
class EarbudFinderAudio(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _isRinging = MutableStateFlow(false)
    val isRinging: StateFlow<Boolean> = _isRinging.asStateFlow()

    private val _activeChannel = MutableStateFlow(FinderChannel.BOTH)
    val activeChannel: StateFlow<FinderChannel> = _activeChannel.asStateFlow()

    @Volatile
    private var playJob: Job? = null

    @Volatile
    private var savedVolume: Int? = null

    @Volatile
    private var focusRequest: AudioFocusRequest? = null

    @Synchronized
    fun start(channel: FinderChannel = FinderChannel.BOTH) {
        if (_isRinging.value && _activeChannel.value == channel) return
        // If switching channel while already ringing, keep the original saved volume!
        val alreadySaved = savedVolume != null
        stopPlaybackOnly()

        _activeChannel.value = channel
        _isRinging.value = true

        if (!alreadySaved) {
            savedVolume = runCatching {
                audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            }.getOrNull()
        }

        requestAudioFocus()
        runCatching {
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            // Use ~88% of max volume — unmistakably audible across a room without harsh clipping
            val targetVol = (maxVol * 0.88f).toInt().coerceIn(1, maxVol)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
        }

        val pcmBuffer = buildSonarPatternPcm(channel)
        playJob = scope.launch {
            var track: AudioTrack? = null
            try {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_STEREO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(maxOf(minBuf, pcmBuffer.size * 2))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()
                while (isActive) {
                    val written = track.write(pcmBuffer, 0, pcmBuffer.size)
                    if (written < 0) break
                }
            } catch (_: Throwable) {
                // Handled in finally
            } finally {
                runCatching {
                    track?.pause()
                    track?.flush()
                    track?.stop()
                    track?.release()
                }
            }
        }
    }

    @Synchronized
    fun stop() {
        stopPlaybackOnly()
        _isRinging.value = false
        restoreVolumeAndFocus()
    }

    fun destroy() {
        stop()
        scope.cancel()
    }

    private fun stopPlaybackOnly() {
        playJob?.cancel()
        playJob = null
    }

    private fun requestAudioFocus() {
        if (focusRequest != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attrs)
            .build()
        focusRequest = req
        runCatching { audioManager.requestAudioFocus(req) }
    }

    private fun restoreVolumeAndFocus() {
        val original = savedVolume
        savedVolume = null
        if (original != null) {
            runCatching {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, original, 0)
            }
        }
        val req = focusRequest
        focusRequest = null
        if (req != null) {
            runCatching { audioManager.abandonAudioFocusRequest(req) }
        }
    }

    /**
     * Synthesizes a 1.2-second rhythmic high-pitch triple sonar chirp (2800Hz -> 3400Hz)
     * with smooth attack/decay envelopes, hard-panned to Left, Right, or Both stereo channels.
     */
    private fun buildSonarPatternPcm(channel: FinderChannel): ShortArray {
        val totalFrames = (SAMPLE_RATE * 1.25).toInt()
        val stereo = ShortArray(totalFrames * 2)
        val leftGain = if (channel == FinderChannel.RIGHT) 0.0 else 1.0
        val rightGain = if (channel == FinderChannel.LEFT) 0.0 else 1.0

        // Three crisp chirps at 0ms, 180ms, 360ms, followed by silence pause
        val chirpStartsSec = doubleArrayOf(0.02, 0.22, 0.42)
        val chirpDurationSec = 0.13
        val freqsHz = doubleArrayOf(2800.0, 3200.0, 3600.0)

        for (i in 0 until totalFrames) {
            val t = i.toDouble() / SAMPLE_RATE
            var sample = 0.0
            for (c in chirpStartsSec.indices) {
                val localT = t - chirpStartsSec[c]
                if (localT in 0.0..chirpDurationSec) {
                    val norm = localT / chirpDurationSec
                    // Smooth raised-cosine envelope prevents clicks
                    val env = sin(PI * norm)
                    val freq = freqsHz[c]
                    sample = (sin(2.0 * PI * freq * localT) * 0.72 +
                        sin(2.0 * PI * (freq * 1.5) * localT) * 0.20) * env
                    break
                }
            }
            val pcmL = (sample * leftGain * 30000.0).toInt().coerceIn(-32767, 32767).toShort()
            val pcmR = (sample * rightGain * 30000.0).toInt().coerceIn(-32767, 32767).toShort()
            stereo[i * 2] = pcmL
            stereo[i * 2 + 1] = pcmR
        }
        return stereo
    }

    companion object {
        private const val SAMPLE_RATE = 44100
    }
}
