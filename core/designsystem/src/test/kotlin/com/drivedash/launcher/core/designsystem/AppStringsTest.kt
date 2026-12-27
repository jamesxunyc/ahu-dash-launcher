package com.drivedash.launcher.core.designsystem

import com.drivedash.launcher.core.contracts.AppLanguage
import com.drivedash.launcher.core.contracts.WeatherCondition
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppStringsTest {
  @Test
  fun everySupportedLanguage_hasDistinctNonBlankTitles() {
    val explicitLanguages = AppLanguage.entries.filter { it != AppLanguage.SYSTEM }
    val settingsTitles = mutableSetOf<String>()

    for (language in explicitLanguages) {
      val s = stringsFor(language, Locale.US)
      assertTrue(s.speedoTitle.isNotBlank())
      assertTrue(s.settingsTitle.isNotBlank())
      assertTrue(s.weatherTitle.isNotBlank())
      assertTrue(s.compassTitle.isNotBlank())
      assertTrue(s.gpsTitle.isNotBlank())
      assertTrue(s.tripTitle.isNotBlank())
      assertTrue(s.obd2CardTitle.isNotBlank())
      assertTrue(s.mp3CardTitle.isNotBlank())
      assertTrue(s.radioCardTitle.isNotBlank())
      assertTrue(s.phonePanelTitle.isNotBlank())
      for (condition in WeatherCondition.entries) {
        assertTrue(s.weatherConditionLabel(condition).isNotBlank())
      }
      settingsTitles.add(s.settingsTitle)
      if (language != AppLanguage.ENGLISH) {
        assertNotEquals("Expected localized settingsTitle for $language", EnglishStrings.settingsTitle, s.settingsTitle)
      }
    }
    assertEquals(explicitLanguages.size, settingsTitles.size)
  }
}
