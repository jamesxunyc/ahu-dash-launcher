package com.drivedash.launcher.feature.mp3

import com.drivedash.launcher.core.contracts.MediaTrackInfo
import com.drivedash.launcher.core.contracts.RepeatMode
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaQueueEngineTest {
  private val tracks = listOf(
    MediaTrackInfo("1", "Track 1", "Artist A", "Album 1", 120_000L, "content://1", "Rock"),
    MediaTrackInfo("2", "Track 2", "Artist B", "Album 1", 180_000L, "content://2", "Jazz"),
    MediaTrackInfo("3", "Track 3", "Artist C", "Album 2", 240_000L, "content://3", "Rock"),
  )

  @Test
  fun folderExtractionAndFiltering() {
    assertEquals(listOf("Jazz", "Rock"), MediaQueueEngine.extractFolders(tracks))
    assertEquals(listOf("1", "3"), MediaQueueEngine.filterByFolder(tracks, "Rock").map { it.id })
    assertEquals(3, MediaQueueEngine.filterByFolder(tracks, null).size)
  }

  @Test
  fun nextAndPreviousRespectRepeatModes() {
    assertEquals("2", MediaQueueEngine.nextTrack(tracks, "1", RepeatMode.OFF, false)?.id)
    assertNull(MediaQueueEngine.nextTrack(tracks, "3", RepeatMode.OFF, false))
    assertEquals("1", MediaQueueEngine.nextTrack(tracks, "3", RepeatMode.ALL, false)?.id)
    assertEquals("2", MediaQueueEngine.nextTrack(tracks, "2", RepeatMode.ONE, false)?.id)

    assertEquals("1", MediaQueueEngine.previousTrack(tracks, "1", RepeatMode.OFF)?.id)
    assertEquals("3", MediaQueueEngine.previousTrack(tracks, "1", RepeatMode.ALL)?.id)
    assertEquals("1", MediaQueueEngine.previousTrack(tracks, "2", RepeatMode.OFF)?.id)
  }

  @Test
  fun shuffleAvoidsImmediateRepeatAndFormatsTime() {
    val next = MediaQueueEngine.nextTrack(tracks, "1", RepeatMode.ALL, true, Random(42))
    assertTrueNotSame("1", next?.id)
    assertEquals("0:00", MediaQueueEngine.formatTrackTime(0L))
    assertEquals("2:05", MediaQueueEngine.formatTrackTime(125_000L))
  }

  private fun assertTrueNotSame(expectedNot: String, actual: String?) {
    org.junit.Assert.assertNotEquals(expectedNot, actual)
  }
}
