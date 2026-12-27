package com.drivedash.launcher.feature.mp3

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.drivedash.launcher.core.contracts.LocalMediaPlayerContract
import com.drivedash.launcher.core.contracts.MediaPlaybackState
import com.drivedash.launcher.core.contracts.MediaTrackInfo
import com.drivedash.launcher.core.contracts.RepeatMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Local & USB MP3/audio player backed by Android [MediaStore] and [MediaPlayer]
 * with proper [AudioManager] audio-focus management.
 */
class AndroidLocalMediaPlayer(
  private val context: Context,
  private val scope: CoroutineScope,
) : LocalMediaPlayerContract {
  private val _library = MutableStateFlow<List<MediaTrackInfo>>(emptyList())
  override val library: StateFlow<List<MediaTrackInfo>> = _library.asStateFlow()

  private val _playbackState = MutableStateFlow(
    MediaPlaybackState(hasAudioPermission = hasAudioPermission()),
  )
  override val playbackState: StateFlow<MediaPlaybackState> = _playbackState.asStateFlow()

  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  private val audioAttributes = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_MEDIA)
    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
    .build()

  private var mediaPlayer: MediaPlayer? = null
  private var positionJob: Job? = null
  private var focusRequest: AudioFocusRequest? = null

  private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
    when (change) {
      AudioManager.AUDIOFOCUS_LOSS -> pauseInternal()
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pauseInternal()
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> mediaPlayer?.setVolume(0.25f, 0.25f)
      AudioManager.AUDIOFOCUS_GAIN -> mediaPlayer?.setVolume(1.0f, 1.0f)
    }
  }

  private fun hasAudioPermission(): Boolean {
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      Manifest.permission.READ_MEDIA_AUDIO
    } else {
      Manifest.permission.READ_EXTERNAL_STORAGE
    }
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
  }

  override fun refreshPermissionAndScan() {
    val granted = hasAudioPermission()
    _playbackState.update { it.copy(hasAudioPermission = granted, errorMessage = null) }
    if (granted) {
      scope.launch { rescanFolders(emptyList()) }
    }
  }

  override suspend fun rescanFolders(paths: List<String>) {
    val granted = hasAudioPermission()
    _playbackState.update { it.copy(hasAudioPermission = granted, isScanning = granted, errorMessage = null) }
    if (!granted) return

    val scanned = withContext(Dispatchers.IO) {
      val results = mutableListOf<MediaTrackInfo>()
      val projection = buildList {
        add(MediaStore.Audio.Media._ID)
        add(MediaStore.Audio.Media.TITLE)
        add(MediaStore.Audio.Media.ARTIST)
        add(MediaStore.Audio.Media.ALBUM)
        add(MediaStore.Audio.Media.DURATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          add(MediaStore.Audio.Media.RELATIVE_PATH)
        } else {
          @Suppress("DEPRECATION")
          add(MediaStore.Audio.Media.DATA)
        }
      }.toTypedArray()

      val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
      val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

      runCatching {
        context.contentResolver.query(
          MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
          projection,
          selection,
          null,
          sortOrder,
        )?.use { cursor ->
          val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
          val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
          val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
          val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
          val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
          val pathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
          } else {
            @Suppress("DEPRECATION")
            cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
          }

          while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val title = cursor.getString(titleCol).orEmpty().ifBlank { "Track $id" }
            val artist = cursor.getString(artistCol).orEmpty().let {
              if (it.isBlank() || it == "<unknown>") "Unknown Artist" else it
            }
            val album = cursor.getString(albumCol).orEmpty().let {
              if (it.isBlank() || it == "<unknown>") "Unknown Album" else it
            }
            val duration = cursor.getLong(durCol).coerceAtLeast(0L)
            val rawPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty() else ""
            val folder = rawPath.trim('/').substringAfterLast('/', "").ifBlank { "Music" }
            val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
            results.add(
              MediaTrackInfo(
                id = id.toString(),
                title = title,
                artist = artist,
                album = album,
                durationMs = duration,
                uriString = uri.toString(),
                folder = folder,
              ),
            )
          }
        }
      }

      if (paths.isEmpty()) {
        results
      } else {
        results.filter { track -> paths.any { track.folder.contains(it, ignoreCase = true) } }
      }
    }

    val folders = MediaQueueEngine.extractFolders(scanned)
    _library.value = scanned
    _playbackState.update { state ->
      val validFolder = state.selectedFolder?.takeIf { it in folders }
      state.copy(
        folders = folders,
        selectedFolder = validFolder,
        isScanning = false,
        errorMessage = if (scanned.isEmpty()) "No local audio files found on device or USB" else null,
      )
    }
  }

  override fun selectFolder(folder: String?) {
    _playbackState.update { it.copy(selectedFolder = folder) }
  }

  override fun playTrack(trackId: String) {
    val track = _library.value.firstOrNull { it.id == trackId } ?: return
    startPlayback(track)
  }

  override fun togglePlayPause() {
    val mp = mediaPlayer
    if (mp != null) {
      if (mp.isPlaying) {
        pauseInternal()
      } else {
        if (requestAudioFocus()) {
          mp.start()
          _playbackState.update { it.copy(isPlaying = true, errorMessage = null) }
          startPositionTicker()
        }
      }
      return
    }

    val current = _playbackState.value.currentTrack
    val target = current ?: activeQueue().firstOrNull()
    if (target != null) {
      startPlayback(target)
    }
  }

  override fun skipNext() {
    val state = _playbackState.value
    val next = MediaQueueEngine.nextTrack(
      queue = activeQueue(),
      currentTrackId = state.currentTrack?.id,
      repeatMode = if (state.repeatMode == RepeatMode.ONE) RepeatMode.ALL else state.repeatMode,
      shuffleEnabled = state.shuffleEnabled,
    )
    if (next != null) {
      startPlayback(next)
    } else {
      pauseInternal()
    }
  }

  override fun skipPrevious() {
    val state = _playbackState.value
    if (state.positionMs > 4_000L && mediaPlayer != null) {
      seekTo(0L)
      return
    }
    val prev = MediaQueueEngine.previousTrack(
      queue = activeQueue(),
      currentTrackId = state.currentTrack?.id,
      repeatMode = state.repeatMode,
    )
    if (prev != null) {
      startPlayback(prev)
    }
  }

  override fun seekTo(positionMs: Long) {
    val mp = mediaPlayer ?: return
    val clamped = positionMs.coerceIn(0L, mp.duration.coerceAtLeast(0).toLong())
    runCatching { mp.seekTo(clamped.toInt()) }
    _playbackState.update { it.copy(positionMs = clamped) }
  }

  override fun toggleShuffle() {
    _playbackState.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
  }

  override fun cycleRepeatMode() {
    _playbackState.update { state ->
      val next = when (state.repeatMode) {
        RepeatMode.OFF -> RepeatMode.ALL
        RepeatMode.ALL -> RepeatMode.ONE
        RepeatMode.ONE -> RepeatMode.OFF
      }
      state.copy(repeatMode = next, repeatEnabled = next != RepeatMode.OFF)
    }
  }

  fun release() {
    positionJob?.cancel()
    positionJob = null
    runCatching { mediaPlayer?.release() }
    mediaPlayer = null
    abandonAudioFocus()
  }

  private fun activeQueue(): List<MediaTrackInfo> =
    MediaQueueEngine.filterByFolder(_library.value, _playbackState.value.selectedFolder)

  private fun startPlayback(track: MediaTrackInfo) {
    positionJob?.cancel()
    runCatching { mediaPlayer?.release() }
    mediaPlayer = null

    if (!requestAudioFocus()) {
      _playbackState.update { it.copy(errorMessage = "Audio focus unavailable") }
      return
    }

    try {
      val player = MediaPlayer().apply {
        setAudioAttributes(audioAttributes)
        setDataSource(context, Uri.parse(track.uriString))
        setOnCompletionListener {
          handleTrackCompletion()
        }
        setOnErrorListener { _, _, _ ->
          _playbackState.update {
            it.copy(isPlaying = false, errorMessage = "Unable to play ${track.title}")
          }
          true
        }
        prepare()
        start()
      }
      mediaPlayer = player
      _playbackState.update {
        it.copy(
          currentTrack = track.copy(
            durationMs = if (track.durationMs > 0L) track.durationMs else player.duration.toLong().coerceAtLeast(0L),
          ),
          isPlaying = true,
          positionMs = 0L,
          errorMessage = null,
        )
      }
      startPositionTicker()
    } catch (t: Throwable) {
      _playbackState.update {
        it.copy(
          currentTrack = track,
          isPlaying = false,
          errorMessage = "Playback failed: ${t.message ?: "Unsupported format"}",
        )
      }
    }
  }

  private fun handleTrackCompletion() {
    val state = _playbackState.value
    val next = MediaQueueEngine.nextTrack(
      queue = activeQueue(),
      currentTrackId = state.currentTrack?.id,
      repeatMode = state.repeatMode,
      shuffleEnabled = state.shuffleEnabled,
    )
    if (next != null) {
      startPlayback(next)
    } else {
      _playbackState.update { it.copy(isPlaying = false, positionMs = 0L) }
      positionJob?.cancel()
    }
  }

  private fun pauseInternal() {
    runCatching {
      if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
    }
    positionJob?.cancel()
    _playbackState.update { it.copy(isPlaying = false) }
  }

  private fun startPositionTicker() {
    positionJob?.cancel()
    positionJob = scope.launch {
      while (isActive) {
        val mp = mediaPlayer
        if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
          val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
          _playbackState.update { it.copy(positionMs = pos) }
        }
        delay(500L)
      }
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
}
