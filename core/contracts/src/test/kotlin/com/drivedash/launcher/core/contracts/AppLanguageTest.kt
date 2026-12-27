package com.drivedash.launcher.core.contracts

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
  @Test
  fun systemLanguage_resolvesKnownLocalesAndFallsBackToEnglish() {
    assertEquals(AppLanguage.ENGLISH, AppLanguage.SYSTEM.resolveEffective(Locale.US))
    assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.SYSTEM.resolveEffective(Locale.SIMPLIFIED_CHINESE))
    assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.SYSTEM.resolveEffective(Locale.forLanguageTag("zh-SG")))
    assertEquals(AppLanguage.CHINESE_SIMPLIFIED, AppLanguage.SYSTEM.resolveEffective(Locale.forLanguageTag("zh-Hans")))
    assertEquals(AppLanguage.CHINESE_TRADITIONAL, AppLanguage.SYSTEM.resolveEffective(Locale.TRADITIONAL_CHINESE))
    assertEquals(AppLanguage.CHINESE_TRADITIONAL, AppLanguage.SYSTEM.resolveEffective(Locale.forLanguageTag("zh-HK")))
    assertEquals(AppLanguage.CHINESE_TRADITIONAL, AppLanguage.SYSTEM.resolveEffective(Locale.forLanguageTag("zh-MO")))
    assertEquals(AppLanguage.CHINESE_TRADITIONAL, AppLanguage.SYSTEM.resolveEffective(Locale.forLanguageTag("zh-Hant")))
    assertEquals(AppLanguage.SPANISH, AppLanguage.SYSTEM.resolveEffective(Locale.forLanguageTag("es-MX")))
    assertEquals(AppLanguage.JAPANESE, AppLanguage.SYSTEM.resolveEffective(Locale.JAPAN))
    assertEquals(AppLanguage.KOREAN, AppLanguage.SYSTEM.resolveEffective(Locale.KOREA))
    assertEquals(AppLanguage.FRENCH, AppLanguage.SYSTEM.resolveEffective(Locale.FRANCE))
    assertEquals(AppLanguage.GERMAN, AppLanguage.SYSTEM.resolveEffective(Locale.GERMANY))
    assertEquals(AppLanguage.ENGLISH, AppLanguage.SYSTEM.resolveEffective(Locale.forLanguageTag("pt-BR")))
  }

  @Test
  fun explicitLanguage_overridesSystemLocale() {
    assertEquals(AppLanguage.JAPANESE, AppLanguage.JAPANESE.resolveEffective(Locale.US))
    assertEquals(AppLanguage.CHINESE_TRADITIONAL, AppLanguage.CHINESE_TRADITIONAL.resolveEffective(Locale.SIMPLIFIED_CHINESE))
    assertEquals(Locale.FRENCH, AppLanguage.FRENCH.toLocale(Locale.GERMANY))
  }
}
