package com.drivedash.launcher.feature.mp3

import com.drivedash.launcher.core.contracts.MediaTrackInfo
import com.drivedash.launcher.core.contracts.RepeatMode
import kotlin.random.Random

/**
 * Pure Kotlin queue logic for folder filtering, shuffle, and repeat-mode advancement.
 */
object MediaQueueEngine {
  fun filterByFolder(tracks: List<MediaTrackInfo>, folder: String?): List<MediaTrackInfo> {
    if (folder.isNullOrBlank()) return tracks
    return tracks.filter { it.folder == folder }
  }

  fun extractFolders(tracks: List<MediaTrackInfo>): List<String> {
    return tracks.mapNotNull { it.folder.takeIf(String::isNotBlank) }
      .distinct()
      .sortedBy { it.lowercase() }
  }

  fun nextTrack(
    queue: List<MediaTrackInfo>,
    currentTrackId: String?,
    repeatMode: RepeatMode,
    shuffleEnabled: Boolean,
    random: Random = Random.Default,
  ): MediaTrackInfo? {
    if (queue.isEmpty()) return null
    val currentIndex = queue.indexOfFirst { it.id == currentTrackId }

    if (repeatMode == RepeatMode.ONE && currentIndex >= 0) {
      return queue[currentIndex]
    }

    if (shuffleEnabled && queue.size > 1) {
      val candidates = if (currentIndex >= 0) queue.filterIndexed { idx, _ -> idx != currentIndex } else queue
      return candidates[random.nextInt(candidates.size)]
    }

    if (currentIndex < 0) return queue.first()
    val nextIndex = currentIndex + 1
    return when {
      nextIndex < queue.size -> queue[nextIndex]
      repeatMode == RepeatMode.ALL -> queue.first()
      else -> null
    }
  }

  fun previousTrack(
    queue: List<MediaTrackInfo>,
    currentTrackId: String?,
    repeatMode: RepeatMode,
  ): MediaTrackInfo? {
    if (queue.isEmpty()) return null
    val currentIndex = queue.indexOfFirst { it.id == currentTrackId }
    if (currentIndex < 0) return queue.first()
    return when {
      currentIndex > 0 -> queue[currentIndex - 1]
      repeatMode == RepeatMode.ALL -> queue.last()
      else -> queue.first()
    }
  }

  fun formatTrackTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L)) / 1000L
    val minutes = totalSec / 60L
    val seconds = totalSec % 60L
    return String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)
  }
}
