package com.drivedash.launcher.core.contracts

import kotlinx.coroutines.flow.StateFlow

/**
 * Contracts for future hardware & media integrations. Implementations can be placed in
 * dedicated feature modules and wired into [DefaultTelemetryBus] / [ModuleRegistry]
 * without modifying the launcher shell.
 */

/**
 * Future Bluetooth ELM327 (SPP / BLE) OBD2 reader contract.
 * Standard PIDs to poll:
 *  - 0x0C: Engine RPM ((256*A + B) / 4)
 *  - 0x0D: Vehicle speed (km/h)
 *  - 0x05: Engine coolant temp (A - 40 °C)
 *  - 0x11: Throttle position (A * 100 / 255 %)
 *  - 0x2F: Fuel tank level (A * 100 / 255 %)
 *  - AT RV: Battery voltage (V)
 */
interface Obd2AdapterContract : TelemetrySource {
  val telemetry: StateFlow<Obd2Telemetry>

  suspend fun scanPairedDevices(): List<String>
  suspend fun connect(deviceAddress: String): Result<Unit>
  suspend fun disconnect()
}

data class MediaTrackInfo(
  val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationMs: Long,
  val uriString: String,
)

data class MediaPlaybackState(
  val currentTrack: MediaTrackInfo? = null,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0L,
  val shuffleEnabled: Boolean = false,
  val repeatEnabled: Boolean = false,
)

/**
 * Future local MP3 / USB audio player contract (e.g., backed by AndroidX Media3 ExoPlayer).
 */
interface LocalMediaPlayerContract {
  val playbackState: StateFlow<MediaPlaybackState>
  val library: StateFlow<List<MediaTrackInfo>>

  suspend fun rescanFolders(paths: List<String>)
  fun playTrack(trackId: String)
  fun togglePlayPause()
  fun skipNext()
  fun skipPrevious()
  fun seekTo(positionMs: Long)
}

enum class RadioBand {
  FM,
  AM,
  DAB,
}

data class RadioState(
  val band: RadioBand = RadioBand.FM,
  val frequencyKhz: Int = 98500,
  val stationName: String = "",
  val rdsText: String = "",
  val isMuted: Boolean = false,
  val presetsKhz: List<Int> = emptyList(),
)

/**
 * Future hardware FM / AM / DAB radio tuner contract for Android head units.
 */
interface RadioTunerContract {
  val radioState: StateFlow<RadioState>

  fun setBand(band: RadioBand)
  fun tuneTo(frequencyKhz: Int)
  fun seekUp()
  fun seekDown()
  fun savePreset(slotIndex: Int)
  fun toggleMute()
}

enum class CallState {
  IDLE,
  RINGING,
  DIALING,
  ACTIVE,
}

data class PhoneState(
  val isConnected: Boolean = false,
  val deviceName: String? = null,
  val callState: CallState = CallState.IDLE,
  val remoteDisplayName: String? = null,
  val remoteNumber: String? = null,
  val callDurationSeconds: Int = 0,
  val isMuted: Boolean = false,
)

/**
 * Future Bluetooth HFP hands-free phone integration contract.
 */
interface HandsFreePhoneContract {
  val phoneState: StateFlow<PhoneState>

  fun dial(number: String)
  fun answerCall()
  fun hangUp()
  fun toggleMute()
}
