package com.drivedash.launcher.core.contracts

import java.util.Locale

/**
 * Supported UI languages for AHU Dash Launcher.
 * [SYSTEM] automatically follows the Android head unit's configured locale.
 */
enum class AppLanguage(
  val nativeName: String,
  val languageTag: String?,
) {
  SYSTEM("System Default", null),
  ENGLISH("English", "en"),
  CHINESE_SIMPLIFIED("简体中文", "zh-Hans"),
  CHINESE_TRADITIONAL("繁體中文", "zh-Hant"),
  SPANISH("Español", "es"),
  JAPANESE("日本語", "ja"),
  KOREAN("한국어", "ko"),
  FRENCH("Français", "fr"),
  GERMAN("Deutsch", "de");

  fun resolveEffective(systemLocale: Locale = Locale.getDefault()): AppLanguage {
    if (this != SYSTEM) return this
    val lang = systemLocale.language.lowercase(Locale.ROOT)
    val script = systemLocale.script.lowercase(Locale.ROOT)
    val country = systemLocale.country.uppercase(Locale.ROOT)
    return when (lang) {
      "zh" -> if (script == "hant" || country in TRADITIONAL_CHINESE_REGIONS) {
        CHINESE_TRADITIONAL
      } else {
        CHINESE_SIMPLIFIED
      }
      "es" -> SPANISH
      "ja" -> JAPANESE
      "ko" -> KOREAN
      "fr" -> FRENCH
      "de" -> GERMAN
      else -> ENGLISH
    }
  }

  fun toLocale(systemLocale: Locale = Locale.getDefault()): Locale {
    return when (resolveEffective(systemLocale)) {
      ENGLISH -> Locale.ENGLISH
      CHINESE_SIMPLIFIED -> Locale.SIMPLIFIED_CHINESE
      CHINESE_TRADITIONAL -> Locale.TRADITIONAL_CHINESE
      SPANISH -> Locale.forLanguageTag("es")
      JAPANESE -> Locale.JAPANESE
      KOREAN -> Locale.KOREAN
      FRENCH -> Locale.FRENCH
      GERMAN -> Locale.GERMAN
      SYSTEM -> Locale.ENGLISH
    }
  }

  companion object {
    private val TRADITIONAL_CHINESE_REGIONS = setOf("TW", "HK", "MO")
  }
}
