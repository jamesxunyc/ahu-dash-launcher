package com.drivedash.launcher.core.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SystemConnectivityMonitorTest {
  @Test
  fun resolveLinkState_mapsEnabledAndConnectedFlags() {
    assertEquals(SystemLinkState.OFF, SystemConnectivityMonitor.resolveLinkState(enabled = false, connected = false))
    assertEquals(SystemLinkState.OFF, SystemConnectivityMonitor.resolveLinkState(enabled = false, connected = true))
    assertEquals(SystemLinkState.ON, SystemConnectivityMonitor.resolveLinkState(enabled = true, connected = false))
    assertEquals(SystemLinkState.CONNECTED, SystemConnectivityMonitor.resolveLinkState(enabled = true, connected = true))
  }
}
