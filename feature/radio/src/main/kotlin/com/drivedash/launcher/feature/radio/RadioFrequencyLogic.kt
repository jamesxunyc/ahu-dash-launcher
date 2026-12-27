package com.drivedash.launcher.feature.radio

import com.drivedash.launcher.core.contracts.RadioBand
import com.drivedash.launcher.core.contracts.RadioStreamStation
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

data class BandSpec(
  val minKhz: Int,
  val maxKhz: Int,
  val stepKhz: Int,
  val defaultFrequencyKhz: Int,
  val defaultPresetsKhz: List<Int>,
)

/**
 * Pure Kotlin frequency math, formatting, and JSON serialization for the Radio Tuner.
 */
object RadioFrequencyLogic {
  val FM_SPEC = BandSpec(
    minKhz = 87_500,
    maxKhz = 108_000,
    stepKhz = 200,
    defaultFrequencyKhz = 98_500,
    defaultPresetsKhz = listOf(88_500, 92_300, 95_500, 98_500, 101_100, 106_700),
  )

  val AM_SPEC = BandSpec(
    minKhz = 530,
    maxKhz = 1_710,
    stepKhz = 10,
    defaultFrequencyKhz = 1_010,
    defaultPresetsKhz = listOf(660, 770, 880, 1_010, 1_130, 1_560),
  )

  val DAB_SPEC = BandSpec(
    minKhz = 174_928,
    maxKhz = 239_200,
    stepKhz = 1_712,
    defaultFrequencyKhz = 225_648,
    defaultPresetsKhz = listOf(174_928, 185_360, 199_360, 211_648, 225_648, 239_200),
  )

  fun specFor(band: RadioBand): BandSpec = when (band) {
    RadioBand.FM, RadioBand.STREAM -> FM_SPEC
    RadioBand.AM -> AM_SPEC
    RadioBand.DAB -> DAB_SPEC
  }

  fun clampFrequency(band: RadioBand, freqKhz: Int): Int {
    val spec = specFor(band)
    return freqKhz.coerceIn(spec.minKhz, spec.maxKhz)
  }

  fun stepFrequency(band: RadioBand, currentKhz: Int, steps: Int): Int {
    val spec = specFor(band)
    val next = currentKhz + steps * spec.stepKhz
    return when {
      next > spec.maxKhz -> spec.minKhz
      next < spec.minKhz -> spec.maxKhz
      else -> next
    }
  }

  fun formatFrequency(band: RadioBand, freqKhz: Int): String = when (band) {
    RadioBand.FM -> String.format(Locale.US, "%.1f", freqKhz / 1000.0)
    RadioBand.AM -> freqKhz.toString()
    RadioBand.DAB -> String.format(Locale.US, "%.1f", freqKhz / 1000.0)
    RadioBand.STREAM -> "STREAM"
  }

  fun unitLabel(band: RadioBand): String = when (band) {
    RadioBand.FM, RadioBand.DAB -> "MHz"
    RadioBand.AM -> "kHz"
    RadioBand.STREAM -> "LIVE"
  }

  fun defaultStreamStations(): List<RadioStreamStation> = listOf(
    RadioStreamStation(
      id = "soma_groove",
      name = "Groove Salad",
      streamUrl = "https://ice1.somafm.com/groovesalad-128-mp3",
      genre = "Ambient / Chill",
    ),
    RadioStreamStation(
      id = "soma_defcon",
      name = "DEF CON Radio",
      streamUrl = "https://ice1.somafm.com/defcon-128-mp3",
      genre = "Electronic",
    ),
    RadioStreamStation(
      id = "soma_lush",
      name = "SomaFM Lush",
      streamUrl = "https://ice1.somafm.com/lush-128-mp3",
      genre = "Vocal / Lounge",
    ),
    RadioStreamStation(
      id = "soma_space",
      name = "Space Station",
      streamUrl = "https://ice1.somafm.com/spacestation-128-mp3",
      genre = "Spaced Out",
    ),
  )

  fun encodeStreams(stations: List<RadioStreamStation>): String {
    val array = JSONArray()
    stations.forEach { st ->
      array.put(
        JSONObject().apply {
          put("id", st.id)
          put("name", st.name)
          put("streamUrl", st.streamUrl)
          put("genre", st.genre)
        },
      )
    }
    return array.toString()
  }

  fun decodeStreams(raw: String): List<RadioStreamStation> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val id = obj.optString("id").trim()
          val name = obj.optString("name").trim()
          val url = obj.optString("streamUrl").trim()
          if (id.isNotEmpty() && name.isNotEmpty() && url.isNotEmpty()) {
            add(RadioStreamStation(id, name, url, obj.optString("genre").trim()))
          }
        }
      }
    }.getOrDefault(emptyList())
  }
}
