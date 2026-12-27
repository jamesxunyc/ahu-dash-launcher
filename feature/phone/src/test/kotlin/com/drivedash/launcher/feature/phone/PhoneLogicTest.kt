package com.drivedash.launcher.feature.phone

import com.drivedash.launcher.core.contracts.QuickContact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneLogicTest {
  @Test
  fun normalizeDialNumber_keepsOnlyDialableCharacters() {
    assertEquals("+12125550199", PhoneLogic.normalizeDialNumber("+1 (212) 555-0199 ext"))
    assertEquals("*#06#", PhoneLogic.normalizeDialNumber("*#06#"))
  }

  @Test
  fun formatCallDuration_handlesMinutesAndHours() {
    assertEquals("00:00", PhoneLogic.formatCallDuration(0))
    assertEquals("02:15", PhoneLogic.formatCallDuration(135))
    assertEquals("1:02:03", PhoneLogic.formatCallDuration(3723))
  }

  @Test
  fun favoritesCodecRoundTrips() {
    val list = listOf(
      QuickContact("c1", "Home", "555-1234"),
      QuickContact("c2", "Work", "+1-555-9876"),
    )
    val decoded = PhoneLogic.decodeFavorites(PhoneLogic.encodeFavorites(list))
    assertEquals(
      listOf(QuickContact("c1", "Home", "5551234"), QuickContact("c2", "Work", "+15559876")),
      decoded,
    )
    assertTrue(PhoneLogic.decodeFavorites("not-json").isEmpty())
  }
}
