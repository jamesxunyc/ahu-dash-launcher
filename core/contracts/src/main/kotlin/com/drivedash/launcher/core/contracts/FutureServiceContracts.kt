package com.drivedash.launcher.core.contracts

import kotlinx.coroutines.flow.StateFlow

/**
 * Contracts for hardware & media integrations. Concrete implementations live in
 * dedicated feature modules (`:feature:obd2`, `:feature:mp3`, `:feature:radio`,
 * `:feature:phone`) and are wired into [DefaultTelemetryBus] / [ModuleRegistry].
 */

data class PairedBluetoothDevice(
  val name: String,
  val address: String,
  val isLikelyObd2: Boolean = false,
)

/**
 * Bluetooth ELM327 (SPP / RFCOMM) OBD2 reader contract.
 * Standard PIDs polled:
 *  - 0x0C: Engine RPM ((256*A + B) / 4)
 *  - 0x0D: Vehicle speed (km/h)
 *  - 0x05: Engine coolant temp (A - 40 °C)
 *  - 0x11: Throttle position (A * 100 / 255 %)
 *  - 0x04: Calculated engine load (A * 100 / 255 %)
 *  - 0x2F: Fuel tank level (A * 100 / 255 %)
 *  - AT RV: Battery voltage (V)
 *  - Mode 03 / 04: Read / Clear DTCs
 */
interface Obd2AdapterContract : TelemetrySource {
  val telemetry: StateFlow<Obd2Telemetry>
  val pairedDevices: StateFlow<List<PairedBluetoothDevice>>
  val hasBluetoothPermission: StateFlow<Boolean>
  val connectedAddress: StateFlow<String?>

  suspend fun scanPairedDevices(): List<String>
  suspend fun refreshPairedDevices(): List<PairedBluetoothDevice>
  suspend fun connect(deviceAddress: String): Result<Unit>
  suspend fun disconnect()
  suspend fun readDtcs(): Result<List<String>>
  suspend fun clearDtcs(): Result<Unit>
}

enum class RepeatMode {
  OFF,
  ALL,
  ONE,
}

data class MediaTrackInfo(
  val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val durationMs: Long,
  val uriString: String,
  val folder: String = "",
)

data class MediaPlaybackState(
  val currentTrack: MediaTrackInfo? = null,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0L,
  val shuffleEnabled: Boolean = false,
  val repeatEnabled: Boolean = false,
  val repeatMode: RepeatMode = RepeatMode.OFF,
  val selectedFolder: String? = null,
  val folders: List<String> = emptyList(),
  val hasAudioPermission: Boolean = false,
  val isScanning: Boolean = false,
  val errorMessage: String? = null,
)

/**
 * Local MP3 / USB audio player contract.
 */
interface LocalMediaPlayerContract {
  val playbackState: StateFlow<MediaPlaybackState>
  val library: StateFlow<List<MediaTrackInfo>>

  suspend fun rescanFolders(paths: List<String>)
  fun refreshPermissionAndScan()
  fun selectFolder(folder: String?)
  fun playTrack(trackId: String)
  fun togglePlayPause()
  fun skipNext()
  fun skipPrevious()
  fun seekTo(positionMs: Long)
  fun toggleShuffle()
  fun cycleRepeatMode()
}

enum class RadioBand {
  FM,
  AM,
  DAB,
  STREAM,
}

data class RadioStreamStation(
  val id: String,
  val name: String,
  val streamUrl: String,
  val genre: String = "",
)

data class RadioState(
  val band: RadioBand = RadioBand.FM,
  val frequencyKhz: Int = 98500,
  val stationName: String = "",
  val rdsText: String = "",
  val isMuted: Boolean = false,
  val presetsKhz: List<Int> = emptyList(),
  val isPlayingStream: Boolean = false,
  val isBuffering: Boolean = false,
  val activeStreamId: String? = null,
  val streamStations: List<RadioStreamStation> = emptyList(),
  val errorMessage: String? = null,
)

/**
 * FM / AM / DAB head unit radio tuner + live internet radio stream contract.
 */
interface RadioTunerContract {
  val radioState: StateFlow<RadioState>

  fun setBand(band: RadioBand)
  fun tuneTo(frequencyKhz: Int)
  fun stepUp()
  fun stepDown()
  fun seekUp()
  fun seekDown()
  fun savePreset(slotIndex: Int)
  fun selectPreset(slotIndex: Int)
  fun toggleMute()
  fun playStream(stationId: String)
  fun stopStream()
  fun addCustomStream(name: String, url: String, genre: String = "")
  fun removeCustomStream(stationId: String)
}

enum class CallState {
  IDLE,
  RINGING,
  DIALING,
  ACTIVE,
}

data class QuickContact(
  val id: String,
  val name: String,
  val number: String,
)

data class RecentCallEntry(
  val id: String,
  val displayName: String,
  val number: String,
  val typeLabel: String,
  val timestampMs: Long,
)

data class PhoneState(
  val isConnected: Boolean = false,
  val deviceName: String? = null,
  val callState: CallState = CallState.IDLE,
  val remoteDisplayName: String? = null,
  val remoteNumber: String? = null,
  val callDurationSeconds: Int = 0,
  val isMuted: Boolean = false,
  val isSpeakerOn: Boolean = false,
  val hasPhonePermissions: Boolean = false,
  val favorites: List<QuickContact> = emptyList(),
  val recentCalls: List<RecentCallEntry> = emptyList(),
  val statusMessage: String? = null,
)

/**
 * Bluetooth HFP hands-free phone integration contract.
 */
interface HandsFreePhoneContract {
  val phoneState: StateFlow<PhoneState>

  fun dial(number: String)
  fun answerCall()
  fun hangUp()
  fun toggleMute()
  fun toggleSpeaker()
  fun addFavorite(name: String, number: String)
  fun removeFavorite(id: String)
  fun refreshState()
}
