package com.drivedash.launcher.core.contracts

import kotlinx.coroutines.flow.StateFlow

/**
 * Central reactive stream of real-time driving telemetry shared by all dashboard modules
 * and dock extensions. Deliberately contains no routing, map, or turn-by-turn fields.
 */
interface TelemetryBus {
  val snapshot: StateFlow<TelemetrySnapshot>
}

/**
 * Lifecycle-managed producer of telemetry samples (e.g., Android GPS, Driving Simulator,
 * or a future Bluetooth ELM327 OBD2 adapter service).
 */
interface TelemetrySource {
  val id: String
  val displayName: String
  val isRunning: StateFlow<Boolean>

  fun start()
  fun stop()
}
