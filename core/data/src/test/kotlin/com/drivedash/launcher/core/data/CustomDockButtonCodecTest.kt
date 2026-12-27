package com.drivedash.launcher.core.data

import com.drivedash.launcher.core.contracts.CustomDockButton
import com.drivedash.launcher.core.contracts.DockButtonIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomDockButtonCodecTest {
  @Test
  fun roundTrip_preservesButtonsSpecialCharactersAndIconStyles() {
    val input = listOf(
      CustomDockButton(
        id = "btn-1",
        packageName = "com.spotify.music",
        customLabel = "My \"Music\"",
        iconStyle = DockButtonIcon.MUSIC,
      ),
      CustomDockButton(
        id = "btn-2",
        packageName = "com.example.dashcam",
        customLabel = "DashCam",
        iconStyle = DockButtonIcon.CAMERA,
      ),
      CustomDockButton(
        id = "btn-3",
        packageName = "com.example.app",
        customLabel = "Quick",
        iconStyle = DockButtonIcon.APP_ICON,
      ),
    )

    val encoded = CustomDockButtonCodec.encode(input)
    val decoded = CustomDockButtonCodec.decode(encoded)
    assertEquals(input, decoded)
  }

  @Test
  fun decode_handlesBlankMalformedAndUnknownIconGracefully() {
    assertTrue(CustomDockButtonCodec.decode("").isEmpty())
    assertTrue(CustomDockButtonCodec.decode("not-json").isEmpty())

    val raw = """
      [
        {"id": "1", "packageName": "com.foo.bar", "customLabel": "Bar", "iconStyle": "FUTURE_ICON"},
        {"id": "", "packageName": "com.missing.id", "customLabel": "Skip"},
        {"id": "2", "packageName": "com.no.label"}
      ]
    """.trimIndent()
    val decoded = CustomDockButtonCodec.decode(raw)
    assertEquals(2, decoded.size)
    assertEquals(DockButtonIcon.APP_ICON, decoded[0].iconStyle)
    assertEquals("Bar", decoded[0].customLabel)
    assertEquals("label", decoded[1].customLabel)
  }
}
