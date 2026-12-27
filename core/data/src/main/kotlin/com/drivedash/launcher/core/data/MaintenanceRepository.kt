package com.drivedash.launcher.core.data

import android.content.Context
import android.content.SharedPreferences
import com.drivedash.launcher.core.contracts.MaintenanceItem
import com.drivedash.launcher.core.contracts.MaintenanceKind
import com.drivedash.launcher.core.contracts.MaintenanceTrackerContract
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object MaintenanceCodec {
  private const val ENTRY_SEP = "\u001E"
  private const val FIELD_SEP = "\u001F"

  fun encode(items: List<MaintenanceItem>): String {
    return items.joinToString(ENTRY_SEP) { item ->
      listOf(
        escape(item.id),
        item.kind.name,
        escape(item.customName),
        java.lang.Double.doubleToRawLongBits(item.intervalMeters).toString(),
        java.lang.Double.doubleToRawLongBits(item.lastServiceOdometerMeters).toString(),
      ).joinToString(FIELD_SEP)
    }
  }

  fun decode(raw: String): List<MaintenanceItem> {
    if (raw.isBlank()) return emptyList()
    return raw.split(ENTRY_SEP).mapNotNull { entry ->
      val parts = entry.split(FIELD_SEP)
      if (parts.size < 5) return@mapNotNull null
      val kind = runCatching { MaintenanceKind.valueOf(parts[1]) }.getOrNull() ?: return@mapNotNull null
      val intervalBits = parts[3].toLongOrNull() ?: return@mapNotNull null
      val lastBits = parts[4].toLongOrNull() ?: return@mapNotNull null
      val interval = java.lang.Double.longBitsToDouble(intervalBits)
      val lastOdo = java.lang.Double.longBitsToDouble(lastBits)
      if (!interval.isFinite() || !lastOdo.isFinite()) return@mapNotNull null
      MaintenanceItem(
        id = parts[0],
        kind = kind,
        customName = parts[2],
        intervalMeters = interval.coerceAtLeast(1_000.0),
        lastServiceOdometerMeters = lastOdo.coerceAtLeast(0.0),
      )
    }
  }

  private fun escape(value: String): String =
    value.replace(ENTRY_SEP, " ").replace(FIELD_SEP, " ")
}

class MaintenanceRepository(context: Context) : MaintenanceTrackerContract {
  private val prefs: SharedPreferences =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _items = MutableStateFlow(loadOrSeedItems())
  override val items: StateFlow<List<MaintenanceItem>> = _items.asStateFlow()

  override fun markServiced(id: String, currentOdometerMeters: Double) {
    val safeOdo = currentOdometerMeters.coerceAtLeast(0.0)
    updateList { list ->
      list.map { item ->
        if (item.id == id) item.copy(lastServiceOdometerMeters = safeOdo) else item
      }
    }
  }

  override fun updateInterval(id: String, intervalMeters: Double) {
    val safeInterval = intervalMeters.coerceAtLeast(MIN_INTERVAL_METERS)
    updateList { list ->
      list.map { item ->
        if (item.id == id) item.copy(intervalMeters = safeInterval) else item
      }
    }
  }

  override fun addItem(
    kind: MaintenanceKind,
    customName: String,
    intervalMeters: Double,
    currentOdometerMeters: Double,
  ) {
    val item = MaintenanceItem(
      id = UUID.randomUUID().toString(),
      kind = kind,
      customName = customName.trim(),
      intervalMeters = intervalMeters.coerceAtLeast(MIN_INTERVAL_METERS),
      lastServiceOdometerMeters = currentOdometerMeters.coerceAtLeast(0.0),
    )
    updateList { it + item }
  }

  override fun removeItem(id: String) {
    updateList { list -> list.filterNot { it.id == id } }
  }

  private fun updateList(transform: (List<MaintenanceItem>) -> List<MaintenanceItem>) {
    val updated = transform(_items.value)
    prefs.edit().putString(KEY_ITEMS, MaintenanceCodec.encode(updated)).apply()
    _items.value = updated
  }

  private fun loadOrSeedItems(): List<MaintenanceItem> {
    if (!prefs.contains(KEY_ITEMS)) {
      val defaults = defaultItems()
      prefs.edit().putString(KEY_ITEMS, MaintenanceCodec.encode(defaults)).apply()
      return defaults
    }
    return MaintenanceCodec.decode(prefs.getString(KEY_ITEMS, "").orEmpty())
  }

  companion object {
    private const val PREFS_NAME = "drivedash_maintenance"
    private const val KEY_ITEMS = "maintenance_items"
    private const val MIN_INTERVAL_METERS = 804.672 // 0.5 mi

    fun defaultItems(): List<MaintenanceItem> = listOf(
      MaintenanceItem(
        id = "default_oil",
        kind = MaintenanceKind.OIL_CHANGE,
        intervalMeters = 8_046_720.0, // 5,000 mi
      ),
      MaintenanceItem(
        id = "default_tires",
        kind = MaintenanceKind.TIRE_ROTATION,
        intervalMeters = 12_070_080.0, // 7,500 mi
      ),
      MaintenanceItem(
        id = "default_air_filter",
        kind = MaintenanceKind.AIR_FILTER,
        intervalMeters = 24_140_160.0, // 15,000 mi
      ),
    )
  }
}
