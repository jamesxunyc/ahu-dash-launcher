package com.drivedash.launcher.feature.phone

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.CallLog
import android.telecom.TelecomManager
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.drivedash.launcher.core.contracts.CallState
import com.drivedash.launcher.core.contracts.HandsFreePhoneContract
import com.drivedash.launcher.core.contracts.PhoneState
import com.drivedash.launcher.core.contracts.QuickContact
import com.drivedash.launcher.core.contracts.RecentCallEntry
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Hands-Free Bluetooth HFP & Telephony controller.
 * Safely degrades on Wi-Fi tablets or when optional permissions are not granted.
 */
class AndroidHandsFreePhoneController(
  private val context: Context,
  private val scope: CoroutineScope,
) : HandsFreePhoneContract {
  private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  private val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
  private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
  private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
  private val btAdapter: BluetoothAdapter? get() = bluetoothManager?.adapter

  private var headsetProxy: BluetoothHeadset? = null
  private var callTimerJob: Job? = null
  private var telephonyRegistered = false
  private var legacyListener: PhoneStateListener? = null
  private var modernCallback: Any? = null

  private val _phoneState = MutableStateFlow(
    PhoneState(
      hasPhonePermissions = checkPhonePermissions(),
      favorites = loadFavorites(),
    ),
  )
  override val phoneState: StateFlow<PhoneState> = _phoneState.asStateFlow()

  private val profileListener = object : BluetoothProfile.ServiceListener {
    @SuppressLint("MissingPermission")
    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
      if (profile == BluetoothProfile.HEADSET && proxy is BluetoothHeadset) {
        headsetProxy = proxy
        updateBluetoothHeadsetStatus()
      }
    }

    override fun onServiceDisconnected(profile: Int) {
      if (profile == BluetoothProfile.HEADSET) {
        headsetProxy = null
        _phoneState.update { it.copy(isConnected = false, deviceName = null) }
      }
    }
  }

  fun start() {
    refreshState()
  }

  fun release() {
    callTimerJob?.cancel()
    callTimerJob = null
    unregisterTelephonyListener()
    headsetProxy?.let { proxy ->
      runCatching { btAdapter?.closeProfileProxy(BluetoothProfile.HEADSET, proxy) }
    }
    headsetProxy = null
  }

  override fun refreshState() {
    val hasPerms = checkPhonePermissions()
    _phoneState.update { it.copy(hasPhonePermissions = hasPerms) }
    if (hasBluetoothConnectPermission() && headsetProxy == null) {
      runCatching {
        btAdapter?.getProfileProxy(context, profileListener, BluetoothProfile.HEADSET)
      }
    } else {
      updateBluetoothHeadsetStatus()
    }
    if (hasPermission(Manifest.permission.READ_PHONE_STATE)) {
      registerTelephonyListener()
    }
    if (hasPermission(Manifest.permission.READ_CALL_LOG)) {
      loadRecentCallsAsync()
    }
  }

  @SuppressLint("MissingPermission")
  override fun dial(number: String) {
    val cleaned = PhoneLogic.normalizeDialNumber(number)
    if (cleaned.isEmpty()) return

    val uri = Uri.parse("tel:${Uri.encode(cleaned)}")
    val launched = if (hasPermission(Manifest.permission.CALL_PHONE)) {
      runCatching {
        context.startActivity(
          Intent(Intent.ACTION_CALL, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          },
        )
        true
      }.getOrDefault(false)
    } else {
      false
    }

    if (!launched) {
      val fallbackOk = runCatching {
        context.startActivity(
          Intent(Intent.ACTION_DIAL, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          },
        )
        true
      }.getOrDefault(false)
      if (!fallbackOk) {
        _phoneState.update { it.copy(statusMessage = "No phone dialer app available on this device") }
        return
      }
    }

    _phoneState.update {
      it.copy(
        remoteNumber = cleaned,
        remoteDisplayName = it.favorites.firstOrNull { fav ->
          PhoneLogic.normalizeDialNumber(fav.number) == cleaned
        }?.name ?: cleaned,
        statusMessage = "Dialing $cleaned",
      )
    }
  }

  @SuppressLint("MissingPermission")
  override fun answerCall() {
    if (hasPermission(Manifest.permission.ANSWER_PHONE_CALLS)) {
      val ok = runCatching {
        telecomManager?.acceptRingingCall()
        true
      }.getOrDefault(false)
      if (!ok) {
        _phoneState.update { it.copy(statusMessage = "Unable to answer call automatically") }
      }
    } else {
      _phoneState.update { it.copy(statusMessage = "Grant Phone permissions to answer hands-free") }
    }
  }

  @SuppressLint("MissingPermission")
  override fun hangUp() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && hasPermission(Manifest.permission.ANSWER_PHONE_CALLS)) {
      @Suppress("DEPRECATION")
      val ok = runCatching { telecomManager?.endCall() == true }.getOrDefault(false)
      if (!ok) {
        _phoneState.update { it.copy(statusMessage = "Use active call screen to hang up") }
      }
    } else {
      _phoneState.update { it.copy(statusMessage = "Grant Phone permissions to end calls hands-free") }
    }
  }

  override fun toggleMute() {
    val nextMuted = !_phoneState.value.isMuted
    runCatching { audioManager.isMicrophoneMute = nextMuted }
    _phoneState.update { it.copy(isMuted = nextMuted) }
  }

  @Suppress("DEPRECATION")
  override fun toggleSpeaker() {
    val nextSpeaker = !_phoneState.value.isSpeakerOn
    runCatching { audioManager.isSpeakerphoneOn = nextSpeaker }
    _phoneState.update { it.copy(isSpeakerOn = nextSpeaker) }
  }

  override fun addFavorite(name: String, number: String) {
    val cleanName = name.trim()
    val cleanNumber = PhoneLogic.normalizeDialNumber(number)
    if (cleanName.isEmpty() || cleanNumber.isEmpty()) return
    val updated = _phoneState.value.favorites + QuickContact(
      id = UUID.randomUUID().toString(),
      name = cleanName,
      number = cleanNumber,
    )
    saveFavorites(updated)
    _phoneState.update { it.copy(favorites = updated) }
  }

  override fun removeFavorite(id: String) {
    val updated = _phoneState.value.favorites.filterNot { it.id == id }
    saveFavorites(updated)
    _phoneState.update { it.copy(favorites = updated) }
  }

  @SuppressLint("MissingPermission")
  private fun updateBluetoothHeadsetStatus() {
    if (!hasBluetoothConnectPermission()) return
    val proxy = headsetProxy ?: return
    val connected = runCatching { proxy.connectedDevices }.getOrDefault(emptyList())
    val first = connected.firstOrNull()
    val name = first?.let { runCatching { it.name }.getOrNull() }
    _phoneState.update {
      it.copy(
        isConnected = first != null,
        deviceName = name,
      )
    }
  }

  private fun registerTelephonyListener() {
    val tm = telephonyManager ?: return
    if (telephonyRegistered) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      runCatching {
        val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
          override fun onCallStateChanged(state: Int) {
            handleCallStateChanged(state)
          }
        }
        tm.registerTelephonyCallback(context.mainExecutor, callback)
        modernCallback = callback
        telephonyRegistered = true
      }
    } else {
      @Suppress("DEPRECATION")
      runCatching {
        val listener = object : PhoneStateListener() {
          @Deprecated("Deprecated in Java")
          override fun onCallStateChanged(state: Int, phoneNumber: String?) {
            handleCallStateChanged(state, phoneNumber)
          }
        }
        tm.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
        legacyListener = listener
        telephonyRegistered = true
      }
    }
  }

  private fun unregisterTelephonyListener() {
    val tm = telephonyManager ?: return
    if (!telephonyRegistered) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      (modernCallback as? TelephonyCallback)?.let {
        runCatching { tm.unregisterTelephonyCallback(it) }
      }
      modernCallback = null
    } else {
      @Suppress("DEPRECATION")
      legacyListener?.let {
        runCatching { tm.listen(it, PhoneStateListener.LISTEN_NONE) }
      }
      legacyListener = null
    }
    telephonyRegistered = false
  }

  private fun handleCallStateChanged(state: Int, number: String? = null) {
    val mapped = when (state) {
      TelephonyManager.CALL_STATE_RINGING -> CallState.RINGING
      TelephonyManager.CALL_STATE_OFFHOOK -> CallState.ACTIVE
      else -> CallState.IDLE
    }
    if (mapped == CallState.ACTIVE) {
      startCallTimer()
    } else {
      callTimerJob?.cancel()
      callTimerJob = null
    }
    _phoneState.update { current ->
      current.copy(
        callState = mapped,
        remoteNumber = number?.takeIf { it.isNotBlank() } ?: if (mapped == CallState.IDLE) null else current.remoteNumber,
        remoteDisplayName = if (mapped == CallState.IDLE) null else current.remoteDisplayName ?: number,
        callDurationSeconds = if (mapped == CallState.ACTIVE) current.callDurationSeconds else 0,
      )
    }
    if (mapped == CallState.IDLE && hasPermission(Manifest.permission.READ_CALL_LOG)) {
      loadRecentCallsAsync()
    }
  }

  private fun startCallTimer() {
    callTimerJob?.cancel()
    callTimerJob = scope.launch {
      var elapsed = 0
      while (isActive) {
        delay(1_000L)
        elapsed++
        _phoneState.update { it.copy(callDurationSeconds = elapsed) }
      }
    }
  }

  @SuppressLint("MissingPermission")
  private fun loadRecentCallsAsync() {
    scope.launch {
      val recents = withContext(Dispatchers.IO) {
        val list = mutableListOf<RecentCallEntry>()
        runCatching {
          val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
          )
          context.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC",
          )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
            val nameCol = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
            val numCol = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
            val typeCol = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
            val dateCol = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
            var count = 0
            while (cursor.moveToNext() && count < 20) {
              val id = cursor.getString(idCol).orEmpty()
              val num = cursor.getString(numCol).orEmpty()
              val name = cursor.getString(nameCol).orEmpty().ifBlank { num }
              val typeLabel = when (cursor.getInt(typeCol)) {
                CallLog.Calls.INCOMING_TYPE -> "Incoming"
                CallLog.Calls.OUTGOING_TYPE -> "Outgoing"
                CallLog.Calls.MISSED_TYPE -> "Missed"
                else -> "Call"
              }
              val date = cursor.getLong(dateCol)
              if (num.isNotBlank()) {
                list.add(RecentCallEntry(id, name, num, typeLabel, date))
                count++
              }
            }
          }
        }
        list
      }
      _phoneState.update { it.copy(recentCalls = recents) }
    }
  }

  private fun hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

  private fun hasBluetoothConnectPermission(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      hasPermission(Manifest.permission.BLUETOOTH_CONNECT)
    } else {
      hasPermission(Manifest.permission.BLUETOOTH)
    }

  private fun checkPhonePermissions(): Boolean =
    hasPermission(Manifest.permission.CALL_PHONE) &&
      hasPermission(Manifest.permission.READ_PHONE_STATE)

  private fun loadFavorites(): List<QuickContact> =
    PhoneLogic.decodeFavorites(prefs.getString(KEY_FAVORITES, "").orEmpty())

  private fun saveFavorites(favorites: List<QuickContact>) {
    prefs.edit().putString(KEY_FAVORITES, PhoneLogic.encodeFavorites(favorites)).apply()
  }

  companion object {
    private const val PREFS_NAME = "ahu_phone_prefs"
    private const val KEY_FAVORITES = "quick_dial_favorites"
  }
}
