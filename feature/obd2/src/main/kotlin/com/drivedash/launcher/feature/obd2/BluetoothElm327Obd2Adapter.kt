package com.drivedash.launcher.feature.obd2

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.drivedash.launcher.core.contracts.Obd2AdapterContract
import com.drivedash.launcher.core.contracts.Obd2ConnectionState
import com.drivedash.launcher.core.contracts.Obd2Telemetry
import com.drivedash.launcher.core.contracts.PairedBluetoothDevice
import com.drivedash.launcher.core.data.SettingsRepository
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Real Bluetooth Classic (SPP / RFCOMM) ELM327 OBD2 adapter driver.
 * Polls standard Mode 01 PIDs and battery voltage (`ATRV`), supports Mode 03/04 DTCs,
 * and remembers the last connected adapter for optional auto-reconnect.
 */
class BluetoothElm327Obd2Adapter(
  private val context: Context,
  private val settingsRepository: SettingsRepository,
  private val scope: CoroutineScope,
  private val onTelemetryUpdate: (Obd2Telemetry) -> Unit,
) : Obd2AdapterContract {
  override val id: String = "bluetooth_elm327_obd2"
  override val displayName: String = "Bluetooth ELM327 OBD2"

  private val _isRunning = MutableStateFlow(false)
  override val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

  private val _telemetry = MutableStateFlow(
    Obd2Telemetry(
      connectionState = Obd2ConnectionState.DISCONNECTED,
      statusMessage = "Not connected",
    ),
  )
  override val telemetry: StateFlow<Obd2Telemetry> = _telemetry.asStateFlow()

  private val _pairedDevices = MutableStateFlow<List<PairedBluetoothDevice>>(emptyList())
  override val pairedDevices: StateFlow<List<PairedBluetoothDevice>> = _pairedDevices.asStateFlow()

  private val _hasBluetoothPermission = MutableStateFlow(checkBluetoothPermission())
  override val hasBluetoothPermission: StateFlow<Boolean> = _hasBluetoothPermission.asStateFlow()

  private val _connectedAddress = MutableStateFlow<String?>(null)
  override val connectedAddress: StateFlow<String?> = _connectedAddress.asStateFlow()

  private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
  private val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

  private val ioMutex = Mutex()
  private var socket: BluetoothSocket? = null
  private var inputStream: InputStream? = null
  private var outputStream: OutputStream? = null
  private var pollingJob: Job? = null
  private var connectedName: String? = null

  private fun checkBluetoothPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.BLUETOOTH_CONNECT,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.BLUETOOTH,
      ) == PackageManager.PERMISSION_GRANTED
    }
  }

  fun onPermissionChanged() {
    val granted = checkBluetoothPermission()
    _hasBluetoothPermission.value = granted
    if (granted) {
      scope.launch { refreshPairedDevices() }
    }
  }

  override fun start() {
    onPermissionChanged()
    val lastAddress = settingsRepository.loadLastObd2Address()
    if (
      settingsRepository.loadObd2AutoConnect() &&
      lastAddress != null &&
      _hasBluetoothPermission.value &&
      !_isRunning.value
    ) {
      scope.launch { connect(lastAddress) }
    }
  }

  override fun stop() {
    scope.launch { disconnect() }
  }

  override suspend fun scanPairedDevices(): List<String> {
    return refreshPairedDevices().map { "${it.name} (${it.address})" }
  }

  @SuppressLint("MissingPermission")
  override suspend fun refreshPairedDevices(): List<PairedBluetoothDevice> = withContext(Dispatchers.IO) {
    val granted = checkBluetoothPermission()
    _hasBluetoothPermission.value = granted
    if (!granted) {
      emitTelemetry(
        _telemetry.value.copy(
          statusMessage = "Bluetooth permission required",
        ),
      )
      return@withContext emptyList()
    }
    val btAdapter = adapter
    if (btAdapter == null) {
      emitTelemetry(_telemetry.value.copy(statusMessage = "Bluetooth hardware unavailable"))
      return@withContext emptyList()
    }
    if (!btAdapter.isEnabled) {
      emitTelemetry(_telemetry.value.copy(statusMessage = "Bluetooth is turned off"))
      return@withContext emptyList()
    }

    val devices = runCatching {
      btAdapter.bondedDevices
        .orEmpty()
        .map { device ->
          val name = runCatching { device.name }.getOrNull().orEmpty().ifBlank { "Bluetooth Device" }
          val address = device.address ?: ""
          PairedBluetoothDevice(
            name = name,
            address = address,
            isLikelyObd2 = Elm327Parser.isLikelyObd2DeviceName(name),
          )
        }
        .filter { it.address.isNotBlank() }
        .sortedWith(compareByDescending<PairedBluetoothDevice> { it.isLikelyObd2 }.thenBy { it.name.lowercase() })
    }.getOrDefault(emptyList())

    _pairedDevices.value = devices
    devices
  }

  @SuppressLint("MissingPermission")
  override suspend fun connect(deviceAddress: String): Result<Unit> = withContext(Dispatchers.IO) {
    if (!checkBluetoothPermission()) {
      _hasBluetoothPermission.value = false
      val err = IllegalStateException("Bluetooth permission not granted")
      emitTelemetry(
        Obd2Telemetry(
          connectionState = Obd2ConnectionState.DISCONNECTED,
          statusMessage = "Grant Bluetooth permission first",
        ),
      )
      return@withContext Result.failure(err)
    }

    val btAdapter = adapter
      ?: return@withContext Result.failure(IllegalStateException("Bluetooth unavailable"))
    if (!btAdapter.isEnabled) {
      return@withContext Result.failure(IllegalStateException("Turn on Bluetooth in system settings"))
    }

    disconnect()

    emitTelemetry(
      Obd2Telemetry(
        connectionState = Obd2ConnectionState.CONNECTING,
        statusMessage = "Connecting to $deviceAddress…",
      ),
    )

    try {
      val device: BluetoothDevice = btAdapter.getRemoteDevice(deviceAddress)
      connectedName = runCatching { device.name }.getOrNull() ?: deviceAddress
      runCatching { btAdapter.cancelDiscovery() }

      val openedSocket = openRfcommSocket(device)
      socket = openedSocket
      inputStream = openedSocket.inputStream
      outputStream = openedSocket.outputStream

      // Standard ELM327 initialization sequence
      ioMutex.withLock {
        sendCommandLocked("ATZ", timeoutMs = 2_000L)
        delay(400L)
        sendCommandLocked("ATE0", timeoutMs = 1_000L) // Echo off
        sendCommandLocked("ATL0", timeoutMs = 1_000L) // Linefeeds off
        sendCommandLocked("ATS0", timeoutMs = 1_000L) // Spaces off
        sendCommandLocked("ATH0", timeoutMs = 1_000L) // Headers off
        sendCommandLocked("ATSP0", timeoutMs = 1_500L) // Auto protocol
      }

      _connectedAddress.value = deviceAddress
      _isRunning.value = true
      settingsRepository.saveLastObd2Address(deviceAddress)

      emitTelemetry(
        Obd2Telemetry(
          connectionState = Obd2ConnectionState.CONNECTED,
          connectedDeviceName = connectedName,
          statusMessage = "Connected to $connectedName",
        ),
      )

      startPollingLoop()
      Result.success(Unit)
    } catch (t: Throwable) {
      closeSocketQuietly()
      _isRunning.value = false
      _connectedAddress.value = null
      emitTelemetry(
        Obd2Telemetry(
          connectionState = Obd2ConnectionState.DISCONNECTED,
          statusMessage = "Connection failed: ${t.message ?: "Unable to reach adapter"}",
        ),
      )
      Result.failure(t)
    }
  }

  override suspend fun disconnect() = withContext(Dispatchers.IO) {
    pollingJob?.cancel()
    pollingJob = null
    closeSocketQuietly()
    _isRunning.value = false
    _connectedAddress.value = null
    connectedName = null
    emitTelemetry(
      Obd2Telemetry(
        connectionState = Obd2ConnectionState.DISCONNECTED,
        statusMessage = "Disconnected",
      ),
    )
  }

  override suspend fun readDtcs(): Result<List<String>> = withContext(Dispatchers.IO) {
    if (!_isRunning.value || socket == null) {
      return@withContext Result.failure(IllegalStateException("Connect an ELM327 adapter first"))
    }
    try {
      val response = ioMutex.withLock { sendCommandLocked("03", timeoutMs = 3_000L) }
      val dtcs = Elm327Parser.parseDtcs(response)
      emitTelemetry(
        _telemetry.value.copy(
          dtcs = dtcs,
          statusMessage = if (dtcs.isEmpty()) "No fault codes found" else "${dtcs.size} fault code(s) found",
        ),
      )
      Result.success(dtcs)
    } catch (t: Throwable) {
      Result.failure(t)
    }
  }

  override suspend fun clearDtcs(): Result<Unit> = withContext(Dispatchers.IO) {
    if (!_isRunning.value || socket == null) {
      return@withContext Result.failure(IllegalStateException("Connect an ELM327 adapter first"))
    }
    try {
      ioMutex.withLock { sendCommandLocked("04", timeoutMs = 3_000L) }
      emitTelemetry(
        _telemetry.value.copy(
          dtcs = emptyList(),
          statusMessage = "Fault codes cleared",
        ),
      )
      Result.success(Unit)
    } catch (t: Throwable) {
      Result.failure(t)
    }
  }

  private fun startPollingLoop() {
    pollingJob?.cancel()
    pollingJob = scope.launch(Dispatchers.IO) {
      var slowPollCounter = 0
      var consecutiveErrors = 0
      while (isActive && _isRunning.value) {
        try {
          val (rpmResp, speedResp, throttleResp, loadResp, coolantResp, fuelResp, voltResp) =
            ioMutex.withLock {
              val rpm = sendCommandLocked("010C")
              val spd = sendCommandLocked("010D")
              val thr = sendCommandLocked("0111")
              val load = if (slowPollCounter % 2 == 0) sendCommandLocked("0104") else ""
              val cool = if (slowPollCounter % 4 == 0) sendCommandLocked("0105") else ""
              val fuel = if (slowPollCounter % 10 == 0) sendCommandLocked("012F") else ""
              val volt = if (slowPollCounter % 4 == 0) sendCommandLocked("ATRV") else ""
              PollBatch(rpm, spd, thr, load, cool, fuel, volt)
            }
          slowPollCounter++
          consecutiveErrors = 0

          val prev = _telemetry.value
          val speedKmh = Elm327Parser.parseVehicleSpeedKmh(speedResp)
          val updated = prev.copy(
            connectionState = Obd2ConnectionState.CONNECTED,
            connectedDeviceName = connectedName,
            rpm = Elm327Parser.parseRpm(rpmResp) ?: prev.rpm,
            vehicleSpeedMps = speedKmh?.let { it / 3.6f } ?: prev.vehicleSpeedMps,
            throttlePercent = Elm327Parser.parseThrottlePercent(throttleResp) ?: prev.throttlePercent,
            engineLoadPercent = if (loadResp.isNotEmpty()) {
              Elm327Parser.parseEngineLoadPercent(loadResp) ?: prev.engineLoadPercent
            } else {
              prev.engineLoadPercent
            },
            coolantTempCelsius = if (coolantResp.isNotEmpty()) {
              Elm327Parser.parseCoolantTempC(coolantResp) ?: prev.coolantTempCelsius
            } else {
              prev.coolantTempCelsius
            },
            fuelLevelPercent = if (fuelResp.isNotEmpty()) {
              Elm327Parser.parseFuelLevelPercent(fuelResp) ?: prev.fuelLevelPercent
            } else {
              prev.fuelLevelPercent
            },
            batteryVoltage = if (voltResp.isNotEmpty()) {
              Elm327Parser.parseBatteryVoltage(voltResp) ?: prev.batteryVoltage
            } else {
              prev.batteryVoltage
            },
            statusMessage = "Streaming live PIDs",
          )
          emitTelemetry(updated)
          delay(POLL_INTERVAL_MS)
        } catch (t: IOException) {
          consecutiveErrors++
          if (consecutiveErrors >= MAX_CONSECUTIVE_ERRORS) {
            closeSocketQuietly()
            _isRunning.value = false
            _connectedAddress.value = null
            emitTelemetry(
              Obd2Telemetry(
                connectionState = Obd2ConnectionState.DISCONNECTED,
                statusMessage = "Connection lost — tap Connect to retry",
              ),
            )
            break
          }
          delay(500L)
        }
      }
    }
  }

  @SuppressLint("MissingPermission")
  private fun openRfcommSocket(device: BluetoothDevice): BluetoothSocket {
    return try {
      device.createRfcommSocketToServiceRecord(SPP_UUID).apply { connect() }
    } catch (_: IOException) {
      device.createInsecureRfcommSocketToServiceRecord(SPP_UUID).apply { connect() }
    }
  }

  private fun sendCommandLocked(command: String, timeoutMs: Long = 1_500L): String {
    val out = outputStream ?: throw IOException("Output stream closed")
    val inp = inputStream ?: throw IOException("Input stream closed")
    // Flush any stale unread bytes before sending the next command
    while (inp.available() > 0) {
      inp.read()
    }
    out.write("$command\r".toByteArray(Charsets.US_ASCII))
    out.flush()

    val buffer = StringBuilder()
    val deadline = System.currentTimeMillis() + timeoutMs
    val temp = ByteArray(128)
    while (System.currentTimeMillis() < deadline) {
      val available = inp.available()
      if (available > 0) {
        val read = inp.read(temp, 0, minOf(available, temp.size))
        if (read > 0) {
          val chunk = String(temp, 0, read, Charsets.US_ASCII)
          buffer.append(chunk)
          if (chunk.contains('>')) break
        }
      } else {
        Thread.sleep(20L)
      }
    }
    return buffer.toString()
  }

  private fun closeSocketQuietly() {
    runCatching { inputStream?.close() }
    runCatching { outputStream?.close() }
    runCatching { socket?.close() }
    inputStream = null
    outputStream = null
    socket = null
  }

  private fun emitTelemetry(value: Obd2Telemetry) {
    _telemetry.value = value
    onTelemetryUpdate(value)
  }

  private data class PollBatch(
    val rpm: String,
    val speed: String,
    val throttle: String,
    val load: String,
    val coolant: String,
    val fuel: String,
    val voltage: String,
  )

  companion object {
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private const val POLL_INTERVAL_MS = 250L
    private const val MAX_CONSECUTIVE_ERRORS = 4
  }
}
