package com.drivedash.launcher.feature.obd2

/**
 * Pure Kotlin parser for ELM327 ASCII responses to standard OBD-II Mode 01/03 and AT commands.
 */
object Elm327Parser {
  private val VOLTAGE_REGEX = Regex("""(\d+(?:\.\d+)?)\s*V?""", RegexOption.IGNORE_CASE)
  private val HEX_CLEAN_REGEX = Regex("""[^0-9A-F]""")
  private val DTC_PREFIXES = charArrayOf('P', 'C', 'B', 'U')

  fun parseRpm(raw: String): Int? {
    val bytes = extractMode01Payload(raw, pid = "0C", requiredBytes = 2) ?: return null
    return (bytes[0] * 256 + bytes[1]) / 4
  }

  fun parseVehicleSpeedKmh(raw: String): Int? {
    val bytes = extractMode01Payload(raw, pid = "0D", requiredBytes = 1) ?: return null
    return bytes[0]
  }

  fun parseCoolantTempC(raw: String): Double? {
    val bytes = extractMode01Payload(raw, pid = "05", requiredBytes = 1) ?: return null
    return (bytes[0] - 40).toDouble()
  }

  fun parseThrottlePercent(raw: String): Float? {
    val bytes = extractMode01Payload(raw, pid = "11", requiredBytes = 1) ?: return null
    return bytes[0] * 100f / 255f
  }

  fun parseFuelLevelPercent(raw: String): Float? {
    val bytes = extractMode01Payload(raw, pid = "2F", requiredBytes = 1) ?: return null
    return bytes[0] * 100f / 255f
  }

  fun parseEngineLoadPercent(raw: String): Float? {
    val bytes = extractMode01Payload(raw, pid = "04", requiredBytes = 1) ?: return null
    return bytes[0] * 100f / 255f
  }

  fun parseBatteryVoltage(raw: String): Float? {
    if (raw.contains("NO DATA", ignoreCase = true) || raw.contains("ERROR", ignoreCase = true)) {
      return null
    }
    val match = VOLTAGE_REGEX.find(raw.replace(">", "").trim()) ?: return null
    val value = match.groupValues[1].toFloatOrNull() ?: return null
    return value.takeIf { it in 5f..30f }
  }

  /**
   * Parses Mode 03 response bytes into standard OBD-II DTC strings (e.g., `P0300`, `C0045`).
   */
  fun parseDtcs(raw: String): List<String> {
    if (raw.contains("NO DATA", ignoreCase = true)) return emptyList()
    val cleaned = raw.uppercase()
      .replace("SEARCHING...", "")
      .replace(HEX_CLEAN_REGEX, "")
    val idx = cleaned.indexOf("43")
    if (idx < 0) return emptyList()

    val payload = cleaned.substring(idx + 2)
    val dtcs = LinkedHashSet<String>()
    var pos = 0
    while (pos + 4 <= payload.length) {
      val codeHex = payload.substring(pos, pos + 4)
      pos += 4
      if (codeHex == "0000") continue
      val firstNibble = codeHex[0].digitToIntOrNull(16) ?: continue
      val typeIndex = (firstNibble shr 2) and 0x03
      val secondDigit = firstNibble and 0x03
      val dtc = "${DTC_PREFIXES[typeIndex]}$secondDigit${codeHex.substring(1)}"
      dtcs.add(dtc)
    }
    return dtcs.toList()
  }

  fun isLikelyObd2DeviceName(name: String): Boolean {
    val upper = name.uppercase()
    return upper.contains("OBD") ||
      upper.contains("ELM") ||
      upper.contains("V-LINK") ||
      upper.contains("VGATE") ||
      upper.contains("CARISTA") ||
      upper.contains("KONNWEI") ||
      upper.contains("SCAN")
  }

  private fun extractMode01Payload(raw: String, pid: String, requiredBytes: Int): IntArray? {
    val upper = raw.uppercase()
    if (upper.contains("NO DATA") || upper.contains("UNABLE TO CONNECT") || upper.contains("ERROR")) {
      return null
    }
    val cleaned = upper
      .replace("SEARCHING...", "")
      .replace(HEX_CLEAN_REGEX, "")
    val header = "41${pid.uppercase()}"
    val idx = cleaned.indexOf(header)
    if (idx < 0) return null
    val dataStart = idx + header.length
    val neededHex = requiredBytes * 2
    if (dataStart + neededHex > cleaned.length) return null

    val result = IntArray(requiredBytes)
    for (i in 0 until requiredBytes) {
      val hexByte = cleaned.substring(dataStart + i * 2, dataStart + i * 2 + 2)
      result[i] = hexByte.toIntOrNull(16) ?: return null
    }
    return result
  }
}
