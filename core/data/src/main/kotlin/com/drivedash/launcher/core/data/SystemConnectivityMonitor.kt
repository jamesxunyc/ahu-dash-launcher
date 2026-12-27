package com.drivedash.launcher.core.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SystemLinkState {
  OFF,
  ON,
  CONNECTED,
}

data class SystemConnectivityState(
  val wifiState: SystemLinkState = SystemLinkState.OFF,
  val bluetoothState: SystemLinkState = SystemLinkState.OFF,
)

/**
 * Monitors Android system Wi-Fi and Bluetooth enabled/connected state for quick
 * display in the top cockpit status strip.
 */
class SystemConnectivityMonitor(context: Context) {
  private val appContext = context.applicationContext
  private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
  private val connectivityManager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
  private val bluetoothAdapter: BluetoothAdapter? = runCatching {
    val manager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    manager?.adapter
  }.getOrNull()

  private val _state = MutableStateFlow(readCurrentState())
  val state: StateFlow<SystemConnectivityState> = _state.asStateFlow()

  private var started = false
  private var networkCallbackRegistered = false

  private val networkCallback = object : ConnectivityManager.NetworkCallback() {
    override fun onAvailable(network: Network) = refresh()
    override fun onLost(network: Network) = refresh()
    override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = refresh()
  }

  private val stateReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      refresh()
    }
  }

  fun start() {
    if (started) {
      refresh()
      return
    }
    started = true
    refresh()

    val filter = IntentFilter().apply {
      addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
      addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
      addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
    }
    runCatching {
      ContextCompat.registerReceiver(
        appContext,
        stateReceiver,
        filter,
        ContextCompat.RECEIVER_EXPORTED,
      )
    }

    val request = NetworkRequest.Builder()
      .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
      .build()
    runCatching {
      connectivityManager?.registerNetworkCallback(request, networkCallback)
      networkCallbackRegistered = true
    }
  }

  fun stop() {
    if (!started) return
    started = false
    runCatching { appContext.unregisterReceiver(stateReceiver) }
    if (networkCallbackRegistered) {
      runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
      networkCallbackRegistered = false
    }
  }

  fun refresh() {
    _state.value = readCurrentState()
  }

  @SuppressLint("MissingPermission")
  private fun readCurrentState(): SystemConnectivityState {
    val wifiEnabled = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(false)
    val wifiConnected = runCatching {
      val cm = connectivityManager ?: return@runCatching false
      val network = cm.activeNetwork ?: return@runCatching false
      val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
      caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)

    val btAdapter = bluetoothAdapter
    val btEnabled = runCatching { btAdapter?.isEnabled == true }.getOrDefault(false)
    val hasBtConnectPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      ContextCompat.checkSelfPermission(
        appContext,
        Manifest.permission.BLUETOOTH_CONNECT,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
    val btConnected = if (btEnabled && btAdapter != null && hasBtConnectPerm) {
      runCatching {
        btAdapter.getProfileConnectionState(BluetoothProfile.HEADSET) == BluetoothProfile.STATE_CONNECTED ||
          btAdapter.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothProfile.STATE_CONNECTED
      }.getOrDefault(false)
    } else {
      false
    }

    return SystemConnectivityState(
      wifiState = resolveLinkState(enabled = wifiEnabled, connected = wifiConnected),
      bluetoothState = resolveLinkState(enabled = btEnabled, connected = btConnected),
    )
  }

  companion object {
    fun resolveLinkState(enabled: Boolean, connected: Boolean): SystemLinkState = when {
      !enabled -> SystemLinkState.OFF
      connected -> SystemLinkState.CONNECTED
      else -> SystemLinkState.ON
    }
  }
}
