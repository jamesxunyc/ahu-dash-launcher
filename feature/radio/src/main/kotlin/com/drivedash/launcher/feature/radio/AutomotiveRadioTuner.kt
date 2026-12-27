package com.drivedash.launcher.feature.radio

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import com.drivedash.launcher.core.contracts.RadioBand
import com.drivedash.launcher.core.contracts.RadioState
import com.drivedash.launcher.core.contracts.RadioStreamStation
import com.drivedash.launcher.core.contracts.RadioTunerContract
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Dual-mode automotive Radio Tuner:
 * - FM / AM / DAB bands: full frequency tuning, seek, 6 persistent presets per band,
 *   plus broadcasts [ACTION_RADIO_TUNE] so head-unit MCU bridges can drive hardware tuner chips.
 * - STREAM band: live internet radio playback with [MediaPlayer.prepareAsync], curated public
 *   stations, and user-managed custom stream URLs.
 */
class AutomotiveRadioTuner(
  private val context: Context,
) : RadioTunerContract {
  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  private val audioAttributes = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_MEDIA)
    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
    .build()

  private var mediaPlayer: MediaPlayer? = null
  private var focusRequest: AudioFocusRequest? = null

  private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
    when (change) {
      AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> stopStream()
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> mediaPlayer?.setVolume(0.25f, 0.25f)
      AudioManager.AUDIOFOCUS_GAIN -> {
        val vol = if (_radioState.value.isMuted) 0f else 1f
        mediaPlayer?.setVolume(vol, vol)
      }
    }
  }

  private val _radioState = MutableStateFlow(loadInitialState())
  override val radioState: StateFlow<RadioState> = _radioState.asStateFlow()

  override fun setBand(band: RadioBand) {
    val freq = loadBandFrequency(band)
    val presets = loadPresets(band)
    if (band != RadioBand.STREAM) {
      stopStream()
      broadcastTune(band, freq)
    }
    prefs.edit().putString(KEY_BAND, band.name).apply()
    _radioState.update { state ->
      state.copy(
        band = band,
        frequencyKhz = freq,
        presetsKhz = presets,
        stationName = if (band == RadioBand.STREAM) state.stationName else "${band.name} Tuner",
        rdsText = if (band == RadioBand.STREAM) {
          state.rdsText
        } else {
          "Broadcasting tune intent for MCU/hardware tuner bridge"
        },
        errorMessage = null,
      )
    }
  }

  override fun tuneTo(frequencyKhz: Int) {
    val band = _radioState.value.band
    if (band == RadioBand.STREAM) return
    val clamped = RadioFrequencyLogic.clampFrequency(band, frequencyKhz)
    saveBandFrequency(band, clamped)
    broadcastTune(band, clamped)
    _radioState.update { it.copy(frequencyKhz = clamped, errorMessage = null) }
  }

  override fun stepUp() {
    val band = _radioState.value.band
    if (band == RadioBand.STREAM) return
    val next = RadioFrequencyLogic.stepFrequency(band, _radioState.value.frequencyKhz, steps = 1)
    tuneTo(next)
  }

  override fun stepDown() {
    val band = _radioState.value.band
    if (band == RadioBand.STREAM) return
    val next = RadioFrequencyLogic.stepFrequency(band, _radioState.value.frequencyKhz, steps = -1)
    tuneTo(next)
  }

  override fun seekUp() {
    val band = _radioState.value.band
    if (band == RadioBand.STREAM) return
    val next = RadioFrequencyLogic.stepFrequency(band, _radioState.value.frequencyKhz, steps = 5)
    tuneTo(next)
  }

  override fun seekDown() {
    val band = _radioState.value.band
    if (band == RadioBand.STREAM) return
    val next = RadioFrequencyLogic.stepFrequency(band, _radioState.value.frequencyKhz, steps = -5)
    tuneTo(next)
  }

  override fun savePreset(slotIndex: Int) {
    val state = _radioState.value
    if (state.band == RadioBand.STREAM || slotIndex !in 0..5) return
    val updated = state.presetsKhz.toMutableList()
    while (updated.size < 6) {
      updated.add(RadioFrequencyLogic.specFor(state.band).defaultFrequencyKhz)
    }
    updated[slotIndex] = state.frequencyKhz
    savePresets(state.band, updated)
    _radioState.update {
      it.copy(
        presetsKhz = updated,
        rdsText = "Saved ${RadioFrequencyLogic.formatFrequency(state.band, state.frequencyKhz)} ${RadioFrequencyLogic.unitLabel(state.band)} to Preset ${slotIndex + 1}",
      )
    }
  }

  override fun selectPreset(slotIndex: Int) {
    val presets = _radioState.value.presetsKhz
    if (slotIndex in presets.indices) {
      tuneTo(presets[slotIndex])
    }
  }

  override fun toggleMute() {
    val nextMuted = !_radioState.value.isMuted
    val vol = if (nextMuted) 0f else 1f
    runCatching { mediaPlayer?.setVolume(vol, vol) }
    _radioState.update { it.copy(isMuted = nextMuted) }
  }

  override fun playStream(stationId: String) {
    val station = _radioState.value.streamStations.firstOrNull { it.id == stationId } ?: return
    stopStream()

    if (!requestAudioFocus()) {
      _radioState.update { it.copy(errorMessage = "Audio focus unavailable") }
      return
    }

    _radioState.update {
      it.copy(
        band = RadioBand.STREAM,
        activeStreamId = station.id,
        stationName = station.name,
        rdsText = station.genre.ifBlank { "Internet Radio Stream" },
        isBuffering = true,
        isPlayingStream = false,
        errorMessage = null,
      )
    }

    try {
      val player = MediaPlayer().apply {
        setAudioAttributes(audioAttributes)
        setDataSource(station.streamUrl)
        setOnPreparedListener { mp ->
          val vol = if (_radioState.value.isMuted) 0f else 1f
          mp.setVolume(vol, vol)
          mp.start()
          _radioState.update { it.copy(isBuffering = false, isPlayingStream = true, errorMessage = null) }
        }
        setOnErrorListener { _, _, _ ->
          _radioState.update {
            it.copy(
              isBuffering = false,
              isPlayingStream = false,
              errorMessage = "Stream unavailable — check internet connection",
            )
          }
          true
        }
        prepareAsync()
      }
      mediaPlayer = player
    } catch (t: Throwable) {
      _radioState.update {
        it.copy(
          isBuffering = false,
          isPlayingStream = false,
          errorMessage = t.message ?: "Could not open stream",
        )
      }
    }
  }

  override fun stopStream() {
    runCatching { mediaPlayer?.stop() }
    runCatching { mediaPlayer?.release() }
    mediaPlayer = null
    abandonAudioFocus()
    _radioState.update { it.copy(isPlayingStream = false, isBuffering = false) }
  }

  override fun addCustomStream(name: String, url: String, genre: String) {
    val cleanName = name.trim()
    val cleanUrl = url.trim()
    if (cleanName.isEmpty() || cleanUrl.isEmpty()) return
    val newStation = RadioStreamStation(
      id = UUID.randomUUID().toString(),
      name = cleanName,
      streamUrl = cleanUrl,
      genre = genre.trim().ifBlank { "Custom Stream" },
    )
    val updated = _radioState.value.streamStations + newStation
    prefs.edit().putString(KEY_STREAMS, RadioFrequencyLogic.encodeStreams(updated)).apply()
    _radioState.update { it.copy(streamStations = updated) }
  }

  override fun removeCustomStream(stationId: String) {
    if (_radioState.value.activeStreamId == stationId) {
      stopStream()
    }
    val updated = _radioState.value.streamStations.filterNot { it.id == stationId }
    prefs.edit().putString(KEY_STREAMS, RadioFrequencyLogic.encodeStreams(updated)).apply()
    _radioState.update { it.copy(streamStations = updated) }
  }

  fun release() {
    stopStream()
  }

  private fun broadcastTune(band: RadioBand, frequencyKhz: Int) {
    runCatching {
      context.sendBroadcast(
        Intent(ACTION_RADIO_TUNE).apply {
          putExtra(EXTRA_BAND, band.name)
          putExtra(EXTRA_FREQUENCY_KHZ, frequencyKhz)
        },
      )
    }
  }

  private fun requestAudioFocus(): Boolean {
    val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
      .setAudioAttributes(audioAttributes)
      .setOnAudioFocusChangeListener(focusListener)
      .build()
    focusRequest = request
    return audioManager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
  }

  private fun abandonAudioFocus() {
    focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
    focusRequest = null
  }

  private fun loadInitialState(): RadioState {
    val bandName = prefs.getString(KEY_BAND, RadioBand.FM.name)
    val band = runCatching { RadioBand.valueOf(bandName ?: "FM") }.getOrDefault(RadioBand.FM)
    val rawStreams = prefs.getString(KEY_STREAMS, null)
    val streams = if (rawStreams != null) {
      RadioFrequencyLogic.decodeStreams(rawStreams).ifEmpty { RadioFrequencyLogic.defaultStreamStations() }
    } else {
      RadioFrequencyLogic.defaultStreamStations()
    }
    return RadioState(
      band = band,
      frequencyKhz = loadBandFrequency(band),
      presetsKhz = loadPresets(band),
      stationName = if (band == RadioBand.STREAM) "Internet Radio" else "${band.name} Tuner",
      rdsText = if (band == RadioBand.STREAM) {
        "Select a station to stream live audio"
      } else {
        "Tap a preset to tune • Long-press to save current frequency"
      },
      streamStations = streams,
    )
  }

  private fun loadBandFrequency(band: RadioBand): Int {
    val spec = RadioFrequencyLogic.specFor(band)
    return prefs.getInt("freq_${band.name}", spec.defaultFrequencyKhz)
  }

  private fun saveBandFrequency(band: RadioBand, frequencyKhz: Int) {
    prefs.edit().putInt("freq_${band.name}", frequencyKhz).apply()
  }

  private fun loadPresets(band: RadioBand): List<Int> {
    val defaults = RadioFrequencyLogic.specFor(band).defaultPresetsKhz
    val raw = prefs.getString("presets_${band.name}", null) ?: return defaults
    val parsed = raw.split(",").mapNotNull { it.toIntOrNull() }
    return if (parsed.size == 6) parsed else defaults
  }

  private fun savePresets(band: RadioBand, presets: List<Int>) {
    prefs.edit().putString("presets_${band.name}", presets.joinToString(",")).apply()
  }

  companion object {
    const val ACTION_RADIO_TUNE = "com.drivedash.launcher.ACTION_RADIO_TUNE"
    const val EXTRA_BAND = "band"
    const val EXTRA_FREQUENCY_KHZ = "frequency_khz"
    private const val PREFS_NAME = "ahu_radio_prefs"
    private const val KEY_BAND = "active_band"
    private const val KEY_STREAMS = "stream_stations"
  }
}
