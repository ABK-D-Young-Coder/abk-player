package com.example.playback

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqBandState(
    val bandIndex: Short,
    val centerFreqHz: Int,
    val levelMb: Short,
    val minLevelMb: Short,
    val maxLevelMb: Short
)

data class AudioEnhancementState(
    val isAttached: Boolean = false,
    val isEqSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val bands: List<EqBandState> = emptyList(),
    val presets: List<String> = emptyList(),
    val selectedPresetIndex: Int = -1,
    val bassBoostSupported: Boolean = false,
    val bassStrength: Int = 0, // 0..1000
    val virtualizerSupported: Boolean = false,
    val virtualizerStrength: Int = 0, // 0..1000
    val outputDeviceName: String = "Device Speaker",
    val statusMessage: String? = null
)

class AudioEnhancementManager(private val context: Context) {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var attachedSessionId: Int = 0

    private val _state = MutableStateFlow(AudioEnhancementState())
    val state: StateFlow<AudioEnhancementState> = _state.asStateFlow()

    fun refreshOutputDeviceInfo() {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val label = if (audioManager != null) {
            val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val preferred = outputs.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_HDMI
            } ?: outputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }

            when (preferred?.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER ->
                    "Bluetooth (${preferred.productName ?: "Audio"})"
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired Headphones"
                AudioDeviceInfo.TYPE_USB_HEADSET,
                AudioDeviceInfo.TYPE_USB_DEVICE -> "USB Audio"
                AudioDeviceInfo.TYPE_HDMI -> "HDMI Output"
                else -> "Phone Speaker"
            }
        } else {
            "Phone Speaker"
        }
        _state.value = _state.value.copy(outputDeviceName = label)
    }

    fun attachToSession(audioSessionId: Int) {
        refreshOutputDeviceInfo()
        if (audioSessionId <= 0) {
            _state.value = _state.value.copy(
                isAttached = false,
                statusMessage = "Start audio playback to inspect and adjust device audio effects."
            )
            return
        }
        if (attachedSessionId == audioSessionId && equalizer != null) return

        releaseEffects()
        attachedSessionId = audioSessionId

        var eqSupported = false
        val bandsList = mutableListOf<EqBandState>()
        val presetsList = mutableListOf<String>()

        runCatching {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            val numBands = eq.numberOfBands
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0) ?: (-1500).toShort()
            val maxMb = range.getOrNull(1) ?: 1500.toShort()
            if (numBands > 0) {
                eqSupported = true
                for (i in 0 until numBands) {
                    val idx = i.toShort()
                    bandsList.add(
                        EqBandState(
                            bandIndex = idx,
                            centerFreqHz = eq.getCenterFreq(idx) / 1000,
                            levelMb = eq.getBandLevel(idx),
                            minLevelMb = minMb,
                            maxLevelMb = maxMb
                        )
                    )
                }
                val presetCount = eq.numberOfPresets
                for (p in 0 until presetCount) {
                    presetsList.add(eq.getPresetName(p.toShort()))
                }
            }
        }

        var bassSupported = false
        runCatching {
            val bb = BassBoost(0, audioSessionId)
            if (bb.strengthSupported) {
                bassBoost = bb
                bassSupported = true
            } else {
                bb.release()
            }
        }

        var virtSupported = false
        runCatching {
            val virt = Virtualizer(0, audioSessionId)
            if (virt.strengthSupported) {
                virtualizer = virt
                virtSupported = true
            } else {
                virt.release()
            }
        }

        val currentEnabled = _state.value.isEnabled
        applyEnabledState(currentEnabled)

        _state.value = _state.value.copy(
            isAttached = true,
            isEqSupported = eqSupported,
            bands = bandsList,
            presets = presetsList,
            bassBoostSupported = bassSupported,
            virtualizerSupported = virtSupported,
            statusMessage = if (!eqSupported && !bassSupported && !virtSupported) {
                "Hardware audio effects are not supported on this device/emulator."
            } else null
        )
    }

    fun setEffectsEnabled(enabled: Boolean) {
        applyEnabledState(enabled)
        _state.value = _state.value.copy(isEnabled = enabled)
    }

    private fun applyEnabledState(enabled: Boolean) {
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled }
        runCatching { virtualizer?.enabled = enabled }
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        val eq = equalizer ?: return
        runCatching {
            eq.setBandLevel(bandIndex, levelMb)
            val updatedBands = _state.value.bands.map {
                if (it.bandIndex == bandIndex) it.copy(levelMb = levelMb) else it
            }
            _state.value = _state.value.copy(
                bands = updatedBands,
                selectedPresetIndex = -1
            )
        }
    }

    fun usePreset(presetIndex: Int) {
        val eq = equalizer ?: return
        if (presetIndex !in _state.value.presets.indices) return
        runCatching {
            eq.usePreset(presetIndex.toShort())
            val updatedBands = _state.value.bands.map { band ->
                band.copy(levelMb = eq.getBandLevel(band.bandIndex))
            }
            _state.value = _state.value.copy(
                bands = updatedBands,
                selectedPresetIndex = presetIndex
            )
        }
    }

    fun setBassStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            bassBoost?.setStrength(clamped.toShort())
            _state.value = _state.value.copy(bassStrength = clamped)
        }
    }

    fun setVirtualizerStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        runCatching {
            virtualizer?.setStrength(clamped.toShort())
            _state.value = _state.value.copy(virtualizerStrength = clamped)
        }
    }

    fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        attachedSessionId = 0
    }
}
