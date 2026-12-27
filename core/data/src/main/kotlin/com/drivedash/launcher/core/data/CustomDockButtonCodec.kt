package com.drivedash.launcher.core.data

import com.drivedash.launcher.core.contracts.CustomDockButton
import com.drivedash.launcher.core.contracts.DockButtonIcon
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure Kotlin JSON encoder/decoder for [CustomDockButton] lists stored in SharedPreferences.
 */
object CustomDockButtonCodec {
  private const val FIELD_ID = "id"
  private const val FIELD_PACKAGE = "packageName"
  private const val FIELD_LABEL = "customLabel"
  private const val FIELD_ICON = "iconStyle"

  fun encode(buttons: List<CustomDockButton>): String {
    val array = JSONArray()
    buttons.forEach { button ->
      val obj = JSONObject().apply {
        put(FIELD_ID, button.id)
        put(FIELD_PACKAGE, button.packageName)
        put(FIELD_LABEL, button.customLabel)
        put(FIELD_ICON, button.iconStyle.name)
      }
      array.put(obj)
    }
    return array.toString()
  }

  fun decode(raw: String): List<CustomDockButton> {
    if (raw.isBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(raw)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val id = obj.optString(FIELD_ID).trim()
          val packageName = obj.optString(FIELD_PACKAGE).trim()
          if (id.isEmpty() || packageName.isEmpty()) continue
          val label = obj.optString(FIELD_LABEL).trim().ifEmpty {
            packageName.substringAfterLast('.')
          }
          val iconName = obj.optString(FIELD_ICON, DockButtonIcon.APP_ICON.name)
          val iconStyle = runCatching { DockButtonIcon.valueOf(iconName) }
            .getOrDefault(DockButtonIcon.APP_ICON)
          add(
            CustomDockButton(
              id = id,
              packageName = packageName,
              customLabel = label,
              iconStyle = iconStyle,
            ),
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}
